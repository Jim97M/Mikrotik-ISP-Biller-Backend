package com.portal_management.payload.response.portalsession;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreatePortalSessionRequest {
    private String clientIp;
    private String clientMac;
    private Long routerId;
    private Long packageId;
}
