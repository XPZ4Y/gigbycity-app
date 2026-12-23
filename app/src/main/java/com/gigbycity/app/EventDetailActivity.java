/*
Purpose: Show full event details, rules, comments, tier selector, checkout, and artist application actions.
Classes: EventDetailActivity.
*/
package com.gigbycity.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gigbycity.app.config.AppConfig;
import com.gigbycity.app.model.EventComment;
import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.model.TicketTier;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.net.JsonCodec;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.Formatters;
import com.gigbycity.app.util.ImageLoader;
import com.gigbycity.app.util.UiHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EventDetailActivity extends Activity {
    private static final int REQ_CHECKOUT = 200;

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String eventId = "";
    private EventItem event;
    private int selectedTier = -1;
    private int quantity = 1;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        eventId = getIntent().getStringExtra("eventId");
        if (eventId == null || eventId.isEmpty()) {
            finish();
            return;
        }
        loadEvent();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CHECKOUT && resultCode == RESULT_OK) {
            UiHelper.toast(this, "Pass added to My Passes");
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("tab", "passes");
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void loadEvent() {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.getEvent(eventId, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            event = JsonCodec.parseEventObject(res.body);
                            if (event != null && selectedTier >= event.ticketTiers.size()) {
                                selectedTier = -1;
                            }
                            render();
                        } else {
                            UiHelper.toast(EventDetailActivity.this, res.messageOrDefault("Event not found"));
                            finish();
                        }
                    }
                });
            }
        });
    }

    private void render() {
        if (event == null) {
            return;
        }
        final AppTheme theme = AppTheme.of(store.isDarkMode());
        getWindow().setStatusBarColor(theme.bg);
        final UserProfile user = store.getUser();

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(theme.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.bg);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, UiHelper.dp(this, 96));

        int catColor = AppTheme.categoryColor(event.category);
        FrameLayout hero = new FrameLayout(this);
        hero.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 220)));
        hero.setBackground(UiHelper.gradientBg(UiHelper.darken(catColor), catColor, 0));
        if (event.image != null && event.image.startsWith("https://")) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            ImageLoader.load(event.image, iv);
            hero.addView(iv);
        }
        Button back = UiHelper.actionButton(this, "\u2190 Back", Color.argb(150, 9, 9, 11), Color.WHITE);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        bp.setMargins(UiHelper.dp(this, 14), UiHelper.dp(this, 14), 0, 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        hero.addView(back, bp);
        content.addView(hero);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 16), UiHelper.dp(this, 16), 0);

        body.addView(UiHelper.pill(this, event.category.toUpperCase() + (event.isOnline() ? " \u00B7 ONLINE" : ""), theme.accentSoft, theme.accent));
        TextView title = UiHelper.label(this, event.title, 26f, theme.text, true);
        title.setPadding(0, UiHelper.dp(this, 8), 0, UiHelper.dp(this, 10));
        body.addView(title);

        String spots = event.isUnlimited() ? "Unlimited" : Math.max(0L, event.maxAttendees - event.attendeeCount()) + " left";
        LinearLayout infoGrid = new LinearLayout(this);
        infoGrid.setOrientation(LinearLayout.HORIZONTAL);
        infoGrid.addView(infoTile(theme, "DATE", Formatters.formatShortDate(event.date) + (event.time.isEmpty() ? "" : " \u00B7 " + event.time), true));
        infoGrid.addView(infoTile(theme, "SPOTS", spots, false));
        body.addView(infoGrid);
        body.addView(UiHelper.spacer(this, 8));

        LinearLayout infoGrid2 = new LinearLayout(this);
        infoGrid2.setOrientation(LinearLayout.HORIZONTAL);
        infoGrid2.addView(infoTile(theme, "LOCATION", event.location.isEmpty() ? "TBA" : event.location, true));
        infoGrid2.addView(infoTile(theme, "HOST", event.creatorName.isEmpty() ? "GigByCity" : event.creatorName, false));
        body.addView(infoGrid2);

        if (!event.location.isEmpty() && !event.isOnline()) {
            body.addView(UiHelper.spacer(this, 8));
            Button maps = UiHelper.actionButton(this, "Open in Maps", theme.surface, theme.text);
            maps.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Uri uri = Uri.parse("geo:0,0?q=" + Uri.encode(event.location));
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                }
            });
            body.addView(maps);
        }

        if (!event.description.isEmpty()) {
            body.addView(UiHelper.spacer(this, 16));
            body.addView(UiHelper.label(this, event.description, 14f, theme.textSec, false));
        }

        if (user != null && user.isUser() && !event.ticketTiers.isEmpty()) {
            body.addView(UiHelper.spacer(this, 16));
            body.addView(UiHelper.monoLabel(this, "SELECT TIER", 10f, theme.textMuted, true));
            body.addView(UiHelper.spacer(this, 8));
            body.addView(tierRow(theme, "General", event.price, -1));
            for (int i = 0; i < event.ticketTiers.size(); i++) {
                TicketTier tier = event.ticketTiers.get(i);
                body.addView(tierRow(theme, tier.name, tier.price, i));
            }
        }

        if (user != null && user.isUser()) {
            body.addView(UiHelper.spacer(this, 10));
            LinearLayout qtyRow = new LinearLayout(this);
            qtyRow.setOrientation(LinearLayout.HORIZONTAL);
            qtyRow.setGravity(Gravity.CENTER_VERTICAL);
            qtyRow.addView(UiHelper.label(this, "Quantity", 14f, theme.text, true));
            View gap = new View(this);
            gap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
            qtyRow.addView(gap);
            Button minus = UiHelper.actionButton(this, "-", theme.surface, theme.text);
            minus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (quantity > 1) {
                        quantity--;
                        render();
                    }
                }
            });
            qtyRow.addView(minus);
            TextView qTv = UiHelper.monoLabel(this, "  " + quantity + "  ", 16f, theme.text, true);
            qtyRow.addView(qTv);
            Button plus = UiHelper.actionButton(this, "+", theme.surface, theme.text);
            plus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (quantity < AppConfig.MAX_TICKETS_PER_USER) {
                        quantity++;
                        render();
                    }
                }
            });
            qtyRow.addView(plus);
            body.addView(qtyRow);
        }

        if (event.countRules() > 0) {
            body.addView(UiHelper.spacer(this, 16));
            LinearLayout rulesBox = new LinearLayout(this);
            rulesBox.setOrientation(LinearLayout.VERTICAL);
            rulesBox.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(this, 1), UiHelper.dp(this, 14)));
            rulesBox.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14));
            rulesBox.addView(UiHelper.monoLabel(this, "RULES AND GUIDELINES", 10f, theme.accent, true));
            rulesBox.addView(UiHelper.spacer(this, 6));
            rulesBox.addView(UiHelper.label(this, event.rules, 13f, theme.textSec, false));
            body.addView(rulesBox);
        }

        if (user != null) {
            body.addView(UiHelper.spacer(this, 16));
            LinearLayout commentBox = new LinearLayout(this);
            commentBox.setOrientation(LinearLayout.VERTICAL);
            commentBox.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(this, 1), UiHelper.dp(this, 14)));
            commentBox.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14));
            commentBox.addView(UiHelper.monoLabel(this, "COMMENTS (" + event.comments.size() + ")", 10f, theme.textMuted, true));
            for (int i = 0; i < event.comments.size(); i++) {
                final EventComment c = event.comments.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, UiHelper.dp(this, 8), 0, 0);
                TextView txt = UiHelper.label(this, c.userName + ": " + c.text, 12f, theme.textSec, false);
                txt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(txt);
                if (user.id.equals(c.userId)) {
                    TextView del = UiHelper.monoLabel(this, "DEL", 10f, theme.accent, true);
                    del.setPadding(UiHelper.dp(this, 8), 0, 0, 0);
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            deleteComment(c.id);
                        }
                    });
                    row.addView(del);
                }
                commentBox.addView(row);
            }
            commentBox.addView(UiHelper.spacer(this, 10));
            final EditText commentInput = UiHelper.inputField(this, "Write a comment...", theme);
            commentBox.addView(commentInput);
            commentBox.addView(UiHelper.spacer(this, 8));
            Button postBtn = UiHelper.actionButton(this, "Post Comment", theme.text, theme.bg);
            postBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    postComment(commentInput.getText().toString().trim());
                }
            });
            commentBox.addView(postBtn);
            body.addView(commentBox);
        }

        content.addView(body);
        scroll.addView(content);
        frame.addView(scroll);

        frame.addView(buildCheckoutBar(theme, user), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        setContentView(frame);
    }

    private View buildCheckoutBar(AppTheme theme, final UserProfile user) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(UiHelper.roundBorder(theme.dockBg, theme.borderStrong, UiHelper.dp(this, 1), 0));
        bar.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 12), UiHelper.dp(this, 16), UiHelper.dp(this, 16));

        double unitPrice = currentUnitPrice();
        double total = unitPrice * quantity;

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (user == null) {
            left.addView(UiHelper.label(this, "Sign in to continue", 14f, theme.text, true));
        } else if (user.isArtist()) {
            left.addView(UiHelper.label(this, event.allowArtistApplications ? "Applications open" : "Closed to artists", 13f, theme.text, true));
        } else if (user.isOrganizer()) {
            left.addView(UiHelper.label(this, user.id.equals(event.creatorId) ? "Your event" : "Organizer view", 13f, theme.text, true));
        } else {
            left.addView(UiHelper.monoLabel(this, quantity + (quantity == 1 ? " PASS \u00B7 TOTAL" : " PASSES \u00B7 TOTAL"), 9f, theme.textMuted, true));
            left.addView(UiHelper.monoLabel(this, Formatters.formatPrice(total), 19f, total <= 0 ? theme.success : theme.text, true));
        }
        bar.addView(left);

        if (user == null) {
            Button btn = UiHelper.actionButton(this, "Sign In", theme.accent, Color.WHITE);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(EventDetailActivity.this, AuthActivity.class));
                }
            });
            bar.addView(btn);
        } else if (user.isArtist()) {
            boolean applied = user.hasApplied(event.id);
            Button btn = UiHelper.actionButton(this, applied ? "Applied" : "Apply", theme.accent, Color.WHITE);
            btn.setEnabled(!busy && event.allowArtistApplications && !applied);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    applyArtist();
                }
            });
            bar.addView(btn);
        } else if (user.isOrganizer()) {
            Button btn = UiHelper.actionButton(this, user.id.equals(event.creatorId) ? "Scan QR" : "Host Console", theme.text, theme.bg);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (user.id.equals(event.creatorId)) {
                        Intent intent = new Intent(EventDetailActivity.this, ScannerActivity.class);
                        intent.putExtra("eventId", event.id);
                        intent.putExtra("eventTitle", event.title);
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(EventDetailActivity.this, MainActivity.class);
                        intent.putExtra("tab", "organizer");
                        startActivity(intent);
                    }
                }
            });
            bar.addView(btn);
        } else {
            Button btn = UiHelper.actionButton(this, busy ? "Wait..." : (total <= 0 ? "Join Free" : "Buy Pass"), theme.accent, Color.WHITE);
            btn.setEnabled(!busy && !event.isSoldOut());
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (currentUnitPrice() <= 0) {
                        joinFree();
                    } else {
                        Intent intent = new Intent(EventDetailActivity.this, CheckoutActivity.class);
                        intent.putExtra("eventId", event.id);
                        intent.putExtra("quantity", quantity);
                        intent.putExtra("tierIndex", selectedTier);
                        startActivityForResult(intent, REQ_CHECKOUT);
                    }
                }
            });
            bar.addView(btn);
        }
        return bar;
    }

    private View tierRow(AppTheme theme, String tierName, double price, final int tierIdx) {
        boolean active = tierIdx == selectedTier;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(UiHelper.roundBorder(active ? theme.accentSoft : theme.surface, active ? theme.accent : theme.borderStrong, UiHelper.dp(this, active ? 2 : 1), UiHelper.dp(this, 12)));
        row.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 12), UiHelper.dp(this, 14), UiHelper.dp(this, 12));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.bottomMargin = UiHelper.dp(this, 8);
        row.setLayoutParams(tp);
        TextView name = UiHelper.label(this, tierName, 14f, theme.text, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(name);
        row.addView(UiHelper.monoLabel(this, Formatters.formatPrice(price), 14f, price <= 0 ? theme.success : theme.text, true));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTier = tierIdx;
                render();
            }
        });
        return row;
    }

    private double currentUnitPrice() {
        if (!event.ticketTiers.isEmpty() && selectedTier >= 0 && selectedTier < event.ticketTiers.size()) {
            return event.ticketTiers.get(selectedTier).price;
        }
        return event.price;
    }

    private View infoTile(AppTheme theme, String key, String val, boolean marginRight) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(this, 1), UiHelper.dp(this, 12)));
        tile.setPadding(UiHelper.dp(this, 12), UiHelper.dp(this, 10), UiHelper.dp(this, 12), UiHelper.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (marginRight) {
            lp.rightMargin = UiHelper.dp(this, 8);
        }
        tile.setLayoutParams(lp);
        tile.addView(UiHelper.monoLabel(this, key, 9f, theme.textMuted, true));
        tile.addView(UiHelper.label(this, val, 13f, theme.text, true));
        return tile;
    }

    private void joinFree() {
        busy = true;
        render();
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.joinFree(event.id, quantity, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (res.isOk()) {
                            UiHelper.toast(EventDetailActivity.this, "Joined successfully");
                            Intent intent = new Intent(EventDetailActivity.this, MainActivity.class);
                            intent.putExtra("tab", "passes");
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            startActivity(intent);
                            finish();
                        } else {
                            UiHelper.toast(EventDetailActivity.this, res.messageOrDefault("Join failed"));
                            render();
                        }
                    }
                });
            }
        });
    }

    private void applyArtist() {
        busy = true;
        render();
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.applyArtist(event.id, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (res.isOk()) {
                            UserProfile user = store.getUser();
                            if (user != null && !user.appliedEvents.contains(event.id)) {
                                user.appliedEvents.add(event.id);
                                store.saveUser(user);
                            }
                            UiHelper.toast(EventDetailActivity.this, "Application submitted");
                        } else {
                            UiHelper.toast(EventDetailActivity.this, res.messageOrDefault("Application failed"));
                        }
                        render();
                    }
                });
            }
        });
    }

    private void postComment(final String text) {
        if (text.isEmpty()) {
            return;
        }
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.addComment(event.id, text, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            loadEvent();
                        } else {
                            UiHelper.toast(EventDetailActivity.this, res.messageOrDefault("Comment failed"));
                        }
                    }
                });
            }
        });
    }

    private void deleteComment(final String commentId) {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.deleteComment(event.id, commentId, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            loadEvent();
                        } else {
                            UiHelper.toast(EventDetailActivity.this, res.messageOrDefault("Delete failed"));
                        }
                    }
                });
            }
        });
    }
}
