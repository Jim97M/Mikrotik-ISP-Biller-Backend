package com.paymentservice.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentservice.config.MpesaProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class MpesaClient {

    private final MpesaProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public MpesaStkResponse initiateStkPush(String phoneNumber, java.math.BigDecimal amount) {
        validateConfiguration();

        String accessToken = getAccessToken();
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .format(LocalDateTime.now());
        String password = Base64.getEncoder().encodeToString(
                (properties.getBusinessShortCode() + properties.getPasskey() + timestamp)
                        .getBytes(StandardCharsets.UTF_8));

        Map<String, Object> body = new HashMap<>();
        body.put("BusinessShortCode", properties.getBusinessShortCode());
        body.put("Password", password);
        body.put("Timestamp", timestamp);
        body.put("TransactionType", "CustomerPayBillOnline");
        body.put("Amount", amount.stripTrailingZeros().toPlainString());
        body.put("PartyA", phoneNumber);
        body.put("PartyB", properties.getBusinessShortCode());
        body.put("PhoneNumber", phoneNumber);
        body.put("CallBackURL", properties.getCallbackUrl());
        body.put("AccountReference", properties.getAccountReference());
        body.put("TransactionDesc", properties.getTransactionDescription());

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.baseUrl() + "/mpesa/stkpush/v1/processrequest"))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "M-Pesa STK Push failed with HTTP " + response.statusCode());
            }

            return objectMapper.readValue(response.body(), MpesaStkResponse.class);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to initiate M-Pesa STK Push", exception);
        }
    }

    private String getAccessToken() {
        String credentials = properties.getConsumerKey()
                + ":" + properties.getConsumerSecret();

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.baseUrl()
                            + "/oauth/v1/generate?grant_type=client_credentials"))
                    .header("Authorization", "Basic " + Base64.getEncoder()
                            .encodeToString(credentials.getBytes(StandardCharsets.UTF_8)))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "M-Pesa OAuth failed with HTTP " + response.statusCode());
            }

            JsonNode body = objectMapper.readTree(response.body());
            String accessToken = body.path("access_token").asText();
            if (accessToken.isBlank()) {
                throw new IllegalStateException("M-Pesa OAuth response has no access_token");
            }
            return accessToken;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to authenticate with M-Pesa Daraja", exception);
        }
    }

    private void validateConfiguration() {
        if (isBlank(properties.getConsumerKey())
                || isBlank(properties.getConsumerSecret())
                || isBlank(properties.getBusinessShortCode())
                || isBlank(properties.getPasskey())
                || isBlank(properties.getCallbackUrl())) {
            throw new IllegalStateException(
                    "M-Pesa credentials are not configured");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
