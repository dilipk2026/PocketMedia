package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.WebsiteEntity;
import com.pocketmedia.app.databinding.FragmentWebsiteManagerBinding;

import java.util.Locale;

public class WebsiteManagerFragment extends Fragment {

    private FragmentWebsiteManagerBinding binding;
    private AppDatabase db;
    private long siteId = 0;
    private WebsiteEntity currentSite;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebsiteManagerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        if (getArguments() != null) {
            siteId = getArguments().getLong("site_id", 0);
        }

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        loadWebsiteDetails();

        binding.btnSaveSite.setOnClickListener(v -> saveWebsiteChanges());
        binding.btnDeleteSite.setOnClickListener(v -> confirmDeleteWebsite());
    }

    private void loadWebsiteDetails() {
        if (siteId <= 0) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentSite = db.websiteDao().getByIdSync(siteId);
            if (currentSite != null && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;
                    binding.etSiteName.setText(currentSite.name);
                    binding.etSiteSlug.setText(currentSite.slug);
                    binding.etSiteDescription.setText(currentSite.description);
                    binding.etIndexFile.setText(currentSite.indexFile);
                    binding.switchEnabled.setChecked(currentSite.isEnabled);
                    binding.switchPublic.setChecked(currentSite.isPublic);
                    binding.switchSpa.setChecked(currentSite.spaFallback);
                });
            }
        });
    }

    private void saveWebsiteChanges() {
        if (currentSite == null) return;
        String name = binding.etSiteName.getText() != null ? binding.etSiteName.getText().toString().trim() : "Website";
        String slug = binding.etSiteSlug.getText() != null ? binding.etSiteSlug.getText().toString().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-") : "site";
        String desc = binding.etSiteDescription.getText() != null ? binding.etSiteDescription.getText().toString().trim() : "";
        String index = binding.etIndexFile.getText() != null ? binding.etIndexFile.getText().toString().trim() : "index.html";

        if (slug.isEmpty()) slug = "site-" + System.currentTimeMillis();

        currentSite.name = name;
        currentSite.slug = slug;
        currentSite.description = desc;
        currentSite.indexFile = index.isEmpty() ? "index.html" : index;
        currentSite.isEnabled = binding.switchEnabled.isChecked();
        currentSite.isPublic = binding.switchPublic.isChecked();
        currentSite.spaFallback = binding.switchSpa.isChecked();
        currentSite.updatedAt = System.currentTimeMillis();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            db.websiteDao().update(currentSite);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Website settings saved", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).navigateUp();
                });
            }
        });
    }

    private void confirmDeleteWebsite() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Website Registration")
                .setMessage("Are you sure you want to remove this website registration? (Original files on your device will NOT be deleted).")
                .setPositiveButton("Delete", (dialog, which) -> {
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        db.websiteDao().deleteById(siteId);
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(requireContext(), "Website registration deleted", Toast.LENGTH_SHORT).show();
                                Navigation.findNavController(requireView()).navigateUp();
                            });
                        }
                    });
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
