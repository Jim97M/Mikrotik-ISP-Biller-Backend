package com.portal_management.service.impl;

import com.portal_management.entity.Router;
import com.portal_management.enums.PackageType;
import com.portal_management.exception.MikrotikIntegrationException;
import com.portal_management.service.MikrotikService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.legrange.mikrotik.ApiConnection;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MikrotikServiceImpl implements MikrotikService {

    private static final Logger log = LoggerFactory.getLogger(MikrotikServiceImpl.class);

    private final TextEncryptor textEncryptor;

    @Override
    public void createHotspotUser(Router router, String username, String password, com.portal_management.entity.Package pkg) {
        try (ApiConnection connection = connect(router)) {
            Map<String, String> params = new HashMap<>();
            params.put("name", username);
            params.put("password", password);
            params.put("profile", pkg.getMikrotikProfile());

            if (pkg.getType() == PackageType.TIME) {
                params.put("limit-uptime", pkg.getLimitValue() + "s");
            } else {
                params.put("limit-bytes-total", pkg.getLimitValue().toString());
            }

            connection.execute("/ip/hotspot/user/add", params);
            log.info("Created hotspot user '{}' on router '{}'", username, router.getName());
        } catch (Exception e) {
            throw new MikrotikIntegrationException(
                    "Failed to create hotspot user on router " + router.getName(), e);
        }
    }

    @Override
    public void removeHotspotUser(Router router, String username) {
        try (ApiConnection connection = connect(router)) {
            List<Map<String, String>> users = connection.execute(
                    "/ip/hotspot/user/print", Map.of("?name", username));

            if (!users.isEmpty()) {
                String internalId = users.get(0).get(".id");
                connection.execute("/ip/hotspot/user/remove", Map.of(".id", internalId));
                log.info("Removed hotspot user '{}' on router '{}'", username, router.getName());
            }
        } catch (Exception e) {
            throw new MikrotikIntegrationException(
                    "Failed to remove hotspot user on router " + router.getName(), e);
        }
    }

    @Override
    public long getBytesUsed(Router router, String username) {
        try (ApiConnection connection = connect(router)) {
            List<Map<String, String>> users = connection.execute(
                    "/ip/hotspot/user/print", Map.of("?name", username));

            if (users.isEmpty()) return 0L;

            String bytesIn = users.get(0).getOrDefault("bytes-in", "0");
            String bytesOut = users.get(0).getOrDefault("bytes-out", "0");
            return Long.parseLong(bytesIn) + Long.parseLong(bytesOut);
        } catch (Exception e) {
            throw new MikrotikIntegrationException(
                    "Failed to fetch usage from router " + router.getName(), e);
        }
    }

    private ApiConnection connect(Router router) throws Exception {
        ApiConnection connection = ApiConnection.connect(router.getHost(), router.getApiPort());
        connection.login(router.getUsername(), textEncryptor.decrypt(router.getPassword()));
        return connection;
    }
}
