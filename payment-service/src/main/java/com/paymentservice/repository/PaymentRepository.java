package com.paymentservice.repository;

import com.paymentservice.entity.Payment;
import com.paymentservice.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByCheckoutRequestId(String checkoutRequestId);
    Optional<Payment> findByMpesaReceiptNumber(String mpesaReceiptNumber);
    List<Payment> findByPortalSessionId(Long portalSessionId);
    List<Payment> findByStatus(PaymentStatus status);
}
