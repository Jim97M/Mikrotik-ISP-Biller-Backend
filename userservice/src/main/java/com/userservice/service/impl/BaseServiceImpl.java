package com.userservice.service.impl;

import com.userservice.entity.User;
import com.userservice.exception.ApiResourceNotFoundException;
import com.userservice.repository.UserRepository;
import com.userservice.security.service.UserDetailsImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;


import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class BaseServiceImpl {

    private static final Logger logger = LoggerFactory.getLogger(BaseServiceImpl.class);
    private final UserRepository userRepository;

    public BaseServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getUserByEmail(String email){
        User user;

        user = userRepository.findByEmail(email).orElseThrow(() -> new ApiResourceNotFoundException("USER NOT FOUND"));

        return user;
    }

//    public User getUserFromSecurityContext(){
//        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
//        logger.info("Principal type: {}", principal.getClass().getName());
//
//
//        if(principal instanceof UserDetailsImpl){
//            UserDetailsImpl userDetails = (UserDetailsImpl) principal;
//
//            return userRepository.findByEmail(userDetails.getEmail())
//                    .orElseThrow(() -> new ApiResourceNotFoundException("USER_NOT_LOGIN"));
//        } else {
//            throw new ApiResourceNotFoundException("USER_NOT_LOGIN");
//        }
//    }

    public User getUserFromSecurityContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            logger.error("No authentication found in SecurityContext or not authenticated");
            throw new ApiResourceNotFoundException("USER_NOT_LOGIN");
        }

        Object principal = authentication.getPrincipal();
        logger.info("Principal type: {}, Principal: {}",
                principal != null ? principal.getClass().getName() : "null", principal);

        if (principal instanceof UserDetailsImpl) {
            UserDetailsImpl userDetails = (UserDetailsImpl) principal;
            logger.info("Authenticated user: {}", userDetails.getUsername());
            return userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new ApiResourceNotFoundException("USER_NOT_LOGIN"));
        } else {
            logger.error("Principal is not UserDetailsImpl: {}", principal);
            throw new ApiResourceNotFoundException("USER_NOT_LOGIN");
        }
    }
}
