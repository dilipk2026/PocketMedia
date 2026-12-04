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

        // Section A: Media Server Observers
        viewModel.isMediaServerRunning().observe(getViewLifecycleOwner(), isRunning -> {
            if (Boolean.TRUE.equals(isRunning)) {
                binding.tvMediaServerStatus.setText("Media Running");
                binding.btnToggleMediaServer.setText("Stop Media Server");
                binding.viewMediaStatusDot.setBackgroundResource(R.drawable.bg_status_active);
            } else {
                binding.tvMediaServerStatus.setText("Media Stopped");
                binding.btnToggleMediaServer.setText("Start Media Server");
                binding.viewMediaStatusDot.setBackgroundResource(R.drawable.bg_status_stopped);
            }
        });

        viewModel.getMediaServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvMediaServerUrl.setText(url);
            } else {
                binding.tvMediaServerUrl.setText("http://127.0.0.1:8080");
            }
        });

        // Section B: Website Server Observers
        viewModel.isWebsiteServerRunning().observe(getViewLifecycleOwner(), isRunning -> {
            if (Boolean.TRUE.equals(isRunning)) {
                binding.tvWebsiteServerStatus.setText("Hosting Active");
                binding.btnToggleWebsiteServer.setText("Stop Web Server");
                binding.viewWebsiteStatusDot.setBackgroundResource(R.drawable.bg_status_active);
            } else {
                binding.tvWebsiteServerStatus.setText("Hosting Stopped");
                binding.btnToggleWebsiteServer.setText("Start Web Server");
                binding.viewWebsiteStatusDot.setBackgroundResource(R.drawable.bg_status_stopped);
            }
        });

        viewModel.getWebsiteServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvWebsiteServerUrl.setText(url);
            } else {
                binding.tvWebsiteServerUrl.setText("http://127.0.0.1:8081");
            }
        });

        viewModel.getHasOwnerPassword().observe(getViewLifecycleOwner(), hasPassword -> {
            if (Boolean.TRUE.equals(hasPassword)) {
                binding.tvPasswordStatus.setText("Protected & Active");
            } else {
                binding.tvPasswordStatus.setText("Not Configured (Initial Setup Required)");
            }
        });

        viewModel.getPhotoCount().observe(getViewLifecycleOwner(), count ->
                binding.tvCountPhotos.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getVideoCount().observe(getViewLifecycleOwner(), count ->
                binding.tvCountVideos.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getFolderCount().observe(getViewLifecycleOwner(), count ->
                binding.tvCountFolders.setText(String.valueOf(count != null ? count : 0)));

        viewModel.getDeviceCount().observe(getViewLifecycleOwner(), count ->
                binding.tvCountDevices.setText(String.valueOf(count != null ? count : 0)));

        // Server Toggles
        binding.btnToggleMediaServer.setOnClickListener(v -> {
            Boolean running = viewModel.isMediaServerRunning().getValue();
            if (Boolean.TRUE.equals(running)) {
                viewModel.stopMediaServer();
            } else {
                viewModel.startMediaServer();
            }
        });

        binding.btnToggleWebsiteServer.setOnClickListener(v -> {
            Boolean running = viewModel.isWebsiteServerRunning().getValue();
            if (Boolean.TRUE.equals(running)) {
                viewModel.stopWebsiteServer();
            } else {
                viewModel.startWebsiteServer();
            }
        });

        // Navigation Buttons
        // Card Direct Access Click Listeners
        binding.cardMediaServer.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_media_hub);
        });

        binding.cardWebsiteServer.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_website_hub);
        });

        binding.btnOpenMediaGallery.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_media);
        });

        binding.btnOpenWebsitePlatform.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_website_hosting);
        });

        binding.btnUserGuide.setOnClickListener(v -> {
            com.pocketmedia.app.ui.OnboardingGuideDialog.show(requireContext());
        });

        binding.btnWhatsNew.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_whats_new);
        });

        binding.btnStorageAnalyzer.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_storage_analyzer);
        });

        binding.btnDiagnostics.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_diagnostics);
        });

        // Trigger first-time onboarding guide automatically on initial run
        com.pocketmedia.app.ui.OnboardingGuideDialog.showIfFirstTime(requireContext());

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
