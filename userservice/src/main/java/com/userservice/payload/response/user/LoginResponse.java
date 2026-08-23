package com.userservice.payload.response.user;

public class LoginResponse {
    private String message;
    private  String email;

    private Boolean first_login;

    private Boolean initial_login;


    public LoginResponse(String message, String email, Boolean first_login, Boolean initial_login) {
        this.message = message;
        this.email = email;
        this.first_login = first_login;
        this.initial_login = initial_login;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Boolean getFirst_login() {
        return first_login;
    }

    public void setFirst_login(Boolean first_login) {
        this.first_login = first_login;
    }

    public Boolean getInitial_login() {
        return initial_login;
    }

    public void setInitial_login(Boolean initial_login) {
        this.initial_login = initial_login;
    }
}
