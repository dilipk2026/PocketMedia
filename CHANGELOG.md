# 📜 PocketMedia CHANGELOG

All notable changes to the PocketMedia platform across development phases are documented in this file.

---

## [2.0.0] - 2026-12-01

### Added
- **PBKDF2 Admin Security:** PBKDF2-HMAC-SHA-256 password hashing with 10,000 iterations and 16-byte random salt. Dual-persisted in Room DB and SharedPreferences.
- **Smart Media Gallery:** Photo & Video grid/list views, categories (Photos, Videos, Favorites, History, Duplicates, Smart Albums), search, and Material 3 filter chips.
- **Full-Screen Photo Viewer ([PhotoViewerActivity.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/activities/PhotoViewerActivity.java)):** Touch zoom, pan, swipe navigation, image dimensions overlay, and Sharesheet integration.
- **AndroidX Media3 ExoPlayer Video Player ([VideoPlayerActivity.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/activities/VideoPlayerActivity.java)):** Playback speed selector (`0.5x`–`2.0x`), Picture-in-Picture (PiP), and automatic position resume (`PlaybackHistoryEntity`).
- **Download Manager Engine ([DownloadManagerEngine.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/media/DownloadManagerEngine.java)):** Resumable downloads with HTTP Range support (`Range: bytes=start-`), `.tmp` file writing, speed & ETA tracking, and FileProvider opening/sharing.
- **Bulk ZIP Archive Generator ([ZipEngine.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/media/ZipEngine.java)):** Multi-select ZIP package creator with anti-ZIP Slip path sanitization.
- **Security Center & Real-Time Device Blocking ([SecurityFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/SecurityFragment.java), [DevicesFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/DevicesFragment.java)):** Live security audit feed, active session revocation, and instant device blocking with real-time UI status updates (`BLOCKED` red / `ACTIVE` green).
- **Server Link Sharing & Pure Java Local QR Generator ([ServerSharingFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/ServerSharingFragment.java)):** Shares active server URL via native Sharesheet, generates 512x512 local QR Bitmaps without cloud services, and saves/shares QR images via FileProvider.
- **Backup, Restore & Diagnostics Center ([BackupManager.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/media/BackupManager.java), [BackupFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/BackupFragment.java)):** Export JSON system backup with SHA-256 checksum verification, safe restore engine, Media Index Repair, and Storage Cleanup tools.
- **Website Studio & Live Customizer ([WebsiteStudioFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/WebsiteStudioFragment.java)):** Visual theme presets (`Modern Dark`, `PocketMedia Classic`, `Minimal Light`, `Glass Style`, `Premium Gallery`, `Midnight`, `Ocean`), gallery layout selector, atomic versioning with rollback.
- **In-App Website Preview ([WebsitePreviewFragment.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/fragments/WebsitePreviewFragment.java)):** Real-time embedded WebView site preview with device mode viewports (Mobile 375dp, Tablet 768dp, Desktop, Fullscreen).

### Changed
- Upgraded Room Database schema to v5 with 16 synchronized entities.
- Redesigned Android UI with Material 3 design system, Day/Night theme switcher, and modern vector branding logo ([ic_app_logo_large.xml](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/res/drawable/ic_app_logo_large.xml)).
- Expanded media format mapping to support `.heic`, `.heif`, `.svg`, `.tiff`, `.flv`, `.wmv`, `.3gp`, `.m4v`, `.ts`, `.ogv`, `.mpg` formats.

### Fixed
- Fixed Room database main-thread access crashes (`IllegalStateException`) by offloading all Room queries to `AppDatabase.databaseWriteExecutor`.
- Fixed foreign key constraint failure in `PlaybackHistoryDao.insertOrUpdate` by adding pre-insertion database record existence validation.
- Fixed `InputMethodManager: invalidateInput` soft keyboard invalidation loops by setting `android:windowSoftInputMode="adjustPan|stateUnchanged"`.
