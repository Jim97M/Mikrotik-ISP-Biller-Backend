# Portal Management Service

The `portal-management` microservice manages MikroTik hotspot infrastructure, internet packages, and captive-portal sessions for the ISP billing system.

## Responsibilities

- Store and manage MikroTik routers.
- Encrypt router API passwords at rest.
- Create, remove, and query hotspot users through the RouterOS API.
- Define time-based or data-based internet packages.
- Record captive-portal sessions and usage-related state.

The service is currently under active backend development. Service and repository layers exist, but REST controllers have not yet been added.

## Technology

- Java 17
- Spring Boot
- Spring Data JPA
- PostgreSQL
- Spring Security text encryption
- Kafka and Eureka dependencies
- MikroTik Java API `me.legrange:mikrotik:3.0.8`

## Ports and Database

The local application configuration in `src/main/resources/application.yaml` starts the service on port `8091`.

| Resource | Local address |
|---|---|
| Portal service | `http://localhost:8091` |
| PostgreSQL | `localhost:5437` |
| Database | `portalmanagement_db` |
| Eureka | `http://localhost:8761` |

The database defaults are:

```text
username: portalmanagement_user
password: portalmanagement_pass
```

Override sensitive values through `DATABASE_USERNAME` and `DATABASE_PASSWORD` or the equivalent Spring environment properties.

## Running the Service

Start PostgreSQL and the supporting infrastructure:

```bash
docker compose up -d portalmanagement-db eureka-server
```

Run the service locally:

```bash
cd portal-management
./mvnw spring-boot:run
```

Build and test it:

```bash
cd portal-management
./mvnw clean verify
```

If it is run through Docker, ensure the container, Compose mapping, and `server.port` configuration use the same port. The source configuration currently uses `8091`, while the Compose example exposes `8082`.

## Core Domain

### Router

A router record contains:

- Name and location
- Host or IP address
- RouterOS API port
- API username
- Encrypted API password

The API password is encrypted with Spring `TextEncryptor` before persistence and decrypted when an API connection is opened.

`/ip/hotspot/user` operations use the MikroTik API on port `8728` by default unless a different `apiPort` is stored.

### Package

Packages are available in two types:

| Package type | Limit field | MikroTik command |
|---|---|---|
| `TIME` | Seconds | `limit-uptime=<seconds>s` |
| `DATA` | Bytes | `limit-bytes-total=<bytes>` |

A package must be associated with a router and contains a MikroTik hotspot profile name.

### Portal Session

A portal session identifies a connected hotspot client by IP and MAC address. Its lifecycle is represented by `PortalSessionStatus`:

- `PENDING_PAYMENT`
- `PAID`
- `ACTIVE`
- `EXPIRED`
- `BLOCKED`

The entity stores creation and expiration timestamps.

## MikroTik Integration Flow

The integration is implemented in `MikrotikServiceImpl` using `me.legrange.mikrotik.ApiConnection`.

### Connect

```java
ApiConnection.connect(
    SocketFactory.getDefault(),
    router.getHost(),
    router.getApiPort(),
    ApiConnection.DEFAULT_CONNECTION_TIMEOUT
);
```

The service then calls the library login method with the stored username and decrypted password.

### Create a Hotspot User

The service sends a RouterOS command similar to:

```text
/ip/hotspot/user/add
    name=<username>
    password=<password>
    profile=<mikrotik-profile>
    limit-uptime=<seconds>s
```

Or, for data packages:

```text
/ip/hotspot/user/add
    name=<username>
    password=<password>
    profile=<mikrotik-profile>
    limit-bytes-total=<bytes>
```

### Remove a Hotspot User

The service performs:

```text
/ip/hotspot/user/print ?name=<username>
/ip/hotspot/user/remove .id=<internal-id>
```

### Read Usage

The service prints hotspot users filtered by name and adds the user's `bytes-in` and `bytes-out` values.

## Request DTOs

### Create or update a router

```json
{
  "name": "Main Router",
  "host": "192.168.88.1",
  "apiPort": 8728,
  "username": "api-user",
  "password": "api-password",
  "location": "Main Office"
}
```

### Create or update a package

```json
{
  "name": "One Hour",
  "type": "TIME",
  "limitValue": 3600,
  "price": 20.00,
  "mikrotikProfile": "hourly",
  "routerId": 1
}
```

For `DATA` packages, `limitValue` is expressed in bytes.

### Create a portal session

```json
{
  "clientIp": "10.5.50.20",
  "clientMac": "AA:BB:CC:DD:EE:FF",
  "routerId": 1,
  "packageId": 1
}
```

## REST API

The service base URL is `http://localhost:8091` for the local Spring configuration.

### Routers

| Method | Path | Success response | What it does |
|---|---|---|---|
| `POST` | `/api/routers` | `201 Created` + `RouterResponse` | Registers a router and encrypts its API password before saving |
| `GET` | `/api/routers` | `200 OK` + router array | Lists every registered router |
| `GET` | `/api/routers/{id}` | `200 OK` + `RouterResponse` | Finds one router |
| `PUT` | `/api/routers/{id}` | `200 OK` + `RouterResponse` | Replaces editable router fields; an omitted or blank password keeps the existing encrypted password |
| `DELETE` | `/api/routers/{id}` | `204 No Content` | Deletes a router if no database constraint prevents it |

Create or update request:

```json
{
  "name": "Main Router",
  "host": "192.168.88.1",
  "apiPort": 8728,
  "username": "api-user",
  "password": "api-password",
  "location": "Main Office"
}
```

Example create response:

```json
{
  "id": 1,
  "name": "Main Router",
  "host": "192.168.88.1",
  "apiPort": 8728,
  "location": "Main Office"
}
```

The router password is intentionally excluded from responses.

Example:

```bash
curl -X POST http://localhost:8091/api/routers \
  -H 'Content-Type: application/json' \
  -d '{
    "name":"Main Router",
    "host":"192.168.88.1",
    "apiPort":8728,
    "username":"api-user",
    "password":"api-password",
    "location":"Main Office"
  }'
```

### Packages

| Method | Path | Success response | What it does |
|---|---|---|---|
| `POST` | `/api/packages` | `201 Created` + `PackageResponse` | Creates a package for a router |
| `GET` | `/api/packages` | `200 OK` + package array | Lists all packages |
| `GET` | `/api/packages/{id}` | `200 OK` + `PackageResponse` | Finds one package |
| `GET` | `/api/packages/router/{routerId}` | `200 OK` + package array | Lists packages belonging to a router |
| `PUT` | `/api/packages/{id}` | `200 OK` + `PackageResponse` | Updates an existing package |
| `DELETE` | `/api/packages/{id}` | `204 No Content` | Deletes a package if no database constraint prevents it |

Create or update request:

```json
{
  "name": "One Hour",
  "type": "TIME",
  "limitValue": 3600,
  "price": 20.00,
  "mikrotikProfile": "hourly",
  "routerId": 1
}
```

Example response:

```json
{
  "id": 1,
  "name": "One Hour",
  "type": "TIME",
  "limitValue": 3600,
  "price": 20.00,
  "mikrotikProfile": "hourly",
  "routerId": 1
}
```

- `TIME.limitValue` is in seconds and creates `limit-uptime=<seconds>s`.
- `DATA.limitValue` is in bytes and creates `limit-bytes-total=<bytes>`.

### Portal Sessions

| Method | Path | Success response | What it does |
|---|---|---|---|
| `POST` | `/api/portal-sessions` | `201 Created` + `PortalSessionResponse` | Creates a session in `PENDING_PAYMENT` status |
| `GET` | `/api/portal-sessions` | `200 OK` + session array | Lists all portal sessions |
| `GET` | `/api/portal-sessions/{id}` | `200 OK` + `PortalSessionResponse` | Finds one portal session |
| `POST` | `/api/portal-sessions/{id}/activate` | `200 OK` + `PortalSessionResponse` | Creates the RouterOS hotspot user and changes the session to `ACTIVE` |
| `POST` | `/api/portal-sessions/{id}/expire` | `200 OK` + `PortalSessionResponse` | Removes the RouterOS hotspot user and changes the session to `EXPIRED` |
| `POST` | `/api/portal-sessions/{id}/block` | `200 OK` + `PortalSessionResponse` | Removes the RouterOS hotspot user and changes the session to `BLOCKED` |

Create request:

```json
{
  "clientIp": "10.5.50.20",
  "clientMac": "AA:BB:CC:DD:EE:FF",
  "routerId": 1,
  "packageId": 1
}
```

Example response:

```json
{
  "id": 1,
  "clientIp": "10.5.50.20",
  "clientMac": "AABBCCDDEEFF",
  "routerId": 1,
  "packageId": 1,
  "status": "PENDING_PAYMENT",
  "createdAt": "2026-12-24T16:00:00",
  "expiresAt": null
}
```

Activation uses the normalized MAC address as both the hotspot username and password. Colons, hyphens, and dots are removed. For example, `AA:BB:CC:DD:EE:FF` becomes `AABBCCDDEEFF`.

Session behavior:

- Creation validates that the router and package exist and that the package belongs to the selected router.
- Activation creates `/ip/hotspot/user/add` on the selected router.
- Activation sets `expiresAt` to the current time plus package seconds for `TIME`.
- Activation does not assign an expiration timestamp for `DATA`; usage synchronization must be added for data limits.
- Expire and block remove the matching hotspot user through `/ip/hotspot/user/print` and `/ip/hotspot/user/remove`.

Example activation:

```bash
curl -X POST http://localhost:8091/api/portal-sessions/1/activate
```

### Endpoint Errors

The global exception handler returns JSON errors with this shape:

```json
{
  "timestamp": "2026-12-24T16:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Router not found with ID: 1"
}
```

| Status | Cause |
|---|---|
| `400 Bad Request` | Invalid session IP/MAC, or package does not belong to the selected router |
| `404 Not Found` | Router, package, or portal session ID was not found |
| `502 Bad Gateway` | RouterOS connection, login, or hotspot command failed |

## MikroTik Router Requirements

- Enable the RouterOS API or API-SSL service.
- The API user should have permission for `/ip/hotspot/user` commands.
- Create the hotspot profile names referenced by package records.
- The API host must be reachable from the service container or host process.
- For container deployments, do not use `localhost` or `127.0.0.1` to refer to the RouterBoard host.
- If RouterOS API-SSL is used, configure the connection and certificate trust separately.

## Captive Portal Integration

The expected user flow is:

1. A device connects to the MikroTik hotspot and loads the captive-portal frontend.
2. The frontend sends the device IP, MAC address, selected package, and router information to the backend.
3. The backend creates or updates a portal session and package selection.
4. Payment or authorization logic determines whether access is granted.
5. The backend creates the hotspot user with the package limits.
6. MikroTik enforces the selected time or data limits.
7. The session expiration or usage state is synchronized and reflected in the backend.

The hotspot user should be removed or blocked according to the chosen ISP business rules when access expires.

## Security Notes

- Captive-portal `/api/**` routes are currently public so hotspot devices can load packages and create/activate sessions.
- Administrative router and package writes should be secured before production deployment.
- Never commit real MikroTik usernames or passwords.
- Replace the example encryption password and salt in `application.yaml` before deploying.
- Prefer environment variables or an external secrets manager for database and encryption secrets.
- Do not expose RouterOS API access directly to the internet.
- Restrict API credentials to the minimum RouterOS policy permissions required.

## Current Implementation Status

Implemented:

- Router entities and persistence
- Package entities and persistence
- Portal session entities and persistence
- Spring text encryption configuration
- MikroTik API connection and hotspot-user operations
- Package and router service classes
- REST CRUD endpoints for routers and packages
- Portal-session create, activation, expiry, and block endpoints
- Liquibase database changelog configuration

Still recommended for production:

- Real payment integration before activation
- Scheduled synchronization of RouterOS usage and expiry
- Authentication and authorization at the HTTP boundary
- Limits on CORS origins and API exposure
