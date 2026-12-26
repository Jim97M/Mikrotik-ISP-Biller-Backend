package com.paymentservice.entity;

import com.paymentservice.enums.CallbackProcessingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payment_callbacks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentCallback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(length = 100)
    private String checkoutRequestId;

    @Column(length = 100)
    private String merchantRequestId;

    @Column(length = 30)
    private String resultCode;

    @Column(length = 1000)
    private String resultDescription;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String callbackPayload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CallbackProcessingStatus processingStatus;

    @Column(nullable = false)
    private LocalDateTime receivedAt;

    private LocalDateTime processedAt;

    @PrePersist
    void onCreate() {
        receivedAt = LocalDateTime.now();
        if (processingStatus == null) processingStatus = CallbackProcessingStatus.RECEIVED;
    }
}
