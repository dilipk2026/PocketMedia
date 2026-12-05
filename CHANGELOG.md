# 📜 PocketMedia CHANGELOG

All notable changes to the PocketMedia platform across development phases are documented in this file.

---

## [2.0.0] - 2026-12-XX

### Added
- **Security:** Added RBAC separation explicitly walling off `Guest`, `User`, and `Administrator` network domains.
- **Security:** Hardened Authentication boundaries defaulting PBKDF2 to 100,000 iterations and eliminating query-token leaks.
- **Security:** Secured API horizontal privilege escalations. Client-side UIDs are cleanly replaced with backend token scopes.
- **Media:** Implemented robust `StreamController` 206 partial streaming mechanisms enabling ExoPlayer fast-seeking.
- **Media:** Thumbnails decoded inherently into RGB_565 buffers preventing widespread OOM issues on deep library folders.
- **App:** Backup/Restore natively wrapped in SQL transactions allowing full rollback states on broken imports.
- **App:** Incremental ZIP packaging prevents RAM explosion on massive file archives.
- **UI:** Overhauled Dashboard fragment mapping direct SQLite configurations against Material 3 UI constraints.

---

## [1.1.0] - 2026-12-03

### Added
- **Termux Commands Section (`TermuxCommandsFragment.java`):** Dedicated CLI command library for Android web hosting and Termux administration.
- **13 Termux Command Categories:** Essential Termux Commands, Package Management, Installation Commands, Python Hosting, PHP Hosting, Node.js Hosting, Cloudflare Tunnel, File and Folder Management, MariaDB Database, Git and GitHub, Networking Tools, System Monitoring, and Termux Utilities.
- **Room Database v8 Migration (`TermuxCommandEntity.java`, `TermuxCommandDao.java`, `MIGRATION_7_8`):** Persisted command library with 43 pre-populated commands, custom command insertion, favorites, and `lastCopiedAt` tracking.
- **Command Copy Safety Controls:** Safety classifications (`SAFE`, `REQUIRES_ATTENTION`, `DESTRUCTIVE`) with confirmation warning modals before copying dangerous commands to clipboard.
- **Web Hosting & Tunnel Security Card (`fragment_security.xml`):** Added web hosting security guidelines and checklist items (Local Loopback `127.0.0.1` binding, MariaDB `3306` isolation, Cloudflare Quick Tunnel caution, secrets hygiene, admin shell protection).

### Changed
- Updated `SecurityFragment.java` to set password protection status text dynamically (`tv_pass_status_detail`).
- Hardened `SecurityManager.isPathTraversalSafe()` to URL-decode paths prior to canonicalization check.
- Externalized all hardcoded layout text strings into `strings.xml`.

---

## [1.0.0] - 2026-12-03

### Added
- **Version 1.0.0 Release:** Official production release of PocketMedia platform (Version Code 1).
- **Four Dedicated Primary Section Hubs:**
  - **Media Server Hub (`MediaServerHubFragment`):** Streaming, photo/video gallery, playlists, and Port 8080 controls.
  - **Website Hosting Hub (`WebsiteHostingHubFragment`):** Local web hosting, site templates, domain slugs, in-app web editor, and Port 8081 controls.
  - **Storage & Downloads Hub (`StorageDownloadsHubFragment`):** Integrated disk analyzer, active download manager, and cache cleaner.
  - **Security & System Hub (`SecuritySystemHubFragment`):** PBKDF2 password setup, active device sessions, security audit logs, health diagnostics, and system backup/restore.
- **In-App Web Code Editor (`WebCodeEditorFragment.java`):** Surgical editing of hosted static site files (`index.html`, `style.css`, `app.js`) directly inside the app with instant save & live preview reload.
- **Smart Media Playlists (`PlaylistEntity.java`, `PlaylistDao.java`, `PlaylistManager.java`):** Custom media collections combining photos and videos across folders without file duplication.
- **Room Database v7 Migration:** Added `media_playlists` table with safe migration `MIGRATION_6_7`.
- **Theme-Aware Brand Logos:** Vector logos (`drawable/ic_app_logo.xml` for light mode, `drawable-night/ic_app_logo.xml` for dark mode, `ic_pocketmedia_logo_horizontal.xml`).
- **ZXing QR Code Generator & Decoder:** Standards-compliant QR barcode encoding and programmatic decoding verification (`decodeQrCode`).
- **Smart Storage Analyzer (`StorageAnalyzerFragment.java`):** Real-time disk space breakdown via `StatFs`.
- **Photo Slideshow Mode:** Auto-advancing photo viewer slideshow mode with play/pause controls.
- **Server Diagnostics Center (`DiagnosticsFragment.java`):** Health diagnostic checks for Media Server (8080), Website Server (8081), Wi-Fi/LAN IPv4, Room DB, and SAF grants.

### Changed
- Separated embedded server architecture into two independent managers: `MediaServerManager` (Port 8080) and `WebsiteServerManager` (Port 8081).
- Enabled Cleartext HTTP traffic (`android:usesCleartextTraffic="true"`) in `AndroidManifest.xml` for in-app WebView live previews.
- Enabled Write-Ahead Logging (WAL) in Room Database (`AppDatabase.java`) for concurrent read/write execution.

### Fixed
- Fixed Room `RoomTrackingLiveData` database compute crashes by enabling WAL mode and throttling download progress updates.
- Fixed in-app WebView preview loopback routing for internal previews (`http://127.0.0.1:8081/sites/<slug>/`).
