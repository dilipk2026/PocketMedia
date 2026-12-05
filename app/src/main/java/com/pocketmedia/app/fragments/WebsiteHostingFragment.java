package com.pocketmedia.app.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.R;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.WebsiteEntity;
import com.pocketmedia.app.databinding.FragmentWebsiteHostingBinding;
import com.pocketmedia.app.databinding.ItemHostedWebsiteBinding;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.WebsiteServerConfig;
import com.pocketmedia.app.storage.UriAccessManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WebsiteHostingFragment extends Fragment {

    private FragmentWebsiteHostingBinding binding;
    private AppDatabase db;
    private WebsiteAdapter adapter;

    private final ActivityResultLauncher<Uri> websiteFolderPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(),
            uri -> {
                if (uri != null) {
                    promptWebsiteImportDetails(uri);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebsiteHostingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        adapter = new WebsiteAdapter();
        binding.rvHostedWebsites.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHostedWebsites.setAdapter(adapter);

        binding.btnImportWebsite.setOnClickListener(v -> websiteFolderPicker.launch(null));

        db.websiteDao().getAllWebsitesLiveData().observe(getViewLifecycleOwner(), websites -> {
            List<WebsiteEntity> list = websites != null ? websites : new ArrayList<>();
            adapter.setWebsites(list);

            binding.tvEmptyWebsites.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            int activeCount = 0;
            for (WebsiteEntity w : list) {
                if (w.isEnabled) activeCount++;
            }
            binding.tvHostingSummary.setText("Hosting " + list.size() + " website(s) (" + activeCount + " active) on local network");
        });
    }

    private void promptWebsiteImportDetails(Uri treeUri) {
        UriAccessManager.takePersistablePermission(requireContext(), treeUri);
        DocumentFile doc = DocumentFile.fromTreeUri(requireContext(), treeUri);
        String defaultName = doc != null && doc.getName() != null ? doc.getName() : "Local Website";
        String defaultSlug = defaultName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-");

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.fragment_website_studio, null, false);
        final EditText etName = new EditText(requireContext());
        etName.setHint("Website Name (e.g. Portfolio)");
        etName.setText(defaultName);

        new AlertDialog.Builder(requireContext())
                .setTitle("Host New Website")
                .setMessage("Enter display name and slug for website in " + defaultName)
                .setView(etName)
                .setPositiveButton("Host Site", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) name = defaultName;
                    String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-");

                    final String finalName = name;
                    final String finalSlug = slug;
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        long now = System.currentTimeMillis();
                        WebsiteEntity website = new WebsiteEntity(
                                finalName,
                                finalSlug,
                                "Imported SAF Website Folder",
                                treeUri.toString(),
                                null,
                                "index.html",
                                true,
                                true, // Default to public LAN access
                                false,
                                now,
                                now,
                                now
                        );
                        db.websiteDao().insert(website);
                        if (getActivity() != null && isAdded()) {
                            getActivity().runOnUiThread(() -> {
                                if (getContext() != null) {
                                    Toast.makeText(getContext(), "Website '" + finalName + "' hosted successfully!", Toast.LENGTH_SHORT).show();
                                }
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

    private class WebsiteAdapter extends RecyclerView.Adapter<WebsiteAdapter.ViewHolder> {
        private List<WebsiteEntity> websites = new ArrayList<>();

        public void setWebsites(List<WebsiteEntity> websites) {
            this.websites = websites != null ? websites : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemHostedWebsiteBinding itemBinding = ItemHostedWebsiteBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            WebsiteEntity site = websites.get(position);
            holder.binding.tvSiteName.setText(site.name);
            holder.binding.tvSiteDescription.setText(site.description != null ? site.description : "No description");

            String ip = LocalAddressManager.getLocalIpAddress(requireContext());
            int port = com.pocketmedia.app.server.WebsiteServerConfig.getPort(requireContext());
            String siteUrl = "http://" + ip + ":" + port + "/sites/" + site.slug + "/";
            holder.binding.tvSiteUrl.setText(siteUrl);

            boolean isEnabled = site.isEnabled;
            holder.binding.tvStatusBadge.setText(isEnabled ? "ACTIVE" : "DISABLED");
            holder.binding.tvStatusBadge.setBackgroundResource(isEnabled ? R.drawable.bg_status_active : R.drawable.bg_status_stopped);

            holder.binding.btnCopyUrl.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Hosted Website Link", siteUrl);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(requireContext(), "Link copied to clipboard", Toast.LENGTH_SHORT).show();
                }
            });

            holder.binding.btnPreviewSite.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putString("url", siteUrl);
                Navigation.findNavController(v).navigate(R.id.nav_website_preview, args);
            });

            holder.binding.btnManageSite.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong("site_id", site.id);
                Navigation.findNavController(v).navigate(R.id.nav_website_manager, args);
            });
        }

        @Override
        public int getItemCount() {
            return websites.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemHostedWebsiteBinding binding;
            public ViewHolder(ItemHostedWebsiteBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
