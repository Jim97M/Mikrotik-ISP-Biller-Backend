package com.userservice.service.impl;

import com.userservice.entity.Otp;
import com.userservice.enums.OtpType;
import com.userservice.repository.OtpRepository;
import com.userservice.service.OtpService;
import com.userservice.utils.OtpGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private OtpGenerator otpGenerator;

    private static final int EXPIRY_MINUTES = 5;

    public String generateAndSave(String email, OtpType type) {

        otpRepository.deleteByEmailAndType(email, type);

        String code = otpGenerator.generate();
        Otp otp = Otp.builder()
                .email(email)
                .code(code)
                .type(type)
                .expiresAt(LocalDateTime.now().plusMinutes(EXPIRY_MINUTES))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        otpRepository.save(otp);

        return code;
    }

    public boolean verify(String email, String code, OtpType type) {
        Optional<Otp> otpOpt = otpRepository.findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(email, type);

        if (otpOpt.isEmpty()) return false;

        Otp otp = otpOpt.get();

        if (otp.isUsed()) return false;
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) return false;
        if (!otp.getCode().equals(code)) return false;

        otp.setUsed(true);
        otpRepository.save(otp);
        return true;
    }
}
