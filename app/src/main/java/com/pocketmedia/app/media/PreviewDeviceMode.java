package com.pocketmedia.app.media;

public enum PreviewDeviceMode {
    MOBILE("Mobile (375dp)", 375),
    TABLET("Tablet (768dp)", 768),
    DESKTOP("Desktop (1024dp)", 1024),
    FULLSCREEN("Full Screen", -1);

    private final String label;
    private final int widthDp;

    PreviewDeviceMode(String label, int widthDp) {
        this.label = label;
        this.widthDp = widthDp;
    }

    public String getLabel() {
        return label;
    }

    public int getWidthDp() {
        return widthDp;
    }
}
