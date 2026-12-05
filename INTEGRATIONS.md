# PocketMedia External Integrations & Capabilities

PocketMedia provides support for local network integrations, cloud backup providers, streaming renderers, and external metadata services.

---

## 1. Cloudflare Tunnel Integration
- **Purpose:** Provide secure, external HTTPS URLs (`https://<subdomain>.trycloudflare.com`) without opening router ports or exposing local public IP addresses.
- **Architecture:** PocketMedia supports executing ARM64/ARMv7 `cloudflared` binaries in local user space.
- **Security:** Local HTTP servers bind to `127.0.0.1` while Cloudflare handles TLS termination and ingress rules.

---

## 2. Google Drive & OneDrive Cloud Backup
- **Purpose:** Offsite automated backups for system configuration, media metadata, user accounts, and playlists.
- **Google Drive Integration:** Utilizes OAuth 2.0 authorization scopes (`https://www.googleapis.com/auth/drive.appdata`) saving system backup JSON packages to the application's secure AppData folder.
- **OneDrive Integration:** Utilizes Microsoft Graph API (`/me/drive/special/approot`) for uploading SHA-256 verified backup packages.

---

## 3. External Metadata (TMDB & OMDb)
- **TMDB (The Movie Database):** Optional API key integration for retrieving posters, backdrops, cast info, release dates, and plot descriptions for indexed videos.
- **OMDb API:** Lightweight title and IMDb rating lookup.
- **Storage & Caching:** Extracted metadata is cached in local SQLite Room entities (`media_metadata`) without modifying original file assets on disk.

---

## 4. DLNA / UPnP & Google Cast (Chromecast)
- **DLNA / UPnP:** Discovers local network Smart TVs and Media Renderers using SSDP (Simple Service Discovery Protocol) and streams media via HTTP 206 local server endpoints.
- **Google Cast:** Integrates official `com.google.android.gms:play-services-cast-framework` for casting video/audio playback to Chromecast devices.

---

## 5. FTP / FTPS / SFTP Remote Storage Access
- **FTP / FTPS:** Implicit/explicit TLS secure file transfer protocol support for syncing remote server directories to PocketMedia SAF folders.
- **SFTP:** SSH File Transfer Protocol support using JSch / SSHJ libraries, enforcing strict host-key verification and password/RSA key authentication.
