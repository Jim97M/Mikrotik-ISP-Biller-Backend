package com.userservice.service;

import com.userservice.payload.request.LoginRequest;
import com.userservice.payload.request.OtpRequest;
import com.userservice.payload.request.UserRegistrationRequest;
import com.userservice.payload.request.VerifyPasswordOtpRequest;
import com.userservice.payload.response.user.UserRegistrationResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

public interface AuthenticationService {

    UserRegistrationResponse registerUser(UserRegistrationRequest request, HttpServletRequest httpServletRequest) throws Exception;
    ResponseEntity<?> loginUser(LoginRequest request);

    ResponseEntity<?> verifyOtpAndLogin(OtpRequest otpRequest);


    public ResponseEntity<?> verifyOtp(VerifyPasswordOtpRequest verifyPasswordOtpRequest);
}
