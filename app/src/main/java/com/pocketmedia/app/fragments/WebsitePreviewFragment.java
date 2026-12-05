package com.pocketmedia.app.fragments;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.pocketmedia.app.R;
import com.pocketmedia.app.databinding.FragmentWebsitePreviewBinding;
import com.pocketmedia.app.media.PreviewDeviceMode;
import com.pocketmedia.app.network.LocalAddressManager;
import com.pocketmedia.app.server.WebsiteServerConfig;
import com.pocketmedia.app.server.WebsiteServerManager;

public class WebsitePreviewFragment extends Fragment {

    private FragmentWebsitePreviewBinding binding;
    private String activeUrl = "http://127.0.0.1:8081";
    private PreviewDeviceMode currentMode = PreviewDeviceMode.DESKTOP;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWebsitePreviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupWebView();
        setupControls();

        WebsiteServerManager websiteServerManager = WebsiteServerManager.getInstance(requireContext());
        if (!Boolean.TRUE.equals(websiteServerManager.getIsRunning().getValue())) {
            websiteServerManager.startServer();
        }

        websiteServerManager.getIsRunning().observe(getViewLifecycleOwner(), isRunning -> {
            boolean active = Boolean.TRUE.equals(isRunning);
            if (active) {
                binding.viewPreviewError.setVisibility(View.GONE);
                loadWebsiteUrl();
            } else {
                binding.viewPreviewError.setVisibility(View.VISIBLE);
                binding.tvErrorDetails.setText("Website hosting server (Port 8081) is starting...");
            }
        });
    }

    private void setupWebView() {
        WebSettings webSettings = binding.webViewPreview.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setAllowFileAccess(false);
        webSettings.setAllowContentAccess(false);

        binding.webViewPreview.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (binding != null) {
                    binding.progressPreviewLoading.setVisibility(View.VISIBLE);
                    binding.viewPreviewError.setVisibility(View.GONE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (binding != null) {
                    binding.progressPreviewLoading.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (binding != null && request.isForMainFrame()) {
                    binding.progressPreviewLoading.setVisibility(View.GONE);
                    binding.viewPreviewError.setVisibility(View.VISIBLE);
                    if (error != null) {
                        binding.tvErrorDetails.setText("Error (" + error.getErrorCode() + "): " + error.getDescription());
                    }
                }
            }
        });
    }

    private void setupControls() {
        binding.btnBack.setOnClickListener(v -> {
            if (binding.webViewPreview.canGoBack()) {
                binding.webViewPreview.goBack();
            } else {
                Navigation.findNavController(v).navigateUp();
            }
        });

        binding.btnRefreshPreview.setOnClickListener(v -> {
            binding.webViewPreview.reload();
            Toast.makeText(requireContext(), "Refreshing preview...", Toast.LENGTH_SHORT).show();
        });

        binding.btnExternalBrowser.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(activeUrl));
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Cannot open browser", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnRetryPreview.setOnClickListener(v -> {
            WebsiteServerManager websiteServerManager = WebsiteServerManager.getInstance(requireContext());
            if (!Boolean.TRUE.equals(websiteServerManager.getIsRunning().getValue())) {
                websiteServerManager.startServer();
            }
            loadWebsiteUrl();
        });

        binding.btnEditInStudio.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.nav_website_studio);
        });

        binding.chipGroupDeviceModes.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(binding.chipModeMobile.getId())) {
                setDeviceMode(PreviewDeviceMode.MOBILE);
            } else if (checkedIds.contains(binding.chipModeTablet.getId())) {
                setDeviceMode(PreviewDeviceMode.TABLET);
            } else if (checkedIds.contains(binding.chipModeFullscreen.getId())) {
                setDeviceMode(PreviewDeviceMode.FULLSCREEN);
            } else {
                setDeviceMode(PreviewDeviceMode.DESKTOP);
            }
        });
    }

    private void loadWebsiteUrl() {
        int port = WebsiteServerConfig.getPort(requireContext());
        String ip = LocalAddressManager.getLocalIpAddress(requireContext());
        activeUrl = "http://" + ip + ":" + port + "/";

        String webViewUrl = "http://127.0.0.1:" + port + "/";

        if (getArguments() != null && getArguments().containsKey("url")) {
            String customUrl = getArguments().getString("url");
            if (customUrl != null && !customUrl.trim().isEmpty()) {
                activeUrl = customUrl;
                webViewUrl = customUrl.replaceAll("http://[0-9.]+:([0-9]+)", "http://127.0.0.1:$1");
            }
        }

        binding.tvPreviewUrl.setText(activeUrl);
        binding.webViewPreview.loadUrl(webViewUrl);
    }

    private void setDeviceMode(PreviewDeviceMode mode) {
        this.currentMode = mode;
        ViewGroup.LayoutParams params = binding.cardWebviewFrame.getLayoutParams();

        if (mode == PreviewDeviceMode.FULLSCREEN) {
            binding.toolbarDeviceSelector.setVisibility(View.GONE);
            binding.previewBottomBar.setVisibility(View.GONE);
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        } else {
            binding.toolbarDeviceSelector.setVisibility(View.VISIBLE);
            binding.previewBottomBar.setVisibility(View.VISIBLE);

            if (mode.getWidthDp() > 0) {
                int widthPx = dpToPx(mode.getWidthDp());
                int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
                params.width = Math.min(widthPx, screenWidthPx - dpToPx(32));
            } else {
                params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            }
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        }

        binding.cardWebviewFrame.setLayoutParams(params);
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.webViewPreview.stopLoading();
            binding.webViewPreview.destroy();
            binding = null;
        }
        super.onDestroyView();
    }
}
