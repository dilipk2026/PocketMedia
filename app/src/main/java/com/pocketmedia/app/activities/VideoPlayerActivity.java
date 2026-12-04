package com.pocketmedia.app.activities;

import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Rational;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.PlaybackHistoryEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.databinding.ActivityVideoPlayerBinding;

import java.util.ArrayList;
import java.util.List;

public class VideoPlayerActivity extends AppCompatActivity {

    public static final String EXTRA_MEDIA_ID = "extra_media_id";

    private ActivityVideoPlayerBinding binding;
    private ExoPlayer player;
    private AppDatabase db;
    private List<MediaEntity> videoList = new ArrayList<>();
    private int currentIndex = 0;
    private long ownerUserId = 1;
    private Handler historyHandler = new Handler(Looper.getMainLooper());
    private Runnable historyRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVideoPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getInstance(this);
        long targetId = getIntent().getLongExtra(EXTRA_MEDIA_ID, -1);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSpeed.setOnClickListener(this::showSpeedMenu);
        binding.btnShare.setOnClickListener(v -> shareCurrentVideo());
        binding.btnPip.setOnClickListener(v -> enterPipMode());

        AppDatabase.databaseWriteExecutor.execute(() -> {
            UserEntity owner = db.userDao().getOwner();
            if (owner != null) ownerUserId = owner.id;

            List<MediaEntity> videos = db.mediaDao().getMediaByTypeSync("VIDEO", 500, 0);
            if (videos == null || videos.isEmpty()) {
                videos = db.mediaDao().getAllMediaSync();
            }

            this.videoList = videos;
            if (videoList != null && !videoList.isEmpty()) {
                for (int i = 0; i < videoList.size(); i++) {
                    if (videoList.get(i).id == targetId) {
                        currentIndex = i;
                        break;
                    }
                }
            }

            runOnUiThread(this::initializePlayer);
        });
    }

    private void initializePlayer() {
        if (videoList == null || videoList.isEmpty() || currentIndex < 0 || currentIndex >= videoList.size()) {
            Toast.makeText(this, "Video unavailable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MediaEntity item = videoList.get(currentIndex);
        binding.tvVideoTitle.setText(item.displayName);

        if (player != null) {
            player.release();
        }

        player = new ExoPlayer.Builder(this).build();
        binding.playerView.setPlayer(player);

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(item.documentUri));
        player.setMediaItem(mediaItem);
        player.prepare();
        player.setPlayWhenReady(true);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            PlaybackHistoryEntity history = db.playbackHistoryDao().getHistorySync(ownerUserId, item.id);
            if (history != null && history.positionMs > 2000) {
                runOnUiThread(() -> {
                    if (player != null) {
                        player.seekTo(history.positionMs);
                    }
                });
            }
        });

        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                binding.viewError.setVisibility(View.VISIBLE);
                binding.tvErrorMessage.setText("Playback Error: " + error.getMessage());
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY) {
                    binding.viewError.setVisibility(View.GONE);
                }
            }
        });

        startHistoryTracker();
    }

    private void startHistoryTracker() {
        historyRunnable = new Runnable() {
            @Override
            public void run() {
                if (player != null && player.isPlaying() && videoList != null && !videoList.isEmpty()) {
                    long currentPos = player.getCurrentPosition();
                    long duration = player.getDuration();
                    MediaEntity currentItem = videoList.get(currentIndex);
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        db.playbackHistoryDao().insertOrUpdate(new PlaybackHistoryEntity(
                                ownerUserId,
                                currentItem.id,
                                currentPos,
                                duration > 0 ? duration : currentItem.durationMs,
                                System.currentTimeMillis()
                        ));
                    });
                }
                historyHandler.postDelayed(this, 3000);
            }
        };
        historyHandler.postDelayed(historyRunnable, 3000);
    }

    private void showSpeedMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add("0.5x");
        popup.getMenu().add("0.75x");
        popup.getMenu().add("1.0x (Normal)");
        popup.getMenu().add("1.25x");
        popup.getMenu().add("1.5x");
        popup.getMenu().add("1.75x");
        popup.getMenu().add("2.0x");

        popup.setOnMenuItemClickListener(menuItem -> {
            String title = menuItem.getTitle().toString();
            float speed = 1.0f;
            if (title.contains("0.5")) speed = 0.5f;
            else if (title.contains("0.75")) speed = 0.75f;
            else if (title.contains("1.25")) speed = 1.25f;
            else if (title.contains("1.5")) speed = 1.5f;
            else if (title.contains("1.75")) speed = 1.75f;
            else if (title.contains("2.0")) speed = 2.0f;

            if (player != null) {
                player.setPlaybackSpeed(speed);
                binding.btnSpeed.setText(String.format("%.2fx", speed));
            }
            return true;
        });
        popup.show();
    }

    private void enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PictureInPictureParams params = new PictureInPictureParams.Builder()
                        .setAspectRatio(new Rational(16, 9))
                        .build();
                enterPictureInPictureMode(params);
            } catch (Exception e) {
                Toast.makeText(this, "PiP not supported", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void shareCurrentVideo() {
        if (videoList == null || videoList.isEmpty() || currentIndex < 0 || currentIndex >= videoList.size()) return;
        MediaEntity item = videoList.get(currentIndex);
        com.pocketmedia.app.media.ShareMediaDialogHelper.showShareDialog(this, item);
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, @NonNull Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        if (isInPictureInPictureMode) {
            binding.topBar.setVisibility(View.GONE);
            binding.playerView.setUseController(false);
        } else {
            binding.topBar.setVisibility(View.VISIBLE);
            binding.playerView.setUseController(true);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) {
            player.pause();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (historyHandler != null && historyRunnable != null) {
            historyHandler.removeCallbacks(historyRunnable);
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
