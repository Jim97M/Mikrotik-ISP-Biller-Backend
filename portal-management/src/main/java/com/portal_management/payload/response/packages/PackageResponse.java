package com.portal_management.payload.response.packages;

import com.portal_management.enums.PackageType;
import lombok.*;
import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PackageResponse {
    private Long id;
    private String name;
    private PackageType type;
    private Long limitValue;
    private BigDecimal price;
    private String mikrotikProfile;
    private Long routerId;
}
