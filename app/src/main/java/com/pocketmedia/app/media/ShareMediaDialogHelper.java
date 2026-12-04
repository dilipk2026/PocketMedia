package com.pocketmedia.app.media;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import com.pocketmedia.app.R;
import com.pocketmedia.app.database.MediaEntity;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.ServerConfig;

import java.io.File;
import java.io.FileOutputStream;

public class ShareMediaDialogHelper {

    public static void showShareDialog(Context context, MediaEntity item) {
        if (context == null || item == null) return;

        String ip = LocalAddressManager.getLocalIpAddress(context);
        int port = ServerConfig.getPort(context);
        String liveUrl = "http://" + ip + ":" + port + "/api/stream?id=" + item.id;

        Bitmap qrBitmap = QrCodeGenerator.generateQrCode(liveUrl, 512, 512);

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_share_media_qr, null, false);
        ImageView ivQr = dialogView.findViewById(R.id.iv_dialog_qr);
        TextView tvUrl = dialogView.findViewById(R.id.tv_dialog_url);
        TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_title);

        if (ivQr != null && qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
        }
        if (tvUrl != null) {
            tvUrl.setText(liveUrl);
        }
        if (tvTitle != null) {
            tvTitle.setText(item.displayName);
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Live Stream Link & QR Code")
                .setView(dialogView)
                .setPositiveButton("Copy Link", (d, w) -> {
                    ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Live Stream Link", liveUrl));
                        Toast.makeText(context, "Live stream link copied!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Share Link", (d, w) -> {
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, item.displayName);
                    shareIntent.putExtra(Intent.EXTRA_TEXT, "Stream '" + item.displayName + "' live on PocketMedia Cloud:\n" + liveUrl);
                    context.startActivity(Intent.createChooser(shareIntent, "Share Live Stream Link"));
                })
                .setNegativeButton("Share QR", (d, w) -> {
                    if (qrBitmap != null) {
                        shareQrBitmap(context, item.displayName, qrBitmap, liveUrl);
                    }
                })
                .create();

        dialog.show();
    }

    private static void shareQrBitmap(Context context, String title, Bitmap qrBitmap, String url) {
        try {
            File cacheDir = new File(context.getCacheDir(), "shared");
            if (!cacheDir.exists()) cacheDir.mkdirs();

            File file = new File(cacheDir, "pocketmedia_qr_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }

            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_TEXT, "Scan QR to stream '" + title + "' on PocketMedia Cloud:\n" + url);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, "Share QR Code Image"));
        } catch (Exception e) {
            Toast.makeText(context, "Failed to share QR image", Toast.LENGTH_SHORT).show();
        }
    }
}
