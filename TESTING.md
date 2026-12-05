# PocketMedia Testing & Quality Assurance Guide

PocketMedia includes comprehensive unit, security, streaming, and backup test suites using **JUnit 4** and **Mockito**.

---

## Test Suites Overview

### 1. Security Tests (`com.pocketmedia.app.security.SecurityTests`)
- **`testInvalidPasswordFails`**: Verifies that incorrect passwords fail authentication when checked against PBKDF2 hashes.
- **`testBlockedDeviceDenied`**: Asserts that devices flagged as blocked in `DeviceDao` are rejected when attempting token validation.
- **`testExpiredSessionRejected`**: Ensures session tokens past their expiration timestamp return `false` on verification.
- **`testQueryTokenRejected`**: Verifies that tokens passed in URL query strings (e.g. `?token=abc`) are stripped and rejected by `RequestRouter`.
- **`testRolePermissions`**: Validates role enforcement between `ADMINISTRATOR`, `USER`, and `GUEST` roles.

### 2. Streaming & Range Tests (`com.pocketmedia.app.server.StreamControllerTest`)
- **`testFullRangeStream`**: Tests HTTP 200 responses when no Range header is provided.
- **`testValidPartialRangeStream`**: Validates HTTP 206 Partial Content responses and `Content-Range: bytes start-end/total` headers.
- **`testSuffixRangeStream`**: Tests suffix range parsing (`bytes=-500`).
- **`testInvalidRangeReturns416`**: Verifies HTTP 416 Range Not Satisfiable when range bounds exceed file length.

### 3. ZIP Engine Tests (`com.pocketmedia.app.media.ZipEngineTest`)
- **`testDuplicateFilenameHandling`**: Ensures duplicate files added to an archive automatically receive sequential suffixes (`photo_1.jpg`, `photo_2.jpg`).
- **`testFilenameSanitization`**: Verifies path traversal sequences (`../`) and illegal OS characters are removed from entry names.
- **`testCancellationListener`**: Validates that triggering cancellation mid-stream throws a `CancellationException` and cleans up temporary files.

### 4. Backup & Restore Tests (`com.pocketmedia.app.media.BackupManagerTest`)
- **`testBackupPackageGenerationAndVerification`**: Verifies JSON backup package output contains valid manifest data and a matching SHA-256 checksum.
- **`testCorruptedChecksumRejected`**: Asserts that tampered payloads fail verification and return an error.
- **`testTransactionalRollback`**: Tests that database restoration executes inside a Room transaction and rolls back atomically if an error occurs.

---

## Running Tests

### Command Line (Gradle)
Run all unit tests:
```bash
./gradlew test
```

Run specific test class:
```bash
./gradlew test --tests "com.pocketmedia.app.security.SecurityTests"
```

### Android Studio IDE
Right-click on `app/src/test/java` directory in Project View and select **Run 'Tests in 'com.pocketmedia.app''**.
