![Developer Dilip](https://img.shields.io/badge/Developer-Dilip-6366F1?style=for-the-badge&logo=github&logoColor=white)
![Version v2.0.0](https://img.shields.io/badge/Version-v2.0.0-10B981?style=for-the-badge)
![Android SDK 34](https://img.shields.io/badge/Android-SDK%2034-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java 17](https://img.shields.io/badge/Language-Java%2017-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![License MIT](https://img.shields.io/badge/License-MIT-6366F1?style=for-the-badge)

**PocketMedia V2** (Developer: **Dilip**, Version: **v2.0.0**) transforms an Android smartphone into a secure, high-performance personal media hosting and streaming server. Share, stream, manage, and download your local photos, videos, and smart albums with any device connected to the same Wi-Fi/LAN network through a responsive HTML5 browser web dashboard.

---

## 🌟 Key Platform Features

### 📡 Embedded Java Local HTTP Server
- **Zero Cloud Dependencies:** Operates 100% locally on your Wi-Fi/LAN network.
- **HTTP 206 Partial Content Video Streaming:** Full seekbar seeking support for MP4, MKV, MOV, WEBM, AVI, 3GP, and TS formats without loading entire files into RAM.
- **Dynamic Address Provider:** Automatically resolves local IP address and port (`http://<PHONE_IP>:8080`).

### 🔒 Advanced Security Center & Access Control
- **PBKDF2-HMAC-SHA-256 Authentication:** 10,000 iterations with 16-byte cryptographically random salt. Dual-persisted in Room DB and SharedPreferences.
- **Immediate Device Blocking:** Block connected devices instantly, revoking all active 256-bit session tokens and rejecting future requests with `HTTP 403 Forbidden`.
- **Granular Server-Side RBAC:** Enforces role permissions (`OWNER`, `VIEWER`, `DOWNLOADER`, `CUSTOM`, `BLOCKED`) and Storage Access Framework (SAF) folder scopes on every request.
- **Persistent Security Audit Logs:** Tracks logins, session revocations, and access attempts in Room DB and `pocketmedia_activity_logs.log`.

### 🎬 Smart Media Gallery & Cinematic Players
- **Smart Categorization:** Browse All Media, Photos, Videos, Favorites, Playback History, Folders, Duplicates, and Smart Albums.
- **Full-Screen Photo Viewer ([PhotoViewerActivity.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/activities/PhotoViewerActivity.java)):** Touch zoom, pan, swipe navigation, image dimensions overlay, and Sharesheet integration.
- **AndroidX Media3 ExoPlayer ([VideoPlayerActivity.java](file:///C:/Users/dilip/AndroidStudioProjects/PocketMedia/app/src/main/java/com/pocketmedia/app/activities/VideoPlayerActivity.java)):** Playback speed selector (`0.5x`–`2.0x`), Picture-in-Picture (PiP), and automatic playback position resume.

### ⬇️ Download Manager & Bulk ZIP Generator
- **Resumable Downloads:** HTTP Range support (`Range: bytes=start-`) with temporary `.tmp` file writing and exponential backoff retries.
- **Bulk ZIP Archive Generator:** Streams selected SAF files into a compressed ZIP package with anti-ZIP Slip path sanitization.
- **FileProvider Integration:** Direct file opening (`Intent.ACTION_VIEW`) and sharing (`Intent.ACTION_SEND`).

### 🎨 Website Studio & Live Customizer
- **Visual Website Builder:** Customize Website Title, Welcome Message, Announcement Banner, and Footer Text.
- **Theme Presets:** 7 built-in presets (`Modern Dark`, `PocketMedia Classic`, `Minimal Light`, `Glass Style`, `Premium Gallery`, `Midnight`, `Ocean`).
- **Live Preview & Version Rollback:** Draft/Published preview with atomic configuration updates and version rollback.

### 📱 Shareable Server Links & Pure Java QR Code Generator
- **Native Android Sharesheet:** Share active server link via WhatsApp, Telegram, Gmail, Bluetooth, or Quick Share.
- **Local Pure Java QR Generator:** Renders sharp 512x512 QR Bitmaps locally. Scanning opens `login.html` where mandatory admin authentication is enforced. **Zero QR pairing or auth bypass.**

### 💾 Backup, Restore & System Reliability
- **Verified JSON Backup Package (v3.0):** Includes settings, SAF folder tree references, media metadata index, user roles, devices, favorites, and history with SHA-256 integrity checksum verification.
- **Media Index Repair & Cleanup:** Audits indexed entries against SAF tree permissions, prunes stale DB records, and cleans thumbnail cache. **Original user photos/videos are NEVER copied or deleted.**

---

## 🛠️ Technical Stack & Architecture

- **Language:** Pure Java 17
- **UI Architecture:** Material 3 XML Layouts, MVVM + Repository Pattern
- **Database:** Room Database v5 (16 Entities)
- **Server:** Embedded NanoHTTPD Server
- **Media Player:** AndroidX Media3 ExoPlayer
- **Image Engine:** Glide
- **Web Frontend:** HTML5, CSS3 (6-Tier Responsive Breakpoints), Vanilla JavaScript

---

## 🚀 Getting Started & Installation

### Prerequisites
- Android device running **Android 8.0 (API 26)** or higher.
- Both Android host phone and client browser devices must be connected to the same Wi-Fi/LAN network.

### Building from Source
1. Clone the repository:
   ```bash
   git clone https://github.com/your-username/PocketMedia.git
   cd PocketMedia
   ```
2. Open the project in **Android Studio**.
3. Build & run the debug or release APK:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 📡 REST API Reference

| Endpoint | Method | Auth Required | Description |
| :--- | :--- | :---: | :--- |
| `/api/status` | GET | No | Public server status & password setup indicator |
| `/api/auth/login` | POST | No | Authenticates admin password, returns 256-bit session token |
| `/api/media` | GET | Yes | Lists media items with type, folder, and query filters |
| `/api/duplicates` | GET | Yes | Retrieves duplicate media groups for owner review |
| `/api/favorites` | GET | Yes | Retrieves user's favorite media list |
| `/api/favorites/toggle` | POST | Yes | Toggles favorite status for specified `mediaId` |
| `/api/history/recent` | GET | Yes | Retrieves recent playback history |
| `/api/history/update` | POST | Yes | Updates playback position for a media item |
| `/api/stream` | GET | Yes | Serves Range 206 partial content video/image stream |
| `/api/download` | GET | Yes | Downloads single authorized media file |
| `/api/download-zip` | GET | Yes | Downloads multi-selected files as ZIP package |
| `/api/admin/devices/block` | POST | Yes (Owner) | Blocks device & revokes all active sessions |
| `/api/admin/website/config` | POST | Yes (Owner) | Publishes website configuration changes |
| `/api/admin/backup/create` | POST | Yes (Owner) | Generates backup package JSON with SHA-256 checksum |
| `/api/admin/activity-logs` | GET | Yes (Owner) | Retrieves security and activity logs |

---

## 📜 License

Distributed under the **MIT License**. See `LICENSE` for details.
