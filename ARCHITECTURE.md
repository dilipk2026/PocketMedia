# PocketMedia V2 Architecture & Technical Specification

## 1. System Overview

PocketMedia V2 is structured as a decoupled, multi-tier application executing entirely on the host Android device:

```
+-------------------------------------------------------------------+
|                     PocketMedia V2 Android App                    |
|                                                                   |
|  +-------------------------+      +----------------------------+  |
|  | Native UI (Material 3)  |      | Embedded HTTP Server       |  |
|  | - DashboardFragment     |      | - MediaServer (NanoHTTPD)  |  |
|  | - StorageFragment (SAF) |      | - ApiController            |  |
|  | - MediaFragment         |      | - StreamController (206)   |  |
|  | - DevicesFragment       |      | - DownloadController (ZIP) |  |
|  +------------+------------+      +-------------+--------------+  |
|               |                                 |                 |
|               +----------------+----------------+                 |
|                                |                                  |
|                   +------------v-------------+                    |
|                   |  Repository Layer        |                    |
|                   |  - MediaRepository       |                    |
|                   |  - AuthManager           |                    |
|                   |  - AccessControlManager  |                    |
|                   +------------+-------------+                    |
|                                |                                  |
|                   +------------v-------------+                    |
|                   | Room Database v2 (SQLite)|                    |
|                   | - Users, Devices, Media  |                    |
|                   | - Folders, Sessions, Logs|                    |
|                   | - Favorites, History     |                    |
|                   | - App Settings           |                    |
|                   +--------------------------+                    |
+-------------------------------------------------------------------+
```

---

## 2. Component Design

### 2.1 Admin Password Persistence
- Password verifiers are computed using **PBKDF2-HMAC-SHA-256** (10,000 iterations, 16-byte random salt).
- Double-persisted in Room Database `users` table AND local SharedPreferences (`pocketmedia_admin_security`).
- Automatically re-synced if database is reset or migrated, guaranteeing 100% password persistence across app restarts, force stops, server restarts, and device reboots.

### 2.2 Direct Website Access
- Browsers navigate directly to `http://PHONE-IP:8080`.
- Unauthenticated requests load `login.html` directly with a clean password entry form (or first-time setup form if no password configured yet).
- No QR codes or pairing codes required.

### 2.3 Storage Access Framework (SAF)
Android SAF allows user-directed folder permission grants without needing `MANAGE_EXTERNAL_STORAGE`. 
- URIs are persisted via `takePersistableUriPermission()`.
- Directory trees are traversed recursively via `DocumentFile.fromTreeUri()`.
- SAF Document URIs (`content://...`) are stored in `MediaEntity` for streaming and downloading.

### 2.4 Embedded HTTP Server & Range Requests
`MediaServer` extends `NanoHTTPD`.
- **Static Assets**: `WebController` reads web assets from `assets/web/`.
- **REST APIs**: `ApiController` produces JSON output for authentication, folder listing, media metadata, favorites, playback history, website settings, and system stats.
- **HTTP Range Requests**: `StreamController` handles `Range: bytes=START-END` request headers.
  - Returns `HTTP 206 Partial Content`.
  - Sends `Content-Range: bytes START-END/TOTAL`.
  - Skips input stream bytes using `InputStream.skip()` to avoid loading full files into memory.
- **ZIP Archives**: `DownloadController` streams multi-file zip archives on-the-fly using `ZipOutputStream`.

---

## 3. Database Schema (Version 2)

| Entity | Key Fields | Description |
|---|---|---|
| `UserEntity` | `id`, `displayName`, `role`, `status`, `passwordHash`, `salt` | User credentials and assigned role. |
| `DeviceEntity` | `id`, `userId`, `deviceLabel`, `deviceFingerprint`, `lastIp` | Authorized paired devices. |
| `FolderEntity` | `id`, `displayName`, `treeUri`, `sourceType`, `isEnabled` | Registered SAF folders. |
| `MediaEntity` | `id`, `folderId`, `displayName`, `documentUri`, `mediaType`, `size` | Indexed photo and video items. |
| `SessionEntity` | `id`, `deviceId`, `tokenHash`, `expiresAt`, `revoked` | Active authentication bearer sessions. |
| `PermissionEntity` | `id`, `userId`, `permissionName`, `isAllowed` | Custom permission overrides. |
| `FolderAccessEntity` | `id`, `userId`, `folderId`, `isAllowed` | Per-folder access rules. |
| `AccessLogEntity` | `id`, `userId`, `deviceId`, `clientIp`, `action`, `result`, `timestamp` | Security and access audit log. |
| `FavoriteEntity` | `id`, `userId`, `mediaId`, `createdAt` | User favorite media items. |
| `PlaybackHistoryEntity` | `id`, `userId`, `mediaId`, `positionMs`, `durationMs`, `lastWatchedAt` | Video playback resume points & watch history. |
| `SettingsEntity` | `id`, `websiteTitle`, `welcomeMessage`, `accentColor`, `enableUploads` | Website customization & server config. |
