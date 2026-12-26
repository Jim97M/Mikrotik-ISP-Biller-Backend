package com.paymentservice.service;

import com.paymentservice.dto.InitiatePaymentRequest;
import com.paymentservice.dto.PaymentResponse;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.UUID;

public interface PaymentService {
    PaymentResponse initiate(InitiatePaymentRequest request);
    PaymentResponse getById(UUID id);
    List<PaymentResponse> getByPortalSession(Long portalSessionId);
    void processCallback(JsonNode callback);
}
