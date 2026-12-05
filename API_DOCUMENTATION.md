# PocketMedia API Documentation

The PocketMedia REST API provides localized media management capabilities via HTTP. 
**Base URL:** `http://<device_ip>:<port>/api/v1`

## Authentication
Every protected endpoint requires an API Bearer token retrieved from authentication.
```http
Authorization: Bearer <SESSION_TOKEN>
```
*Note: Tokens passed through query parameters (`?token=xyz`) are strictly rejected.*

---

## 1. System Endpoints

### Health Check
* **Endpoint:** `GET /health`
* **Access:** Public
* **Description:** Retrieves basic connection telemetry and application up-state.

### Server Status
* **Endpoint:** `GET /server/status`
* **Access:** Admin
* **Description:** Provides active connection counts, uptime, and configuration limits.

---

## 2. Media Endpoints

### List Media
* **Endpoint:** `GET /media`
* **Parameters:** `limit` (default: 50), `offset` (default: 0)
* **Access:** User / Admin
* **Description:** Retrieves paginated arrays of media artifacts available to the requesting user.

### Fetch Media Details
* **Endpoint:** `GET /media/{id}`
* **Access:** User / Admin
* **Description:** Fetches complete metadata, timestamps, format, and dimension data for a specific media artifact.

### Stream Media
* **Endpoint:** `GET /media/{id}/stream`
* **Headers Support:** `Range: bytes=start-end`
* **Access:** User / Admin
* **Description:** Incrementally streams raw media content. Strictly honors `206 Partial Content` requests for video/audio seeking.

### Retrieve Thumbnails
* **Endpoint:** `GET /media/{id}/thumbnail`
* **Access:** User / Admin
* **Description:** Returns cached, compressed preview images avoiding raw media pulls.

---

## 3. Account Endpoints

### Session Activity
* **Endpoint:** `GET /activity`
* **Access:** Admin
* **Description:** Pulls raw SQLite audit logs for system login/failures, archive commands, and stream requests.

### Active Devices
* **Endpoint:** `GET /devices`
* **Access:** Admin
* **Description:** Exposes active session states, connection metadata, and lifecycle tokens tied to registered endpoints.