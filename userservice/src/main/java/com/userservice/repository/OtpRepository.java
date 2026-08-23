package com.userservice.repository;

import com.userservice.entity.Otp;
import com.userservice.enums.OtpType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp, Long> {

    Optional<Otp> findTopByEmailAndTypeAndUsedFalseOrderByCreatedAtDesc(String email, OtpType type);

    void deleteByEmailAndType(String email, OtpType type);
}
