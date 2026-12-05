# 🏛️ PocketMedia Architecture & Technical Specifications

This document outlines the software architecture, database schema, threading model, security framework, and media streaming pipeline of PocketMedia.

---

## 1. Architectural Layers

PocketMedia follows a clean **MVVM (Model-View-ViewModel) + Repository Pattern**:

```
[ Android UI / XML Layouts ] <---> [ ViewModels ] <---> [ Repositories ] <---> [ Room Database v8 (WAL) ]
                                                                ^
                                                                |
[ Web Client / Browser ] <---> [ NanoHTTPD Servers ] <----------+
                               (8080 Media / 8081 Web)
```

### Key Components:
- **`com.pocketmedia.app.MainActivity`**: Primary Activity hosting `NavHostFragment` with bottom navigation destinations and section hubs.
- **`com.pocketmedia.app.server.MediaServerService`**: Foreground Service hosting the embedded `MediaServer` (Port 8080) for HTTP 206 streaming.
- **`com.pocketmedia.app.server.WebsiteServerService`**: Foreground Service hosting the embedded `WebsiteServer` (Port 8081) for local static web hosting.
- **`com.pocketmedia.app.database.AppDatabase`**: Room Database v8 (Write-Ahead Logging mode enabled) managing synchronized entities with bounded thread pool executors.
- **`com.pocketmedia.app.media.MediaRepository`**: Media indexing and Storage Access Framework (SAF) document tree traversal.
- **`com.pocketmedia.app.media.DownloadManagerEngine`**: Download queue manager with incremental streaming and HTTP Range resume support.

---

## 2. Room Database Schema (v8)

`pocketmedia_database` contains 19 entities:

1. `UserEntity`: User account, role (`ADMINISTRATOR`, `USER`, `GUEST`), PBKDF2 hash, salt.
2. `DeviceEntity`: Device label, fingerprint, client IP, last active timestamp, blocked status.
3. `FolderEntity`: Shared SAF tree URI, file count, total size.
4. `MediaEntity`: Display name, document URI, mime type, media type (`VIDEO`/`AUDIO`/`PHOTO`), duration, dimensions.
   - Indices: `displayName`, composite `(mediaType, folderId)`.
5. `SessionEntity`: Device ID, 256-bit token hash, creation & expiration timestamps, revoked status.
6. `PermissionEntity`: Role permissions mapping.
7. `FolderAccessEntity`: Granular folder access grants per user/device.
8. `AccessLogEntity`: Security audit logs.
9. `FavoriteEntity`: User favorites mapping (`userId`, `mediaId`).
10. `PlaybackHistoryEntity`: Playback progress tracking (`positionMs`, `durationMs`, `lastWatchedAt`).
11. `SettingsEntity`: System server port & website defaults.
12. `DownloadEntity`: Download tasks queue and history (`status`, `downloadedBytes`, `speedBytesPerSec`).
13. `ActivityLogEntity`: In-app activity log entries.
14. `WebsiteEntity`: Hosted static website definitions (`name`, `slug`, `indexFile`, `isEnabled`, `spaFallback`).
15. `WebsiteConfigEntity`: Website Studio configuration versions.
16. `CustomAlbumEntity`: Smart album metadata (`name`, `description`, `coverMediaId`).
17. `AlbumMediaEntity`: Album to media mapping.
18. `PlaylistEntity`: Custom user collections.
19. `TermuxCommandEntity`: Pre-populated CLI command library for Android web hosting and Termux administration.

---

## 3. Security Architecture

1. **Password Hashing:** PBKDF2-HMAC-SHA-256 (100,000 iterations, 16-byte SecureRandom salt). Versioned as `v1$100000$hash`.
2. **Session Token Validation:** 256-bit secure random token created on login, stored as SHA-256 hash in Room `sessions` table. Mandatory `Authorization: Bearer <TOKEN>` header transport. Tokens passed in query parameters are explicitly stripped and rejected.
3. **Role-Based Access Control (RBAC):** Server-side enforcement of `ADMINISTRATOR`, `USER`, and `GUEST` capabilities via `PermissionManager.java`.
4. **Immediate Device Blocking:** Marking a user/device `BLOCKED` immediately revokes all active session tokens and returns `HTTP 403 Forbidden` on subsequent API/media requests.
5. **Path Traversal & ZIP Protection:** Canonical path validation and sanitization strip leading `/`, `..`, and illegal path characters during ZIP creation and SAF streaming.

---

## 4. Threading & Concurrency Model

- **Main UI Thread:** Handles ViewBinding UI interactions, LiveData observation, and Fragment transactions. **Room database queries are strictly prohibited on the main thread.**
- **`AppDatabase.databaseWriteExecutor`:** Bounded `ThreadPoolExecutor` with `ArrayBlockingQueue` dedicated to Room database reads and writes without thread exhaustion.
- **Download Executor (`DownloadManagerEngine`):** Bounded thread pool managing streaming file downloads and ZIP generation.
