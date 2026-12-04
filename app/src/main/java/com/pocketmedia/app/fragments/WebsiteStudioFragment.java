package com.pocketmedia.app.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.pocketmedia.app.audit.ActivityLogManager;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.CustomAlbumEntity;
import com.pocketmedia.app.database.WebsiteConfigEntity;
import com.pocketmedia.app.databinding.FragmentWebsiteStudioBinding;

import java.util.List;

public class WebsiteStudioFragment extends Fragment {

    private FragmentWebsiteStudioBinding binding;
    private AppDatabase db;

    private final String[] themePresets = new String[]{
            "Modern Dark", "PocketMedia Classic", "Minimal Light", "Glass Style", "Premium Gallery", "Midnight", "Ocean"
    };

    private final String[] galleryLayouts = new String[]{
            "Standard Grid (grid)", "Compact Grid (compact)", "List View (list)", "Masonry (masonry)"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebsiteStudioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        ArrayAdapter<String> themeAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, themePresets);
        themeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spThemePreset.setAdapter(themeAdapter);

        ArrayAdapter<String> layoutAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, galleryLayouts);
        layoutAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spGalleryLayout.setAdapter(layoutAdapter);

        loadCurrentPublishedConfig();

        binding.btnPreviewWebsite.setOnClickListener(v -> {
            androidx.navigation.Navigation.findNavController(v).navigate(com.pocketmedia.app.R.id.nav_website_preview);
        });

        binding.btnPublishWebsite.setOnClickListener(v -> publishWebsiteConfig());
        binding.btnRollbackWebsite.setOnClickListener(v -> rollbackWebsiteConfig());
        binding.btnCreateAlbum.setOnClickListener(v -> showCreateAlbumDialog());
    }

    private void loadCurrentPublishedConfig() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            WebsiteConfigEntity config = db.websiteConfigDao().getPublishedConfigSync();
            if (config != null && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;
                    binding.etStudioTitle.setText(config.websiteTitle);
                    if (config.welcomeMessage != null) binding.etStudioWelcome.setText(config.welcomeMessage);
                    if (config.announcementBanner != null) binding.etStudioAnnouncement.setText(config.announcementBanner);

                    if (config.themePreset != null) {
                        for (int i = 0; i < themePresets.length; i++) {
                            if (themePresets[i].equalsIgnoreCase(config.themePreset)) {
                                binding.spThemePreset.setSelection(i);
                                break;
                            }
                        }
                    }
                });
            }
        });
    }

    private void publishWebsiteConfig() {
        String title = binding.etStudioTitle.getText() != null ? binding.etStudioTitle.getText().toString().trim() : "PocketMedia Cloud";
        String welcome = binding.etStudioWelcome.getText() != null ? binding.etStudioWelcome.getText().toString().trim() : "Welcome";
        String announcement = binding.etStudioAnnouncement.getText() != null ? binding.etStudioAnnouncement.getText().toString().trim() : "";
        String theme = themePresets[binding.spThemePreset.getSelectedItemPosition()];
        String layoutStr = galleryLayouts[binding.spGalleryLayout.getSelectedItemPosition()];
        String layout = layoutStr.contains("compact") ? "compact" : (layoutStr.contains("list") ? "list" : (layoutStr.contains("masonry") ? "masonry" : "grid"));

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<WebsiteConfigEntity> allVersions = db.websiteConfigDao().getAllVersionsSync(10);
            long nextVersion = (allVersions != null && !allVersions.isEmpty()) ? allVersions.get(0).version + 1 : 1;

            WebsiteConfigEntity newConfig = new WebsiteConfigEntity(
                    nextVersion,
                    true,
                    title,
                    welcome,
                    announcement,
                    "#6366f1",
                    theme,
                    layout,
                    null,
                    null,
                    "Powered by PocketMedia Cloud V2",
                    System.currentTimeMillis()
            );

            db.websiteConfigDao().insertOrUpdate(newConfig);

            Context context = getContext();
            if (context != null) {
                ActivityLogManager.logEvent(context, "WEBSITE_PUBLISHED", 0L, "Host Phone", "127.0.0.1", "WEBSITE_STUDIO", "SUCCESS", "Published website version " + nextVersion + " (" + theme + ")");
            }

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Website v" + nextVersion + " Published Successfully!", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void rollbackWebsiteConfig() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<WebsiteConfigEntity> allVersions = db.websiteConfigDao().getAllVersionsSync(5);
            if (allVersions != null && allVersions.size() > 1) {
                WebsiteConfigEntity previous = allVersions.get(1);
                previous.isPublished = true;
                previous.updatedAt = System.currentTimeMillis();
                db.websiteConfigDao().insertOrUpdate(previous);

                Context context = getContext();
                if (context != null) {
                    ActivityLogManager.logEvent(context, "WEBSITE_ROLLBACK", 0L, "Host Phone", "127.0.0.1", "WEBSITE_STUDIO", "SUCCESS", "Rolled back to website version " + previous.version);
                }

                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Rolled back to Website v" + previous.version, Toast.LENGTH_SHORT).show();
                            loadCurrentPublishedConfig();
                        }
                    });
                }
            } else {
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "No previous version available for rollback", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }

    private void showCreateAlbumDialog() {
        final EditText input = new EditText(requireContext());
        input.setHint("Album Name (e.g. Summer Vacation)");

        new AlertDialog.Builder(requireContext())
                .setTitle("Create Smart Album")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String albumName = input.getText().toString().trim();
                    if (!albumName.isEmpty()) {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            long now = System.currentTimeMillis();
                            CustomAlbumEntity album = new CustomAlbumEntity(albumName, "Smart Album", 0, now, now);
                            db.customAlbumDao().insertAlbum(album);
                            if (getActivity() != null && isAdded()) {
                                getActivity().runOnUiThread(() -> {
                                    if (getContext() != null) {
                                        Toast.makeText(getContext(), "Smart Album '" + albumName + "' Created!", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
