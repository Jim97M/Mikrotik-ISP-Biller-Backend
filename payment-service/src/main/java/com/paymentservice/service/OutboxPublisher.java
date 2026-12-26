package com.paymentservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentservice.entity.OutboxEvent;
import com.paymentservice.enums.OutboxStatus;
import com.paymentservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${app.outbox.publish-delay-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository
                .findTop20ByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
                        OutboxStatus.PENDING, LocalDateTime.now());

        for (OutboxEvent event : events) {
            try {
                Object payload = objectMapper.readValue(event.getPayload(), Object.class);
                kafkaTemplate.send("payment.completed", event.getAggregateId().toString(), payload)
                        .get();
                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(LocalDateTime.now());
                event.setAttemptCount(event.getAttemptCount() + 1);
                outboxEventRepository.save(event);
            } catch (Exception exception) {
                event.setStatus(OutboxStatus.PENDING);
                event.setAvailableAt(LocalDateTime.now().plusSeconds(30));
                event.setAttemptCount(event.getAttemptCount() + 1);
                outboxEventRepository.save(event);
                log.error("Failed to publish outbox event {}", event.getId(), exception);
            }
        }
    }
}
