/*
Purpose: Build the Platinum and Crimson event feed with persistent full-width live search and updatable results.
Classes: FeedViewBuilder.
*/
package com.gigbycity.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gigbycity.app.R;
import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.Formatters;
import com.gigbycity.app.util.ImageLoader;
import com.gigbycity.app.util.UiHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class FeedViewBuilder {
    public interface Listener {
        void onOpenEvent(EventItem event);
        void onCategorySelected(String category);
        void onSearchChanged(String query);
        void onLoadMore();
        void onOpenProfile();
    }

    public static final class FeedHandle {
        public final View root;
        public final LinearLayout categoryHost;
        public final LinearLayout dynamicContainer;
        public final EditText searchInput;
        public final TextView clearButton;

        FeedHandle(View root, LinearLayout categoryHost, LinearLayout dynamicContainer, EditText searchInput, TextView clearButton) {
            this.root = root;
            this.categoryHost = categoryHost;
            this.dynamicContainer = dynamicContainer;
            this.searchInput = searchInput;
            this.clearButton = clearButton;
        }
    }

    private static final String[] CATEGORIES = { "ALL", "GIG", "PARTY", "SHOW", "RUN", "RACE", "MEET", "STANDUP", "FREE" };

    private FeedViewBuilder() {
    }

    public static FeedHandle buildShell(Context ctx, AppTheme theme, UserProfile user, List<EventItem> allEvents,
                                        Set<String> joinedIds, String selectedCategory, String query,
                                        boolean loading, boolean hasMore, final Listener listener) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.bg);
        root.setPadding(0, UiHelper.dp(ctx, 10), 0, UiHelper.dp(ctx, 98));

        root.addView(buildTopBar(ctx, theme, user, listener));

        LinearLayout searchHost = new LinearLayout(ctx);
        searchHost.setOrientation(LinearLayout.HORIZONTAL);
        searchHost.setGravity(Gravity.CENTER_VERTICAL);
        searchHost.setBackground(UiHelper.roundBorder(theme.surface, theme.borderStrong, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 14)));
        searchHost.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 2), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 2));
        LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        shp.setMargins(UiHelper.dp(ctx, 16), 0, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 10));
        searchHost.setLayoutParams(shp);

        final EditText search = new EditText(ctx);
        search.setHint("Search events or locations...");
        search.setHintTextColor(theme.textMuted);
        search.setTextColor(theme.text);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        search.setBackground(null);
        search.setSingleLine(true);
        search.setPadding(0, UiHelper.dp(ctx, 11), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 11));
        search.setText(query);
        search.setSelection(query.length());
        search.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        searchHost.addView(search);

        final TextView clearBtn = UiHelper.label(ctx, "\u00D7", 20f, theme.textMuted, true);
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 4));
        clearBtn.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                search.setText("");
                search.requestFocus();
            }
        });
        searchHost.addView(clearBtn);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String value = s == null ? "" : s.toString();
                clearBtn.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE);
                listener.onSearchChanged(value);
            }
        });
        root.addView(searchHost);

        LinearLayout categoryHost = new LinearLayout(ctx);
        categoryHost.setOrientation(LinearLayout.VERTICAL);
        root.addView(categoryHost);

        LinearLayout dynamicContainer = new LinearLayout(ctx);
        dynamicContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(dynamicContainer);

        FeedHandle handle = new FeedHandle(root, categoryHost, dynamicContainer, search, clearBtn);
        populateDynamic(ctx, handle, theme, user, allEvents, joinedIds, selectedCategory, query, loading, hasMore, listener);
        return handle;
    }

    public static void populateDynamic(Context ctx, FeedHandle handle, AppTheme theme, UserProfile user,
                                       List<EventItem> allEvents, Set<String> joinedIds, String selectedCategory,
                                       String query, boolean loading, boolean hasMore, final Listener listener) {
        handle.categoryHost.removeAllViews();
        handle.categoryHost.addView(buildCategoryPills(ctx, theme, selectedCategory, listener));

        LinearLayout container = handle.dynamicContainer;
        container.removeAllViews();

        List<EventItem> filtered = filterEvents(allEvents, selectedCategory, query);
        boolean showHighlights = query.trim().isEmpty() && "ALL".equals(selectedCategory);

        if (!allEvents.isEmpty() && showHighlights) {
            container.addView(buildHero(ctx, theme, allEvents.get(0), listener));
        }

        long now = System.currentTimeMillis();
        if (showHighlights) {
            List<EventItem> soon = new ArrayList<EventItem>();
            for (int i = 0; i < allEvents.size() && soon.size() < 8; i++) {
                EventItem ev = allEvents.get(i);
                if (Formatters.isWithinDays(ev.date, 4, now)) {
                    soon.add(ev);
                }
            }
            if (!soon.isEmpty()) {
                container.addView(buildSectionHeader(ctx, theme, "THIS WEEKEND", String.valueOf(soon.size()), true));
                container.addView(buildWeekendStrip(ctx, theme, soon, listener));
            }
        }

        container.addView(buildSectionHeader(ctx, theme, showHighlights ? "All Events" : "Search Results", String.valueOf(filtered.size()), false));

        if (loading && allEvents.isEmpty()) {
            TextView tv = UiHelper.label(ctx, "Loading upcoming gigs...", 14f, theme.textSec, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, UiHelper.dp(ctx, 40), 0, UiHelper.dp(ctx, 40));
            container.addView(tv);
            return;
        }

        if (filtered.isEmpty()) {
            TextView tv = UiHelper.label(ctx, "No events match your filter.", 14f, theme.textSec, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(UiHelper.dp(ctx, 24), UiHelper.dp(ctx, 40), UiHelper.dp(ctx, 24), UiHelper.dp(ctx, 40));
            container.addView(tv);
            return;
        }

        for (int i = 0; i < filtered.size(); i++) {
            EventItem ev = filtered.get(i);
            container.addView(buildTicketCard(ctx, theme, ev, user, joinedIds.contains(ev.id), now, listener));
        }

        if (hasMore && showHighlights) {
            Button more = UiHelper.actionButton(ctx, "Load More Events", theme.surface, theme.text);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mp.setMargins(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16));
            more.setLayoutParams(mp);
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onLoadMore();
                }
            });
            container.addView(more);
        } else {
            TextView end = UiHelper.monoLabel(ctx, "END OF SIGNAL", 11f, theme.textMuted, true);
            end.setGravity(Gravity.CENTER);
            end.setPadding(0, UiHelper.dp(ctx, 18), 0, UiHelper.dp(ctx, 18));
            container.addView(end);
        }
    }

    private static View buildTopBar(Context ctx, AppTheme theme, UserProfile user, final Listener listener) {
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 6), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12));

        ImageView logo = new ImageView(ctx);
        logo.setImageResource(R.drawable.brand_logo);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiHelper.dp(ctx, 30), UiHelper.dp(ctx, 30));
        lp.rightMargin = UiHelper.dp(ctx, 8);
        logo.setLayoutParams(lp);
        bar.addView(logo);

        TextView title = UiHelper.label(ctx, "GigByCity", 20f, theme.text, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(tp);
        bar.addView(title);

        String displayName = (user != null && !user.name.isEmpty()) ? user.name.split(" ")[0].toUpperCase() : "GUEST";
        String initial = displayName.substring(0, 1);
        String chipTag = "EXPLORE";
        int avatarBg = theme.text;
        if (user != null) {
            if (user.isOrganizer()) {
                chipTag = "HOST \u25BE";
                avatarBg = Color.parseColor("#E61919");
            } else if (user.isArtist()) {
                chipTag = "ARTIST \u25BE";
                avatarBg = Color.parseColor("#A855F7");
            } else {
                chipTag = "FAN \u25BE";
                avatarBg = Color.parseColor("#3B82F6");
            }
        }
        LinearLayout chip = new LinearLayout(ctx);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 999)));
        chip.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 4));

        LinearLayout nameCol = new LinearLayout(ctx);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        nameCol.setGravity(Gravity.END);
        nameCol.setPadding(0, 0, UiHelper.dp(ctx, 8), 0);
        nameCol.addView(UiHelper.monoLabel(ctx, chipTag, 8f, user != null ? avatarBg : theme.textMuted, true));
        nameCol.addView(UiHelper.label(ctx, displayName, 11f, theme.text, true));
        chip.addView(nameCol);

        TextView avatar = UiHelper.label(ctx, initial, 12f, user != null ? Color.WHITE : theme.bg, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(UiHelper.roundBg(avatarBg, UiHelper.dp(ctx, 999)));
        avatar.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(ctx, 28), UiHelper.dp(ctx, 28)));
        chip.addView(avatar);

        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpenProfile();
            }
        });
        bar.addView(chip);
        return bar;
    }

    private static View buildHero(Context ctx, AppTheme theme, final EventItem ev, final Listener listener) {
        FrameLayout card = new FrameLayout(ctx);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(ctx, 196));
        cp.setMargins(UiHelper.dp(ctx, 16), 0, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14));
        card.setLayoutParams(cp);
        card.setBackground(UiHelper.gradientBg(Color.parseColor("#18181B"), theme.accent, UiHelper.dp(ctx, 22)));
        card.setClipToOutline(true);

        if (ev.image != null && ev.image.startsWith("https://")) {
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            ImageLoader.load(ev.image, iv);
            card.addView(iv);
        }

        View scrim = new View(ctx);
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { Color.argb(65, 9, 9, 11), Color.argb(220, 9, 9, 11) });
        gd.setCornerRadius(UiHelper.dp(ctx, 22));
        scrim.setBackground(gd);
        scrim.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        card.addView(scrim);

        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 16));
        inner.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(UiHelper.pill(ctx, ev.category.toUpperCase(), Color.argb(75, 255, 255, 255), Color.WHITE));
        View gap = new View(ctx);
        gap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(gap);
        top.addView(UiHelper.monoLabel(ctx, "FEATURED", 10f, Color.WHITE, true));
        inner.addView(top);

        View flex = new View(ctx);
        flex.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        inner.addView(flex);

        TextView title = UiHelper.label(ctx, ev.title, 22f, Color.WHITE, true);
        title.setMaxLines(2);
        inner.addView(title);

        String sub = Formatters.formatShortDate(ev.date) + (ev.time.isEmpty() ? "" : " \u00B7 " + ev.time) + (ev.location.isEmpty() ? "" : " \u00B7 " + ev.location);
        TextView meta = UiHelper.monoLabel(ctx, sub, 10f, Color.argb(220, 255, 255, 255), false);
        meta.setPadding(0, UiHelper.dp(ctx, 6), 0, 0);
        inner.addView(meta);

        card.addView(inner);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpenEvent(ev);
            }
        });
        return card;
    }

    private static View buildCategoryPills(Context ctx, AppTheme theme, String selected, final Listener listener) {
        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setPadding(UiHelper.dp(ctx, 16), 0, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 12));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < CATEGORIES.length; i++) {
            final String cat = CATEGORIES[i];
            boolean active = cat.equals(selected);
            int bg = active ? ("ALL".equals(cat) ? theme.text : AppTheme.categoryColor(cat)) : theme.surface;
            int fg = active ? ("ALL".equals(cat) ? theme.bg : Color.WHITE) : theme.textSec;
            TextView pill = UiHelper.monoLabel(ctx, cat, 10f, fg, true);
            pill.setBackground(active ? UiHelper.roundBg(bg, UiHelper.dp(ctx, 999)) : UiHelper.roundBorder(bg, theme.borderStrong, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 999)));
            pill.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 7), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 7));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pp.rightMargin = UiHelper.dp(ctx, 8);
            pill.setLayoutParams(pp);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onCategorySelected(cat);
                }
            });
            row.addView(pill);
        }
        scroll.addView(row);
        return scroll;
    }

    private static View buildSectionHeader(Context ctx, AppTheme theme, String title, String count, boolean weekendBadge) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 8));

        if (weekendBadge) {
            TextView badge = UiHelper.monoLabel(ctx, title, 10f, Color.WHITE, true);
            badge.setBackground(UiHelper.gradientBg(Color.parseColor("#F97316"), theme.accent, UiHelper.dp(ctx, 999)));
            badge.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 4));
            row.addView(badge);
        } else {
            row.addView(UiHelper.label(ctx, title, 17f, theme.text, true));
        }

        View flex = new View(ctx);
        flex.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(flex);

        TextView c = UiHelper.monoLabel(ctx, count, 10f, theme.textMuted, true);
        c.setBackground(UiHelper.roundBg(theme.sub, UiHelper.dp(ctx, 6)));
        c.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 3), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 3));
        row.addView(c);
        return row;
    }

    private static View buildWeekendStrip(Context ctx, AppTheme theme, List<EventItem> items, final Listener listener) {
        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setPadding(UiHelper.dp(ctx, 16), 0, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 10));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < items.size(); i++) {
            final EventItem ev = items.get(i);
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 16)));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(UiHelper.dp(ctx, 168), LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.rightMargin = UiHelper.dp(ctx, 12);
            card.setLayoutParams(cp);

            int catColor = AppTheme.categoryColor(ev.category);
            FrameLayout art = new FrameLayout(ctx);
            art.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(ctx, 78)));
            art.setBackground(UiHelper.gradientBg(UiHelper.darken(catColor), catColor, UiHelper.dp(ctx, 14)));
            if (ev.image != null && ev.image.startsWith("https://")) {
                ImageView iv = new ImageView(ctx);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                ImageLoader.load(ev.image, iv);
                art.addView(iv);
            }
            card.addView(art);

            LinearLayout body = new LinearLayout(ctx);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 10));
            body.addView(UiHelper.monoLabel(ctx, ev.category.toUpperCase(), 9f, theme.textMuted, true));
            TextView t = UiHelper.label(ctx, ev.title, 13f, theme.text, true);
            t.setSingleLine(true);
            body.addView(t);
            body.addView(UiHelper.label(ctx, Formatters.formatShortDate(ev.date), 11f, theme.textSec, false));
            TextView p = UiHelper.monoLabel(ctx, Formatters.formatPrice(ev.price), 11f, ev.price <= 0 ? theme.success : theme.text, true);
            p.setPadding(0, UiHelper.dp(ctx, 4), 0, 0);
            body.addView(p);
            card.addView(body);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onOpenEvent(ev);
                }
            });
            row.addView(card);
        }
        scroll.addView(row);
        return scroll;
    }

    private static View buildTicketCard(Context ctx, AppTheme theme, final EventItem ev, UserProfile user, boolean joined, long now, final Listener listener) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(ctx, 1), UiHelper.dp(ctx, 18)));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.setMargins(UiHelper.dp(ctx, 16), 0, UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 14));
        card.setLayoutParams(cp);

        int catColor = AppTheme.categoryColor(ev.category);
        View topBar = new View(ctx);
        topBar.setBackgroundColor(catColor);
        topBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(ctx, 4)));
        card.addView(topBar);

        FrameLayout cover = new FrameLayout(ctx);
        cover.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(ctx, 132)));
        cover.setBackground(UiHelper.gradientBg(UiHelper.darken(catColor), catColor, 0));
        if (ev.image != null && ev.image.startsWith("https://")) {
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            ImageLoader.load(ev.image, iv);
            cover.addView(iv);
        }
        if (ev.isSoldOut() && !joined) {
            FrameLayout overlay = new FrameLayout(ctx);
            overlay.setBackgroundColor(Color.argb(145, 0, 0, 0));
            overlay.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            TextView stamp = UiHelper.monoLabel(ctx, "SOLD OUT", 18f, Color.WHITE, true);
            stamp.setBackground(UiHelper.roundBorder(Color.TRANSPARENT, Color.WHITE, UiHelper.dp(ctx, 2), UiHelper.dp(ctx, 6)));
            stamp.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 4));
            stamp.setRotation(-10f);
            FrameLayout.LayoutParams stp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            overlay.addView(stamp, stp);
            cover.addView(overlay);
        } else if (joined) {
            TextView going = UiHelper.monoLabel(ctx, "GOING", 10f, Color.WHITE, true);
            going.setBackground(UiHelper.roundBg(theme.accent, UiHelper.dp(ctx, 5)));
            going.setPadding(UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 4), UiHelper.dp(ctx, 8), UiHelper.dp(ctx, 4));
            going.setRotation(6f);
            FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            gp.setMargins(0, UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 12), 0);
            cover.addView(going, gp);
        }
        card.addView(cover);

        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 8));

        LinearLayout tags = new LinearLayout(ctx);
        tags.setOrientation(LinearLayout.HORIZONTAL);
        tags.setGravity(Gravity.CENTER_VERTICAL);
        String catText = ev.category.toUpperCase() + (ev.isOnline() ? " \u00B7 ONLINE" : "");
        tags.addView(UiHelper.pill(ctx, catText, theme.sub, catColor));

        View tGap = new View(ctx);
        tGap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        tags.addView(tGap);

        if (user != null && user.isArtist() && ev.allowArtistApplications) {
            tags.addView(UiHelper.pill(ctx, "ARTISTS OPEN", Color.parseColor("#EDE9FE"), Color.parseColor("#6D28D9")));
        } else if (ev.ageRestriction != null && !ev.ageRestriction.trim().isEmpty() && !"All Ages".equalsIgnoreCase(ev.ageRestriction.trim())) {
            tags.addView(UiHelper.pill(ctx, ev.ageRestriction.toUpperCase(), Color.parseColor("#FEFCE8"), Color.parseColor("#A16207")));
        }
        body.addView(tags);

        TextView title = UiHelper.label(ctx, ev.title, 18f, ev.isSoldOut() && !joined ? theme.textMuted : theme.text, true);
        title.setPadding(0, UiHelper.dp(ctx, 8), 0, UiHelper.dp(ctx, 4));
        body.addView(title);

        String metaText = (ev.location.isEmpty() ? "TBA" : ev.location) + " \u00B7 " + Formatters.formatShortDate(ev.date) + (ev.time.isEmpty() ? "" : " \u00B7 " + ev.time);
        body.addView(UiHelper.label(ctx, metaText, 12f, theme.textSec, false));

        String chip = Formatters.countdownChip(ev.date, ev.time, now);
        if (!chip.isEmpty()) {
            LinearLayout cdRow = new LinearLayout(ctx);
            cdRow.setPadding(0, UiHelper.dp(ctx, 6), 0, 0);
            cdRow.addView(UiHelper.pill(ctx, chip, theme.accentSoft, theme.accent));
            body.addView(cdRow);
        }

        int rulesCount = ev.countRules();
        if (rulesCount > 0) {
            LinearLayout rr = new LinearLayout(ctx);
            rr.setPadding(0, UiHelper.dp(ctx, 6), 0, 0);
            rr.addView(UiHelper.pill(ctx, rulesCount + (rulesCount == 1 ? " RULE" : " RULES"), Color.parseColor("#EDE9FE"), Color.parseColor("#6D28D9")));
            body.addView(rr);
        }
        card.addView(body);

        card.addView(UiHelper.ripDivider(ctx, theme));

        LinearLayout stub = new LinearLayout(ctx);
        stub.setOrientation(LinearLayout.HORIZONTAL);
        stub.setGravity(Gravity.CENTER_VERTICAL);
        stub.setBackgroundColor(theme.sub);
        stub.setPadding(UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 10), UiHelper.dp(ctx, 14), UiHelper.dp(ctx, 12));

        TextView price = UiHelper.monoLabel(ctx, Formatters.formatPrice(ev.price), 17f, ev.price <= 0 ? theme.success : theme.text, true);
        price.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        stub.addView(price);

        String btnLabel = joined ? "GET MORE" : (ev.isSoldOut() ? "FULL" : (user != null && user.isArtist() && ev.allowArtistApplications ? "APPLY" : (ev.price <= 0 ? "GET PASS" : "VIEW")));
        int btnBg = joined ? theme.surface : (ev.isSoldOut() ? theme.sub : (ev.price <= 0 ? theme.accent : theme.text));
        int btnFg = joined ? theme.textSec : (ev.isSoldOut() ? theme.textMuted : (ev.price <= 0 ? Color.WHITE : theme.bg));
        Button btn = UiHelper.actionButton(ctx, btnLabel, btnBg, btnFg);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpenEvent(ev);
            }
        });
        stub.addView(btn);
        card.addView(stub);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpenEvent(ev);
            }
        });
        return card;
    }

    private static List<EventItem> filterEvents(List<EventItem> all, String cat, String query) {
        List<EventItem> out = new ArrayList<EventItem>();
        String q = query == null ? "" : query.trim().toLowerCase();
        for (int i = 0; i < all.size(); i++) {
            EventItem ev = all.get(i);
            boolean matchQuery = q.isEmpty() || ev.title.toLowerCase().contains(q) || ev.location.toLowerCase().contains(q);
            boolean matchCat = "ALL".equals(cat) || ("FREE".equals(cat) ? ev.price <= 0 : cat.equalsIgnoreCase(ev.category));
            if (matchQuery && matchCat) {
                out.add(ev);
            }
        }
        return out;
    }
}
