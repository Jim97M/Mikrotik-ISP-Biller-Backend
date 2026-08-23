package com.userservice.service.impl;
import com.userservice.entity.RefreshToken;
import com.userservice.repository.RefreshTokenRepository;
import com.userservice.repository.UserRepository;
import com.userservice.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    @Value("${token.refreshexpiration}")
    private Long refreshTokenDurationMs;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;
    @Autowired
    UserRepository userRepository;

    @Override
    public RefreshToken createRefreshToken(Long id) {

        Optional<RefreshToken> existingTokenOpt = refreshTokenRepository.findByUser_Id(id);

        RefreshToken refreshToken = existingTokenOpt.orElseGet(RefreshToken::new);
        refreshToken.setUser(userRepository.findById(id).get());

        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setRefreshToken(UUID.randomUUID().toString());
        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshToken;
    }

    @Override
    public RefreshToken findByRefreshToken(String refreshToken) {
        return refreshTokenRepository.findByRefreshToken(refreshToken);
    }


    public RefreshToken verifyExpiration(RefreshToken refreshToken){
        if(refreshToken.getExpiryDate().compareTo(Instant.now())<0){
            refreshTokenRepository.delete(refreshToken);
            throw new RuntimeException(refreshToken.getRefreshToken() + " Refresh token is expired. Please make a new login..!");
        }
        return refreshToken;
    }
}

