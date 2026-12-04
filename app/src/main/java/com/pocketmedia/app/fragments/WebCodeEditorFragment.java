package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.WebsiteEntity;
import com.pocketmedia.app.databinding.FragmentWebCodeEditorBinding;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class WebCodeEditorFragment extends Fragment {

    private FragmentWebCodeEditorBinding binding;
    private AppDatabase db;
    private List<WebsiteEntity> sites = new ArrayList<>();
    private WebsiteEntity currentSite;
    private String currentFileName = "index.html";

    private final String[] targetFiles = new String[]{"index.html", "style.css", "app.js"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebCodeEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        ArrayAdapter<String> fileAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, targetFiles);
        fileAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spFiles.setAdapter(fileAdapter);

        binding.spFiles.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFileName = targetFiles[position];
                loadFileContent();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        loadSitesList();

        binding.btnSaveCode.setOnClickListener(v -> saveFileContent());
    }

    private void loadSitesList() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<WebsiteEntity> list = db.websiteDao().getAllWebsitesSync();
            this.sites = list != null ? list : new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (WebsiteEntity w : sites) {
                names.add(w.name + " (" + w.slug + ")");
            }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;
                    if (names.isEmpty()) {
                        names.add("No Hosted Websites");
                    }
                    ArrayAdapter<String> siteAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, names);
                    siteAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    binding.spSites.setAdapter(siteAdapter);

                    binding.spSites.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                            if (!sites.isEmpty() && position < sites.size()) {
                                currentSite = sites.get(position);
                                loadFileContent();
                            }
                        }
                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {}
                    });
                });
            }
        });
    }

    private void loadFileContent() {
        if (currentSite == null || currentSite.managedPath == null) {
            binding.etCodeContent.setText("<!-- No managed file path available for editing -->");
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            File target = new File(currentSite.managedPath, currentFileName);
            String content = "<!-- File not found -->";
            if (target.exists() && target.isFile()) {
                try (FileInputStream fis = new FileInputStream(target)) {
                    byte[] data = new byte[(int) target.length()];
                    fis.read(data);
                    content = new String(data, StandardCharsets.UTF_8);
                } catch (Exception e) {
                    content = "<!-- Error loading file: " + e.getMessage() + " -->";
                }
            }

            final String finalContent = content;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.etCodeContent.setText(finalContent);
                    }
                });
            }
        });
    }

    private void saveFileContent() {
        if (currentSite == null || currentSite.managedPath == null) {
            Toast.makeText(requireContext(), "No target site selected for saving", Toast.LENGTH_SHORT).show();
            return;
        }

        String code = binding.etCodeContent.getText() != null ? binding.etCodeContent.getText().toString() : "";
        AppDatabase.databaseWriteExecutor.execute(() -> {
            File root = new File(currentSite.managedPath);
            if (!root.exists()) root.mkdirs();
            File target = new File(root, currentFileName);

            try (FileOutputStream fos = new FileOutputStream(target)) {
                fos.write(code.getBytes(StandardCharsets.UTF_8));
                fos.flush();
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Saved " + currentFileName + " successfully!", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
