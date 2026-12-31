package com.portal_management.service;


import com.portal_management.entity.Router;
import com.portal_management.payload.response.router.ActiveConnectionResponse;

import java.util.List;

public interface MikrotikService {
    void testConnection(Router router);
    void createHotspotUser(Router router, String username, String password, com.portal_management.entity.Package pkg);
    void removeHotspotUser(Router router, String username);
    long getBytesUsed(Router router, String username);
    List<ActiveConnectionResponse> getActiveConnections(Router router);
}
