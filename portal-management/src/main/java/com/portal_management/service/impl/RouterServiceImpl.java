package com.portal_management.service.impl;

import com.portal_management.entity.Router;
import com.portal_management.exception.RouterNotFoundException;
import com.portal_management.payload.request.router.RouterRequest;
import com.portal_management.payload.response.router.RouterResponse;
import com.portal_management.payload.response.router.ActiveConnectionResponse;
import com.portal_management.repository.RouterRepository;
import com.portal_management.service.RouterService;
import com.portal_management.service.MikrotikService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RouterServiceImpl implements RouterService {

    private final RouterRepository routerRepository;
    private final TextEncryptor textEncryptor; // see encryption note below
    private final MikrotikService mikrotikService;

    @Override
    public RouterResponse create(RouterRequest request) {
        Router router = Router.builder()
                .name(request.getName())
                .host(request.getHost())
                .apiPort(request.getApiPort())
                .username(request.getUsername())
                .password(textEncryptor.encrypt(request.getPassword()))
                .location(request.getLocation())
                .build();

        Router saved = routerRepository.save(router);
        return toResponse(saved);
    }

    @Override
    public RouterResponse getById(Long id) {
        Router router = routerRepository.findById(id)
                .orElseThrow(() -> new RouterNotFoundException(id));
        return toResponse(router);
    }

    @Override
    public List<RouterResponse> getAll() {
        return routerRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public RouterResponse update(Long id, RouterRequest request) {
        Router router = routerRepository.findById(id)
                .orElseThrow(() -> new RouterNotFoundException(id));

        router.setName(request.getName());
        router.setHost(request.getHost());
        router.setApiPort(request.getApiPort());
        router.setUsername(request.getUsername());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            router.setPassword(textEncryptor.encrypt(request.getPassword()));
        }
        router.setLocation(request.getLocation());

        return toResponse(routerRepository.save(router));
    }

    @Override
    public void delete(Long id) {
        if (!routerRepository.existsById(id)) {
            throw new RouterNotFoundException(id);
        }
        routerRepository.deleteById(id);
    }

    @Override
    public void testConnection(Long id) {
        Router router = routerRepository.findById(id)
                .orElseThrow(() -> new RouterNotFoundException(id));
        mikrotikService.testConnection(router);
    }

    @Override
    public List<ActiveConnectionResponse> getActiveConnections(Long id) {
        Router router = routerRepository.findById(id)
                .orElseThrow(() -> new RouterNotFoundException(id));
        return mikrotikService.getActiveConnections(router);
    }

    private RouterResponse toResponse(Router router) {
        return RouterResponse.builder()
                .id(router.getId())
                .name(router.getName())
                .host(router.getHost())
                .apiPort(router.getApiPort())
                .location(router.getLocation())
                .build();
    }
}
