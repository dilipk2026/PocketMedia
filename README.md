# PocketMedia 📱
## Professional Android Media Hosting & Personal Cloud Application

PocketMedia transforms an Android smartphone into a high-performance, secure personal media hosting server. Users can select folders from internal storage or external SD card using the Storage Access Framework (SAF), launch a local HTTP server, and instantly stream videos, browse photos, and download media across devices on the same Wi-Fi network.

---

## 🌟 Key Features

- **Embedded Java HTTP Server**: High-throughput `NanoHTTPD` embedded web server with multi-threaded request routing.
- **Responsive Web Dashboard**: Served directly from Android assets (`HTML5`, `CSS3`, `Vanilla JavaScript`) with light & dark theme modes. Fully responsive across smartwatches, feature phones, smartphones, tablets, laptops, and 4K displays.
- **Persistent Admin Password Authentication**: Secure PBKDF2-HMAC-SHA-256 password verifier backed by local database and encrypted preference persistence that survives app restarts, force stops, server restarts, and device reboots.
- **Direct Website Access**: Open `http://PHONE-IP:8080` directly on any browser — no QR code or pairing code required!
- **Video Streaming & HTTP Range (206 Partial Content)**: Seamless seeking and playback for MP4, MKV, WEBM videos directly in standard web browsers.
- **Storage Access Framework (SAF)**: Full support for internal storage and external SD cards without requesting legacy filesystem permissions.
- **Granular Access Control**: Role-based access (`OWNER`, `VIEWER`, `DOWNLOADER`, `CUSTOM`, `BLOCKED`) with per-feature and per-folder security enforcement.
- **Batch & ZIP Downloads**: Download individual media items or stream multi-file ZIP archives on-the-fly.
- **Android Foreground Service**: Continuous background server operation with persistent notification and status updates.

---

## 🏗️ Architecture

- **Language**: Java 17
- **UI Architecture**: MVVM + Repository Pattern
- **Database**: Room Database with SQLite
- **Web Server**: Embedded NanoHTTPD REST API & static asset server
- **Media Engine**: Glide for thumbnail generation and MediaMetadataRetriever / ExoPlayer for native Android playback

---

## 🚀 Getting Started

### Prerequisites
- Android device or emulator running API 26 (Android 8.0) or higher.
- Both Android host phone and client devices (laptop, tablet, TV) connected to the same Wi-Fi network or mobile hotspot.

### Running the App
1. Open the project in Android Studio.
2. Build and run the `app` module on your Android device (`./gradlew assembleDebug`).
3. Launch PocketMedia.
4. Set your **Administrator Password** in Settings or on first startup.
5. Navigate to **Folders** tab and tap **Add Folder** to grant SAF permission for any folder on internal storage or SD card.
6. Tap **Start Server** on the **Dashboard** tab.
7. Open the displayed local IP address (e.g. `http://192.168.1.5:8080`) on any browser on the same Wi-Fi network and sign in with your admin password!

---

## 🔒 Security Summary
- Path traversal validation (`..` protection).
- Brute-force IP rate-limiting & lockout protection.
- Session token hashing (SHA-256) and PBKDF2-HMAC-SHA-256 password verifiers.
- Zero public internet exposure (Local Wi-Fi network interface binding only).

---

## 📜 License
PocketMedia is open-source under the MIT License.
