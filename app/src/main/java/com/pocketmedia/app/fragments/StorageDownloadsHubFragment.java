package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.R;
import com.pocketmedia.app.databinding.FragmentStorageDownloadsHubBinding;

public class StorageDownloadsHubFragment extends Fragment {

    private FragmentStorageDownloadsHubBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStorageDownloadsHubBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnOpenStorageAnalyzer.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_storage_analyzer));
        binding.btnOpenDownloads.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_downloads));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
