package com.pocketmedia.app.fragments;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.databinding.FragmentMediaBinding;
import com.pocketmedia.app.databinding.ItemMediaBinding;
import com.pocketmedia.app.viewmodel.MediaViewModel;

import java.util.ArrayList;
import java.util.List;

public class MediaFragment extends Fragment {

    private FragmentMediaBinding binding;
    private MediaViewModel viewModel;
    private MediaAdapter adapter;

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

        adapter = new MediaAdapter();
        int screenWidthDp = getResources().getConfiguration().screenWidthDp;
        int spanCount = Math.max(2, screenWidthDp / 120);
        binding.rvMedia.setLayoutManager(new GridLayoutManager(requireContext(), spanCount));
        binding.rvMedia.setAdapter(adapter);

        viewModel.getAllMedia().observe(getViewLifecycleOwner(), media -> adapter.setMediaList(media));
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
