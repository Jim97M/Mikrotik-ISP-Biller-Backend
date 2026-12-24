package com.portal_management.controller;

import com.portal_management.payload.response.portalsession.CreatePortalSessionRequest;
import com.portal_management.payload.response.portalsession.PortalSessionResponse;
import com.portal_management.service.PortalSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/portal-sessions")
@RequiredArgsConstructor
public class PortalSessionController {

    private final PortalSessionService portalSessionService;

    @PostMapping
    public ResponseEntity<PortalSessionResponse> create(@RequestBody CreatePortalSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(portalSessionService.create(request));
    }

    @GetMapping
    public List<PortalSessionResponse> getAll() {
        return portalSessionService.getAll();
    }

    @GetMapping("/{id}")
    public PortalSessionResponse getById(@PathVariable Long id) {
        return portalSessionService.getById(id);
    }

    @PostMapping("/{id}/activate")
    public PortalSessionResponse activate(@PathVariable Long id) {
        return portalSessionService.activate(id);
    }

    @PostMapping("/{id}/expire")
    public PortalSessionResponse expire(@PathVariable Long id) {
        return portalSessionService.expire(id);
    }

    @PostMapping("/{id}/block")
    public PortalSessionResponse block(@PathVariable Long id) {
        return portalSessionService.block(id);
    }
}
