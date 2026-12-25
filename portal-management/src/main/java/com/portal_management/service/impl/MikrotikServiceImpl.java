package com.portal_management.service.impl;

import com.portal_management.entity.Router;
import com.portal_management.enums.PackageType;
import com.portal_management.exception.MikrotikIntegrationException;
import com.portal_management.service.MikrotikService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.legrange.mikrotik.ApiConnection;
import me.legrange.mikrotik.MikrotikApiException;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;

import javax.net.SocketFactory;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MikrotikServiceImpl implements MikrotikService {

    private static final Logger log = LoggerFactory.getLogger(MikrotikServiceImpl.class);

    private final TextEncryptor textEncryptor;

    @Override
    public void testConnection(Router router) {
        try (ApiConnection connection = connect(router)) {
            connection.execute("/system/resource/print");
            log.info("Successfully connected to MikroTik router '{}' at {}:{}",
                    router.getName(), router.getHost(), router.getApiPort());
        } catch (Exception e) {
            log.error("MikroTik connection test failed for router '{}' at {}:{}",
                    router.getName(), router.getHost(), router.getApiPort(), e);
            throw new MikrotikIntegrationException(
                    "Failed to connect to MikroTik router " + router.getName(), e);
        }
    }

    @Override
    public void createHotspotUser(Router router, String username, String password, com.portal_management.entity.Package pkg) {
        try (ApiConnection connection = connect(router)) {
            List<Map<String, String>> profiles = connection.execute(
                    "/ip/hotspot/user/profile/print");
            boolean profileExists = profiles.stream()
                    .anyMatch(profile -> pkg.getMikrotikProfile().equals(profile.get("name")));
            if (!profileExists) {
                throw new MikrotikApiException(
                        "Hotspot profile '" + pkg.getMikrotikProfile()
                                + "' does not exist on router " + router.getName());
            }

            List<Map<String, String>> allUsers = connection.execute("/ip/hotspot/user/print");
            for (Map<String, String> existingUser : allUsers) {
                if (username.equals(existingUser.get("name"))) {
                    String internalId = existingUser.get(".id");
                    if (internalId != null) {
                        connection.execute(appendParameter(
                                "/ip/hotspot/user/remove", ".id", internalId));
                        log.info("Removed existing hotspot user '{}' from router '{}'",
                                username, router.getName());
                    }
                }
            }

            StringBuilder command = new StringBuilder("/ip/hotspot/user/add");
            appendParameter(command, "name", username);
            appendParameter(command, "password", password);
            appendParameter(command, "profile", pkg.getMikrotikProfile());

            if (pkg.getType() == PackageType.TIME) {
                appendParameter(command, "limit-uptime", pkg.getLimitValue() + "s");
            } else {
                appendParameter(command, "limit-bytes-total", pkg.getLimitValue().toString());
            }

            connection.execute(command.toString());
            log.info("Created hotspot user '{}' on router '{}'", username, router.getName());
        } catch (Exception e) {
            log.error("Failed to create hotspot user '{}' on router '{}' ({}:{})",
                    username, router.getName(), router.getHost(), router.getApiPort(), e);
            throw new MikrotikIntegrationException(
                    "Failed to create hotspot user on router " + router.getName(), e);
        }
    }

    @Override
    public void removeHotspotUser(Router router, String username) {
        try (ApiConnection connection = connect(router)) {
            List<Map<String, String>> users = connection.execute("/ip/hotspot/user/print");
            for (Map<String, String> user : users) {
                if (!username.equals(user.get("name"))) continue;
                String internalId = user.get(".id");
                if (internalId == null) continue;
                connection.execute(appendParameter(
                        "/ip/hotspot/user/remove", ".id", internalId));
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
            List<Map<String, String>> users = connection.execute("/ip/hotspot/user/print");
            String bytesIn = "0";
            String bytesOut = "0";
            for (Map<String, String> user : users) {
                if (!username.equals(user.get("name"))) continue;
                bytesIn = user.getOrDefault("bytes-in", "0");
                bytesOut = user.getOrDefault("bytes-out", "0");
                break;
            }
            return Long.parseLong(bytesIn) + Long.parseLong(bytesOut);
        } catch (Exception e) {
            throw new MikrotikIntegrationException(
                    "Failed to fetch usage from router " + router.getName(), e);
        }
    }

    private ApiConnection connect(Router router) throws Exception {
        ApiConnection connection = ApiConnection.connect(
                SocketFactory.getDefault(),
                router.getHost(),
                router.getApiPort(),
                ApiConnection.DEFAULT_CONNECTION_TIMEOUT);
        connection.login(router.getUsername(), textEncryptor.decrypt(router.getPassword()));
        return connection;
    }

    private void appendParameter(StringBuilder command, String name, String value) {
        command.append(' ').append(name).append('=').append(value);
    }

    private String appendParameter(String command, String name, String value) {
        return command + " " + name + "=" + value;
    }
}
