/*
Purpose: Build the Profile and Settings view with profile editing, theme toggle, and logout.
Classes: ProfileViewBuilder.
*/
package com.gigbycity.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.gigbycity.app.config.AppConfig;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.UiHelper;

public final class ProfileViewBuilder {
    public interface Listener {
        void onSaveProfile(String name, String phone, String city);
        void onToggleDarkMode(boolean dark);
        void onLogout();
        void onLogin();
    }

    private ProfileViewBuilder() {
    }

    public static View build(Context ctx, AppTheme theme, UserProfile user, int cachedTickets, final Listener listener) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(0, 0, 0, UiHelper.dp(ctx, 98));

        LinearLayout banner = new LinearLayout(ctx);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setBackground(UiHelper.gradientBg(Color.parseColor("#18181B"), theme.accent, 0));
        banner.setPadding(UiHelper.dp(ctx, 20), UiHelper.dp(ctx, 26), UiHelper.dp(ctx, 20), UiHelper.dp(ctx, 22));
        String heading = user != null && !user.name.isEmpty() ? user.name : "Guest Explorer";
        banner.addView(UiHelper.label(ctx, heading, 24f, Color.WHITE, true));
        String email = user != null ? user.email : "Sign in to book passes and sync your profile.";
        banner.addView(UiHelper.label(ctx, email, 13f, Color.argb(220, 255, 255, 255), false));
        LinearLayout pills = new LinearLayout(ctx);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setPadding(0, UiHelper.dp(ctx, 12), 0, 0);
        if (user != null) {
            pills.addView(UiHelper.pill(ctx, user.role.toUpperCase(), Color.argb(70, 255, 255, 255), Color.WHITE));
            View gap = new View(ctx);
            gap.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(ctx, 8), 1));
            pills.addView(gap);
            pills.addView(UiHelper.pill(ctx, cachedTickets + " PASSES", Color.argb(50, 0, 0, 0), Color.WHITE));
        }
        banner.addView(pills);
        root.addView(banner);

        LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), 0);

        if (user != null) {
            LinearLayout form = new LinearLayout(ctx);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 18)));
            form.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16));
            form.addView(UiHelper.monoLabel(ctx, "PERSONAL INFORMATION", 10f, theme.textMuted, true));
            form.addView(UiHelper.spacer(ctx, 10));

            final EditText nameEt = UiHelper.inputField(ctx, "Full Name", theme);
            nameEt.setText(user.name);
            form.addView(nameEt);
            form.addView(UiHelper.spacer(ctx, 10));

            final EditText phoneEt = UiHelper.inputField(ctx, "Phone Number", theme);
            phoneEt.setText(user.phone);
            form.addView(phoneEt);
            form.addView(UiHelper.spacer(ctx, 10));

            final EditText cityEt = UiHelper.inputField(ctx, "City", theme);
            cityEt.setText(user.city);
            form.addView(cityEt);
            form.addView(UiHelper.spacer(ctx, 12));

            Button save = UiHelper.actionButton(ctx, "Save Changes", theme.accent, Color.WHITE);
            save.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onSaveProfile(nameEt.getText().toString(), phoneEt.getText().toString(), cityEt.getText().toString());
                }
            });
            form.addView(save);
            content.addView(form);
            content.addView(UiHelper.spacer(ctx, 14));
        }

        LinearLayout prefs = new LinearLayout(ctx);
        prefs.setOrientation(LinearLayout.VERTICAL);
        prefs.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 18)));
        prefs.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14));

        LinearLayout darkRow = new LinearLayout(ctx);
        darkRow.setOrientation(LinearLayout.HORIZONTAL);
        darkRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView darkLbl = UiHelper.label(ctx, "Dark Mode", 14f, theme.text, true);
        darkLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        darkRow.addView(darkLbl);
        final Switch toggle = new Switch(ctx);
        toggle.setChecked(theme.dark);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onToggleDarkMode(toggle.isChecked());
            }
        });
        darkRow.addView(toggle);
        prefs.addView(darkRow);

        prefs.addView(UiHelper.spacer(ctx, 10));
        prefs.addView(UiHelper.monoLabel(ctx, "VERSION " + AppConfig.APP_VERSION, 11f, theme.textMuted, true));
        prefs.addView(UiHelper.spacer(ctx, 4));
        prefs.addView(UiHelper.monoLabel(ctx, "BACKEND " + AppConfig.BACKEND_URL, 10f, theme.textMuted, false));
        content.addView(prefs);

        content.addView(UiHelper.spacer(ctx, 16));
        if (user != null) {
            Button logout = UiHelper.actionButton(ctx, "Log Out", theme.accentSoft, theme.accent);
            logout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLogout();
                }
            });
            content.addView(logout);
        } else {
            Button login = UiHelper.actionButton(ctx, "Sign In / Create Account", theme.accent, Color.WHITE);
            login.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLogin();
                }
            });
            content.addView(login);
        }

        root.addView(content);
        return root;
    }
}
