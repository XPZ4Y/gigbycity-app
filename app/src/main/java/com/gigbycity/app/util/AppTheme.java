/*
Purpose: Hold Platinum and Crimson color tokens for Light (default) and Dark modes.
Classes: AppTheme.
*/
package com.gigbycity.app.util;

import android.graphics.Color;

public final class AppTheme {
    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int sub;
    public final int text;
    public final int textSec;
    public final int textMuted;
    public final int border;
    public final int borderStrong;
    public final int accent;
    public final int accentDim;
    public final int accentSoft;
    public final int success;
    public final int successBg;
    public final int warning;
    public final int warningBg;
    public final int expiredRedBg;
    public final int expiredRedBorder;
    public final int expiredRedText;
    public final int expiredGreenBg;
    public final int expiredGreenBorder;
    public final int expiredGreenText;
    public final int dockBg;

    private AppTheme(boolean dark) {
        this.dark = dark;
        this.accent = Color.parseColor("#E61919");
        this.accentDim = Color.parseColor("#C41616");
        this.success = Color.parseColor("#10B981");
        this.warning = Color.parseColor("#F59E0B");
        if (dark) {
            this.bg = Color.parseColor("#09090B");
            this.surface = Color.parseColor("#18181B");
            this.sub = Color.parseColor("#1F1F23");
            this.text = Color.parseColor("#F4F4F5");
            this.textSec = Color.parseColor("#A1A1AA");
            this.textMuted = Color.parseColor("#71717A");
            this.border = Color.argb(24, 255, 255, 255);
            this.borderStrong = Color.argb(44, 255, 255, 255);
            this.accentSoft = Color.argb(46, 230, 25, 25);
            this.successBg = Color.argb(38, 16, 185, 129);
            this.warningBg = Color.argb(36, 245, 158, 11);
            this.expiredRedBg = Color.parseColor("#211616");
            this.expiredRedBorder = Color.parseColor("#734D4D");
            this.expiredRedText = Color.parseColor("#B58989");
            this.expiredGreenBg = Color.parseColor("#141D19");
            this.expiredGreenBorder = Color.parseColor("#4C7363");
            this.expiredGreenText = Color.parseColor("#7FA896");
            this.dockBg = Color.argb(235, 24, 24, 27);
        } else {
            this.bg = Color.parseColor("#F2F2F4");
            this.surface = Color.parseColor("#FFFFFF");
            this.sub = Color.parseColor("#F8F8FA");
            this.text = Color.parseColor("#18181B");
            this.textSec = Color.parseColor("#52525B");
            this.textMuted = Color.parseColor("#A1A1AA");
            this.border = Color.argb(20, 0, 0, 0);
            this.borderStrong = Color.argb(36, 0, 0, 0);
            this.accentSoft = Color.argb(26, 230, 25, 25);
            this.successBg = Color.parseColor("#ECFDF5");
            this.warningBg = Color.parseColor("#FFFBEB");
            this.expiredRedBg = Color.parseColor("#F4ECEC");
            this.expiredRedBorder = Color.parseColor("#B58B8B");
            this.expiredRedText = Color.parseColor("#8A5A5A");
            this.expiredGreenBg = Color.parseColor("#EEF4F1");
            this.expiredGreenBorder = Color.parseColor("#7FA394");
            this.expiredGreenText = Color.parseColor("#4F7867");
            this.dockBg = Color.argb(238, 255, 255, 255);
        }
    }

    public static AppTheme of(boolean dark) {
        return new AppTheme(dark);
    }

    public static int categoryColor(String category) {
        if (category == null) {
            return Color.parseColor("#E61919");
        }
        String c = category.trim().toUpperCase();
        if ("PARTY".equals(c)) {
            return Color.parseColor("#F97316");
        }
        if ("RACE".equals(c) || "RUN".equals(c)) {
            return Color.parseColor("#3B82F6");
        }
        if ("SHOW".equals(c) || "STANDUP".equals(c)) {
            return Color.parseColor("#A855F7");
        }
        if ("MEET".equals(c) || "WORKSHOP".equals(c)) {
            return Color.parseColor("#10B981");
        }
        return Color.parseColor("#E61919");
    }
}
