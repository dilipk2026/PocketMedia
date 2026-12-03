package com.pocketmedia.app.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FavoriteEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.databinding.ActivityPhotoViewerBinding;

import java.util.ArrayList;
import java.util.List;

public class PhotoViewerActivity extends AppCompatActivity {

    public static final String EXTRA_MEDIA_ID = "extra_media_id";

    private ActivityPhotoViewerBinding binding;
    private AppDatabase db;
    private List<MediaEntity> mediaList = new ArrayList<>();
    private int currentIndex = 0;
    private boolean isFavorite = false;
    private long ownerUserId = 1;

    private boolean isSlideshowActive = false;
    private final Handler slideshowHandler = new Handler(Looper.getMainLooper());
    private Runnable slideshowRunnable;
    private final int slideshowIntervalMs = 3000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPhotoViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getInstance(this);

        long targetId = getIntent().getLongExtra(EXTRA_MEDIA_ID, -1);

        binding.btnBack.setOnClickListener(v -> finish());

        AppDatabase.databaseWriteExecutor.execute(() -> {
            UserEntity owner = db.userDao().getOwner();
            if (owner != null) ownerUserId = owner.id;

            List<MediaEntity> photos = db.mediaDao().getMediaByTypeSync("IMAGE", 500, 0);
            if (photos == null || photos.isEmpty()) {
                photos = db.mediaDao().getAllMediaSync();
            }

            this.mediaList = photos;
            if (mediaList != null && !mediaList.isEmpty()) {
                for (int i = 0; i < mediaList.size(); i++) {
                    if (mediaList.get(i).id == targetId) {
                        currentIndex = i;
                        break;
                    }
                }
            }

            runOnUiThread(this::loadCurrentPhoto);
        });

        binding.btnPrev.setOnClickListener(v -> navigatePhoto(-1));
        binding.btnNext.setOnClickListener(v -> navigatePhoto(1));
        binding.btnSlideshow.setOnClickListener(v -> toggleSlideshow());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.btnShare.setOnClickListener(v -> shareCurrentPhoto());
    }

    private void loadCurrentPhoto() {
        if (mediaList == null || mediaList.isEmpty() || currentIndex < 0 || currentIndex >= mediaList.size()) {
            Toast.makeText(this, "Photo unavailable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MediaEntity item = mediaList.get(currentIndex);
        binding.tvTitle.setText(item.displayName);

        String details = "Format: " + item.mimeType + " | Size: " + formatSize(item.size);
        if (item.width > 0 && item.height > 0) {
            details += " | Dimensions: " + item.width + "x" + item.height;
        }
        binding.tvDetails.setText(details);

        binding.progressLoading.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(Uri.parse(item.documentUri))
                .into(binding.ivPhoto);
        binding.progressLoading.setVisibility(View.GONE);

        com.pocketmedia.app.audit.ActivityLogManager.logEvent(this, "PHOTO_VIEWED", 0, "Host Phone", "127.0.0.1", "MEDIA", "SUCCESS", "Viewed photo: " + item.displayName);

        checkFavoriteStatus(item.id);
    }

    private void navigatePhoto(int direction) {
        if (mediaList == null || mediaList.isEmpty()) return;
        currentIndex += direction;
        if (currentIndex < 0) currentIndex = mediaList.size() - 1;
        if (currentIndex >= mediaList.size()) currentIndex = 0;
        loadCurrentPhoto();
    }

    private void toggleSlideshow() {
        if (isSlideshowActive) {
            stopSlideshow();
        } else {
            startSlideshow();
        }
    }

    private void startSlideshow() {
        isSlideshowActive = true;
        binding.btnSlideshow.setImageResource(android.R.drawable.ic_media_pause);
        Toast.makeText(this, "Slideshow Started (3s interval)", Toast.LENGTH_SHORT).show();
        slideshowRunnable = new Runnable() {
            @Override
            public void run() {
                if (isSlideshowActive) {
                    navigatePhoto(1);
                    slideshowHandler.postDelayed(this, slideshowIntervalMs);
                }
            }
        };
        slideshowHandler.postDelayed(slideshowRunnable, slideshowIntervalMs);
    }

    private void stopSlideshow() {
        isSlideshowActive = false;
        binding.btnSlideshow.setImageResource(android.R.drawable.ic_media_play);
        if (slideshowRunnable != null) {
            slideshowHandler.removeCallbacks(slideshowRunnable);
            slideshowRunnable = null;
        }
    }

    private void checkFavoriteStatus(long mediaId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean fav = db.favoriteDao().isFavoriteSync(ownerUserId, mediaId);
            isFavorite = fav;
            runOnUiThread(() -> {
                binding.btnFavorite.setAlpha(fav ? 1.0f : 0.4f);
            });
        });
    }

    private void toggleFavorite() {
        if (mediaList == null || mediaList.isEmpty()) return;
        MediaEntity item = mediaList.get(currentIndex);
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

    private void shareCurrentPhoto() {
        if (mediaList == null || mediaList.isEmpty()) return;
        MediaEntity item = mediaList.get(currentIndex);
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(item.mimeType);
            intent.putExtra(Intent.EXTRA_STREAM, Uri.parse(item.documentUri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Share Photo"));

            com.pocketmedia.app.audit.ActivityLogManager.logEvent(this, "PHOTO_SHARED", 0, "Host Phone", "127.0.0.1", "SHARING", "SUCCESS", "Shared photo: " + item.displayName);
        } catch (Exception e) {
            Toast.makeText(this, "Sharing failed", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopSlideshow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSlideshow();
    }
}
