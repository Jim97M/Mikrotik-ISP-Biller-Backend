package com.portal_management.service;

import com.portal_management.payload.response.portalsession.CreatePortalSessionRequest;
import com.portal_management.payload.response.portalsession.PortalSessionResponse;

import java.util.List;

public interface PortalSessionService {
    PortalSessionResponse create(CreatePortalSessionRequest request);
    PortalSessionResponse getById(Long id);
    List<PortalSessionResponse> getAll();
    PortalSessionResponse activate(Long id);
    PortalSessionResponse expire(Long id);
    PortalSessionResponse block(Long id);
}
