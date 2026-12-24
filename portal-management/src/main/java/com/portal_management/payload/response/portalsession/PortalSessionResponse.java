package com.portal_management.payload.response.portalsession;

import com.portal_management.enums.PortalSessionStatus;
import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PortalSessionResponse {
    private Long id;
    private String clientIp;
    private String clientMac;
    private Long routerId;
    private Long packageId;
    private PortalSessionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
}
