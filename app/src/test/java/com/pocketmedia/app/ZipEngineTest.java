package com.pocketmedia.app;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.media.ZipEngine;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CancellationException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class ZipEngineTest {

    @Mock
    private Context mockContext;

    @Mock
    private ContentResolver mockContentResolver;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
    }

    @Test
    public void testSanitizeEntryName_RemovesPathTraversal() {
        String input = "../../../etc/passwd";
        String clean = ZipEngine.sanitizeEntryName(input);
        assertFalse(clean.contains(".."));
    }

    @Test
    public void testSanitizeEntryName_CleansIllegalCharacters() {
        String input = "My:Vacation*Photo<1>.jpg";
        String clean = ZipEngine.sanitizeEntryName(input);
        assertEquals("My_Vacation_Photo_1_.jpg", clean);
    }

    @Test
    public void testSanitizeEntryName_HandlesNullAndEmpty() {
        assertEquals("unnamed_file", ZipEngine.sanitizeEntryName(null));
        assertEquals("unnamed_file", ZipEngine.sanitizeEntryName("   "));
    }

    @Test
    public void testDuplicateFilenames() throws Exception {
        MediaEntity m1 = new MediaEntity(1L, "photo.jpg", "uri1", "", "image/jpeg", 10, 0, "IMAGE", 0, 0, 0);
        MediaEntity m2 = new MediaEntity(1L, "photo.jpg", "uri2", "", "image/jpeg", 10, 0, "IMAGE", 0, 0, 0);

        InputStream is1 = new ByteArrayInputStream("A".getBytes());
        InputStream is2 = new ByteArrayInputStream("B".getBytes());

        when(mockContentResolver.openInputStream(any()))
                .thenReturn(is1)
                .thenReturn(is2);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ZipEngine.createZipArchive(mockContext, Arrays.asList(m1, m2), baos, null);

        ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(baos.toByteArray()));
        ZipEntry entry1 = zis.getNextEntry();
        assertEquals("photo.jpg", entry1.getName());
        ZipEntry entry2 = zis.getNextEntry();
        assertEquals("photo_1.jpg", entry2.getName());
        zis.close();
    }

    @Test
    public void testMissingFiles() throws Exception {
        MediaEntity m1 = new MediaEntity(1L, "missing.jpg", "uri", "", "image/jpeg", 10, 0, "IMAGE", 0, 0, 0);

        when(mockContentResolver.openInputStream(any())).thenReturn(null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            ZipEngine.createZipArchive(mockContext, Collections.singletonList(m1), baos, null);
            fail("Expected IOException for missing file");
        } catch (java.io.IOException e) {
            assertTrue(e.getMessage().contains("missing.jpg"));
        }
    }

    @Test
    public void testCancellation() throws Exception {
        MediaEntity m1 = new MediaEntity(1L, "photo1.jpg", "uri1", "", "image/jpeg", 10, 0, "IMAGE", 0, 0, 0);
        MediaEntity m2 = new MediaEntity(1L, "photo2.jpg", "uri2", "", "image/jpeg", 10, 0, "IMAGE", 0, 0, 0);

        InputStream is1 = new ByteArrayInputStream("A".getBytes());
        when(mockContentResolver.openInputStream(any())).thenReturn(is1);

        ZipEngine.ZipProgressListener listener = new ZipEngine.ZipProgressListener() {
            @Override
            public void onProgress(int current, int total, String currentFileName) {}

            @Override
            public boolean isCancelled() {
                return true; // Cancel immediately
            }
        };

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            ZipEngine.createZipArchive(mockContext, Arrays.asList(m1, m2), baos, listener);
            fail("Expected CancellationException");
        } catch (CancellationException e) {
            // Success
        }
    }

    @Test
    public void testLargeArchives() throws Exception {
        MediaEntity m1 = new MediaEntity(1L, "large.dat", "uri", "", "application/octet-stream", 10000000000L, 0, "VIDEO", 0, 0, 0);

        // Mock a stream that returns some data but we don't actually read 10GB in unit test, we just test that the Engine accepts large sizes without integer overflow
        InputStream is1 = new ByteArrayInputStream("DATA".getBytes());
        when(mockContentResolver.openInputStream(any())).thenReturn(is1);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ZipEngine.createZipArchive(mockContext, Collections.singletonList(m1), baos, null);

        assertTrue(baos.size() > 0);
    }
}