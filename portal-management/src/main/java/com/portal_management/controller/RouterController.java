package com.portal_management.controller;

import com.portal_management.payload.request.router.RouterRequest;
import com.portal_management.payload.response.router.RouterResponse;
import com.portal_management.payload.response.router.ActiveConnectionResponse;
import com.portal_management.service.RouterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routers")
@RequiredArgsConstructor
public class RouterController {

    private final RouterService routerService;

    @PostMapping
    public ResponseEntity<RouterResponse> create(@RequestBody RouterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(routerService.create(request));
    }

    @GetMapping
    public List<RouterResponse> getAll() {
        return routerService.getAll();
    }

    @GetMapping("/{id}")
    public RouterResponse getById(@PathVariable Long id) {
        return routerService.getById(id);
    }

    @PutMapping("/{id}")
    public RouterResponse update(@PathVariable Long id, @RequestBody RouterRequest request) {
        return routerService.update(id, request);
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<Void> testConnection(@PathVariable Long id) {
        routerService.testConnection(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/connections")
    public List<ActiveConnectionResponse> getActiveConnections(@PathVariable Long id) {
        return routerService.getActiveConnections(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        routerService.delete(id);
    }
}
