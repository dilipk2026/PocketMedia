package com.pocketmedia.app.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.pocketmedia.app.R;
import com.pocketmedia.app.audit.ActivityLogManager;
import com.pocketmedia.app.databinding.FragmentServerSharingBinding;
import com.pocketmedia.app.media.QrCodeGenerator;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.ServerConfig;
import com.pocketmedia.app.server.ServerManager;

import java.io.File;
import java.io.FileOutputStream;

public class ServerSharingFragment extends Fragment {

    private FragmentServerSharingBinding binding;
    private String activeUrl = "http://127.0.0.1:8080";
    private Bitmap currentQrBitmap;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentServerSharingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ServerManager.getInstance(requireContext()).getIsRunning().observe(getViewLifecycleOwner(), isRunning -> {
            boolean active = Boolean.TRUE.equals(isRunning);
            binding.tvServerStatusText.setText(active ? "Server Running" : "Server Stopped");
            binding.viewStatusDot.setBackgroundResource(active ? R.drawable.bg_status_active : R.drawable.bg_status_stopped);
            updateAddress();
        });

        binding.btnRefreshAddress.setOnClickListener(v -> {
            updateAddress();
            ActivityLogManager.logEvent(requireContext(), "URL_REFRESHED", 0, "Host Phone", LocalAddressManager.getLocalIpAddress(requireContext()), "SHARING", "SUCCESS", "Refreshed server address: " + activeUrl);
            Toast.makeText(requireContext(), "Address refreshed", Toast.LENGTH_SHORT).show();
        });

        binding.btnCopyLink.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("PocketMedia Server Link", activeUrl);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                ActivityLogManager.logEvent(requireContext(), "LINK_COPIED", 0, "Host Phone", LocalAddressManager.getLocalIpAddress(requireContext()), "SHARING", "SUCCESS", "Copied URL: " + activeUrl);
                Toast.makeText(requireContext(), "Link copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnShareLink.setOnClickListener(v -> {
            Boolean running = ServerManager.getInstance(requireContext()).getIsRunning().getValue();
            if (!Boolean.TRUE.equals(running)) {
                ActivityLogManager.logEvent(requireContext(), "SHARE_STOPPED_SERVER_WARN", 0, "Host Phone", "127.0.0.1", "SHARING", "DENIED", "Attempted link share while server was stopped");
                Toast.makeText(requireContext(), "Warning: Server is currently stopped", Toast.LENGTH_SHORT).show();
            }

            String shareMessage = "PocketMedia — Personal Media Server\n\nOpen this link on a device connected to the same Wi-Fi network:\n\n" + activeUrl + "\n\nSign in using your authorized PocketMedia account to access shared media.";

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, "PocketMedia Server Link");
            intent.putExtra(Intent.EXTRA_TEXT, shareMessage);
            startActivity(Intent.createChooser(intent, "Share PocketMedia Server Link"));

            ActivityLogManager.logEvent(requireContext(), "LINK_SHARED", 0, "Host Phone", LocalAddressManager.getLocalIpAddress(requireContext()), "SHARING", "SUCCESS", "Shared link via Sharesheet: " + activeUrl);
        });

        binding.btnSaveQr.setOnClickListener(v -> saveQrImageToStorage());
        binding.btnShareQr.setOnClickListener(v -> shareQrImage());

        updateAddress();
    }

    private void updateAddress() {
        String ip = LocalAddressManager.getLocalIpAddress(requireContext());
        int port = ServerConfig.getPort(requireContext());
        activeUrl = "http://" + ip + ":" + port;
        binding.tvActiveUrl.setText(activeUrl);

        currentQrBitmap = QrCodeGenerator.generateQrCode(activeUrl, 512, 512);
        binding.ivQrCode.setImageBitmap(currentQrBitmap);

        ActivityLogManager.logEvent(requireContext(), "QR_GENERATED", 0, "Host Phone", ip, "SHARING", "SUCCESS", "Generated QR for " + activeUrl);
    }

    private void saveQrImageToStorage() {
        if (currentQrBitmap == null) return;
        try {
            File picturesDir = new File(requireContext().getExternalFilesDir(null), "Pictures");
            if (!picturesDir.exists()) picturesDir.mkdirs();

            File file = new File(picturesDir, "PocketMedia_QR_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                currentQrBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }

            ActivityLogManager.logEvent(requireContext(), "QR_SAVED", 0, "Host Phone", LocalAddressManager.getLocalIpAddress(requireContext()), "SHARING", "SUCCESS", "Saved QR image to " + file.getName());
            Toast.makeText(requireContext(), "QR Code saved to " + file.getName(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Failed to save QR image", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareQrImage() {
        if (currentQrBitmap == null) return;
        try {
            File cacheDir = new File(requireContext().getCacheDir(), "shared");
            if (!cacheDir.exists()) cacheDir.mkdirs();

            File file = new File(cacheDir, "pocketmedia_qr_share.png");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                currentQrBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }

            Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_TEXT, "Scan QR to access PocketMedia Server: " + activeUrl);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Share QR Code Image"));

            ActivityLogManager.logEvent(requireContext(), "QR_SHARED", 0, "Host Phone", LocalAddressManager.getLocalIpAddress(requireContext()), "SHARING", "SUCCESS", "Shared QR Code image via Sharesheet");
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Failed to share QR image", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
