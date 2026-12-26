package com.paymentservice.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentservice.client.MpesaClient;
import com.paymentservice.client.MpesaStkResponse;
import com.paymentservice.dto.InitiatePaymentRequest;
import com.paymentservice.dto.PaymentResponse;
import com.paymentservice.entity.OutboxEvent;
import com.paymentservice.entity.Payment;
import com.paymentservice.entity.PaymentCallback;
import com.paymentservice.enums.CallbackProcessingStatus;
import com.paymentservice.enums.OutboxStatus;
import com.paymentservice.enums.PaymentProvider;
import com.paymentservice.enums.PaymentStatus;
import com.paymentservice.event.PaymentCompletedEvent;
import com.paymentservice.exception.PaymentNotFoundException;
import com.paymentservice.repository.OutboxEventRepository;
import com.paymentservice.repository.PaymentCallbackRepository;
import com.paymentservice.repository.PaymentRepository;
import com.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentCallbackRepository paymentCallbackRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final MpesaClient mpesaClient;

    @Override
    @Transactional
    public PaymentResponse initiate(InitiatePaymentRequest request) {
        validateInitiation(request);

        Payment payment = Payment.builder()
                .portalSessionId(request.getPortalSessionId())
                .packageId(request.getPackageId())
                .routerId(request.getRouterId())
                .amount(request.getAmount())
                .currency("KES")
                .phoneNumber(normalizePhoneNumber(request.getPhoneNumber()))
                .provider(PaymentProvider.MPESA_STK)
                .status(PaymentStatus.PENDING)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        try {
            MpesaStkResponse stkResponse = mpesaClient.initiateStkPush(
                    savedPayment.getPhoneNumber(), savedPayment.getAmount());
            savedPayment.setMerchantRequestId(stkResponse.getMerchantRequestId());
            savedPayment.setCheckoutRequestId(stkResponse.getCheckoutRequestId());
            if (stkResponse.getCheckoutRequestId() == null
                    || stkResponse.getCheckoutRequestId().isBlank()) {
                savedPayment.setStatus(PaymentStatus.FAILED);
                savedPayment.setFailureMessage(stkResponse.getResponseDescription());
            }
            savedPayment = paymentRepository.save(savedPayment);
        } catch (Exception exception) {
            savedPayment.setStatus(PaymentStatus.FAILED);
            savedPayment.setFailureMessage(exception.getMessage());
            savedPayment = paymentRepository.save(savedPayment);
        }
        return toResponse(savedPayment);
    }

    @Override
    public PaymentResponse getById(UUID id) {
        return toResponse(paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException(id)));
    }

    @Override
    public List<PaymentResponse> getByPortalSession(Long portalSessionId) {
        return paymentRepository.findByPortalSessionId(portalSessionId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void processCallback(JsonNode callback) {
        JsonNode body = callback.path("Body").path("stkCallback");
        String checkoutRequestId = text(body, "CheckoutRequestID");
        String merchantRequestId = text(body, "MerchantRequestID");

        if (checkoutRequestId.isBlank()) {
            throw new IllegalArgumentException("M-Pesa callback is missing CheckoutRequestID");
        }

        Payment payment = paymentRepository.findByCheckoutRequestId(checkoutRequestId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found for CheckoutRequestID: " + checkoutRequestId));

        String callbackPayload = callback.toString();
        int resultCode = body.path("ResultCode").asInt(-1);
        String resultDescription = text(body, "ResultDesc");

        PaymentCallback paymentCallback = PaymentCallback.builder()
                .payment(payment)
                .checkoutRequestId(checkoutRequestId)
                .merchantRequestId(merchantRequestId)
                .resultCode(String.valueOf(resultCode))
                .resultDescription(resultDescription)
                .callbackPayload(callbackPayload)
                .processingStatus(CallbackProcessingStatus.RECEIVED)
                .build();

        if (payment.getStatus() != PaymentStatus.PENDING) {
            paymentCallback.setProcessingStatus(CallbackProcessingStatus.PROCESSED);
            paymentCallbackRepository.save(paymentCallback);
            return;
        }

        if (resultCode == 0) {
            String receiptNumber = callbackItem(body, "MpesaReceiptNumber");
            if (receiptNumber.isBlank()) {
                throw new IllegalArgumentException("Successful M-Pesa callback is missing MpesaReceiptNumber");
            }
            if (paymentRepository.findByMpesaReceiptNumber(receiptNumber).isPresent()) {
                throw new IllegalArgumentException("M-Pesa receipt has already been processed");
            }

            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setMpesaReceiptNumber(receiptNumber);
            payment.setTransactionDate(LocalDateTime.now());
            payment.setCompletedAt(LocalDateTime.now());
            payment.setFailureCode(null);
            payment.setFailureMessage(null);
            paymentRepository.save(payment);

            PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                    .eventId(UUID.randomUUID())
                    .eventType("payment.completed")
                    .paymentId(payment.getId())
                    .portalSessionId(payment.getPortalSessionId())
                    .packageId(payment.getPackageId())
                    .routerId(payment.getRouterId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .mpesaReceiptNumber(receiptNumber)
                    .occurredAt(LocalDateTime.now())
                    .build();

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateType("Payment")
                    .aggregateId(payment.getId())
                    .eventType("payment.completed")
                    .payload(writeJson(event))
                    .status(OutboxStatus.PENDING)
                    .attemptCount(0)
                    .availableAt(LocalDateTime.now())
                    .build();
            outboxEventRepository.save(outboxEvent);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureCode(String.valueOf(resultCode));
            payment.setFailureMessage(resultDescription);
            paymentRepository.save(payment);
        }

        paymentCallback.setProcessingStatus(CallbackProcessingStatus.PROCESSED);
        paymentCallbackRepository.save(paymentCallback);
    }

    private void validateInitiation(InitiatePaymentRequest request) {
        if (request == null) throw new IllegalArgumentException("Payment request is required");
        if (request.getPortalSessionId() == null) throw new IllegalArgumentException("portalSessionId is required");
        if (request.getPackageId() == null) throw new IllegalArgumentException("packageId is required");
        if (request.getRouterId() == null) throw new IllegalArgumentException("routerId is required");
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
        if (request.getPhoneNumber() == null || request.getPhoneNumber().isBlank()) {
            throw new IllegalArgumentException("phoneNumber is required");
        }
    }

    private String normalizePhoneNumber(String phoneNumber) {
        String digits = phoneNumber.replaceAll("\\D", "");
        if (digits.startsWith("0") && digits.length() == 10) {
            return "254" + digits.substring(1);
        }
        if (digits.startsWith("254")) return digits;
        throw new IllegalArgumentException("phoneNumber must be a valid Kenyan phone number");
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText();
    }

    private String callbackItem(JsonNode callback, String name) {
        JsonNode items = callback.path("CallbackMetadata").path("Item");
        if (!items.isArray()) return "";
        for (JsonNode item : items) {
            if (name.equals(text(item, "Name"))) {
                JsonNode value = item.get("Value");
                return value == null || value.isNull() ? "" : value.asText();
            }
        }
        return "";
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to serialize payment event", exception);
        }
    }

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .portalSessionId(payment.getPortalSessionId())
                .packageId(payment.getPackageId())
                .routerId(payment.getRouterId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .phoneNumber(payment.getPhoneNumber())
                .status(payment.getStatus())
                .checkoutRequestId(payment.getCheckoutRequestId())
                .mpesaReceiptNumber(payment.getMpesaReceiptNumber())
                .failureMessage(payment.getFailureMessage())
                .createdAt(payment.getCreatedAt())
                .expiresAt(payment.getExpiresAt())
                .completedAt(payment.getCompletedAt())
                .build();
    }
}
