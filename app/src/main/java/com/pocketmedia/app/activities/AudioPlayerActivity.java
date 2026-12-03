package com.pocketmedia.app.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FavoriteEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.PlaybackHistoryEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.databinding.ActivityAudioPlayerBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AudioPlayerActivity extends AppCompatActivity {

    public static final String EXTRA_MEDIA_ID = "extra_media_id";

    private ActivityAudioPlayerBinding binding;
    private ExoPlayer player;
    private AppDatabase db;
    private List<MediaEntity> audioList = new ArrayList<>();
    private int currentIndex = 0;
    private boolean isFavorite = false;
    private long ownerUserId = 1;

    private final Handler seekHandler = new Handler(Looper.getMainLooper());
    private Runnable seekRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAudioPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getInstance(this);
        long targetId = getIntent().getLongExtra(EXTRA_MEDIA_ID, -1);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSpeed.setOnClickListener(this::showSpeedMenu);
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.btnShare.setOnClickListener(v -> shareCurrentAudio());
        binding.btnPrev.setOnClickListener(v -> navigateAudio(-1));
        binding.btnNext.setOnClickListener(v -> navigateAudio(1));
        binding.btnPlayPause.setOnClickListener(v -> togglePlayPause());

        binding.seekbarAudio.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    long duration = player.getDuration();
                    if (duration > 0) {
                        long seekPos = (duration * progress) / 100;
                        player.seekTo(seekPos);
                    }
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        AppDatabase.databaseWriteExecutor.execute(() -> {
            UserEntity owner = db.userDao().getOwner();
            if (owner != null) ownerUserId = owner.id;

            List<MediaEntity> audios = db.mediaDao().getMediaByTypeSync("AUDIO", 500, 0);
            if (audios == null || audios.isEmpty()) {
                audios = db.mediaDao().getAllMediaSync();
            }

            this.audioList = audios;
            if (audioList != null && !audioList.isEmpty()) {
                for (int i = 0; i < audioList.size(); i++) {
                    if (audioList.get(i).id == targetId) {
                        currentIndex = i;
                        break;
                    }
                }
            }

            runOnUiThread(this::initializePlayer);
        });
    }

    private void initializePlayer() {
        if (audioList == null || audioList.isEmpty() || currentIndex < 0 || currentIndex >= audioList.size()) {
            Toast.makeText(this, "Audio track unavailable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MediaEntity item = audioList.get(currentIndex);
        binding.tvTrackTitle.setText(item.displayName);
        binding.tvTrackArtist.setText(item.mimeType + " • " + formatSize(item.size));

        if (player != null) {
            player.release();
        }

        player = new ExoPlayer.Builder(this).build();
        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(item.documentUri));
        player.setMediaItem(mediaItem);
        player.prepare();
        player.setPlayWhenReady(true);

        checkFavoriteStatus(item.id);

        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                Toast.makeText(AudioPlayerActivity.this, "Playback Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                binding.btnPlayPause.setImageResource(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
            }
        });

        startSeekTracker();
        com.pocketmedia.app.audit.ActivityLogManager.logEvent(this, "AUDIO_PLAYED", 0, "Host Phone", "127.0.0.1", "MEDIA", "SUCCESS", "Playing audio: " + item.displayName);
    }

    private void togglePlayPause() {
        if (player != null) {
            if (player.isPlaying()) {
                player.pause();
            } else {
                player.play();
            }
        }
    }

    private void navigateAudio(int direction) {
        if (audioList == null || audioList.isEmpty()) return;
        currentIndex += direction;
        if (currentIndex < 0) currentIndex = audioList.size() - 1;
        if (currentIndex >= audioList.size()) currentIndex = 0;
        initializePlayer();
    }

    private void startSeekTracker() {
        seekRunnable = new Runnable() {
            @Override
            public void run() {
                if (player != null && player.isPlaying()) {
                    long currentPos = player.getCurrentPosition();
                    long duration = player.getDuration();

                    if (duration > 0) {
                        int progress = (int) ((currentPos * 100) / duration);
                        binding.seekbarAudio.setProgress(progress);
                        binding.tvTimeElapsed.setText(formatTime(currentPos));
                        binding.tvTimeRemaining.setText(formatTime(duration - currentPos));
                    }
                }
                seekHandler.postDelayed(this, 1000);
            }
        };
        seekHandler.postDelayed(seekRunnable, 1000);
    }

    private void showSpeedMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add("0.5x");
        popup.getMenu().add("0.75x");
        popup.getMenu().add("1.0x (Normal)");
        popup.getMenu().add("1.25x");
        popup.getMenu().add("1.5x");
        popup.getMenu().add("2.0x");

        popup.setOnMenuItemClickListener(menuItem -> {
            String title = menuItem.getTitle().toString();
            float speed = 1.0f;
            if (title.contains("0.5")) speed = 0.5f;
            else if (title.contains("0.75")) speed = 0.75f;
            else if (title.contains("1.25")) speed = 1.25f;
            else if (title.contains("1.5")) speed = 1.5f;
            else if (title.contains("2.0")) speed = 2.0f;

            if (player != null) {
                player.setPlaybackSpeed(speed);
                binding.btnSpeed.setText(String.format(Locale.getDefault(), "%.2fx", speed));
            }
            return true;
        });
        popup.show();
    }

    private void checkFavoriteStatus(long mediaId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean fav = db.favoriteDao().isFavoriteSync(ownerUserId, mediaId);
            isFavorite = fav;
            runOnUiThread(() -> binding.btnFavorite.setAlpha(fav ? 1.0f : 0.4f));
        });
    }

    private void toggleFavorite() {
        if (audioList == null || audioList.isEmpty()) return;
        MediaEntity item = audioList.get(currentIndex);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (isFavorite) {
                db.favoriteDao().delete(ownerUserId, item.id);
                isFavorite = false;
            } else {
                db.favoriteDao().insert(new FavoriteEntity(ownerUserId, item.id, System.currentTimeMillis()));
                isFavorite = true;
            }
            runOnUiThread(() -> {
                binding.btnFavorite.setAlpha(isFavorite ? 1.0f : 0.4f);
                Toast.makeText(this, isFavorite ? "Added to Favorites" : "Removed from Favorites", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void shareCurrentAudio() {
        if (audioList == null || audioList.isEmpty()) return;
        MediaEntity item = audioList.get(currentIndex);
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(item.mimeType);
            intent.putExtra(Intent.EXTRA_STREAM, Uri.parse(item.documentUri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Share Audio Track"));
        } catch (Exception e) {
            Toast.makeText(this, "Sharing failed", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatTime(long ms) {
        long seconds = (ms / 1000) % 60;
        long minutes = (ms / (1000 * 60)) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (seekHandler != null && seekRunnable != null) {
            seekHandler.removeCallbacks(seekRunnable);
        }
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
