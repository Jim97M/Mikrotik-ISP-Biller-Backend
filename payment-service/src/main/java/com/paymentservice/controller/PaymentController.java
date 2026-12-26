package com.paymentservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentservice.dto.InitiatePaymentRequest;
import com.paymentservice.dto.PaymentResponse;
import com.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/stk-push")
    public ResponseEntity<PaymentResponse> initiate(@RequestBody InitiatePaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.initiate(request));
    }

    @GetMapping("/{id}")
    public PaymentResponse getById(@PathVariable UUID id) {
        return paymentService.getById(id);
    }

    @GetMapping("/portal-session/{portalSessionId}")
    public List<PaymentResponse> getByPortalSession(@PathVariable Long portalSessionId) {
        return paymentService.getByPortalSession(portalSessionId);
    }

    @PostMapping("/mpesa/callback")
    public Map<String, String> mpesaCallback(@RequestBody JsonNode callback) {
        paymentService.processCallback(callback);
        return Map.of("ResultCode", "0", "ResultDesc", "Accepted");
    }
}
