package com.paymentservice.repository;

import com.paymentservice.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findTop20ByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
            com.paymentservice.enums.OutboxStatus status,
            LocalDateTime availableAt);
}
