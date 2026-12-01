package com.pocketmedia.app.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
    entities = {
        UserEntity.class,
        DeviceEntity.class,
        FolderEntity.class,
        MediaEntity.class,
        SessionEntity.class,
        PermissionEntity.class,
        FolderAccessEntity.class,
        AccessLogEntity.class,
        FavoriteEntity.class,
        PlaybackHistoryEntity.class,
        SettingsEntity.class,
        DownloadEntity.class,
        ActivityLogEntity.class,
        WebsiteConfigEntity.class,
        CustomAlbumEntity.class,
        AlbumMediaEntity.class
    },
    version = 5,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public abstract UserDao userDao();
    public abstract DeviceDao deviceDao();
    public abstract FolderDao folderDao();
    public abstract MediaDao mediaDao();
    public abstract SessionDao sessionDao();
    public abstract PermissionDao permissionDao();
    public abstract FolderAccessDao folderAccessDao();
    public abstract AccessLogDao accessLogDao();
    public abstract FavoriteDao favoriteDao();
    public abstract PlaybackHistoryDao playbackHistoryDao();
    public abstract SettingsDao settingsDao();
    public abstract DownloadDao downloadDao();
    public abstract ActivityLogDao activityLogDao();
    public abstract WebsiteConfigDao websiteConfigDao();
    public abstract CustomAlbumDao customAlbumDao();

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "pocketmedia_database"
                    )
                    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(sRoomDatabaseCallback)
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }

    private static final RoomDatabase.Callback sRoomDatabaseCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            seedDatabase(db);
        }

        @Override
        public void onOpen(@NonNull SupportSQLiteDatabase db) {
            super.onOpen(db);
        }

        private void seedDatabase(@NonNull SupportSQLiteDatabase db) {
            long now = System.currentTimeMillis();
            db.execSQL("INSERT OR IGNORE INTO users (id, displayName, role, status, passwordHash, salt, createdAt, updatedAt) " +
                    "VALUES (1, 'Owner', 'OWNER', 'ACTIVE', NULL, NULL, " + now + ", " + now + ");");
            db.execSQL("INSERT OR IGNORE INTO app_settings (id, websiteTitle, welcomeMessage, accentColor, defaultSort, galleryLayout, enableUploads, maxUploadSizeBytes, updatedAt) " +
                    "VALUES (1, 'PocketMedia Cloud', 'Welcome to PocketMedia Personal Cloud', '#6366f1', 'date-desc', 'grid', 0, 104857600, " + now + ");");
        }
    };
}
