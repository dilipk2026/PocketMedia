package com.pocketmedia.app.fragments;

import android.content.Context;
import android.os.Bundle;
import android.os.StatFs;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.databinding.FragmentStorageAnalyzerBinding;
import com.pocketmedia.app.media.RecoveryManager;

import java.io.File;
import java.util.List;

public class StorageAnalyzerFragment extends Fragment {

    private FragmentStorageAnalyzerBinding binding;
    private AppDatabase db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStorageAnalyzerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.btnClearTempCache.setOnClickListener(v -> {
            RecoveryManager.emergencyCleanup(requireContext());
            Toast.makeText(requireContext(), "Temporary cache & ZIP exports cleared", Toast.LENGTH_SHORT).show();
            calculateStorageBreakdown();
        });

        calculateStorageBreakdown();
    }

    private void calculateStorageBreakdown() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<MediaEntity> allMedia = db.mediaDao().getAllMediaSync();
            long photosBytes = 0;
            long videosBytes = 0;

            if (allMedia != null) {
                for (MediaEntity m : allMedia) {
                    if ("VIDEO".equalsIgnoreCase(m.mediaType)) {
                        videosBytes += m.size;
                    } else {
                        photosBytes += m.size;
                    }
                }
            }

            Context context = getContext();
            if (context == null) return;

            File downloadsDir = new File(context.getExternalFilesDir(null), "Downloads");
            long downloadsBytes = getFolderSize(downloadsDir);

            File cacheDir = context.getCacheDir();
            long cacheBytes = getFolderSize(cacheDir);

            File extFiles = context.getExternalFilesDir(null);
            long totalBytes = 0;
            long freeBytes = 0;
            if (extFiles != null) {
                StatFs stat = new StatFs(extFiles.getPath());
                totalBytes = stat.getTotalBytes();
                freeBytes = stat.getAvailableBytes();
            }

            long usedBytes = totalBytes - freeBytes;
            int percentage = totalBytes > 0 ? (int) ((usedBytes * 100) / totalBytes) : 0;

            final long finalPhotosBytes = photosBytes;
            final long finalVideosBytes = videosBytes;
            final long finalDownloadsBytes = downloadsBytes + cacheBytes;
            final long finalTotalBytes = totalBytes;
            final long finalUsedBytes = usedBytes;

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;
                    binding.progressStorageUsage.setProgress(percentage);
                    binding.tvStorageCapacity.setText(formatSize(finalUsedBytes) + " Used of " + formatSize(finalTotalBytes));
                    binding.tvSizePhotos.setText(formatSize(finalPhotosBytes));
                    binding.tvSizeVideos.setText(formatSize(finalVideosBytes));
                    binding.tvSizeDownloads.setText(formatSize(finalDownloadsBytes));
                    binding.tvSizeWebsites.setText("SAF Managed");
                });
            }
        });
    }

    private long getFolderSize(File folder) {
        if (folder == null || !folder.exists()) return 0;
        long size = 0;
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    size += getFolderSize(f);
                } else {
                    size += f.length();
                }
            }
        }
        return size;
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
