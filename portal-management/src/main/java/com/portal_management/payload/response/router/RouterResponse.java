package com.portal_management.payload.response.router;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RouterResponse {
    private Long id;
    private String name;
    private String host;
    private Integer apiPort;
    private String location;
}
