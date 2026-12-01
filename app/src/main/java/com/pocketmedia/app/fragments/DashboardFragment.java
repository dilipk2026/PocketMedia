package com.pocketmedia.app.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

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

        viewModel.isServerRunning().observe(getViewLifecycleOwner(), isRunning -> {
            if (isRunning) {
                binding.tvServerStatus.setText("Server Running");
                binding.btnToggleServer.setText("Stop Server");
                binding.viewStatusDot.setBackgroundResource(R.drawable.bg_status_active);
            } else {
                binding.tvServerStatus.setText("Server Stopped");
                binding.btnToggleServer.setText("Start Server");
                binding.viewStatusDot.setBackgroundResource(R.drawable.bg_status_stopped);
            }
        });

        viewModel.getServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvServerUrl.setText(url);
            } else {
                binding.tvServerUrl.setText("http://127.0.0.1:8080");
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

        binding.btnToggleServer.setOnClickListener(v -> {
            Boolean running = viewModel.isServerRunning().getValue();
            if (Boolean.TRUE.equals(running)) {
                viewModel.stopServer();
            } else {
                viewModel.startServer();
            }
        });

        binding.btnCopyUrl.setOnClickListener(v -> {
            String url = binding.tvServerUrl.getText().toString();
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("PocketMedia URL", url);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(requireContext(), "URL copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnExitApp.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Exit PocketMedia")
                    .setMessage("Are you sure you want to exit? This will stop the local server and close the app.")
                    .setPositiveButton("Exit & Stop Server", (dialog, which) -> {
                        com.pocketmedia.app.audit.ActivityLogManager.logEvent(requireContext(), "APP_EXITED", 0, "Host Phone", "127.0.0.1", "APP_LIFECYCLE", "SUCCESS", "Owner exited app and stopped server");
                        viewModel.stopServer();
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
