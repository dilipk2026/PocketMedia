package com.pocketmedia.app;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class BackupManagerTest {

    private final Gson gson = new Gson();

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
}
