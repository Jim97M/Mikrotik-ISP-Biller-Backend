package com.portal_management.payload.request.router;


import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RouterRequest {
    private String name;
    private String host;
    private Integer apiPort;
    private String username;
    private String password;
    private String location;
}