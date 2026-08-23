package com.userservice.service;

import com.userservice.entity.RefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

public interface RefreshTokenService {

    public RefreshToken createRefreshToken(Long id);

    public RefreshToken findByRefreshToken(String refreshToken);

    public RefreshToken verifyExpiration(RefreshToken refreshToken);

}
