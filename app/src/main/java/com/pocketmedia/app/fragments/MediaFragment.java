package com.pocketmedia.app.fragments;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.pocketmedia.app.activities.PhotoViewerActivity;
import com.pocketmedia.app.activities.VideoPlayerActivity;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.databinding.FragmentMediaBinding;
import com.pocketmedia.app.databinding.ItemMediaBinding;
import com.pocketmedia.app.media.DownloadManagerEngine;
import com.pocketmedia.app.media.ShareMediaDialogHelper;
import com.pocketmedia.app.storage.FolderManager;
import com.pocketmedia.app.viewmodel.MediaViewModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MediaFragment extends Fragment {

    private FragmentMediaBinding binding;
    private MediaViewModel viewModel;
    private MediaAdapter adapter;
    private boolean isGridView = true;
    private boolean isSelectionMode = false;
    private String currentCategory = "ALL";
    private String currentQuery = "";
    private List<MediaEntity> allMedia = new ArrayList<>();
    private List<MediaEntity> currentFilteredMedia = new ArrayList<>();
    private final Set<Long> selectedMediaIds = new HashSet<>();
    private AppDatabase db;
    private long ownerUserId = 1;

    private final ActivityResultLauncher<Uri> folderPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(),
            uri -> {
                if (uri != null && getContext() != null) {
                    FolderManager.addSharedFolder(getContext(), uri, "INTERNAL", new FolderManager.OnFolderOperationListener() {
                        @Override
                        public void onSuccess(FolderEntity folder) {
                            if (getActivity() != null && isAdded()) {
                                getActivity().runOnUiThread(() -> {
                                    if (getContext() != null) {
                                        Toast.makeText(getContext(), "Folder '" + folder.displayName + "' added & scan started", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (getActivity() != null && isAdded()) {
                                getActivity().runOnUiThread(() -> {
                                    if (getContext() != null) {
                                        Toast.makeText(getContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        }
                    });
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMediaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MediaViewModel.class);
        db = AppDatabase.getInstance(requireContext());

        AppDatabase.databaseWriteExecutor.execute(() -> {
            UserEntity owner = db.userDao().getOwner();
            if (owner != null) ownerUserId = owner.id;
        });

        adapter = new MediaAdapter();
        setupLayoutManager();
        binding.rvMedia.setAdapter(adapter);

        binding.btnAddFolder.setOnClickListener(v -> folderPickerLauncher.launch(null));

        binding.btnToggleView.setOnClickListener(v -> {
            isGridView = !isGridView;
            binding.btnToggleView.setText(isGridView ? "Grid View" : "List View");
            setupLayoutManager();
        });

        binding.btnSelectMode.setOnClickListener(v -> {
            toggleSelectionMode(!isSelectionMode);
        });

        binding.btnSelectAll.setOnClickListener(v -> {
            for (MediaEntity m : currentFilteredMedia) {
                selectedMediaIds.add(m.id);
            }
            updateSelectionUI();
            adapter.notifyDataSetChanged();
        });

        binding.btnClearSelection.setOnClickListener(v -> {
            toggleSelectionMode(false);
        });

        binding.btnShareQr.setOnClickListener(v -> {
            if (selectedMediaIds.isEmpty()) {
                Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                return;
            }
            for (MediaEntity m : currentFilteredMedia) {
                if (selectedMediaIds.contains(m.id)) {
                    ShareMediaDialogHelper.showShareDialog(requireContext(), m);
                    break;
                }
            }
            toggleSelectionMode(false);
        });

        binding.btnDownloadZip.setOnClickListener(v -> {
            if (selectedMediaIds.isEmpty()) {
                Toast.makeText(requireContext(), "No items selected", Toast.LENGTH_SHORT).show();
                return;
            }
            int enqueuedCount = 0;
            for (MediaEntity m : currentFilteredMedia) {
                if (selectedMediaIds.contains(m.id)) {
                    DownloadManagerEngine.getInstance(requireContext()).enqueueDownload(ownerUserId, m, "LOCAL");
                    enqueuedCount++;
                }
            }
            Toast.makeText(requireContext(), "Enqueued " + enqueuedCount + " items for download", Toast.LENGTH_SHORT).show();
            toggleSelectionMode(false);
        });

        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(binding.chipPhotos.getId())) {
                currentCategory = "IMAGE";
            } else if (checkedIds.contains(binding.chipVideos.getId())) {
                currentCategory = "VIDEO";
            } else if (checkedIds.contains(binding.chipAudio.getId())) {
                currentCategory = "AUDIO";
            } else if (checkedIds.contains(binding.chipFavorites.getId())) {
                currentCategory = "FAVORITES";
            } else {
                currentCategory = "ALL";
            }
            filterMedia();
        });

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().toLowerCase().trim() : "";
                filterMedia();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        viewModel.getAllMedia().observe(getViewLifecycleOwner(), media -> {
            this.allMedia = media != null ? media : new ArrayList<>();
            filterMedia();
        });
    }

    private void toggleSelectionMode(boolean enable) {
        this.isSelectionMode = enable;
        if (!enable) {
            selectedMediaIds.clear();
        }
        binding.layoutSelectionBar.setVisibility(enable ? View.VISIBLE : View.GONE);
        binding.btnSelectMode.setText(enable ? "Cancel" : "Select");
        updateSelectionUI();
        adapter.notifyDataSetChanged();
    }

    private void updateSelectionUI() {
        binding.tvSelectedCount.setText(selectedMediaIds.size() + " items selected");
    }

    private void setupLayoutManager() {
        if (isGridView) {
            int screenWidthDp = getResources().getConfiguration().screenWidthDp;
            int spanCount = Math.max(2, screenWidthDp / 120);
            binding.rvMedia.setLayoutManager(new GridLayoutManager(requireContext(), spanCount));
        } else {
            binding.rvMedia.setLayoutManager(new LinearLayoutManager(requireContext()));
        }
    }

    private void filterMedia() {
        if (allMedia == null) return;

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<MediaEntity> filtered = new ArrayList<>();

            List<Long> favoriteIds = new ArrayList<>();
            if ("FAVORITES".equals(currentCategory)) {
                favoriteIds = db.favoriteDao().getFavoriteMediaIdsSync(ownerUserId);
            }

            for (MediaEntity item : allMedia) {
                boolean matchesCat = true;
                if ("IMAGE".equals(currentCategory)) {
                    matchesCat = "IMAGE".equals(item.mediaType);
                } else if ("VIDEO".equals(currentCategory)) {
                    matchesCat = "VIDEO".equals(item.mediaType);
                } else if ("AUDIO".equals(currentCategory)) {
                    matchesCat = "AUDIO".equals(item.mediaType);
                } else if ("FAVORITES".equals(currentCategory)) {
                    matchesCat = favoriteIds.contains(item.id);
                }

                boolean matchesQuery = currentQuery.isEmpty() || item.displayName.toLowerCase().contains(currentQuery);

                if (matchesCat && matchesQuery) {
                    filtered.add(item);
                }
            }

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (!isAdded() || binding == null) return;
                    this.currentFilteredMedia = filtered;
                    adapter.setMediaList(filtered);
                    binding.tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.ViewHolder> {
        private List<MediaEntity> mediaList = new ArrayList<>();

        public void setMediaList(List<MediaEntity> mediaList) {
            this.mediaList = mediaList != null ? mediaList : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemMediaBinding itemBinding = ItemMediaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            MediaEntity item = mediaList.get(position);
            holder.binding.tvMediaTitle.setText(item.displayName);

            Context context = holder.itemView.getContext();
            if (context != null) {
                Glide.with(context)
                        .load(Uri.parse(item.documentUri))
                        .centerCrop()
                        .into(holder.binding.ivThumbnail);
            }

            boolean isSelected = selectedMediaIds.contains(item.id);
            holder.binding.cbSelect.setVisibility(isSelectionMode ? View.VISIBLE : View.GONE);
            holder.binding.cbSelect.setChecked(isSelected);

            holder.itemView.setOnClickListener(v -> {
                if (isSelectionMode) {
                    if (isSelected) {
                        selectedMediaIds.remove(item.id);
                    } else {
                        selectedMediaIds.add(item.id);
                    }
                    updateSelectionUI();
                    notifyItemChanged(position);
                } else {
                    if ("VIDEO".equals(item.mediaType)) {
                        Intent intent = new Intent(requireContext(), VideoPlayerActivity.class);
                        intent.putExtra(VideoPlayerActivity.EXTRA_MEDIA_ID, item.id);
                        startActivity(intent);
                    } else if ("AUDIO".equals(item.mediaType)) {
                        Intent intent = new Intent(requireContext(), com.pocketmedia.app.activities.AudioPlayerActivity.class);
                        intent.putExtra(com.pocketmedia.app.activities.AudioPlayerActivity.EXTRA_MEDIA_ID, item.id);
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(requireContext(), PhotoViewerActivity.class);
                        intent.putExtra(PhotoViewerActivity.EXTRA_MEDIA_ID, item.id);
                        startActivity(intent);
                    }
                }
            });

            holder.itemView.setOnLongClickListener(v -> {
                if (!isSelectionMode) {
                    toggleSelectionMode(true);
                    selectedMediaIds.add(item.id);
                    updateSelectionUI();
                    notifyDataSetChanged();
                    return true;
                }
                return false;
            });
        }

        @Override
        public int getItemCount() {
            return mediaList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemMediaBinding binding;
            public ViewHolder(ItemMediaBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
