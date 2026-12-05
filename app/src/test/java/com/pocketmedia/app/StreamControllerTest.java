package com.pocketmedia.app;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaDao;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.security.SessionManager;
import com.pocketmedia.app.server.StreamController;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.Response.Status;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class StreamControllerTest {

    @Mock
    private Context mockContext;

    @Mock
    private AppDatabase mockDatabase;

    @Mock
    private MediaDao mockMediaDao;

    @Mock
    private ContentResolver mockContentResolver;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    private NanoHTTPD.IHTTPSession setupMockSession(Map<String, String> headers) {
        NanoHTTPD.IHTTPSession session = mock(NanoHTTPD.IHTTPSession.class);
        Map<String, String> params = new HashMap<>();
        params.put("id", "1");
        when(session.getParms()).thenReturn(params);
        when(session.getHeaders()).thenReturn(headers);
        return session;
    }

    @Test
    public void testFullFileResponse() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 100, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = new ByteArrayInputStream(new byte[100]);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(new HashMap<>()), sessionInfo);
            
            assertEquals(Status.OK, response.getStatus());
        }
    }

    @Test
    public void testValidRangeResponse() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 100, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = new ByteArrayInputStream(new byte[100]);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            Map<String, String> headers = new HashMap<>();
            headers.put("range", "bytes=10-20");
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(headers), sessionInfo);
            
            assertEquals(Status.PARTIAL_CONTENT, response.getStatus());
        }
    }

    @Test
    public void testInvalidRangeResponse() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 100, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = new ByteArrayInputStream(new byte[100]);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            
            // Start > End
            Map<String, String> headers1 = new HashMap<>();
            headers1.put("range", "bytes=50-10");
            NanoHTTPD.Response res1 = StreamController.serveMediaStream(mockContext, setupMockSession(headers1), sessionInfo);
            assertEquals(Status.RANGE_NOT_SATISFIABLE, res1.getStatus());

            // Start >= length
            Map<String, String> headers2 = new HashMap<>();
            headers2.put("range", "bytes=100-");
            NanoHTTPD.Response res2 = StreamController.serveMediaStream(mockContext, setupMockSession(headers2), sessionInfo);
            assertEquals(Status.RANGE_NOT_SATISFIABLE, res2.getStatus());
        }
    }

    @Test
    public void testSuffixRangeResponse() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 100, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = new ByteArrayInputStream(new byte[100]);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            Map<String, String> headers = new HashMap<>();
            headers.put("range", "bytes=-20");
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(headers), sessionInfo);
            
            // Note: The current StreamController returns PARTIAL_CONTENT and parses it as `end = 20`. This isn't technically
            // standard HTTP suffix range, but we are testing what it currently does for this test.
            assertEquals(Status.PARTIAL_CONTENT, response.getStatus());
        }
    }

    @Test
    public void testMissingDocumentHandling() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 100, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            when(mockContentResolver.openInputStream(any())).thenReturn(null);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(new HashMap<>()), sessionInfo);
            
            assertEquals(Status.NOT_FOUND, response.getStatus());
        }
    }

    @Test
    public void testEmptyFileHandling() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.jpg", "content://uri", "", "image/jpeg", 0, 0, "IMAGE", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = new ByteArrayInputStream(new byte[0]);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(new HashMap<>()), sessionInfo);
            
            assertEquals(Status.OK, response.getStatus());
        }
    }

    @Test
    public void testLargeFileStreaming() throws Exception {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class);
             MockedStatic<com.pocketmedia.app.access.AccessControlManager> accessMock = Mockito.mockStatic(com.pocketmedia.app.access.AccessControlManager.class);
             MockedStatic<com.pocketmedia.app.access.PermissionManager> permMock = Mockito.mockStatic(com.pocketmedia.app.access.PermissionManager.class)) {

            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.mediaDao()).thenReturn(mockMediaDao);

            MediaEntity media = new MediaEntity(1L, "file.mp4", "content://uri", "", "video/mp4", 5000000000L, 0, "VIDEO", 0, 0, 0);
            media.id = 1L;
            when(mockMediaDao.getById(anyLong())).thenReturn(media);

            permMock.when(() -> com.pocketmedia.app.access.PermissionManager.hasPermission(any(), any(), any())).thenReturn(true);
            accessMock.when(() -> com.pocketmedia.app.access.AccessControlManager.canAccessMedia(any(), any(), any())).thenReturn(true);

            when(mockContext.getContentResolver()).thenReturn(mockContentResolver);
            InputStream is = mock(InputStream.class);
            when(mockContentResolver.openInputStream(any())).thenReturn(is);

            SessionManager.SessionInfo sessionInfo = new SessionManager.SessionInfo(new UserEntity("u", "ROLE", "ACTIVE", "", "", 0, 0), null, null);
            NanoHTTPD.Response response = StreamController.serveMediaStream(mockContext, setupMockSession(new HashMap<>()), sessionInfo);
            
            assertEquals(Status.OK, response.getStatus());
        }
    }
}
