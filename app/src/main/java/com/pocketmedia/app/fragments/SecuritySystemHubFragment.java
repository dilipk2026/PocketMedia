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
import com.pocketmedia.app.databinding.FragmentSecuritySystemHubBinding;

public class SecuritySystemHubFragment extends Fragment {

    private FragmentSecuritySystemHubBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSecuritySystemHubBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnOpenSecurity.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_security));
        binding.btnOpenDiagnostics.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_diagnostics));
        binding.btnOpenBackup.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_backup));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
