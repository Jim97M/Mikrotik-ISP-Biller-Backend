package com.userservice.payload.response.user;

import com.userservice.entity.User;
import com.userservice.entity.UserRoles;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class UserRegistrationResponse {
    private String email;

    private String userType;

    private String token;

    private List<UserRoles> roles;

    public String username;
    private Boolean first_authentication;

    private Boolean initial_password;

    public UserRegistrationResponse(String email, String userType, List<UserRoles> roles, String username, Boolean first_authentication, Boolean initial_password) {
        this.email = email;
        this.userType = userType;
        this.roles = roles;
        this.username = username;
        this.first_authentication = first_authentication;
        this.initial_password = initial_password;
    }

    public static UserRegistrationResponse build(User user){
        return new UserRegistrationResponse(
                user.getEmail(),
                user.getUserType(),
                user.getRoles(),
                user.getUsername(),
                user.getFirst_authentication(),
                user.getInitial_password()
        );
    }
}
