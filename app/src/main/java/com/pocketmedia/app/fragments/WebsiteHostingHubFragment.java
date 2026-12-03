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
import com.pocketmedia.app.databinding.FragmentWebsiteHostingHubBinding;
import com.pocketmedia.app.server.WebsiteServerManager;

public class WebsiteHostingHubFragment extends Fragment {

    private FragmentWebsiteHostingHubBinding binding;
    private WebsiteServerManager websiteServerManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebsiteHostingHubBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        websiteServerManager = WebsiteServerManager.getInstance(requireContext());

        websiteServerManager.getIsRunning().observe(getViewLifecycleOwner(), isRunning -> {
            boolean active = Boolean.TRUE.equals(isRunning);
            binding.tvWebStatus.setText(active ? "Website Server Active (Port 8081)" : "Website Server Stopped (Port 8081)");
            binding.btnToggleWeb.setText(active ? "Stop Web Server" : "Start Web Server");
            binding.viewWebStatusDot.setBackgroundResource(active ? R.drawable.bg_status_active : R.drawable.bg_status_stopped);
        });

        websiteServerManager.getServerUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                binding.tvWebUrl.setText(url);
            } else {
                binding.tvWebUrl.setText("http://127.0.0.1:8081");
            }
        });

        binding.btnToggleWeb.setOnClickListener(v -> {
            boolean active = Boolean.TRUE.equals(websiteServerManager.getIsRunning().getValue());
            if (active) {
                websiteServerManager.stopServer();
            } else {
                websiteServerManager.startServer();
            }
        });

        binding.btnPreview.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_website_preview));
        binding.btnHostingDashboard.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_website_hosting));
        binding.btnWebsiteStudio.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_website_studio));
        binding.btnCodeEditor.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_website_hosting));
        binding.btnWebsiteSettings.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_settings));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
