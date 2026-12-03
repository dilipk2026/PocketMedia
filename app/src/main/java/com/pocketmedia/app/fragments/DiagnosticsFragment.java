package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.databinding.FragmentDiagnosticsBinding;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.MediaServerManager;
import com.pocketmedia.app.server.WebsiteServerManager;

public class DiagnosticsFragment extends Fragment {

    private FragmentDiagnosticsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDiagnosticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnRunDiagnostics.setOnClickListener(v -> {
            runDiagnostics();
            Toast.makeText(requireContext(), "Diagnostics test complete", Toast.LENGTH_SHORT).show();
        });

        runDiagnostics();
    }

    private void runDiagnostics() {
        boolean mediaActive = Boolean.TRUE.equals(MediaServerManager.getInstance(requireContext()).getIsRunning().getValue());
        binding.tvDiagMediaServer.setText(mediaActive ? "✅ Media Server (8080): Active" : "⚠️ Media Server (8080): Stopped");

        boolean webActive = Boolean.TRUE.equals(WebsiteServerManager.getInstance(requireContext()).getIsRunning().getValue());
        binding.tvDiagWebsiteServer.setText(webActive ? "✅ Website Hosting Server (8081): Active" : "⚠️ Website Hosting Server (8081): Stopped");

        String ip = LocalAddressManager.getLocalIpAddress(requireContext());
        boolean hasLan = LocalAddressManager.hasUsableLanAddress(requireContext());
        binding.tvDiagNetwork.setText(hasLan ? "✅ LAN Interface: " + ip : "⚠️ Network: " + ip + " (Localhost Only)");

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                int userCount = AppDatabase.getInstance(requireContext()).userDao().getAllUsersSync().size();
                int folderCount = AppDatabase.getInstance(requireContext()).folderDao().getAllFoldersSync().size();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (binding == null) return;
                        binding.tvDiagDatabase.setText("✅ Room DB v6: Connected (" + userCount + " users)");
                        binding.tvDiagSaf.setText("✅ SAF Storage Grants: " + folderCount + " folders registered");
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (binding == null) return;
                        binding.tvDiagDatabase.setText("❌ Room DB: Error (" + e.getMessage() + ")");
                    });
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
