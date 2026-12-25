package com.portal_management.service.impl;

import com.portal_management.entity.Package;
import com.portal_management.entity.PortalSession;
import com.portal_management.entity.Router;
import com.portal_management.enums.PackageType;
import com.portal_management.enums.PortalSessionStatus;
import com.portal_management.exception.PackageNotFoundException;
import com.portal_management.exception.PortalSessionNotFoundException;
import com.portal_management.exception.RouterNotFoundException;
import com.portal_management.payload.response.portalsession.CreatePortalSessionRequest;
import com.portal_management.payload.response.portalsession.PortalSessionResponse;
import com.portal_management.repository.PackageRepository;
import com.portal_management.repository.PortalSessionRepository;
import com.portal_management.repository.RouterRepository;
import com.portal_management.service.MikrotikService;
import com.portal_management.service.PortalSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortalSessionServiceImpl implements PortalSessionService {

    private final PortalSessionRepository portalSessionRepository;
    private final RouterRepository routerRepository;
    private final PackageRepository packageRepository;
    private final MikrotikService mikrotikService;

    @Override
    public PortalSessionResponse create(CreatePortalSessionRequest request) {
        Router router = routerRepository.findById(request.getRouterId())
                .orElseThrow(() -> new RouterNotFoundException(request.getRouterId()));
        Package pkg = packageRepository.findById(request.getPackageId())
                .orElseThrow(() -> new PackageNotFoundException(request.getPackageId()));

        if (!pkg.getRouter().getId().equals(router.getId())) {
            throw new IllegalArgumentException("Package does not belong to the selected router");
        }
        if (request.getClientMac() == null || request.getClientMac().isBlank()) {
            throw new IllegalArgumentException("Client MAC address is required");
        }
        if (request.getClientIp() == null || request.getClientIp().isBlank()) {
            throw new IllegalArgumentException("Client IP address is required");
        }

        String clientMac = normalizeMac(request.getClientMac());
        java.util.Optional<PortalSession> existing = portalSessionRepository
                .findTopByClientMacAndRouterIdOrderByCreatedAtDesc(clientMac, router.getId());
        if (existing.isPresent()
                && existing.get().getPkg().getId().equals(pkg.getId())
                && (existing.get().getStatus() == PortalSessionStatus.PENDING_PAYMENT
                || existing.get().getStatus() == PortalSessionStatus.ACTIVE)) {
            PortalSession reuse = existing.get();
            reuse.setClientIp(request.getClientIp());
            return toResponse(portalSessionRepository.save(reuse));
        }

        PortalSession session = PortalSession.builder()
                .clientIp(request.getClientIp())
                .clientMac(clientMac)
                .router(router)
                .pkg(pkg)
                .status(PortalSessionStatus.PENDING_PAYMENT)
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(portalSessionRepository.save(session));
    }

    @Override
    public PortalSessionResponse getById(Long id) {
        return toResponse(portalSessionRepository.findById(id)
                .orElseThrow(() -> new PortalSessionNotFoundException(id)));
    }

    @Override
    public List<PortalSessionResponse> getAll() {
        return portalSessionRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PortalSessionResponse activate(Long id) {
        PortalSession session = findSession(id);
        Package pkg = session.getPkg();
        String credential = session.getClientMac();

        mikrotikService.createHotspotUser(session.getRouter(), credential, credential, pkg);

        session.setStatus(PortalSessionStatus.ACTIVE);
        if (pkg.getType() == PackageType.TIME) {
            session.setExpiresAt(LocalDateTime.now().plusSeconds(pkg.getLimitValue()));
        } else {
            session.setExpiresAt(null);
        }
        return toResponse(portalSessionRepository.save(session));
    }

    @Override
    public PortalSessionResponse expire(Long id) {
        PortalSession session = findSession(id);
        mikrotikService.removeHotspotUser(session.getRouter(), session.getClientMac());
        session.setStatus(PortalSessionStatus.EXPIRED);
        session.setExpiresAt(LocalDateTime.now());
        return toResponse(portalSessionRepository.save(session));
    }

    @Override
    public PortalSessionResponse block(Long id) {
        PortalSession session = findSession(id);
        mikrotikService.removeHotspotUser(session.getRouter(), session.getClientMac());
        session.setStatus(PortalSessionStatus.BLOCKED);
        session.setExpiresAt(LocalDateTime.now());
        return toResponse(portalSessionRepository.save(session));
    }

    private PortalSession findSession(Long id) {
        return portalSessionRepository.findById(id)
                .orElseThrow(() -> new PortalSessionNotFoundException(id));
    }

    private String normalizeMac(String clientMac) {
        return clientMac.replace(":", "")
                .replace("-", "")
                .replace(".", "")
                .toUpperCase();
    }

    private PortalSessionResponse toResponse(PortalSession session) {
        return PortalSessionResponse.builder()
                .id(session.getId())
                .clientIp(session.getClientIp())
                .clientMac(session.getClientMac())
                .routerId(session.getRouter().getId())
                .packageId(session.getPkg().getId())
                .status(session.getStatus())
                .createdAt(session.getCreatedAt())
                .expiresAt(session.getExpiresAt())
                .build();
    }
}
