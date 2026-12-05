# PocketMedia Room Database Schema & Migrations

PocketMedia uses **AndroidX Room Database** (`AppDatabase.java`) for high-performance, transactional metadata persistence.

Database Name: `pocketmedia_database`  
Current Version: **v8**  
Write Mode: **Write-Ahead Logging (WAL)** enabled for concurrent read/write throughput.

---

## Core Entities

1. **`UserEntity` (`users`)**
   - Stores user credentials, hashed passwords (PBKDF2-HMAC-SHA256), salt, and role (`ADMINISTRATOR`, `USER`, `GUEST`).
2. **`DeviceEntity` (`devices`)**
   - Registered client devices, MAC/IP info, last active timestamps, and blocked status.
3. **`SessionEntity` (`sessions`)**
   - Active bearer tokens, user ID bindings, expiration dates, and revocation state.
4. **`MediaEntity` (`media_items`)**
   - Indexed SAF media records: display name, document URI, relative path, size, MIME type, duration, width, height, added timestamp.
   - Indices: `displayName`, composite `(mediaType, folderId)`.
5. **`FolderEntity` (`folders`)**
   - Mounted Storage Access Framework (SAF) folder tree URIs, display names, and file counts.
6. **`PlaylistEntity` & `AlbumMediaEntity` (`playlists`, `playlist_media`)**
   - Custom user collections combining photos, videos, and music across mounted folders.
7. **`SettingsEntity` (`settings`)**
   - Application preferences: website title, accent color, default sort order, gallery layout, dark theme toggle.
8. **`ActivityLogEntity` & `AccessLogEntity` (`activity_logs`, `access_logs`)**
   - Comprehensive audit trail for security events, authentication attempts, download commands, and HTTP streaming requests.
9. **`WebsiteEntity` & `WebsiteConfigEntity` (`hosted_websites`, `website_configs`)**
   - Local website hosting configurations, domain slugs, index file overrides, and SPA fallback settings.
10. **`TermuxCommandEntity` (`termux_commands`)**
    - CLI command library categorized by hosting frameworks, safety levels (`SAFE`, `REQUIRES_ATTENTION`, `DESTRUCTIVE`), and copy counters.

---

## Migration History
- **`MIGRATION_5_6`**: Added `hosted_websites` table and SPA fallback flags.
- **`MIGRATION_6_7`**: Added `playlists` and `playlist_media` tables for custom user collections.
- **`MIGRATION_7_8`**: Added `termux_commands` table pre-populated with 43 web hosting CLI utility scripts.
- **`MIGRATION_8_9`**: Added database indices on `media_items(displayName)` and `media_items(mediaType, folderId)` for optimized paginated queries.
