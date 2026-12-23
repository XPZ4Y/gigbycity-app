/*
Purpose: Build the My Passes wallet view with color-coded active/outdated states, centered square countdowns, and live timer handles.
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

import java.util.ArrayList;
import java.util.List;

public final class PassesViewBuilder {
    public interface Listener {
        void onDiscoverEvents();
        void onLoginPrompt();
    }

    public static final class CountdownBinding {
        public final MyTicket ticket;
        public final TextView[] digits;

        CountdownBinding(MyTicket ticket, TextView[] digits) {
            this.ticket = ticket;
            this.digits = digits;
        }
    }

    public static final class PassesHandle {
        public final View root;
        public final List<CountdownBinding> bindings;

        PassesHandle(View root, List<CountdownBinding> bindings) {
            this.root = root;
            this.bindings = bindings;
        }
    }

    private static final class SquareTileLayout extends LinearLayout {
        SquareTileLayout(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, widthMeasureSpec);
        }
    }

    private PassesViewBuilder() {
    }

    public static PassesHandle build(final Context ctx, AppTheme theme, boolean loggedIn, boolean offlineMode,
                                     List<MyTicket> tickets, final String userName, final Listener listener) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 98));

        List<CountdownBinding> bindings = new ArrayList<CountdownBinding>();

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
            return new PassesHandle(root, bindings);
        }

        if (tickets.isEmpty()) {
            root.addView(buildEmpty(ctx, theme, "No passes yet", "Browse upcoming events and grab your first pass.", "Discover Events", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDiscoverEvents();
                }
            }));
            return new PassesHandle(root, bindings);
        }

        long now = System.currentTimeMillis();
        for (int i = 0; i < tickets.size(); i++) {
            final MyTicket ticket = tickets.get(i);
            long[] cd = Formatters.countdownParts(ticket.eventDate, ticket.eventTime, now);
            boolean outdated = cd == null;
            boolean checkedIn = ticket.isCheckedIn();

            int cardBg;
            int cardBorder;
            int dateColor;
            int pillBg;
            int pillFg;
            String pillLabel;
            int btnBg;
            float cardAlpha;

            if (!outdated) {
                cardBg = theme.successBg;
                cardBorder = theme.success;
                dateColor = theme.success;
                pillBg = theme.success;
                pillFg = Color.WHITE;
                pillLabel = checkedIn ? "CHECKED-IN" : "PAID";
                btnBg = theme.success;
                cardAlpha = 1.0f;
            } else if (checkedIn) {
                cardBg = theme.expiredGreenBg;
                cardBorder = theme.expiredGreenBorder;
                dateColor = theme.expiredGreenText;
                pillBg = theme.expiredGreenBorder;
                pillFg = Color.WHITE;
                pillLabel = "CHECKED-IN \u00B7 PAST";
                btnBg = theme.expiredGreenBorder;
                cardAlpha = 0.62f;
            } else {
                cardBg = theme.expiredRedBg;
                cardBorder = theme.expiredRedBorder;
                dateColor = theme.expiredRedText;
                pillBg = theme.expiredRedBorder;
                pillFg = Color.WHITE;
                pillLabel = "EXPIRED";
                btnBg = theme.expiredRedBorder;
                cardAlpha = 0.62f;
            }

            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(UiHelper.roundBorder(cardBg, cardBorder, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 20)));
            card.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16));
            card.setAlpha(cardAlpha);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = UiHelper.dp(ctx, 14);
            card.setLayoutParams(cp);

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            String dt = Formatters.formatShortDate(ticket.eventDate) + (ticket.eventTime.isEmpty() ? "" : " \u00B7 " + ticket.eventTime);
            TextView dateTv = UiHelper.monoLabel(ctx, dt.toUpperCase(), 11f, dateColor, true);
            dateTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(dateTv);
            top.addView(UiHelper.pill(ctx, pillLabel, pillBg, pillFg));
            card.addView(top);

            TextView evTitle = UiHelper.label(ctx, ticket.eventTitle, 19f, theme.text, true);
            evTitle.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 2));
            card.addView(evTitle);

            String sub = (ticket.eventLocation.isEmpty() ? "Venue TBA" : ticket.eventLocation) + " \u00B7 " + (ticket.tierName.isEmpty() ? "General" : ticket.tierName) + " (" + Formatters.formatPrice(ticket.unitPrice) + ")";
            card.addView(UiHelper.label(ctx, sub, 12f, theme.textSec, false));

            if (!outdated && !checkedIn) {
                LinearLayout grid = new LinearLayout(ctx);
                grid.setOrientation(LinearLayout.HORIZONTAL);
                grid.setPadding(0, UiHelper.dp(ctx, 14), 0, UiHelper.dp(ctx, 4));
                String[] labels = { "DAYS", "HRS", "MIN", "SEC" };
                boolean urgent = cd[0] == 0 && cd[1] < 6;
                TextView[] digitViews = new TextView[4];
                for (int k = 0; k < 4; k++) {
                    SquareTileLayout tile = new SquareTileLayout(ctx);
                    tile.setOrientation(LinearLayout.VERTICAL);
                    tile.setGravity(Gravity.CENTER);
                    tile.setBackground(UiHelper.roundBorder(theme.surface, urgent ? theme.accent : theme.success, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 12)));
                    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (k < 3) {
                        tp.rightMargin = UiHelper.dp(ctx, 8);
                    }
                    tile.setLayoutParams(tp);

                    TextView num = UiHelper.monoLabel(ctx, Formatters.pad2(cd[k]), 20f, urgent ? theme.accent : theme.text, true);
                    num.setGravity(Gravity.CENTER);
                    num.setIncludeFontPadding(false);
                    tile.addView(num);

                    TextView unit = UiHelper.monoLabel(ctx, labels[k], 9f, theme.textMuted, true);
                    unit.setGravity(Gravity.CENTER);
                    unit.setPadding(0, UiHelper.dp(ctx, 3), 0, 0);
                    tile.addView(unit);

                    digitViews[k] = num;
                    grid.addView(tile);
                }
                bindings.add(new CountdownBinding(ticket, digitViews));
                card.addView(grid);
            }

            card.addView(UiHelper.spacer(ctx, 12));
            Button qrBtn = UiHelper.actionButton(ctx, outdated ? "View Pass Record" : "View QR Pass", btnBg, Color.WHITE);
            qrBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQrDialog(ctx, ticket, userName, outdated);
                }
            });
            card.addView(qrBtn);
            root.addView(card);
        }
        return new PassesHandle(root, bindings);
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

    private static void showQrDialog(Context ctx, MyTicket ticket, String userName, boolean outdated) {
        LinearLayout modal = new LinearLayout(ctx);
        modal.setOrientation(LinearLayout.VERTICAL);
        modal.setGravity(Gravity.CENTER_HORIZONTAL);
        modal.setBackgroundColor(Color.WHITE);
        modal.setPadding(UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22), UiHelper.dp(ctx, 22));

        modal.addView(UiHelper.label(ctx, ticket.eventTitle, 18f, Color.parseColor("#18181B"), true));
        TextView meta = UiHelper.monoLabel(ctx, outdated ? "PAST EVENT PASS" : "SCANNABLE ENTRY PASS", 10f, Color.parseColor("#71717A"), true);
        meta.setPadding(0, UiHelper.dp(ctx, 4), 0, UiHelper.dp(ctx, 14));
        modal.addView(meta);

        Bitmap qr = QrHelper.encodeQrBitmap(ticket.qrPayload(), UiHelper.dp(ctx, 220), ticket.isCheckedIn() || outdated);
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
        String statusText = outdated ? (ticket.isCheckedIn() ? "CHECKED-IN \u00B7 PAST" : "EXPIRED") : ticket.status.toUpperCase();
        int statusColor = outdated ? (ticket.isCheckedIn() ? Color.parseColor("#4F7867") : Color.parseColor("#8A5A5A")) : Color.parseColor("#10B981");
        modal.addView(UiHelper.monoLabel(ctx, "ADMIT ONE \u00B7 " + statusText, 11f, statusColor, true));

        new AlertDialog.Builder(ctx)
            .setView(modal)
            .setPositiveButton("Close Pass", null)
            .show();
    }
}
