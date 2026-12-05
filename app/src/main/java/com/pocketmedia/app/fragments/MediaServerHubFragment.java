package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.R;
import com.pocketmedia.app.databinding.FragmentMediaServerHubBinding;
import com.pocketmedia.app.server.MediaServerManager;

public class MediaServerHubFragment extends Fragment {

    private FragmentMediaServerHubBinding binding;
    private MediaServerManager mediaServerManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMediaServerHubBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mediaServerManager = MediaServerManager.getInstance(requireContext());

        mediaServerManager.getIsRunning().observe(getViewLifecycleOwner(), isRunning -> {
            boolean active = Boolean.TRUE.equals(isRunning);
            binding.tvMediaStatus.setText(active ? "Media Server Active (Port 8080)" : "Media Server Stopped (Port 8080)");
            binding.btnToggleMedia.setText(active ? "Stop Media Server" : "Start Media Server");
            binding.viewMediaStatusDot.setBackgroundResource(active ? R.drawable.bg_status_active : R.drawable.bg_status_stopped);
        });

        mediaServerManager.getServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvMediaUrl.setText(url);
            } else {
                binding.tvMediaUrl.setText("http://127.0.0.1:8080");
            }
        });

        binding.btnToggleMedia.setOnClickListener(v -> {
            boolean active = Boolean.TRUE.equals(mediaServerManager.getIsRunning().getValue());
            if (active) {
                mediaServerManager.stopServer();
            } else {
                mediaServerManager.startServer();
            }
        });

        binding.btnQrShare.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_sharing));
        binding.btnOpenGallery.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_media));
        binding.btnOpenFolders.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_storage));
        binding.btnOpenPlaylists.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_playlists));
        binding.btnOpenActivityLogs.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_activity_logs));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
