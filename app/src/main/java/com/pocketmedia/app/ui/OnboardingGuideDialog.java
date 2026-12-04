package com.pocketmedia.app.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.pocketmedia.app.R;

public class OnboardingGuideDialog {

    private static final String PREF_ONBOARDING = "pocketmedia_onboarding_prefs";
    private static final String KEY_HAS_SEEN_GUIDE = "has_seen_onboarding_v2";

    public static void showIfFirstTime(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREF_ONBOARDING, Context.MODE_PRIVATE);
        boolean hasSeen = prefs.getBoolean(KEY_HAS_SEEN_GUIDE, false);
        if (!hasSeen) {
            show(context);
        }
    }

    public static void show(Context context) {
        if (context == null) return;

        SharedPreferences prefs = context.getSharedPreferences(PREF_ONBOARDING, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_HAS_SEEN_GUIDE, true).apply();

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_onboarding_guide, null, false);

        new AlertDialog.Builder(context)
                .setView(dialogView)
                .setPositiveButton("Get Started! 🚀", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }
}
