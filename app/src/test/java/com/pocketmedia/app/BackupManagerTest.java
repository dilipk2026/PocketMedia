package com.pocketmedia.app;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.media.BackupManager;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class BackupManagerTest {

    private final Gson gson = new Gson();

    @Mock
    private Context mockContext;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    private String computeSha256(String text) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    @Test
    public void testBackupPackageStructure() {
        JsonObject root = new JsonObject();
        JsonObject manifest = new JsonObject();
        manifest.addProperty("version", "4.0");
        manifest.addProperty("app", "PocketMedia");
        manifest.addProperty("timestamp", System.currentTimeMillis());
        root.add("manifest", manifest);

        JsonObject finalPackage = new JsonObject();
        finalPackage.addProperty("checksum", "test_checksum");
        finalPackage.add("payload", root);

        String json = gson.toJson(finalPackage);
        assertNotNull(json);
        assertTrue(json.contains("PocketMedia"));
        assertTrue(json.contains("test_checksum"));
    }

    @Test
    public void testValidBackup() {
        JsonObject root = new JsonObject();
        JsonObject manifest = new JsonObject();
        manifest.addProperty("version", 4.0);
        manifest.addProperty("app", "PocketMedia");
        manifest.addProperty("timestamp", System.currentTimeMillis());
        root.add("manifest", manifest);

        String payloadJson = gson.toJson(root);
        String checksum = computeSha256(payloadJson);

        JsonObject finalPackage = new JsonObject();
        finalPackage.addProperty("checksum", checksum);
        finalPackage.add("payload", root);

        InputStream is = new ByteArrayInputStream(gson.toJson(finalPackage).getBytes(StandardCharsets.UTF_8));

        try (org.mockito.MockedStatic<AppDatabase> dbMock = org.mockito.Mockito.mockStatic(AppDatabase.class)) {
            AppDatabase mockDb = org.mockito.Mockito.mock(AppDatabase.class);
            dbMock.when(() -> AppDatabase.getInstance(mockContext)).thenReturn(mockDb);

            // Mock transaction execution to just run it directly
            org.mockito.Mockito.doAnswer(invocation -> {
                Runnable r = invocation.getArgument(0);
                r.run();
                return null;
            }).when(mockDb).runInTransaction(org.mockito.ArgumentMatchers.any(Runnable.class));

            BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);
            assertTrue(report.success);
            assertEquals("Backup restored successfully", report.message);
        }
    }

    @Test
    public void testMissingChecksum() {
        JsonObject root = new JsonObject();
        JsonObject finalPackage = new JsonObject();
        finalPackage.add("payload", root);

        InputStream is = new ByteArrayInputStream(gson.toJson(finalPackage).getBytes(StandardCharsets.UTF_8));
        BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);

        assertFalse(report.success);
        assertTrue(report.message.contains("Invalid backup package structure"));
    }

    @Test
    public void testIncorrectChecksum() {
        JsonObject root = new JsonObject();
        JsonObject finalPackage = new JsonObject();
        finalPackage.addProperty("checksum", "bad_checksum");
        finalPackage.add("payload", root);

        InputStream is = new ByteArrayInputStream(gson.toJson(finalPackage).getBytes(StandardCharsets.UTF_8));
        BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);

        assertFalse(report.success);
        assertTrue(report.message.contains("checksum integrity verification failed"));
    }

    @Test
    public void testCorruptedJson() {
        String badJson = "{ \"payload\": { \"manifest\": ";
        InputStream is = new ByteArrayInputStream(badJson.getBytes(StandardCharsets.UTF_8));
        BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);

        assertFalse(report.success);
        assertTrue(report.message.contains("Invalid JSON structure"));
    }

    @Test
    public void testOversizedBackup() {
        InputStream is = new InputStream() {
            int count = 0;
            @Override
            public int read() {
                count++;
                if (count > 50 * 1024 * 1024 + 10) return -1;
                return ' ';
            }

            @Override
            public int read(byte[] b, int off, int len) {
                count += len;
                if (count > 50 * 1024 * 1024 + 10) return -1;
                return len;
            }
        };

        BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);
        assertFalse(report.success);
        assertTrue(report.message.contains("exceeds maximum allowed size"));
    }

    @Test
    public void testInterruptedRestoration() {
        InputStream is = new InputStream() {
            @Override
            public int read() throws java.io.IOException {
                throw new java.io.IOException("Connection closed");
            }
        };

        BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);
        assertFalse(report.success);
        assertTrue(report.message.contains("Restore failed"));
    }

    @Test
    public void testExistingDatabasePreservation() {
        // "Restore failed and rolled back" - we simulate this by throwing an exception inside transaction
        JsonObject root = new JsonObject();
        JsonObject manifest = new JsonObject();
        manifest.addProperty("version", 4.0);
        manifest.addProperty("app", "PocketMedia");
        root.add("manifest", manifest);

        JsonObject folders = new JsonObject(); // Force transaction failure due to wrong type
        root.add("folders", folders);

        String payloadJson = gson.toJson(root);
        String checksum = computeSha256(payloadJson);

        JsonObject finalPackage = new JsonObject();
        finalPackage.addProperty("checksum", checksum);
        finalPackage.add("payload", root);

        InputStream is = new ByteArrayInputStream(gson.toJson(finalPackage).getBytes(StandardCharsets.UTF_8));

        try (org.mockito.MockedStatic<AppDatabase> dbMock = org.mockito.Mockito.mockStatic(AppDatabase.class)) {
            AppDatabase mockDb = org.mockito.Mockito.mock(AppDatabase.class);
            dbMock.when(() -> AppDatabase.getInstance(mockContext)).thenReturn(mockDb);

            org.mockito.Mockito.doAnswer(invocation -> {
                Runnable r = invocation.getArgument(0);
                r.run();
                return null;
            }).when(mockDb).runInTransaction(org.mockito.ArgumentMatchers.any(Runnable.class));

            BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(mockContext, is);
            assertFalse(report.success);
            assertTrue(report.message.contains("rolled back"));
        }
    }
}