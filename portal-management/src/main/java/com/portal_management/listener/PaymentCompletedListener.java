package com.portal_management.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portal_management.entity.PortalSession;
import com.portal_management.enums.PortalSessionStatus;
import com.portal_management.event.PaymentCompletedEvent;
import com.portal_management.exception.PortalSessionNotFoundException;
import com.portal_management.repository.PortalSessionRepository;
import com.portal_management.service.PortalSessionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentCompletedListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentCompletedListener.class);

    private final PortalSessionRepository portalSessionRepository;
    private final PortalSessionService portalSessionService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment.completed", groupId = "portal-management")
    public void handlePaymentCompleted(Object payload) {
        PaymentCompletedEvent event = objectMapper.convertValue(payload, PaymentCompletedEvent.class);
        log.info("Received payment.completed event {} for portal session {}",
                event.getEventId(), event.getPortalSessionId());

        PortalSession session = portalSessionRepository.findById(event.getPortalSessionId())
                .orElseThrow(() -> new PortalSessionNotFoundException(event.getPortalSessionId()));

        if (session.getStatus() == PortalSessionStatus.ACTIVE) {
            log.info("Portal session {} is already ACTIVE", session.getId());
            return;
        }

        portalSessionService.activate(session.getId());
    }
}
