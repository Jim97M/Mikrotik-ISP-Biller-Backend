package com.userservice.payload.response.user;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class JwtResponse {
    private final String token;
    private final String type = "Bearer";
    private final Long id;
    private final String email;
    private final String phoneNumber;
    private final String firstname;
    private final String lastname;
    private final String refreshToken;
    private final Long sessionDuration;
    private final List<String> roles;
    private final List<ServicePermission> services;

    public JwtResponse(String token, Long id, String email, String phoneNumber, String firstname, String lastname,
                       String refreshToken, Long sessionDuration, List<String> roles, List<ServicePermission> services) {
        this.token = token;
        this.id = id;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.firstname = firstname;
        this.lastname = lastname;
        this.refreshToken = refreshToken;
        this.sessionDuration = sessionDuration;
        this.roles = roles;
        this.services = services;
    }



    public static class ServicePermission {
        private final String module;
        private final String permission;

        public ServicePermission(String module, String permission) {
            this.module = module;
            this.permission = permission;
        }

        // Getters
        public String getModule() { return module; }
        public String getPermission() { return permission; }
    }

    // Getters
    public String getToken() { return token; }
    public String getType() { return type; }
    public Long getId() { return id; }
    public String getEmail() { return email; }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getFirstname() { return firstname; }
    public String getLastname() { return lastname; }
    public String getRefreshToken() { return refreshToken; }
    public Long getSessionDuration() { return sessionDuration; }
    public List<String> getRoles() { return roles; }
    public List<ServicePermission> getServices() { return services; }



}
