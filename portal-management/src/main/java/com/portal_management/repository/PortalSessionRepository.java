package com.portal_management.repository;

import com.portal_management.entity.PortalSession;
import com.portal_management.enums.PortalSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PortalSessionRepository extends JpaRepository<PortalSession, Long> {
    Optional<PortalSession> findTopByClientMacAndRouterIdOrderByCreatedAtDesc(String clientMac, Long routerId);
    List<PortalSession> findByStatus(PortalSessionStatus status);
    List<PortalSession> findByRouterIdAndStatus(Long routerId, PortalSessionStatus status);
}
