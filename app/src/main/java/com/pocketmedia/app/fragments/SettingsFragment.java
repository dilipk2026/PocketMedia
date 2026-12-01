package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.pocketmedia.app.databinding.FragmentSettingsBinding;
import com.pocketmedia.app.viewmodel.SettingsViewModel;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        binding.etPort.setText(String.valueOf(viewModel.getPort()));

        binding.btnSavePort.setOnClickListener(v -> {
            String portStr = binding.etPort.getText() != null ? binding.etPort.getText().toString() : "";
            try {
                int port = Integer.parseInt(portStr);
                if (port >= 1024 && port <= 65535) {
                    viewModel.setPort(port);
                    Toast.makeText(requireContext(), "Port updated. Server restarting...", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Port must be between 1024 and 65535", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Invalid port number", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnSavePassword.setOnClickListener(v -> {
            String pass = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";
            if (!pass.trim().isEmpty()) {
                viewModel.setPassword(pass.trim());
                Toast.makeText(requireContext(), "Owner password updated", Toast.LENGTH_SHORT).show();
                binding.etPassword.setText("");
            } else {
                Toast.makeText(requireContext(), "Password cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnClearCache.setOnClickListener(v -> {
            viewModel.clearThumbnailCache();
            Toast.makeText(requireContext(), "Thumbnail cache cleared", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
