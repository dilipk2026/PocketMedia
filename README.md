# PocketMedia V2 📱
## Professional Android Media Hosting & Personal Cloud Application

PocketMedia V2 upgrades your Android smartphone into a premium, secure personal media hosting and streaming server. Users can select folders from internal storage or external SD cards using the Storage Access Framework (SAF), launch a local HTTP server, and instantly stream videos, browse photos, track favorites, save playback progress, and download media across devices on the same Wi-Fi network.

---

## 🌟 What's New in V2

- **Favorites Engine**: Heart any photo or video to add it to your synchronized ⭐ Favorites library.
- **Playback History & Resume**: Video player automatically saves playback progress (`positionMs`) and lets you resume videos right where you left off.
- **Advanced Player Controls**: Speed selector (`0.5x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`), full-screen toggle, volume control, and keyboard navigation (`ArrowLeft` / `ArrowRight` / `Escape`).
- **Website Customization**: Custom title, welcome message, accent colors, default sort, and layout settings saved directly in Room DB and served via `/api/settings`.
- **Enhanced Search Engine**: Filter and search across file names, media categories, file sizes, and folders with instant debounced queries.
- **Persistent Admin Authentication**: Double-persisted PBKDF2-HMAC-SHA-256 password verifier that survives app force-stops, server restarts, and device reboots.
- **Direct Website Access**: Open `http://PHONE-IP:8080` directly on any browser — no QR code or pairing code required!

---

## 🏗️ Technical Architecture

- **Language**: Java 17
- **UI Architecture**: MVVM + Repository Pattern
- **Database**: Room Database Version 2 (11 Entities & DAOs)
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
