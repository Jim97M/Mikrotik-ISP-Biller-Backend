package com.userservice.service;

import com.userservice.enums.OtpType;

public interface OtpService {

    public String generateAndSave(String email, OtpType type);

    public boolean verify(String email, String code, OtpType type);
}
