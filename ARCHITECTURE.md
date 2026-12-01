# 🏛️ PocketMedia V2 — Architecture & Technical Specifications

This document outlines the software architecture, database schema, thread model, security framework, and streaming pipeline of PocketMedia V2.

---

## 1. Architectural Layers

PocketMedia follows a clean **MVVM (Model-View-ViewModel) + Repository Pattern**:

```
[ Android UI / XML Layouts ] <---> [ ViewModels ] <---> [ Repositories ] <---> [ Room Database v5 ]
                                                                ^
                                                                |
[ Web Client / Browser ] <---> [ NanoHTTPD Server ] <------------+
```

### Key Components:
- **`com.pocketmedia.app.MainActivity`**: Single Activity hosting `NavHostFragment` with bottom navigation destinations.
- **`com.pocketmedia.app.server.ServerService`**: Foreground Service (`dataSync`) hosting the embedded `MediaServer` (NanoHTTPD).
- **`com.pocketmedia.app.database.AppDatabase`**: Room Database v5 managing 16 synchronized entities with background thread executor.
- **`com.pocketmedia.app.media.MediaRepository`**: Media indexing and SAF document tree traversal.
- **`com.pocketmedia.app.media.DownloadManagerEngine`**: Download queue manager with HTTP Range resume support and max 2 concurrency bound.

---

## 2. Room Database Schema (v5)

`pocketmedia_database` contains 16 entities:

1. `UserEntity`: User account, role (`OWNER`, `VIEWER`, `DOWNLOADER`, `CUSTOM`, `BLOCKED`), PBKDF2 hash, salt.
2. `DeviceEntity`: Device label, fingerprint, client IP, last active timestamp.
3. `FolderEntity`: Shared SAF tree URI, file count, total size.
4. `MediaEntity`: Display name, document URI, mime type, media type (`IMAGE`/`VIDEO`), duration, dimensions.
5. `SessionEntity`: Device ID, 256-bit token hash, creation & expiration timestamps, revoked status.
6. `PermissionEntity`: Role permissions mapping.
7. `FolderAccessEntity`: Granular folder access grants per user/device.
8. `AccessLogEntity`: Security audit logs.
9. `FavoriteEntity`: User favorites mapping (`userId`, `mediaId`).
10. `PlaybackHistoryEntity`: Playback progress tracking (`positionMs`, `durationMs`, `lastWatchedAt`).
11. `SettingsEntity`: System server port & website defaults.
12. `DownloadEntity`: Download tasks queue and history (`status`, `downloadedBytes`, `speedBytesPerSec`).
13. `ActivityLogEntity`: In-app activity log entries.
14. `WebsiteConfigEntity`: Website Studio published & draft configuration versions.
15. `CustomAlbumEntity`: Smart album metadata (`name`, `description`, `coverMediaId`).
16. `AlbumMediaEntity`: Album to media mapping.

---

## 3. Security Architecture

1. **Password Hashing:** PBKDF2-HMAC-SHA-256 (10,000 iterations, 16-byte random salt). Dual-persisted in Room DB and SharedPreferences.
2. **Session Token Validation:** 256-bit secure random token created on login, stored as SHA-256 hash in Room `sessions` table.
3. **Immediate Device Blocking:** Marking a user/device `BLOCKED` immediately revokes all active session tokens and returns `HTTP 403 Forbidden` on subsequent API/media requests.
4. **ZIP Slip Protection:** `ZipEngine.sanitizeEntryName` strips leading `/`, `..`, and illegal path traversal characters during ZIP creation.

---

## 4. Threading & Concurrency Model

- **Main UI Thread:** Handles ViewBinding UI interactions, LiveData observation, and Fragment transactions. **Room database queries are strictly prohibited on the main thread.**
- **`AppDatabase.databaseWriteExecutor`:** Fixed thread pool (4 threads) dedicated to Room database reads and writes.
- **Download Executor (`DownloadManagerEngine`):** Fixed thread pool (2 threads) managing streaming file downloads.
