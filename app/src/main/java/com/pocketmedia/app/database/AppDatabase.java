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
        SettingsEntity.class
    },
    version = 2,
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

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "pocketmedia_database"
                    )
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
            databaseWriteExecutor.execute(() -> {
                if (INSTANCE != null) {
                    UserDao userDao = INSTANCE.userDao();
                    if (userDao.getOwner() == null) {
                        long now = System.currentTimeMillis();
                        UserEntity owner = new UserEntity(
                                "Owner",
                                "OWNER",
                                "ACTIVE",
                                null, // Set during onboarding/settings
                                null,
                                now,
                                now
                        );
                        userDao.insert(owner);
                    }

                    SettingsDao settingsDao = INSTANCE.settingsDao();
                    if (settingsDao.getSettingsSync() == null) {
                        long now = System.currentTimeMillis();
                        SettingsEntity defaults = new SettingsEntity(
                                "PocketMedia Cloud",
                                "Welcome to PocketMedia Personal Cloud",
                                "#6366f1",
                                "date-desc",
                                "grid",
                                false,
                                100L * 1024 * 1024,
                                now
                        );
                        settingsDao.insertOrUpdate(defaults);
                    }
                }
            });
        }
    };
}
