package com.pocketmedia.app.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.SettingsEntity;
import com.pocketmedia.app.databinding.FragmentSettingsBinding;
import com.pocketmedia.app.viewmodel.SettingsViewModel;

public class SettingsFragment extends Fragment {

    private static final String PREFS_THEME = "pocketmedia_theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        binding.etPort.setText(String.valueOf(viewModel.getPort()));

        SharedPreferences themePrefs = requireContext().getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE);
        int currentThemeMode = themePrefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        if (currentThemeMode == AppCompatDelegate.MODE_NIGHT_NO) {
            binding.rbThemeLight.setChecked(true);
        } else if (currentThemeMode == AppCompatDelegate.MODE_NIGHT_YES) {
            binding.rbThemeDark.setChecked(true);
        } else {
            binding.rbThemeSystem.setChecked(true);
        }

        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int selectedMode;
            if (checkedId == binding.rbThemeLight.getId()) {
                selectedMode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == binding.rbThemeDark.getId()) {
                selectedMode = AppCompatDelegate.MODE_NIGHT_YES;
            } else {
                selectedMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }

            themePrefs.edit().putInt(KEY_THEME_MODE, selectedMode).apply();
            AppCompatDelegate.setDefaultNightMode(selectedMode);
        });

        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            SettingsEntity settings = db.settingsDao().getSettingsSync();
            if (settings != null && getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (binding != null && settings.websiteTitle != null) {
                        binding.etWebsiteTitle.setText(settings.websiteTitle);
                    }
                });
            }
        });

        binding.btnSaveWebsiteSettings.setOnClickListener(v -> {
            String newTitle = binding.etWebsiteTitle.getText() != null ? binding.etWebsiteTitle.getText().toString().trim() : "PocketMedia Cloud";
            if (!newTitle.isEmpty()) {
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    AppDatabase db = AppDatabase.getInstance(requireContext());
                    SettingsEntity settings = db.settingsDao().getSettingsSync();
                    if (settings == null) {
                        settings = new SettingsEntity(newTitle, "Welcome", "#6366f1", "date-desc", "grid", false, 100L * 1024 * 1024, System.currentTimeMillis());
                    } else {
                        settings.websiteTitle = newTitle;
                        settings.updatedAt = System.currentTimeMillis();
                    }
                    db.settingsDao().insertOrUpdate(settings);
                    if (getActivity() != null && isAdded()) {
                        getActivity().runOnUiThread(() -> {
                            if (getContext() != null) {
                                Toast.makeText(getContext(), "Website customization saved", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });
            }
        });

        binding.btnOpenWebsiteStudio.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(com.pocketmedia.app.R.id.nav_website_studio);
        });

        binding.btnSavePort.setOnClickListener(v -> {
            String portStr = binding.etPort.getText() != null ? binding.etPort.getText().toString() : "";
            try {
                int port = Integer.parseInt(portStr);
                if (port >= 1024 && port <= 65535) {
                    viewModel.setPort(port);
                    Toast.makeText(requireContext(), "Port updated. Server restarting...", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Port must be between 1024 and 65535", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Invalid port number", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnSavePassword.setOnClickListener(v -> {
            String pass = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";
            if (!pass.trim().isEmpty()) {
                viewModel.setPassword(pass.trim());
                Toast.makeText(requireContext(), "Owner password updated", Toast.LENGTH_SHORT).show();
                binding.etPassword.setText("");
            } else {
                Toast.makeText(requireContext(), "Password cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnOpenSharing.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(com.pocketmedia.app.R.id.nav_sharing);
        });

        binding.btnOpenActivityLogs.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(com.pocketmedia.app.R.id.nav_activity_logs);
        });

        binding.btnOpenBackupCenter.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(com.pocketmedia.app.R.id.nav_backup);
        });

        binding.btnClearCache.setOnClickListener(v -> {
            viewModel.clearThumbnailCache();
            Toast.makeText(requireContext(), "Thumbnail cache cleared", Toast.LENGTH_SHORT).show();
        });

        binding.btnAboutPlatform.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("About PocketMedia V2")
                    .setMessage("PocketMedia V2\n" +
                            "Version: 2.0.0 (Build 1)\n" +
                            "Developer: Dilip\n\n" +
                            "Architecture & Platform Specs:\n" +
                            "• Pure Java 17, MVVM + Repository\n" +
                            "• Room Database Schema v5\n" +
                            "• Embedded NanoHTTPD HTTP Server\n" +
                            "• AndroidX Media3 ExoPlayer Engine\n" +
                            "• PBKDF2-HMAC-SHA-256 Admin Security\n" +
                            "• Storage Access Framework (SAF)\n" +
                            "• Multi-Device Responsive Web Dashboard\n\n" +
                            "© 2026 Dilip. All rights reserved.")
                    .setPositiveButton("Close", null)
                    .show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
