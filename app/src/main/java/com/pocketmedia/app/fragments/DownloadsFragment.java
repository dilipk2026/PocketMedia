package com.pocketmedia.app.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DownloadEntity;
import com.pocketmedia.app.databinding.FragmentDownloadsBinding;
import com.pocketmedia.app.databinding.ItemDownloadBinding;
import com.pocketmedia.app.media.DownloadManagerEngine;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DownloadsFragment extends Fragment {

    private FragmentDownloadsBinding binding;
    private AppDatabase db;
    private DownloadAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDownloadsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        adapter = new DownloadAdapter();
        binding.rvDownloads.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDownloads.setAdapter(adapter);

        binding.btnClearCompleted.setOnClickListener(v -> {
            DownloadManagerEngine.getInstance(requireContext()).clearCompletedHistory();
        });

        db.downloadDao().getAllDownloadsLiveData().observe(getViewLifecycleOwner(), downloads -> {
            List<DownloadEntity> list = downloads != null ? downloads : new ArrayList<>();
            adapter.setDownloadList(list);

            binding.tvEmptyDownloads.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);

            int activeCount = 0;
            long totalBytes = 0;
            for (DownloadEntity d : list) {
                if ("DOWNLOADING".equalsIgnoreCase(d.status) || "QUEUED".equalsIgnoreCase(d.status)) {
                    activeCount++;
                }
                if ("COMPLETED".equalsIgnoreCase(d.status)) {
                    totalBytes += d.downloadedBytes;
                }
            }

            binding.tvActiveCount.setText(String.valueOf(activeCount));
            binding.tvDownloadedData.setText(formatSize(totalBytes));
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class DownloadAdapter extends RecyclerView.Adapter<DownloadAdapter.ViewHolder> {
        private List<DownloadEntity> downloadList = new ArrayList<>();

        public void setDownloadList(List<DownloadEntity> downloadList) {
            this.downloadList = downloadList != null ? downloadList : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemDownloadBinding itemBinding = ItemDownloadBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DownloadEntity item = downloadList.get(position);
            holder.binding.tvFileName.setText(item.displayName);

            String status = item.status != null ? item.status.toUpperCase() : "QUEUED";
            holder.binding.tvStatusBadge.setText(status);

            String metaText = formatSize(item.downloadedBytes) + " / " + formatSize(item.totalBytes);
            if ("DOWNLOADING".equalsIgnoreCase(status) && item.speedBytesPerSec > 0) {
                metaText += " • " + formatSize(item.speedBytesPerSec) + "/s";
            }
            holder.binding.tvDownloadMeta.setText(metaText);

            int progress = (item.totalBytes > 0) ? (int) ((item.downloadedBytes * 100) / item.totalBytes) : 0;
            holder.binding.progressBar.setProgress(progress);

            if ("COMPLETED".equalsIgnoreCase(status)) {
                holder.binding.btnActionPauseResume.setVisibility(View.GONE);
                holder.binding.btnActionCancel.setVisibility(View.GONE);
                holder.binding.btnActionOpen.setVisibility(View.VISIBLE);
                holder.binding.btnActionShare.setVisibility(View.VISIBLE);

                holder.binding.btnActionOpen.setOnClickListener(v -> openFile(item));
                holder.binding.btnActionShare.setOnClickListener(v -> shareFile(item));
            } else {
                holder.binding.btnActionOpen.setVisibility(View.GONE);
                holder.binding.btnActionShare.setVisibility(View.GONE);
                holder.binding.btnActionPauseResume.setVisibility(View.VISIBLE);
                holder.binding.btnActionCancel.setVisibility(View.VISIBLE);

                if ("PAUSED".equalsIgnoreCase(status)) {
                    holder.binding.btnActionPauseResume.setText("Resume");
                    holder.binding.btnActionPauseResume.setOnClickListener(v -> {
                        DownloadManagerEngine.getInstance(requireContext()).resumeDownload(item.id);
                    });
                } else {
                    holder.binding.btnActionPauseResume.setText("Pause");
                    holder.binding.btnActionPauseResume.setOnClickListener(v -> {
                        DownloadManagerEngine.getInstance(requireContext()).pauseDownload(item.id);
                    });
                }

                holder.binding.btnActionCancel.setOnClickListener(v -> {
                    DownloadManagerEngine.getInstance(requireContext()).cancelDownload(item.id);
                });
            }
        }

        @Override
        public int getItemCount() {
            return downloadList.size();
        }

        private void openFile(DownloadEntity item) {
            try {
                File file = new File(item.destinationUri);
                Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(uri, item.mimeType != null ? item.mimeType : "*/*");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Cannot open file", Toast.LENGTH_SHORT).show();
            }
        }

        private void shareFile(DownloadEntity item) {
            try {
                File file = new File(item.destinationUri);
                Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType(item.mimeType != null ? item.mimeType : "*/*");
                intent.putExtra(Intent.EXTRA_STREAM, uri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(intent, "Share File"));
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Sharing failed", Toast.LENGTH_SHORT).show();
            }
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemDownloadBinding binding;
            public ViewHolder(ItemDownloadBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }
}
