# PocketMedia API v1 Specification

Base URL: `http://<DEVICE_IP>:<PORT>/api/v1`

## Overview
The PocketMedia API v1 provides RESTful endpoints to manage media libraries, control local servers, handle sessions, manage registered devices, query activity logs, and create/restore backups.

## Authentication & Headers
All requests to protected endpoints MUST include the session token in the HTTP `Authorization` header:
```http
Authorization: Bearer <SESSION_TOKEN>
```
*Tokens passed in URL query strings (e.g. `?token=...`) are explicitly rejected for security reasons.*

---

## Endpoints

### 1. Server & Status
- **`GET /api/v1/status`** (Public/User)
  - Returns current server health, up-time, and active connection counts.
- **`GET /api/v1/server/info`** (Admin)
  - Returns device name, Android version, internal IP address, and server listening ports (8080/8081).
- **`GET /api/v1/server/capabilities`** (Public)
  - Returns supported audio/video streaming formats, maximum upload limits, and version metadata.

### 2. Authentication & Sessions
- **`POST /api/v1/auth/login`**
  - **Body:** `{"username": "admin", "password": "your_password"}`
  - **Response:** `{"token": "SESSION_TOKEN_HASH", "expiresAt": 1700000000000}`
- **`POST /api/v1/auth/logout`**
  - Revokes current active session token.
- **`GET /api/v1/auth/session`**
  - Returns requesting user details and current role privileges (`ADMINISTRATOR`, `USER`, or `GUEST`).

### 3. Media & Streaming
- **`GET /api/v1/media`**
  - Query Params: `limit` (default 50), `offset` (default 0), `type` (`VIDEO`|`AUDIO`|`PHOTO`)
  - Returns paginated list of media entities.
- **`GET /api/v1/media/{id}`**
  - Returns detailed metadata for a specific media ID.
- **`GET /api/v1/media/{id}/stream`**
  - **Headers:** `Range: bytes=start-end`
  - Streams raw media content using HTTP 206 Partial Content for ExoPlayer fast-seeking.
- **`GET /api/v1/media/{id}/thumbnail`**
  - Returns compressed thumbnail image (`image/jpeg`).
- **`GET /api/v1/media/search`**
  - Query Param: `q` (search string)
  - Returns list of matching media titles.

### 4. Devices & Management
- **`GET /api/v1/devices`** (Admin)
  - List registered client devices.
- **`POST /api/v1/devices/{id}/revoke`** (Admin)
  - Revokes device access and invalidates associated session tokens.

### 5. Backup & Recovery
- **`GET /api/v1/backup/status`** (Admin)
  - Returns last backup timestamp and backup validation status.
- **`POST /api/v1/backup/create`** (Admin)
  - Triggers backup creation and returns verified JSON package payload with SHA-256 integrity checksum.
- **`POST /api/v1/backup/restore`** (Admin)
  - Accepts backup JSON payload, validates SHA-256 signature, and performs transactional SQL restoration.

### 6. Administration & Logs
- **`GET /api/v1/admin/audit-logs`** (Admin)
  - Returns security access logs and activity event records.
