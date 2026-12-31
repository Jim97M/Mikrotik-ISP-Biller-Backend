package com.portal_management.payload.response.router;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActiveConnectionResponse {
    private String id;
    private String user;
    private String address;
    private String macAddress;
    private String uptime;
    private long bytesIn;
    private long bytesOut;
    private String loginBy;
}
