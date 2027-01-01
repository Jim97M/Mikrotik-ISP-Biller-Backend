package com.userservice.web.rest;

import com.userservice.payload.request.LoginRequest;
import com.userservice.payload.request.OtpRequest;
import com.userservice.payload.request.UserRegistrationRequest;
import com.userservice.payload.response.user.UserRegistrationResponse;
import com.userservice.security.jwt.JwtUtils;
import com.userservice.service.AuthenticationService;
import com.userservice.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Slf4j
@RequiredArgsConstructor
public class AuthenticationController {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private JwtUtils jwtUtils;


    @PostMapping("/register")
    @CrossOrigin(origins = "*")
    public ResponseEntity<UserRegistrationResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest userRegistrationRequest,
            HttpServletRequest httpServletRequest) throws Exception {

        UserRegistrationResponse response = authenticationService.registerUser(userRegistrationRequest, httpServletRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PostMapping("/login")
    @CrossOrigin(origins = "*")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest loginRequest){
        return authenticationService.loginUser(loginRequest);
    }

    @PostMapping("/login/2fa/verify")
    @CrossOrigin(origins = "*")
    public ResponseEntity<?> verifyLoginTwoFactor(@Valid @RequestBody OtpRequest otpRequest) {
        return authenticationService.verifyOtpAndLogin(otpRequest);
    }
}
