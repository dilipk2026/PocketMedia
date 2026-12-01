package com.pocketmedia.app;

import com.pocketmedia.app.access.AccessPolicy;
import com.pocketmedia.app.access.RoleManager;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class AccessPolicyTest {

    @Test
    public void testRolePermissions() {
        List<String> ownerPerms = RoleManager.getDefaultPermissionsForRole("OWNER");
        assertEquals(AccessPolicy.ALL_PERMISSIONS.size(), ownerPerms.size());

        List<String> viewerPerms = RoleManager.getDefaultPermissionsForRole("VIEWER");
        assertTrue(viewerPerms.contains(AccessPolicy.VIEW_PHOTOS));
        assertTrue(viewerPerms.contains(AccessPolicy.STREAM_VIDEOS));
        assertFalse(viewerPerms.contains(AccessPolicy.DOWNLOAD_FILES));
        assertFalse(viewerPerms.contains(AccessPolicy.DOWNLOAD_ZIP));

        List<String> downloaderPerms = RoleManager.getDefaultPermissionsForRole("DOWNLOADER");
        assertTrue(downloaderPerms.contains(AccessPolicy.DOWNLOAD_FILES));
        assertTrue(downloaderPerms.contains(AccessPolicy.DOWNLOAD_ZIP));
    }
}
