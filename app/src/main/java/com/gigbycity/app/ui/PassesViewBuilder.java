/*
Purpose: Build the My Passes wallet view backed by GET /api/tickets/my-tickets and offline cache.
Classes: PassesViewBuilder.
*/
package com.gigbycity.app.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gigbycity.app.model.MyTicket;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.Formatters;
import com.gigbycity.app.util.QrHelper;
import com.gigbycity.app.util.UiHelper;

import java.util.List;

public final class PassesViewBuilder {
    public interface Listener {
        void onDiscoverEvents();
        void onLoginPrompt();
        void onRefreshPasses();
    }

    private PassesViewBuilder() {
    }

    public static View build(final Context ctx, AppTheme theme, boolean loggedIn, boolean offlineMode,
                             List<MyTicket> tickets, final String userName, final Listener listener) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 98));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiHelper.label(ctx, "My Passes", 28f, theme.text, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);
        if (loggedIn) {
            String pillText = offlineMode ? "OFFLINE CACHE" : "OFFLINE READY";
            int pillBg = offlineMode ? theme.warningBg : theme.successBg;
            int pillFg = offlineMode ? theme.warning : theme.success;
            header.addView(UiHelper.pill(ctx, pillText, pillBg, pillFg));
        }
        root.addView(header);
        root.addView(UiHelper.spacer(ctx, 14));

        if (!loggedIn) {
            root.addView(buildEmpty(ctx, theme, "Sign in to view your passes", "Your QR tickets stay cached offline after sign-in.", "Sign In", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLoginPrompt();
                }
            }));
            return root;
        }

        if (tickets.isEmpty()) {
            root.addView(buildEmpty(ctx, theme, "No passes yet", "Browse upcoming events and grab your first pass.", "Discover Events", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDiscoverEvents();
                }
            }));
            return root;
        }

        Button refresh = UiHelper.actionButton(ctx, "Refresh Passes", theme.surface, theme.text);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onRefreshPasses();
            }
        });
        root.addView(refresh);
        root.addView(UiHelper.spacer(ctx, 14));

        long now = System.currentTimeMillis();
        for (int i = 0; i < tickets.size(); i++) {
            final MyTicket ticket = tickets.get(i);
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            int bg = ticket.isCheckedIn() ? theme.successBg : theme.surface;
            int border = ticket.isCheckedIn() ? theme.success : theme.border;
            card.setBackground(UiHelper.roundBorder(bg, border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 20)));
            card.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = UiHelper.dp(ctx, 14);
            card.setLayoutParams(cp);

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            String dt = Formatters.formatShortDate(ticket.eventDate) + (ticket.eventTime.isEmpty() ? "" : " \u00B7 " + ticket.eventTime);
            TextView dateTv = UiHelper.monoLabel(ctx, dt.toUpperCase(), 11f, ticket.isCheckedIn() ? theme.success : theme.accent, true);
            dateTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(dateTv);
            top.addView(UiHelper.pill(ctx, ticket.status.toUpperCase(), ticket.isCheckedIn() ? theme.success : theme.accentSoft, ticket.isCheckedIn() ? Color.WHITE : theme.accent));
            card.addView(top);

            TextView evTitle = UiHelper.label(ctx, ticket.eventTitle, 19f, theme.text, true);
            evTitle.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 2));
            card.addView(evTitle);

            String sub = (ticket.eventLocation.isEmpty() ? "Venue TBA" : ticket.eventLocation) + " \u00B7 " + (ticket.tierName.isEmpty() ? "General" : ticket.tierName) + " (" + Formatters.formatPrice(ticket.unitPrice) + ")";
            card.addView(UiHelper.label(ctx, sub, 12f, theme.textSec, false));

            long[] cd = Formatters.countdownParts(ticket.eventDate, ticket.eventTime, now);
            if (cd != null && !ticket.isCheckedIn()) {
                LinearLayout grid = new LinearLayout(ctx);
                grid.setOrientation(LinearLayout.HORIZONTAL);
                grid.setPadding(0, UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 4));
                String[] labels = { "DAYS", "HRS", "MIN", "SEC" };
                boolean urgent = cd[0] == 0 && cd[1] < 6;
                for (int k = 0; k < 4; k++) {
                    LinearLayout tile = new LinearLayout(ctx);
                    tile.setOrientation(LinearLayout.VERTICAL);
                    tile.setGravity(Gravity.CENTER);
                    tile.setBackground(UiHelper.roundBorder(theme.sub, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 10)));
                    tile.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 8));
                    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (k < 3) {
                        tp.rightMargin = UiHelper.dp(ctx, 6);
                    }
                    tile.setLayoutParams(tp);
                    tile.addView(UiHelper.monoLabel(ctx, Formatters.pad2(cd[k]), 17f, urgent ? theme.accent : theme.text, true));
                    tile.addView(UiHelper.monoLabel(ctx, labels[k], 8f, theme.textMuted, true));
                    grid.addView(tile);
                }
                card.addView(grid);
            }

            card.addView(UiHelper.spacer(ctx, 10));
            Button qrBtn = UiHelper.actionButton(ctx, "View QR Pass", ticket.isCheckedIn() ? theme.success : theme.accent, Color.WHITE);
            qrBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQrDialog(ctx, ticket, userName);
                }
            });
            card.addView(qrBtn);
            root.addView(card);
        }
        return root;
    }

    private static View buildEmpty(Context ctx, AppTheme theme, String heading, String sub, String btnText, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 20)));
        box.setPadding(UiHelper.dp(ctx, 24), UiHelper.dp(ctx, 42), UiHelper.dp(ctx, 24), UiHelper.dp(ctx, 42));
        box.addView(UiHelper.label(ctx, heading, 18f, theme.text, true));
        TextView s = UiHelper.label(ctx, sub, 13f, theme.textSec, false);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 18));
        box.addView(s);
        Button btn = UiHelper.actionButton(ctx, btnText, theme.accent, Color.WHITE);
        btn.setOnClickListener(click);
        box.addView(btn);
        return box;
    }

    private static void showQrDialog(Context ctx, MyTicket ticket, String userName) {
        LinearLayout modal = new LinearLayout(ctx);
        modal.setOrientation(LinearLayout.VERTICAL);
        modal.setGravity(Gravity.CENTER_HORIZONTAL);
        modal.setBackgroundColor(Color.WHITE);
        modal.setPadding(UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22));

        modal.addView(UiHelper.label(ctx, ticket.eventTitle, 18f, Color.parseColor("#18181B"), true));
        TextView meta = UiHelper.monoLabel(ctx, "SCANNABLE ENTRY PASS", 10f, Color.parseColor("#71717A"), true);
        meta.setPadding(0, UiHelper.dp(ctx, 4), 0, UiHelper.dp(ctx, 14));
        modal.addView(meta);

        Bitmap qr = QrHelper.encodeQrBitmap(ticket.qrPayload(), UiHelper.dp(ctx, 220), ticket.isCheckedIn());
        if (qr != null) {
            ImageView iv = new ImageView(ctx);
            iv.setImageBitmap(qr);
            iv.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(ctx, 220), UiHelper.dp(ctx, 220)));
            modal.addView(iv);
        }

        TextView payload = UiHelper.monoLabel(ctx, ticket.qrPayload(), 9f, Color.parseColor("#52525B"), false);
        payload.setGravity(Gravity.CENTER);
        payload.setPadding(0, UiHelper.dp(ctx, 12), 0, UiHelper.dp(ctx, 8));
        modal.addView(payload);

        modal.addView(UiHelper.label(ctx, (userName == null || userName.isEmpty()) ? "Pass Holder" : userName, 15f, Color.parseColor("#18181B"), true));
        modal.addView(UiHelper.monoLabel(ctx, "ADMIT ONE \u00B7 " + ticket.status.toUpperCase(), 11f, ticket.isCheckedIn() ? Color.parseColor("#10B981") : Color.parseColor("#E61919"), true));

        new AlertDialog.Builder(ctx)
            .setView(modal)
            .setPositiveButton("Close Pass", null)
            .show();
    }
}
