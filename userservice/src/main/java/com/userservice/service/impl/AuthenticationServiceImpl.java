package com.userservice.service.impl;

import com.userservice.entity.RefreshToken;
import com.userservice.entity.User;
import com.userservice.entity.UserRoles;
import com.userservice.enums.OtpType;
import com.userservice.event.EmailRequestEvent;
import com.userservice.exception.APIConflictException;
import com.userservice.payload.request.*;
import com.userservice.payload.response.user.JwtResponse;
import com.userservice.payload.response.user.UserRegistrationResponse;
import com.userservice.repository.RefreshTokenRepository;
import com.userservice.repository.UserRepository;
import com.userservice.repository.UserRolesRepository;
import com.userservice.security.jwt.JwtUtils;
import com.userservice.security.service.UserDetailsImpl;
import com.userservice.service.AuthenticationService;
import com.userservice.service.OtpService;
import com.userservice.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationServiceImpl implements AuthenticationService {


    private static final Logger logger = LoggerFactory.getLogger(AuthenticationServiceImpl.class);

    private final UserRepository userRepository;


    private final RefreshTokenRepository refreshTokenRepository;


    private final PasswordEncoder bcryptPasswordEncoder;


    private final BaseServiceImpl baseService;

    private final AuthenticationManager authenticationManager;

    private final JwtUtils jwtUtils;

    private final OtpService otpService;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final RefreshTokenService refreshTokenService;



    private static final String PERMISSIONS_CACHE_KEY = "user:permissions:";


    @Autowired
    private UserRolesRepository userRolesRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;



    private static final int BATCH_SIZE = 100;
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final String PHONE_REGEX = "^\\+?[1-9]\\d{1,14}$";

    public AuthenticationServiceImpl(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository, PasswordEncoder bcryptPasswordEncoder, BaseServiceImpl baseService, AuthenticationManager authenticationManager, JwtUtils jwtUtils, OtpService otpService, KafkaTemplate<String, Object> kafkaTemplate, RefreshTokenService refreshTokenService, UserRolesRepository userRolesRepository, RedisTemplate<String, Object> redisTemplate) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.bcryptPasswordEncoder = bcryptPasswordEncoder;
        this.baseService = baseService;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.otpService = otpService;
        this.kafkaTemplate = kafkaTemplate;
        this.refreshTokenService = refreshTokenService;
        this.userRolesRepository = userRolesRepository;
        this.redisTemplate = redisTemplate;
    }

    public HandleRegistrationDto handleUserRegistration(UserRegistrationRequest request, HttpServletRequest httpServletRequest) throws Exception {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new APIConflictException("Email Already Exists, Please Try Another Email");
        }

        String password = request.getPassword();

        if (password == null || password.isBlank()) {
            password = generateRandomPassword();
        }

        User user = User.builder()
                .email(request.getEmail().toLowerCase())
                .password(bcryptPasswordEncoder.encode(password))
                .username(request.getUsername())
                .firstname(request.getFirstname())
                .lastname(request.getLastname())
                .first_authentication(true)
                .activated(true)
                .initial_password(true)
                .phoneNumber(request.getPhoneNumber())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
//
        if (request.getRoleId() != null) {
            user.setRoles(new ArrayList<>());
            UserRoles role = userRolesRepository.findById(request.getRoleId())
                    .orElseThrow(() -> {
                        logger.error("Role ID: {} not found", request.getRoleId());
                        return new RuntimeException("Role not found with ID: " + request.getRoleId());
                    });
            user.getRoles().add(role);
        }

        User savedUser = saveUser(user);

//        String otp = otpService.generateAndSave(savedUser.getEmail(), OtpType.REGISTRATION);  // ← changed


        EmailRequestEvent event = new EmailRequestEvent(
                savedUser.getEmail(),
                "Verify your account",
                "Your OTP code is: " + 123553 + ". It expires in 5 minutes."
        );
        kafkaTemplate.send("email-request-topic", savedUser.getEmail(), event);
        logger.info("Published OTP email event for: {}", savedUser.getEmail());

        HandleRegistrationDto registrationDto = new HandleRegistrationDto(user);
        registrationDto.setUser(savedUser);

        return registrationDto;
    }

    private User saveUser(User user) {
        try {

            return userRepository.save(user);
        } catch (Exception e) {
            logger.error("Error Saving User into Database", e);
            throw e; // Rethrow the exception or handle it appropriately
        }
    }

//    private UserType validateUserType(Enum userType) {
//        try {
//            return UserType.valueOf(userType.name());
//        } catch (IllegalArgumentException e) {
//            throw new InvalidUserTypeException("Invalid UserType: " + userType);
//        }
//    }

    @Override
    public UserRegistrationResponse registerUser(UserRegistrationRequest request, HttpServletRequest httpServletRequest) throws Exception {
        request.setEmail(request.getEmail().toLowerCase());

        HandleRegistrationDto handleRegistrationDto = handleUserRegistration(request, httpServletRequest);

        return UserRegistrationResponse.build(handleRegistrationDto.getUser());
    }


    @Override
    @Transactional
    public ResponseEntity<?> loginUser(LoginRequest request) {

        request.setEmail(request.getEmail().toLowerCase());
        User user = baseService.getUserByEmail(request.getEmail());


        if (!user.isActivated()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("User Is Inactive");
        }

        if (user != null && passwordMatches(request.getPassword(), user.getPassword())) {



            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(user.getEmail().toLowerCase(), request.getPassword()));
            SecurityContextHolder.getContext().setAuthentication(authentication);


//            TerritoryDto territoryDto = TerritoryMapper.toDto(user.getTerritory());


//            TerritoryDto territoryDto = territoryRepository.findTerritoryDtoByUserId(user.getId());

            String jwt = jwtUtils.generateJwtToken(authentication);

            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            List<JwtResponse.ServicePermission> services = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(authority -> {
                        String[] parts = authority.split(":");
                        return new JwtResponse.ServicePermission(parts[0], parts[1]);
                    })
                    .collect(Collectors.toList());

            List<String> roles = user.getRoles().stream()
                    .map(UserRoles::getRoleName)
                    .collect(Collectors.toList());


            RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());

            long durationInMillis = Duration.between(Instant.now(), refreshToken.getExpiryDate()).toMillis();

            return ResponseEntity.ok().body(new JwtResponse(jwt, userDetails.getId(), userDetails.getUsername(), user.getPhoneNumber(), user.getFirstname(), user.getLastname(), refreshToken.getRefreshToken(), durationInMillis, roles, services));

        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Email or Password Is Incorrect");

    }

    @Override
    public ResponseEntity<?> verifyOtpAndLogin(OtpRequest otpRequest) {
        User user = baseService.getUserByEmail(otpRequest.getEmail());

        if (user == null) {
            return ResponseEntity.badRequest().body("User Not Found");
        }

        boolean otpValid = otpService.verify(otpRequest.getEmail(), otpRequest.getOtp(), OtpType.REGISTRATION);
        if (!otpValid) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Wrong or expired OTP, please try again");
        }

        if (!passwordMatches(otpRequest.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Incorrect Email Or Password");
        }

        Hibernate.initialize(user.getRoles());

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getEmail().toLowerCase(), otpRequest.getPassword())
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);

            String jwt = jwtUtils.generateJwtToken(authentication);
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            Set<String> permissions = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toSet());
            String cacheKey = PERMISSIONS_CACHE_KEY + userDetails.getUsername();
            redisTemplate.opsForValue().set(cacheKey, permissions, 10, TimeUnit.MINUTES);

            List<String> roles = user.getRoles().stream()
                    .map(UserRoles::getRoleName)
                    .collect(Collectors.toList());

            List<JwtResponse.ServicePermission> services = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(authority -> {
                        String[] parts = authority.split(":");
                        return new JwtResponse.ServicePermission(parts[0], parts[1]);
                    })
                    .collect(Collectors.toList());

            RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());
            long durationInMillis = Duration.between(Instant.now(), refreshToken.getExpiryDate()).toMillis();

            return ResponseEntity.ok().body(new JwtResponse(
                    jwt,
                    userDetails.getId(),
                    userDetails.getUsername(),
                    user.getPhoneNumber(),
                    user.getFirstname(),
                    user.getLastname(),
                    refreshToken.getRefreshToken(),
                    durationInMillis,
                    roles,
                    services
            ));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication failed: " + ex.getMessage());
        }
    }

    @Override
    public ResponseEntity<?> verifyOtp(VerifyPasswordOtpRequest verifyPasswordOtpRequest) {

        User user = userRepository.findByMail(verifyPasswordOtpRequest.getEmail());

        if (user == null) {
            return ResponseEntity.badRequest().body("User Not Found");
        }

        boolean otpValid = otpService.verify(
                verifyPasswordOtpRequest.getEmail(),
                verifyPasswordOtpRequest.getOtp(),
                OtpType.PASSWORD_RESET
        );

        if (!otpValid) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Wrong or expired OTP, please try again");
        }

        return ResponseEntity.status(HttpStatus.OK).body("OTP Validated Successfully");
    }


    private boolean passwordMatches(String rawPassword, String encodedPassword) {

        return bcryptPasswordEncoder.matches(rawPassword, encodedPassword);
    }

    public String generateRandomPassword(){
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

        SecureRandom random = new SecureRandom();

        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < 8; i++){
            int randomIndex = random.nextInt(characters.length());
            builder.append(characters.charAt(randomIndex));
        }

        return builder.toString();
    }


}