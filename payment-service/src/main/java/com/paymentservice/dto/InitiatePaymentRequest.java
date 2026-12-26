package com.paymentservice.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class InitiatePaymentRequest {
    private Long portalSessionId;
    private Long packageId;
    private Long routerId;
    private BigDecimal amount;
    private String phoneNumber;
}
