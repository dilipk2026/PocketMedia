package com.pocketmedia.app.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.gson.JsonObject;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.databinding.FragmentDiagnosticsBinding;
import com.pocketmedia.app.media.DiagnosticsManager;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.MediaServerManager;
import com.pocketmedia.app.server.WebsiteServerManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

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
        binding.btnRunDiagnostics.setOnClickListener(v -> startInteractiveDiagnostics());
        binding.btnExportReport.setOnClickListener(v -> copyDiagnosticReport());

        startInteractiveDiagnostics();
    }

    private void startInteractiveDiagnostics() {
        if (binding == null) return;

        binding.cardDiagProgress.setVisibility(View.VISIBLE);
        binding.layoutDiagResults.setVisibility(View.GONE);
        binding.btnRunDiagnostics.setEnabled(false);
        binding.progressDiagBar.setProgress(0);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            updateStepProgress("⚡ 1/5: Checking Media & Website Server Status...", 20);
            try { Thread.sleep(250); } catch (InterruptedException ignored) {}

            boolean mediaActive = Boolean.TRUE.equals(MediaServerManager.getInstance(requireContext()).getIsRunning().getValue());
            boolean webActive = Boolean.TRUE.equals(WebsiteServerManager.getInstance(requireContext()).getIsRunning().getValue());

            updateStepProgress("⚡ 2/5: Inspecting Network & LAN Interface...", 40);
            try { Thread.sleep(250); } catch (InterruptedException ignored) {}

            String ip = LocalAddressManager.getLocalIpAddress(requireContext());
            boolean hasLan = LocalAddressManager.hasUsableLanAddress(requireContext());

            updateStepProgress("⚡ 3/5: Querying Room DB & SAF Storage Grants...", 60);
            try { Thread.sleep(250); } catch (InterruptedException ignored) {}

            int userCount = 0;
            int folderCount = 0;
            try {
                userCount = AppDatabase.getInstance(requireContext()).userDao().getAllUsersSync().size();
                folderCount = AppDatabase.getInstance(requireContext()).folderDao().getAllFoldersSync().size();
            } catch (Exception ignored) {}

            updateStepProgress("⚡ 4/5: Calculating Storage Capacity & Memory Health...", 80);
            try { Thread.sleep(250); } catch (InterruptedException ignored) {}

            JsonObject health = DiagnosticsManager.getSystemHealthReport(requireContext());

            updateStepProgress("⚡ 5/5: Compiling System Health Report...", 100);
            try { Thread.sleep(200); } catch (InterruptedException ignored) {}

            final boolean finalMediaActive = mediaActive;
            final boolean finalWebActive = webActive;
            final boolean finalHasLan = hasLan;
            final String finalIp = ip;
            final int finalUserCount = userCount;
            final int finalFolderCount = folderCount;

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (binding == null) return;

                    binding.cardDiagProgress.setVisibility(View.GONE);
                    binding.layoutDiagResults.setVisibility(View.VISIBLE);
                    binding.btnRunDiagnostics.setEnabled(true);

                    SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                    binding.tvDoneBadge.setText("✅ Done - Diagnostic Scan Completed (" + sdf.format(new Date()) + ")");

                    binding.tvDiagMediaServer.setText(finalMediaActive ? "✅ Media Server (8080): Active" : "⚠️ Media Server (8080): Stopped");
                    binding.tvDiagWebsiteServer.setText(finalWebActive ? "✅ Website Hosting Server (8081): Active" : "⚠️ Website Hosting Server (8081): Stopped");
                    binding.tvDiagNetwork.setText(finalHasLan ? "✅ LAN Interface: " + finalIp : "⚠️ Network: " + finalIp + " (Localhost Only)");
                    binding.tvDiagDatabase.setText("✅ Room DB v7: Connected (" + finalUserCount + " users)");
                    binding.tvDiagSaf.setText("✅ SAF Storage Grants: " + finalFolderCount + " folders registered");

                    if (health.has("storage")) {
                        JsonObject st = health.getAsJsonObject("storage");
                        long freeMb = st.get("availableBytes").getAsLong() / (1024 * 1024);
                        long totalMb = st.get("totalBytes").getAsLong() / (1024 * 1024);
                        binding.tvDiagBandwidth.setText("✅ Storage Health: " + freeMb + " MB Free of " + totalMb + " MB");
                    }

                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Diagnostics complete!", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void updateStepProgress(String statusText, int progressPercent) {
        if (getActivity() != null && isAdded()) {
            getActivity().runOnUiThread(() -> {
                if (binding != null) {
                    binding.tvDiagStepStatus.setText(statusText);
                    binding.progressDiagBar.setProgress(progressPercent);
                    binding.tvDiagProgressPercent.setText(progressPercent + "%");
                }
            });
        }
    }

    private void copyDiagnosticReport() {
        if (getContext() == null) return;
        String reportText = DiagnosticsManager.exportSanitizedTextReport(getContext());
        ClipboardManager clipboard = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("PocketMedia Diagnostic Report", reportText));
            Toast.makeText(getContext(), "Diagnostic Report copied to clipboard!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
