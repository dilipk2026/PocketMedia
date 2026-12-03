package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.PlaylistEntity;
import com.pocketmedia.app.databinding.FragmentPlaylistsBinding;
import com.pocketmedia.app.databinding.ItemPlaylistBinding;
import com.pocketmedia.app.media.PlaylistManager;

import java.util.ArrayList;
import java.util.List;

public class PlaylistsFragment extends Fragment {

    private FragmentPlaylistsBinding binding;
    private AppDatabase db;
    private PlaylistAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaylistsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnCreatePlaylist.setOnClickListener(v -> showCreatePlaylistDialog());

        adapter = new PlaylistAdapter();
        binding.rvPlaylists.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlaylists.setAdapter(adapter);

        db.playlistDao().getAllPlaylistsLiveData().observe(getViewLifecycleOwner(), playlists -> {
            List<PlaylistEntity> list = playlists != null ? playlists : new ArrayList<>();
            adapter.setPlaylists(list);
            binding.tvEmptyPlaylists.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void showCreatePlaylistDialog() {
        final EditText input = new EditText(requireContext());
        input.setHint("Playlist Name (e.g. Summer Vacation)");

        new AlertDialog.Builder(requireContext())
                .setTitle("Create Smart Playlist")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            PlaylistManager.createPlaylist(requireContext(), name, "Custom Collection", new ArrayList<>());
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(requireContext(), "Playlist '" + name + "' created!", Toast.LENGTH_SHORT).show()
                                );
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

    private class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.ViewHolder> {
        private List<PlaylistEntity> playlists = new ArrayList<>();

        public void setPlaylists(List<PlaylistEntity> playlists) {
            this.playlists = playlists != null ? playlists : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemPlaylistBinding itemBinding = ItemPlaylistBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PlaylistEntity item = playlists.get(position);
            holder.binding.tvPlaylistName.setText(item.name);
            List<Long> mediaIds = PlaylistManager.getMediaIdsFromPlaylist(item);
            holder.binding.tvPlaylistMeta.setText(mediaIds.size() + " items");

            holder.binding.btnDeletePlaylist.setOnClickListener(v -> {
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    db.playlistDao().deleteById(item.id);
                });
            });
        }

        @Override
        public int getItemCount() {
            return playlists.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemPlaylistBinding binding;
            public ViewHolder(ItemPlaylistBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
