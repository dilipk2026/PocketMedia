# Security Overview

PocketMedia prioritizes data security, strictly protecting access to private media libraries, network routing boundaries, and system components. 

## Authentication & Cryptography
* **Password Hashing**: New credentials use PBKDF2-HMAC-SHA256 with a strictly mandated 100,000 iteration count. Legacy accounts retain their access through safe backward compatibility checks, updating implicitly going forward. Hashes include version salts (`v1$iterations$hash`).
* **Session Management**: Session tokens are cryptographically randomized securely and must be validated across every single API request. Tokens have explicit expiration boundaries and invalidation hooks tied to manual password resets or explicit device logouts.
* **Token Transport**: Tokens are unconditionally denied if placed in URL queries to avoid logging token bleed. The HTTP header `Authorization: Bearer <TOKEN>` is completely enforced.

## Role-Based Access Control (RBAC)
User actions are strongly walled off using three primary permission umbrellas:
1. **Administrator**: Reserved for managing system backups, defining folder paths, modifying website host layouts, altering user roles, and full server lifecycle control.
2. **User**: Unrestricted access strictly for browsing, viewing, streaming, and archiving explicitly mounted local files. 
3. **Guest**: Extreme access denial defaulting on all network boundaries. Content visibility explicitly restricts to uniquely shared public artifacts.

## Network Security & Media Streaming
* **Horizontal Privilege Escalation (HPE)**: Explicit API interactions requiring `targetId` checks unconditionally overwrite client-passed user IDs with the `sessionInfo.user.id` resolving in backend contexts.
* **Bounded Ranges & SAF Verification**: Stream scopes properly validate against physical underlying SAF (`Storage Access Framework`) boundaries explicitly denying path traversals. `StreamController` handles range verifications bounding payload sizes natively preventing infinite chunk requests from malicious crawlers.
* **Public Network Disclaimer**: PocketMedia inherently serves unencrypted traffic inside local NATs without TLS wrappers. Exposing PocketMedia externally without deploying a Reverse Proxy Tunnel (NGINX/Cloudflare) is strictly unsupported. 

## Limitations & Best Practices
1. **Cleartext Connections**: Do not open the embedded server to the raw public internet. 
2. **Storage Assumptions**: Backups exclusively save configurations, settings, folder maps, and account details. Private media content stored via SAF URIs must be migrated securely at the Android FileSystem OS level.
3. **Android Application Sandboxing**: Device security implicitly trusts the host OS root protections. Rooted Android distributions manipulating embedded `Room` SQLite layers inherently bypass session checks.