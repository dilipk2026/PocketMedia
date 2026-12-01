package com.pocketmedia.app.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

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
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.databinding.FragmentMediaBinding;
import com.pocketmedia.app.databinding.ItemMediaBinding;
import com.pocketmedia.app.viewmodel.MediaViewModel;

import java.util.ArrayList;
import java.util.List;

public class MediaFragment extends Fragment {

    private FragmentMediaBinding binding;
    private MediaViewModel viewModel;
    private MediaAdapter adapter;
    private boolean isGridView = true;
    private String currentCategory = "ALL";
    private String currentQuery = "";
    private List<MediaEntity> allMedia = new ArrayList<>();
    private AppDatabase db;
    private long ownerUserId = 1;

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

        binding.btnToggleView.setOnClickListener(v -> {
            isGridView = !isGridView;
            binding.btnToggleView.setText(isGridView ? "Grid View" : "List View");
            setupLayoutManager();
        });

        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(binding.chipPhotos.getId())) {
                currentCategory = "IMAGE";
            } else if (checkedIds.contains(binding.chipVideos.getId())) {
                currentCategory = "VIDEO";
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
                } else if ("FAVORITES".equals(currentCategory)) {
                    matchesCat = favoriteIds.contains(item.id);
                }

                boolean matchesQuery = currentQuery.isEmpty() || item.displayName.toLowerCase().contains(currentQuery);

                if (matchesCat && matchesQuery) {
                    filtered.add(item);
                }
            }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    adapter.setMediaList(filtered);
                    if (binding != null) {
                        binding.tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
                    }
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

            Glide.with(requireContext())
                    .load(Uri.parse(item.documentUri))
                    .centerCrop()
                    .into(holder.binding.ivThumbnail);

            holder.itemView.setOnClickListener(v -> {
                if ("VIDEO".equals(item.mediaType)) {
                    Intent intent = new Intent(requireContext(), VideoPlayerActivity.class);
                    intent.putExtra(VideoPlayerActivity.EXTRA_MEDIA_ID, item.id);
                    startActivity(intent);
                } else {
                    Intent intent = new Intent(requireContext(), PhotoViewerActivity.class);
                    intent.putExtra(PhotoViewerActivity.EXTRA_MEDIA_ID, item.id);
                    startActivity(intent);
                }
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
