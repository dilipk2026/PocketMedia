# 📜 PocketMedia CHANGELOG

All notable changes to the PocketMedia platform across development phases are documented in this file.

---

## [1.0.0] - 2026-12-03

### Added
- **Version 1.0.0 Release:** Official production release of PocketMedia 2.5 platform (Version Code 1).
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
