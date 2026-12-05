package com.pocketmedia.app;

import android.content.Context;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DeviceDao;
import com.pocketmedia.app.database.DeviceEntity;
import com.pocketmedia.app.database.SessionDao;
import com.pocketmedia.app.database.SessionEntity;
import com.pocketmedia.app.database.UserDao;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.security.AuthManager;
import com.pocketmedia.app.security.SessionManager;
import com.pocketmedia.app.server.RequestRouter;
import com.pocketmedia.app.database.FolderAccessDao;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.PermissionDao;
import com.pocketmedia.app.access.AccessControlManager;
import com.pocketmedia.app.access.PermissionManager;
import com.pocketmedia.app.access.AccessPolicy;
import com.pocketmedia.app.server.ApiController;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.HashMap;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SecurityTests {

    @Mock
    private Context mockContext;

    @Mock
    private AppDatabase mockDatabase;

    @Mock
    private UserDao mockUserDao;

    @Mock
    private DeviceDao mockDeviceDao;

    @Mock
    private SessionDao mockSessionDao;

    @Mock
    private FolderAccessDao mockFolderAccessDao;

    @Mock
    private PermissionDao mockPermissionDao;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testInvalidPasswordNeverAuthenticates() {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class)) {
            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.userDao()).thenReturn(mockUserDao);

            UserEntity owner = new UserEntity("Owner", "OWNER", "ACTIVE", "hash", "salt", 0, 0);
            when(mockUserDao.getOwner()).thenReturn(owner);

            String token = AuthManager.loginWithPassword(mockContext, "wrongpass", "Device", "fp", "192.168.1.1", "Web");
            assertNull(token);
        }
    }

    @Test
    public void testBlockedDevicesCannotAccessProtectedEndpoints() {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class)) {
            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.sessionDao()).thenReturn(mockSessionDao);
            when(mockDatabase.deviceDao()).thenReturn(mockDeviceDao);
            when(mockDatabase.userDao()).thenReturn(mockUserDao);

            SessionEntity sessionEntity = new SessionEntity(1, "hash", 0, System.currentTimeMillis() + 10000, false);
            when(mockSessionDao.getValidSessionByTokenHash(anyString(), anyLong())).thenReturn(sessionEntity);

            DeviceEntity deviceEntity = new DeviceEntity(1, "Device", "fp", "Web", "ip", 0, 0, true);
            when(mockDeviceDao.getById(1)).thenReturn(deviceEntity);

            SessionManager.SessionInfo info = SessionManager.validateToken(mockContext, "dummytoken");
            assertNull(info);
        }
    }

    @Test
    public void testExpiredSessionsAreRejected() {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class)) {
            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.sessionDao()).thenReturn(mockSessionDao);

            when(mockSessionDao.getValidSessionByTokenHash(anyString(), anyLong())).thenReturn(null);

            SessionManager.SessionInfo info = SessionManager.validateToken(mockContext, "dummytoken");
            assertNull(info);
        }
    }

    @Test
    public void testQueryStringTokensMustNotAuthenticate() {
        NanoHTTPD.IHTTPSession mockSession = mock(NanoHTTPD.IHTTPSession.class);
        when(mockSession.getUri()).thenReturn("/api/test");
        when(mockSession.getMethod()).thenReturn(NanoHTTPD.Method.GET);

        Map<String, String> params = new HashMap<>();
        params.put("token", "mysecrettoken");
        when(mockSession.getParms()).thenReturn(params);
        when(mockSession.getHeaders()).thenReturn(new HashMap<>());

        try (MockedStatic<SessionManager> smMock = Mockito.mockStatic(SessionManager.class)) {
            smMock.when(() -> SessionManager.validateToken(any(), anyString())).thenReturn(new SessionManager.SessionInfo(null, null, null));

            RequestRouter.routeRequest(mockContext, mockSession);

            // Should not call validateToken because token shouldn't be extracted
            smMock.verify(() -> SessionManager.validateToken(any(), anyString()), Mockito.never());
        }
    }

    @Test
    public void testUsersMustNotAccessAnotherUsersPrivateMedia() {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class)) {
            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.folderAccessDao()).thenReturn(mockFolderAccessDao);
            when(mockFolderAccessDao.isFolderAllowedSync(1L, 100L)).thenReturn(false);

            UserEntity user = new UserEntity("User", "USER", "ACTIVE", "hash", "salt", 0, 0);
            user.id = 1L;

            MediaEntity media = new MediaEntity(100L, "file", "uri", "path", "image/jpeg", 1000, 0, "IMAGE", 0, 0, 0);

            boolean canAccess = AccessControlManager.canAccessMedia(mockContext, user, media);
            assertEquals(false, canAccess);
        }
    }

    @Test
    public void testGuestUsersMustNotAccessAdministrativeEndpoints() {
        try (MockedStatic<AppDatabase> dbMock = Mockito.mockStatic(AppDatabase.class)) {
            dbMock.when(() -> AppDatabase.getInstance(any())).thenReturn(mockDatabase);
            when(mockDatabase.permissionDao()).thenReturn(mockPermissionDao);
            when(mockPermissionDao.isPermissionAllowedSync(anyLong(), anyString())).thenReturn(null);

            UserEntity guest = new UserEntity("Guest", "GUEST", "ACTIVE", "hash", "salt", 0, 0);
            guest.id = 2L;

            boolean hasAccess = PermissionManager.hasPermission(mockContext, guest, AccessPolicy.MANAGE_DEVICES);
            assertEquals(false, hasAccess);

            SessionManager.SessionInfo info = new SessionManager.SessionInfo(guest, null, null);
            NanoHTTPD.IHTTPSession session = mock(NanoHTTPD.IHTTPSession.class);
            when(session.getUri()).thenReturn("/api/admin/devices");
            when(session.getMethod()).thenReturn(NanoHTTPD.Method.GET);

            NanoHTTPD.Response response = ApiController.handleApiRequest(mockContext, session, info);
            assertEquals(NanoHTTPD.Response.Status.FORBIDDEN, response.getStatus());
        }
    }
}
