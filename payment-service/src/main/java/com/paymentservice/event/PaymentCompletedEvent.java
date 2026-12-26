package com.paymentservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCompletedEvent {
    private UUID eventId;
    private String eventType;
    private UUID paymentId;
    private Long portalSessionId;
    private Long packageId;
    private Long routerId;
    private BigDecimal amount;
    private String currency;
    private String mpesaReceiptNumber;
    private LocalDateTime occurredAt;
}
