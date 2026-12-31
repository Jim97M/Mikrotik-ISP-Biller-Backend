package com.portal_management.service;

import com.portal_management.payload.request.router.RouterRequest;
import com.portal_management.payload.response.router.RouterResponse;
import com.portal_management.payload.response.router.ActiveConnectionResponse;

import java.util.List;

public interface RouterService {
    RouterResponse create(RouterRequest request);
    RouterResponse getById(Long id);
    List<RouterResponse> getAll();
    RouterResponse update(Long id, RouterRequest request);
    void delete(Long id);
    void testConnection(Long id);
    List<ActiveConnectionResponse> getActiveConnections(Long id);
}
