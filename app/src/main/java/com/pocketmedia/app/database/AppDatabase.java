package com.pocketmedia.app.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;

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
        AlbumMediaEntity.class,
        WebsiteEntity.class,
        PlaylistEntity.class,
        TermuxCommandEntity.class
    },
    version = 9,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = Math.max(4, Runtime.getRuntime().availableProcessors());
    public static final ExecutorService databaseWriteExecutor = new java.util.concurrent.ThreadPoolExecutor(
            NUMBER_OF_THREADS, NUMBER_OF_THREADS,
            0L, java.util.concurrent.TimeUnit.MILLISECONDS,
            new java.util.concurrent.ArrayBlockingQueue<>(1000),
            new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy()
    );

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
    public abstract WebsiteDao websiteDao();
    public abstract PlaylistDao playlistDao();
    public abstract TermuxCommandDao termuxCommandDao();

    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `hosted_websites` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`slug` TEXT NOT NULL, " +
                    "`description` TEXT, " +
                    "`rootTreeUri` TEXT, " +
                    "`managedPath` TEXT, " +
                    "`indexFile` TEXT NOT NULL, " +
                    "`isEnabled` INTEGER NOT NULL, " +
                    "`isPublic` INTEGER NOT NULL, " +
                    "`spaFallback` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "`lastAccessedAt` INTEGER NOT NULL);");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_hosted_websites_slug` ON `hosted_websites` (`slug`);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_hosted_websites_isEnabled` ON `hosted_websites` (`isEnabled`);");
        }
    };

    public static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `media_playlists` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`description` TEXT, " +
                    "`coverMediaId` INTEGER NOT NULL, " +
                    "`mediaIdsJson` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_playlists_createdAt` ON `media_playlists` (`createdAt`);");
        }
    };

    public static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `termux_commands` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`description` TEXT, " +
                    "`commandText` TEXT NOT NULL, " +
                    "`category` TEXT NOT NULL, " +
                    "`safetyLevel` TEXT NOT NULL, " +
                    "`instructions` TEXT, " +
                    "`isFavorite` INTEGER NOT NULL, " +
                    "`isCustom` INTEGER NOT NULL, " +
                    "`lastCopiedAt` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_termux_commands_category` ON `termux_commands` (`category`);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_termux_commands_isFavorite` ON `termux_commands` (`isFavorite`);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_termux_commands_lastCopiedAt` ON `termux_commands` (`lastCopiedAt`);");
        }
    };

    public static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_mediaType_folderId` ON `media` (`mediaType`, `folderId`);");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_displayName` ON `media` (`displayName`);");
        }
    };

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
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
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
            seedTermuxCommands(db);
        }

        private void seedDatabase(@NonNull SupportSQLiteDatabase db) {
            long now = System.currentTimeMillis();
            db.execSQL("INSERT OR IGNORE INTO users (id, displayName, role, status, passwordHash, salt, createdAt, updatedAt) " +
                    "VALUES (1, 'Owner', 'OWNER', 'ACTIVE', NULL, NULL, " + now + ", " + now + ");");
            db.execSQL("INSERT OR IGNORE INTO app_settings (id, websiteTitle, welcomeMessage, accentColor, defaultSort, galleryLayout, enableUploads, maxUploadSizeBytes, updatedAt) " +
                    "VALUES (1, 'PocketMedia Cloud', 'Welcome to PocketMedia Personal Cloud', '#6366f1', 'date-desc', 'grid', 0, 104857600, " + now + ");");
            seedTermuxCommands(db);
        }

        private void seedTermuxCommands(@NonNull SupportSQLiteDatabase db) {
            long now = System.currentTimeMillis();
            db.execSQL("INSERT OR IGNORE INTO termux_commands (id, name, description, commandText, category, safetyLevel, instructions, isFavorite, isCustom, lastCopiedAt, createdAt) VALUES " +
                    "(1, 'Storage Permission', 'Grant Termux access to phone storage.', 'termux-setup-storage', 'Essential Termux Commands', 'SAFE', 'Run in Termux and tap Allow on the Android system prompt.', 0, 0, 0, " + now + ")," +
                    "(2, 'Acquire Wake Lock', 'Prevent Android CPU from sleeping during background hosting.', 'termux-wake-lock', 'Essential Termux Commands', 'SAFE', 'Keeps background server active when screen turns off.', 0, 0, 0, " + now + ")," +
                    "(3, 'Release Wake Lock', 'Release wake lock to let device sleep normally.', 'termux-wake-unlock', 'Essential Termux Commands', 'SAFE', 'Run when done hosting web applications.', 0, 0, 0, " + now + ")," +
                    "(4, 'Update Package Lists', 'Fetch latest package manifests from official mirrors.', 'pkg update', 'Package Management', 'SAFE', 'Run before installing any new software.', 0, 0, 0, " + now + ")," +
                    "(5, 'Upgrade Packages', 'Upgrade all installed packages to latest versions.', 'pkg upgrade -y', 'Package Management', 'SAFE', 'Keeps web runtimes and libraries patched.', 0, 0, 0, " + now + ")," +
                    "(6, 'Change Repository Mirror', 'Select working mirror if pkg download fails.', 'termux-change-repo', 'Package Management', 'SAFE', 'Pick an active official mirror from the menu.', 0, 0, 0, " + now + ")," +
                    "(7, 'Install All Web Runtimes', 'Install Python, Node.js, PHP, MariaDB, and Cloudflared.', 'pkg install -y python nodejs php mariadb cloudflared git curl wget nano zip unzip', 'Installation Commands', 'SAFE', 'Sets up full development stack in one command.', 0, 0, 0, " + now + ")," +
                    "(8, 'Install Python Engine', 'Install Python 3 runtime and pip package manager.', 'pkg install -y python', 'Installation Commands', 'SAFE', 'Required for Flask and Django web applications.', 0, 0, 0, " + now + ")," +
                    "(9, 'Install Node.js & NPM', 'Install Node.js runtime and NPM package manager.', 'pkg install -y nodejs', 'Installation Commands', 'SAFE', 'Required for Express and JavaScript web apps.', 0, 0, 0, " + now + ")," +
                    "(10, 'Install PHP Server', 'Install PHP 8 command line interface and web server.', 'pkg install -y php', 'Installation Commands', 'SAFE', 'Required for serving PHP scripts.', 0, 0, 0, " + now + ")," +
                    "(11, 'Install Cloudflare Tunnel', 'Install cloudflared binary utility.', 'pkg install -y cloudflared', 'Installation Commands', 'SAFE', 'Creates secure outbound HTTPS tunnels.', 0, 0, 0, " + now + ")," +
                    "(12, 'Start Python HTTP Server', 'Host static files locally on port 8080.', 'python -m http.server 8080 --bind 127.0.0.1', 'Python Hosting', 'SAFE', 'Binds to loopback 127.0.0.1 for local testing.', 0, 0, 0, " + now + ")," +
                    "(13, 'Create Python VirtualEnv', 'Isolated Python virtual environment setup.', 'python -m venv .venv && source .venv/bin/activate', 'Python Hosting', 'SAFE', 'Activates virtualenv inside project directory.', 0, 0, 0, " + now + ")," +
                    "(14, 'Install Flask Framework', 'Install Flask lightweight web framework.', 'pip install flask', 'Python Hosting', 'SAFE', 'Run inside activated Python virtual environment.', 0, 0, 0, " + now + ")," +
                    "(15, 'Run Flask Application', 'Start Python Flask web server.', 'python app.py', 'Python Hosting', 'SAFE', 'Binds app host to 127.0.0.1 port 8083.', 0, 0, 0, " + now + ")," +
                    "(16, 'Start PHP Dev Server', 'Host PHP website on local port 8081.', 'php -S 127.0.0.1:8081', 'PHP Hosting', 'SAFE', 'Serves PHP scripts from current working folder.', 0, 0, 0, " + now + ")," +
                    "(17, 'Check PHP Version', 'Print PHP CLI version and build options.', 'php -v', 'PHP Hosting', 'SAFE', 'Verifies PHP installation status.', 0, 0, 0, " + now + ")," +
                    "(18, 'Start Node.js Server', 'Run JavaScript web application.', 'node server.js', 'Node.js Hosting', 'SAFE', 'Starts Node http server listening on 127.0.0.1:8082.', 0, 0, 0, " + now + ")," +
                    "(19, 'Install NPM Packages', 'Install project dependencies listed in package.json.', 'npm install', 'Node.js Hosting', 'SAFE', 'Run in directory containing package.json.', 0, 0, 0, " + now + ")," +
                    "(20, 'Start Node.js Project', 'Run production start script defined in package.json.', 'npm start', 'Node.js Hosting', 'SAFE', 'Starts configured main script.', 0, 0, 0, " + now + ")," +
                    "(21, 'Cloudflare Tunnel (Port 8080)', 'Expose local static site with temporary HTTPS URL.', 'cloudflared tunnel --url http://127.0.0.1:8080', 'Cloudflare Tunnel', 'SAFE', 'Prints temporary trycloudflare.com address.', 0, 0, 0, " + now + ")," +
                    "(22, 'Cloudflare Tunnel (Port 8081)', 'Expose local PHP site with temporary HTTPS URL.', 'cloudflared tunnel --url http://127.0.0.1:8081', 'Cloudflare Tunnel', 'SAFE', 'Tunnel stays active until process is stopped (Ctrl+C).', 0, 0, 0, " + now + ")," +
                    "(23, 'Cloudflare Version Check', 'Verify installed cloudflared CLI binary.', 'cloudflared --version', 'Cloudflare Tunnel', 'SAFE', 'Checks version string.', 0, 0, 0, " + now + ")," +
                    "(24, 'Create Hosting Folders', 'Create sites, logs, backups, and config directories.', 'mkdir -p ~/WebHost/sites ~/WebHost/logs ~/WebHost/backups ~/WebHost/config', 'File and Folder Management', 'SAFE', 'Sets up standardized folder structure in Termux home.', 0, 0, 0, " + now + ")," +
                    "(25, 'Copy Downloads to WebHost', 'Copy uploaded site folder from Downloads.', 'mkdir -p ~/WebHost/sites/mywebsite && cp -r ~/storage/downloads/mywebsite/. ~/WebHost/sites/mywebsite/', 'File and Folder Management', 'SAFE', 'Requires termux-setup-storage permission.', 0, 0, 0, " + now + ")," +
                    "(26, 'Unzip Web Archive', 'Extract ZIP website package into WebHost sites.', 'unzip ~/storage/downloads/website.zip -d ~/WebHost/sites/uploaded', 'File and Folder Management', 'SAFE', 'Unpacks ZIP file to uploaded folder.', 0, 0, 0, " + now + ")," +
                    "(27, 'Remove Site Directory', 'Delete project folder and all contents permanently.', 'rm -rf ~/WebHost/sites/oldwebsite', 'File and Folder Management', 'DESTRUCTIVE', 'WARNING: Permanently deletes specified directory and files.', 0, 0, 0, " + now + ")," +
                    "(28, 'Initialize MariaDB Data Dir', 'Initialize MariaDB storage directory (once only).', 'mariadb-install-db --datadir=\"$PREFIX/var/lib/mysql\"', 'MariaDB Database', 'REQUIRES_ATTENTION', 'Do not re-initialize over an existing database folder.', 0, 0, 0, " + now + ")," +
                    "(29, 'Start MariaDB Server', 'Run MariaDB daemon process.', 'mariadbd-safe --datadir=\"$PREFIX/var/lib/mysql\"', 'MariaDB Database', 'SAFE', 'Keep session running in dedicated Termux window.', 0, 0, 0, " + now + ")," +
                    "(30, 'Connect MariaDB Shell', 'Open MariaDB interactive CLI prompt as root user.', 'mariadb -u root', 'MariaDB Database', 'SAFE', 'Allows executing SQL commands locally.', 0, 0, 0, " + now + ")," +
                    "(31, 'Drop Database SQL', 'Permanently drop SQL database schema.', 'DROP DATABASE website_db;', 'MariaDB Database', 'DESTRUCTIVE', 'WARNING: Destroys all tables and database content.', 0, 0, 0, " + now + ")," +
                    "(32, 'Git Clone Repository', 'Clone remote Git repository to current folder.', 'git clone https://github.com/user/repo.git', 'Git and GitHub', 'SAFE', 'Downloads repository source code.', 0, 0, 0, " + now + ")," +
                    "(33, 'Git Pull Updates', 'Fetch and merge latest remote branch commits.', 'git pull origin main', 'Git and GitHub', 'SAFE', 'Updates local working tree.', 0, 0, 0, " + now + ")," +
                    "(34, 'Git Status Check', 'Show modified files and branch tracking state.', 'git status', 'Git and GitHub', 'SAFE', 'Lists changed or untracked files.', 0, 0, 0, " + now + ")," +
                    "(35, 'Check IP Interfaces', 'Display active network interface IP addresses.', 'ifconfig', 'Networking Tools', 'SAFE', 'Shows Wi-Fi and mobile data IP assignments.', 0, 0, 0, " + now + ")," +
                    "(36, 'Test Local HTTP Response', 'Fetch headers from local web server.', 'curl -I http://127.0.0.1:8080', 'Networking Tools', 'SAFE', 'Verifies HTTP response code and server header.', 0, 0, 0, " + now + ")," +
                    "(37, 'Inspect Open Ports', 'List all listening TCP/UDP sockets.', 'netstat -tuln', 'Networking Tools', 'SAFE', 'Shows active listening ports on host.', 0, 0, 0, " + now + ")," +
                    "(38, 'Monitor Process CPU/RAM', 'Real-time task manager in terminal.', 'top', 'System Monitoring', 'SAFE', 'Press q to exit monitoring screen.', 0, 0, 0, " + now + ")," +
                    "(39, 'Check Disk Space', 'Display available storage space on filesystem.', 'df -h', 'System Monitoring', 'SAFE', 'Shows free space in human-readable units.', 0, 0, 0, " + now + ")," +
                    "(40, 'View System Uptime', 'Display uptime and average system load.', 'uptime', 'System Monitoring', 'SAFE', 'Prints running duration.', 0, 0, 0, " + now + ")," +
                    "(41, 'Check Termux Battery', 'Get battery percentage, temperature, and status.', 'termux-battery-status', 'Termux Utilities', 'SAFE', 'Returns JSON string of power metrics.', 0, 0, 0, " + now + ")," +
                    "(42, 'Get Clipboard Content', 'Fetch current text from Android system clipboard.', 'termux-clipboard-get', 'Termux Utilities', 'SAFE', 'Prints copied clipboard string.', 0, 0, 0, " + now + ")," +
                    "(43, 'Vibrate Device Hardware', 'Trigger short phone vibration pulse.', 'termux-vibrate -d 500', 'Termux Utilities', 'SAFE', 'Tests Termux API hardware interaction.', 0, 0, 0, " + now + ");");
        }
    };
}
