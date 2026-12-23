/*
Purpose: Show a modal account switcher listing up to three saved accounts with role badges and add action.
Classes: AccountSwitcherDialog.
*/
package com.gigbycity.app.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gigbycity.app.model.SavedAccount;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.UiHelper;

import java.util.List;

public final class AccountSwitcherDialog {
    public interface Listener {
        void onSelectAccount(SavedAccount account);
        void onAddAccount();
    }

    private AccountSwitcherDialog() {
    }

    public static void show(Context ctx, AppTheme theme, SessionStore store, final Listener listener) {
        List<SavedAccount> accounts = store.getAccounts();
        String activeId = store.getActiveAccountId();

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(theme.surface);
        container.setPadding(UiHelper.dp(ctx, 18), UiHelper.dp(ctx, 18), UiHelper.dp(ctx, 18), UiHelper.dp(ctx, 18));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiHelper.label(ctx, "Switch Account", 19f, theme.text, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);
        header.addView(UiHelper.pill(ctx, accounts.size() + " / " + SessionStore.MAX_ACCOUNTS, theme.sub, theme.textSec));
        container.addView(header);
        container.addView(UiHelper.spacer(ctx, 12));

        final AlertDialog dialog = new AlertDialog.Builder(ctx).setView(container).create();

        for (int i = 0; i < accounts.size(); i++) {
            final SavedAccount account = accounts.get(i);
            boolean active = account.userId.equals(activeId);
            LinearLayout row = buildAccountRow(ctx, theme, account, active, store.countCachedTicketsFor(account.userId));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    listener.onSelectAccount(account);
                }
            });
            container.addView(row);
        }

        container.addView(UiHelper.spacer(ctx, 6));
        boolean canAdd = accounts.size() < SessionStore.MAX_ACCOUNTS;
        Button addBtn = UiHelper.actionButton(ctx, canAdd ? "+ Add Account" : "Limit Reached (3 / 3)", canAdd ? theme.accent : theme.sub, canAdd ? Color.WHITE : theme.textMuted);
        addBtn.setEnabled(canAdd);
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                listener.onAddAccount();
            }
        });
        container.addView(addBtn);
        dialog.show();
    }

    public static LinearLayout buildAccountRow(Context ctx, AppTheme theme, SavedAccount account, boolean active, int passCount) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(UiHelper.roundBorder(active ? theme.accentSoft : theme.sub, active ? theme.accent : theme.border, UiHelper.dp(ctx, active ? 2 : 1), UiHelper.dp(ctx, 14)));
        row.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 10));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.bottomMargin = UiHelper.dp(ctx, 8);
        row.setLayoutParams(rp);

        String displayName = (account.user != null && !account.user.name.isEmpty()) ? account.user.name : "Account";
        int roleColor = roleColor(account);
        TextView avatar = UiHelper.label(ctx, displayName.substring(0, 1).toUpperCase(), 14f, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(UiHelper.roundBg(roleColor, UiHelper.dp(ctx, 999)));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(UiHelper.dp(ctx, 36), UiHelper.dp(ctx, 36));
        ap.rightMargin = UiHelper.dp(ctx, 10);
        avatar.setLayoutParams(ap);
        row.addView(avatar);

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView nameTv = UiHelper.label(ctx, displayName, 14f, theme.text, true);
        nameTv.setSingleLine(true);
        top.addView(nameTv);
        View gap = new View(ctx);
        gap.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(ctx, 6), 1));
        top.addView(gap);
        int badgeFg = account.expired ? Color.parseColor("#18181B") : Color.WHITE;
        top.addView(UiHelper.pill(ctx, account.roleLabel(), roleColor, badgeFg));
        info.addView(top);

        String email = (account.user != null && !account.user.email.isEmpty()) ? account.user.email : "";
        String sub = account.expired ? "Session expired \u2014 tap to sign in" : (email.isEmpty() ? (passCount + " cached pass(es)") : email);
        TextView subTv = UiHelper.label(ctx, sub, 11f, theme.textSec, false);
        subTv.setSingleLine(true);
        info.addView(subTv);
        row.addView(info);

        if (active && !account.expired) {
            TextView check = UiHelper.label(ctx, "\u2713", 16f, theme.accent, true);
            check.setPadding(UiHelper.dp(ctx, 8), 0, 0, 0);
            row.addView(check);
        }
        return row;
    }

    public static int roleColor(SavedAccount account) {
        if (account.expired) {
            return Color.parseColor("#F59E0B");
        }
        if (account.user != null && account.user.isOrganizer()) {
            return Color.parseColor("#E61919");
        }
        if (account.user != null && account.user.isArtist()) {
            return Color.parseColor("#A855F7");
        }
        return Color.parseColor("#3B82F6");
    }
}
