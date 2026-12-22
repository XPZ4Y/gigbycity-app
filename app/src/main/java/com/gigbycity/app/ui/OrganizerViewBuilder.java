/*
Purpose: Build the Organizer Console view displaying KPIs, owned events, scan trigger, and redacted attendees.
Classes: OrganizerViewBuilder.
*/
package com.gigbycity.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.model.RedactedAttendee;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.Formatters;
import com.gigbycity.app.util.UiHelper;

import java.util.List;

public final class OrganizerViewBuilder {
    public interface Listener {
        void onCreateEvent();
        void onEditEvent(EventItem event);
        void onDeleteEvent(EventItem event);
        void onScanEvent(EventItem event);
        void onOpenEvent(EventItem event);
        void onRefresh();
    }

    private OrganizerViewBuilder() {
    }

    public static View build(Context ctx, AppTheme theme, List<EventItem> myEvents, boolean loading, final Listener listener) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 98));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiHelper.label(ctx, "Organizer", 26f, theme.text, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);
        Button create = UiHelper.actionButton(ctx, "+ Create", theme.accent, Color.WHITE);
        create.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onCreateEvent();
            }
        });
        header.addView(create);
        root.addView(header);
        root.addView(UiHelper.spacer(ctx, 14));

        int totalAttendees = 0;
        for (int i = 0; i < myEvents.size(); i++) {
            totalAttendees += myEvents.get(i).attendeeCount();
        }

        LinearLayout kpis = new LinearLayout(ctx);
        kpis.setOrientation(LinearLayout.HORIZONTAL);
        kpis.addView(kpiCard(ctx, theme, "Total Events", String.valueOf(myEvents.size()), theme.accent, true));
        kpis.addView(kpiCard(ctx, theme, "Attendees (All)", String.valueOf(totalAttendees), theme.text, false));
        root.addView(kpis);
        root.addView(UiHelper.spacer(ctx, 12));

        Button refresh = UiHelper.actionButton(ctx, "Refresh My Events", theme.surface, theme.text);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onRefresh();
            }
        });
        root.addView(refresh);
        root.addView(UiHelper.spacer(ctx, 16));

        if (loading && myEvents.isEmpty()) {
            root.addView(UiHelper.label(ctx, "Loading your events...", 14f, theme.textSec, false));
            return root;
        }

        if (myEvents.isEmpty()) {
            root.addView(UiHelper.label(ctx, "You have not created any events yet.", 14f, theme.textSec, false));
            return root;
        }

        for (int i = 0; i < myEvents.size(); i++) {
            final EventItem ev = myEvents.get(i);
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 18)));
            card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = UiHelper.dp(ctx, 14);
            card.setLayoutParams(cp);

            TextView t = UiHelper.label(ctx, ev.title, 17f, theme.text, true);
            card.addView(t);
            String meta = Formatters.formatShortDate(ev.date) + " \u00B7 " + Formatters.formatPrice(ev.price) + " \u00B7 " + ev.attendeeCount() + " attendees";
            card.addView(UiHelper.label(ctx, meta, 12f, theme.textSec, false));
            card.addView(UiHelper.spacer(ctx, 10));

            LinearLayout actions = new LinearLayout(ctx);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button scan = UiHelper.actionButton(ctx, "Scan QR", theme.accent, Color.WHITE);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            sp.rightMargin = UiHelper.dp(ctx, 6);
            scan.setLayoutParams(sp);
            scan.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onScanEvent(ev);
                }
            });
            actions.addView(scan);

            Button edit = UiHelper.actionButton(ctx, "Edit", theme.sub, theme.text);
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            ep.rightMargin = UiHelper.dp(ctx, 6);
            edit.setLayoutParams(ep);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onEditEvent(ev);
                }
            });
            actions.addView(edit);

            Button del = UiHelper.actionButton(ctx, "Delete", theme.accentSoft, theme.accent);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDeleteEvent(ev);
                }
            });
            actions.addView(del);
            card.addView(actions);

            if (!ev.attendees.isEmpty()) {
                card.addView(UiHelper.spacer(ctx, 10));
                card.addView(UiHelper.monoLabel(ctx, "REDACTED GUEST LIST (" + ev.attendees.size() + ")", 10f, theme.textMuted, true));
                int maxShown = Math.min(ev.attendees.size(), 6);
                for (int j = 0; j < maxShown; j++) {
                    RedactedAttendee ra = ev.attendees.get(j);
                    String line = ra.name + " \u00B7 " + (ra.tierName.isEmpty() ? "General" : ra.tierName) + " \u00B7 " + ra.status.toUpperCase();
                    TextView row = UiHelper.label(ctx, line, 12f, theme.textSec, false);
                    row.setPadding(0, UiHelper.dp(ctx, 4), 0, 0);
                    card.addView(row);
                }
            }

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenEvent(ev);
                }
            });
            root.addView(card);
        }
        return root;
    }

    private static View kpiCard(Context ctx, AppTheme theme, String label, String value, int valueColor, boolean marginRight) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 16)));
        card.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (marginRight) {
            lp.rightMargin = UiHelper.dp(ctx, 10);
        }
        card.setLayoutParams(lp);
        card.addView(UiHelper.label(ctx, label, 11f, theme.textSec, true));
        card.addView(UiHelper.label(ctx, value, 24f, valueColor, true));
        return card;
    }
}
