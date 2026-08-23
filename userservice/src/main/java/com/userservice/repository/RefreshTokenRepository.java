package com.userservice.repository;

import com.userservice.entity.RefreshToken;
import com.userservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @Query("SELECT rt FROM RefreshToken rt WHERE rt.refreshToken = ?1")
    RefreshToken findByRefreshToken(String refreshToken);
    @Modifying
    @Transactional
    int deleteByUser(User user);


    Optional<RefreshToken> findByUser_Id(Long userId);
}
