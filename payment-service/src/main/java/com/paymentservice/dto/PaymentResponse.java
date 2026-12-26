package com.paymentservice.dto;

import com.paymentservice.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class PaymentResponse {
    private UUID id;
    private Long portalSessionId;
    private Long packageId;
    private Long routerId;
    private BigDecimal amount;
    private String currency;
    private String phoneNumber;
    private PaymentStatus status;
    private String checkoutRequestId;
    private String mpesaReceiptNumber;
    private String failureMessage;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
}
