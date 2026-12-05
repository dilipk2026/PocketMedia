![Developer Dilip](https://img.shields.io/badge/Developer-Dilip-6366F1?style=for-the-badge&logo=github&logoColor=white)
![Version v1.0.0](https://img.shields.io/badge/Version-v1.0.0-10B981?style=for-the-badge)
![Android SDK 35](https://img.shields.io/badge/Android-SDK%2035-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java 17](https://img.shields.io/badge/Language-Java%2017-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![License MIT](https://img.shields.io/badge/License-MIT-6366F1?style=for-the-badge)

# 📱 PocketMedia — Personal Media Server & Local Website Hosting Platform

**PocketMedia** (Version: **2.0.0**, Build: **2**) transforms an Android smartphone into a high-performance personal media server and local network website hosting platform.

---

## 🔒 Massive Security & Media Upgrade
Version `2.0.0` introduces enterprise-grade security overhauls, robust RBAC, incremental ZIP streaming, database transactional backups, ExoPlayer Range Requests, and a complete Material 3 dashboard overhaul. Review [SECURITY.md](SECURITY.md) and [UPGRADE_REPORT.md](UPGRADE_REPORT.md) for full technical breakdowns.

---

## 📸 App Screenshots & UI Architecture

### 🚀 Five Dedicated Primary Section Hubs
PocketMedia features 5 dedicated primary sections for clean, uncluttered navigation:

![PocketMedia Navigation Hubs](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/res/drawable/ic_app_logo_large.xml)

1. **🎬 Media Server Hub (`MediaServerHubFragment`):** Dedicated control panel for photos/videos streaming, MP3 audio playback, gallery, playlists, SAF folders, and Media Server (Port 8080) metrics.
2. **🌐 Website Hosting Hub (`WebsiteHostingHubFragment`):** Control panel for local web hosting, site templates, domain slugs, in-app web editor, and Website Server (Port 8081) metrics.
3. **💻 Termux Commands Center (`TermuxCommandsFragment`):** CLI command library for Android web hosting and Termux administration with instant search, 13 category filters, copy safety warnings, favorites, and custom command creator.
4. **💾 Storage & Downloads Hub (`StorageDownloadsHubFragment`):** Integrated disk usage analyzer, active download manager, and cache cleaner.
5. **🛡️ Security & System Hub (`SecuritySystemHubFragment`):** PBKDF2 password setup, active device sessions, security audit logs, web hosting & tunnel security guidelines, health diagnostics, and system backup/restore.

---

## 🌟 Key Platform Capabilities

### 🎵 Dedicated MP3 / Audio Player
- **Multi-Format Audio Indexing:** Indexes `.mp3`, `.m4a`, `.aac`, `.flac`, `.wav`, `.ogg`, `.opus`, `.amr`, and `.wma` formats across SAF folders.
- **Dedicated Audio Player (`AudioPlayerActivity`):** AndroidX Media3 ExoPlayer audio playback with seekbar, track title, artist info, play/pause, prev/next, speed menu (`0.5x`–`2.0x`), and favorite toggle.
- **Web Client Audio Player:** Embedded HTML5 `<audio>` player inside the web dashboard lightbox preview modal.

### 📡 Dual Independent Server Architecture
- **Media Server (Port 8080):** Streams local photos, videos, and MP3 audio with HTTP 206 Partial Content range support (ExoPlayer seekable streaming).
- **Website Hosting Server (Port 8081):** Hosts multiple static websites (`http://<LAN_IP>:8081/sites/<slug>/`) with canonical path anti-path-traversal protection, MIME detection, SPA fallback, and public/private access control.
- **Independent Lifecycles:** Start, stop, or restart Media Server and Website Server independently without interfering with each other.

### 💻 In-App Web Code Editor
- **Live HTML/CSS/JS Editing:** View and edit hosted website source files (`index.html`, `style.css`, `app.js`) directly inside the app with instant save and live preview reload.

### 📱 Standards-Compliant ZXing QR Code Engine
- **ZXing Barcode Encoding:** Generates high-contrast QR codes for instant server sharing.
- **Independent Decoding Verification (`decodeQrCode`):** Programmatically decodes and verifies generated QR code payloads before rendering.

### 🎬 Smart Media Gallery & Playlists
- **Smart Categorization:** Browse Photos, Videos, Music, Favorites, History, Duplicates, and Playlists.
- **Photo Viewer & Slideshow:** Touch zoom, pan, swipe navigation, and auto-advancing slideshow mode.
- **Video Player (AndroidX Media3 ExoPlayer):** Speed adjustment (`0.5x`–`2.0x`), Picture-in-Picture (PiP), and position resume.

### ⬇️ Streaming ZIP Engine & Batch Download Queue
- **Disk-Backed Streaming ZIP:** Compress and export multiple media files to ZIP archives using cache buffers without `OutOfMemoryError`.
- **Download Queue Manager:** Queued tasks, pause/resume, speed/ETA calculations, and SAF destination saving.

### 💾 Smart Storage Analyzer & System Backup/Restore
- **Disk Space Breakdown:** Real-time breakdown of Photos, Videos, Hosted Sites, Download Cache, and Available Space via `StatFs`.
- **System Backup & Restore:** Export and import JSON system configuration packages (v4.0) with SHA-256 checksum verification.

---

### 💻 Termux Commands CLI Library
- **Pre-Populated Hosting Commands:** Built-in command library with 43 commands across 13 categories (Essential, Package Mgt, Installation, Python, PHP, Node.js, Cloudflare Tunnel, File Mgt, MariaDB, Git, Networking, Monitoring, Termux Utilities).
- **Copy Safety Classifications:** `SAFE`, `REQUIRES_ATTENTION`, and `DESTRUCTIVE` warnings with confirmation modals for dangerous commands before clipboard copy.
- **Custom Commands & Favorites:** Add, save, search, and favorite custom shell commands backed by Room DB.

---

## 🛠️ Technical Stack & Architecture

- **Language:** Pure Java 17
- **UI Architecture:** Material 3 XML Layouts, MVVM + Repository Pattern
- **Database:** Room Database v8 (19 Entities with non-destructive migrations `MIGRATION_5_6`, `MIGRATION_6_7`, `MIGRATION_7_8`)
- **Servers:** Embedded NanoHTTPD Servers (Ports 8080 & 8081)
- **Media Player:** AndroidX Media3 ExoPlayer
- **Image Engine:** Glide
- **QR Engine:** ZXing (`com.google.zxing:core:3.5.3`)

---

## 🚀 Getting Started & Installation

### Prerequisites
- Android device running **Android 8.0 (API 26)** or higher.
- Both Android host phone and client browser devices must be connected to the same Wi-Fi/LAN network.

### Building from Source
1. Clone the repository:
   ```bash
   git clone https://github.com/dilipk2026/PocketMedia.git
   cd PocketMedia
   ```
2. Open the project in **Android Studio**.
3. Build & run the debug or release APK:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 📜 License

Distributed under the **MIT License**. See `LICENSE` for details.
