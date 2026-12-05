package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.pocketmedia.app.R;
import com.pocketmedia.app.databinding.FragmentDashboardBinding;
import com.pocketmedia.app.viewmodel.DashboardViewModel;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        // Server Observers
        viewModel.isMediaServerRunning().observe(getViewLifecycleOwner(), isRunning -> {
            if (Boolean.TRUE.equals(isRunning)) {
                binding.tvServerStatusText.setText("Running");
                binding.viewServerStatusIndicator.setBackgroundResource(R.drawable.bg_status_active);
                binding.btnActionStartServer.setEnabled(false);
                binding.btnActionStopServer.setEnabled(true);
                // Simple animation
                binding.cardServerStatus.animate().scaleX(1.02f).scaleY(1.02f).setDuration(150).withEndAction(() -> {
                    binding.cardServerStatus.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150);
                });
            } else {
                binding.tvServerStatusText.setText("Offline");
                binding.viewServerStatusIndicator.setBackgroundResource(R.drawable.bg_status_stopped);
                binding.btnActionStartServer.setEnabled(true);
                binding.btnActionStopServer.setEnabled(false);
            }
        });

        viewModel.getMediaServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvServerAddress.setText("Address: " + url);
            } else {
                binding.tvServerAddress.setText("Address: Not available");
            }
        });

        viewModel.getMediaServerPort().observe(getViewLifecycleOwner(), port -> {
            if (port != null && port > 0) {
                binding.tvServerPort.setText("Port: " + port);
            } else {
                binding.tvServerPort.setText("Port: 8080");
            }
        });

        // Statistics Observers
        viewModel.getPhotoCount().observe(getViewLifecycleOwner(), count ->
                binding.tvStatImages.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getVideoCount().observe(getViewLifecycleOwner(), count ->
                binding.tvStatVideos.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getAudioCount().observe(getViewLifecycleOwner(), count ->
                binding.tvStatAudio.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getTotalMediaCount().observe(getViewLifecycleOwner(), count ->
                binding.tvStatTotalMedia.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getTotalStorageSizeBytes().observe(getViewLifecycleOwner(), bytes -> {
            if (bytes != null) {
                double mb = bytes / (1024.0 * 1024.0);
                if (mb > 1024) {
                    binding.tvStatStorage.setText(String.format("%.2f GB", mb / 1024.0));
                } else {
                    binding.tvStatStorage.setText(String.format("%.1f MB", mb));
                }
            } else {
                binding.tvStatStorage.setText("0 MB");
            }
        });

        viewModel.getDeviceCount().observe(getViewLifecycleOwner(), count ->
                binding.tvStatDevices.setText(String.valueOf(count != null ? count : 0)));

        // Server Toggles
        binding.btnActionStartServer.setOnClickListener(v -> viewModel.startMediaServer());
        binding.btnActionStopServer.setOnClickListener(v -> viewModel.stopMediaServer());

        // Navigation Buttons
        binding.btnActionBrowseMedia.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_media);
        });

        binding.btnActionDownloadZip.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_downloads);
        });

        binding.btnActionCreateBackup.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_backup);
        });

        binding.btnActionManageDevices.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_devices);
        });

        binding.ivProfileMenu.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_devices);
        });

        binding.btnExitApp.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Exit PocketMedia")
                    .setMessage("Are you sure you want to exit? This will stop active local servers and close the app.")
                    .setPositiveButton("Exit & Stop Servers", (dialog, which) -> {
                        com.pocketmedia.app.audit.ActivityLogManager.logEvent(requireContext(), "APP_EXITED", 0, "Host Phone", "127.0.0.1", "APP_LIFECYCLE", "SUCCESS", "Owner exited app and stopped servers");
                        viewModel.stopMediaServer();
                        viewModel.stopWebsiteServer();
                        requireActivity().finishAndRemoveTask();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // Recent Activity Section Click Listeners & Observers
        binding.cardActivityMedia.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_media);
        });

        binding.cardActivityDownloads.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_downloads);
        });

        binding.cardActivityAuth.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_activity_logs);
        });

        viewModel.getRecentActivityLogs().observe(getViewLifecycleOwner(), logs -> {
            if (logs != null && !logs.isEmpty()) {
                com.pocketmedia.app.database.ActivityLogEntity latest = logs.get(0);
                if (latest != null && latest.description != null && !latest.description.isEmpty()) {
                    // Log availability verified for activity audit card
                }
            }
        });

        // Trigger first-time onboarding guide automatically on initial run
        com.pocketmedia.app.ui.OnboardingGuideDialog.showIfFirstTime(requireContext());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.checkPasswordStatus();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
