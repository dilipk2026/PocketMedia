package com.pocketmedia.app.fragments;

import android.net.Uri;
import android.os.Bundle;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.database.FolderEntity;
import com.pocketmedia.app.databinding.FragmentStorageBinding;
import com.pocketmedia.app.databinding.ItemFolderBinding;
import com.pocketmedia.app.storage.FolderManager;
import com.pocketmedia.app.viewmodel.StorageViewModel;

import java.util.ArrayList;
import java.util.List;

public class StorageFragment extends Fragment {

    private FragmentStorageBinding binding;
    private StorageViewModel viewModel;
    private FolderAdapter adapter;

    private final ActivityResultLauncher<Uri> folderPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(),
            uri -> {
                if (uri != null) {
                    viewModel.addFolder(uri, "INTERNAL", new FolderManager.OnFolderOperationListener() {
                        @Override
                        public void onSuccess(FolderEntity folder) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(requireContext(), "Folder added and scan started", Toast.LENGTH_SHORT).show()
                                );
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(requireContext(), "Error: " + message, Toast.LENGTH_SHORT).show()
                                );
                            }
                        }
                    });
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStorageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(StorageViewModel.class);

        adapter = new FolderAdapter();
        binding.rvFolders.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFolders.setAdapter(adapter);

        viewModel.getAllFolders().observe(getViewLifecycleOwner(), folders -> adapter.setFolders(folders));

        binding.btnAddFolder.setOnClickListener(v -> folderPickerLauncher.launch(null));

        binding.btnRescanAll.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Rescanning all folders...", Toast.LENGTH_SHORT).show();
            viewModel.rescanAllFolders(count -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), "Scan complete. Indexed " + count + " items.", Toast.LENGTH_SHORT).show()
                    );
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class FolderAdapter extends RecyclerView.Adapter<FolderAdapter.ViewHolder> {
        private List<FolderEntity> folders = new ArrayList<>();

        public void setFolders(List<FolderEntity> folders) {
            this.folders = folders != null ? folders : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemFolderBinding itemBinding = ItemFolderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            FolderEntity folder = folders.get(position);
            holder.binding.tvFolderName.setText(folder.displayName);
            holder.binding.tvFolderSub.setText(folder.fileCount + " files shared");
            holder.binding.switchEnable.setChecked(folder.isEnabled);

            holder.binding.switchEnable.setOnClickListener(v -> viewModel.toggleFolderEnabled(folder));
            holder.binding.btnDeleteFolder.setOnClickListener(v -> viewModel.removeFolder(folder));
        }

        @Override
        public int getItemCount() {
            return folders.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemFolderBinding binding;
            public ViewHolder(ItemFolderBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
