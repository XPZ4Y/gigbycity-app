/*
Purpose: Host the main GigByCity application shell with floating dock, pull-to-refresh, live search, and live pass countdowns.
Classes: MainActivity.
*/
package com.gigbycity.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gigbycity.app.config.AppConfig;
import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.model.MyTicket;
import com.gigbycity.app.model.SavedAccount;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.AuthService;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.net.JsonCodec;
import com.gigbycity.app.net.TicketService;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.ui.AccountSwitcherDialog;
import com.gigbycity.app.ui.FeedViewBuilder;
import com.gigbycity.app.ui.OrganizerViewBuilder;
import com.gigbycity.app.ui.PassesViewBuilder;
import com.gigbycity.app.ui.ProfileViewBuilder;
import com.gigbycity.app.ui.PullRefreshLayout;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.Formatters;
import com.gigbycity.app.util.UiHelper;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String TAB_FEED = "feed";
    private static final String TAB_PASSES = "passes";
    private static final String TAB_ORGANIZER = "organizer";
    private static final String TAB_PROFILE = "profile";

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler tickerHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickerRunnable = new Runnable() {
        @Override
        public void run() {
            updatePassCountdowns();
            tickerHandler.postDelayed(this, 1000L);
        }
    };

    private FrameLayout rootFrame;
    private PullRefreshLayout pullRefresh;
    private ScrollView scrollView;
    private LinearLayout dockHost;
    private FeedViewBuilder.FeedHandle feedHandle;
    private PassesViewBuilder.PassesHandle passesHandle;

    private String currentTab = TAB_FEED;
    private String selectedCategory = "ALL";
    private String searchQuery = "";
    private int feedPage = 1;
    private boolean hasMoreEvents = true;
    private boolean eventsLoading = false;
    private boolean organizerLoading = false;
    private boolean passesOffline = false;
    private boolean pullFeedPending = false;
    private boolean pullPassesPending = false;
    private boolean pullOrganizerPending = false;
    private boolean tickerRunning = false;
    private int sessionEpoch = 0;

    private List<EventItem> feedEvents = new ArrayList<EventItem>();
    private List<EventItem> myEvents = new ArrayList<EventItem>();
    private List<MyTicket> myTickets = new ArrayList<MyTicket>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        myTickets = store.loadCachedTickets();

        rootFrame = new FrameLayout(this);
        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        AppTheme theme = AppTheme.of(store.isDarkMode());
        pullRefresh = new PullRefreshLayout(this, scrollView, theme);
        pullRefresh.setOnRefreshListener(new PullRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                if (TAB_PASSES.equals(currentTab)) {
                    pullPassesPending = true;
                    refreshTickets();
                } else if (TAB_FEED.equals(currentTab)) {
                    pullFeedPending = true;
                    loadFeedEvents(true);
                    refreshTickets();
                } else if (TAB_ORGANIZER.equals(currentTab)) {
                    pullOrganizerPending = true;
                    loadMyEvents();
                } else {
                    pullRefresh.setRefreshing(false);
                }
            }
        });
        rootFrame.addView(pullRefresh, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        dockHost = new LinearLayout(this);
        dockHost.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        dp.bottomMargin = UiHelper.dp(this, 16);
        rootFrame.addView(dockHost, dp);

        setContentView(rootFrame);

        String requestedTab = getIntent().getStringExtra("tab");
        if (requestedTab != null && !requestedTab.isEmpty()) {
            currentTab = requestedTab;
        }

        renderCurrent();
        syncInitialData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store != null) {
            myTickets = store.loadCachedTickets();
            renderCurrent();
            refreshTickets();
            UserProfile user = store.getUser();
            if (TAB_ORGANIZER.equals(currentTab) && user != null && user.isOrganizer()) {
                loadMyEvents();
            }
            syncTickerState();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTicker();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTicker();
        executor.shutdownNow();
    }

    private void syncTickerState() {
        if (TAB_PASSES.equals(currentTab) && passesHandle != null && !passesHandle.bindings.isEmpty()) {
            startTicker();
        } else {
            stopTicker();
        }
    }

    private void startTicker() {
        if (tickerRunning) {
            return;
        }
        tickerRunning = true;
        tickerHandler.postDelayed(tickerRunnable, 1000L);
    }

    private void stopTicker() {
        tickerRunning = false;
        tickerHandler.removeCallbacks(tickerRunnable);
    }

    private void updatePassCountdowns() {
        if (!TAB_PASSES.equals(currentTab) || passesHandle == null) {
            stopTicker();
            return;
        }
        long now = System.currentTimeMillis();
        boolean expiredAny = false;
        for (int i = 0; i < passesHandle.bindings.size(); i++) {
            PassesViewBuilder.CountdownBinding b = passesHandle.bindings.get(i);
            long[] cd = Formatters.countdownParts(b.ticket.eventDate, b.ticket.eventTime, now);
            if (cd == null) {
                expiredAny = true;
                break;
            }
            for (int k = 0; k < 4; k++) {
                b.digits[k].setText(Formatters.pad2(cd[k]));
            }
        }
        if (expiredAny) {
            renderCurrent();
        }
    }

    private void syncInitialData() {
        loadFeedEvents(true);
        if (store.isLoggedIn()) {
            refreshMe();
            refreshTickets();
            UserProfile user = store.getUser();
            if (user != null && user.isOrganizer()) {
                loadMyEvents();
            }
        }
    }

    private void refreshMe() {
        final String token = store.getToken();
        if (token.isEmpty()) {
            return;
        }
        final int epoch = sessionEpoch;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = AuthService.getMe(token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (epoch != sessionEpoch) {
                            return;
                        }
                        if (res.isOk()) {
                            UserProfile user = JsonCodec.parseUserObject(res.body);
                            if (user != null) {
                                store.saveUser(user);
                                if (user.isOrganizer() && myEvents.isEmpty()) {
                                    loadMyEvents();
                                }
                                renderCurrent();
                            }
                        } else if (res.isUnauthorized()) {
                            UserProfile current = store.getUser();
                            String label = current != null && !current.name.isEmpty() ? current.name : "account";
                            store.markActiveExpired();
                            UiHelper.toast(MainActivity.this, "Session expired for " + label + ". Tap RE-LOGIN.");
                            renderCurrent();
                        }
                    }
                });
            }
        });
    }

    private void loadFeedEvents(final boolean reset) {
        if (eventsLoading) {
            if (pullFeedPending) {
                pullFeedPending = false;
                pullRefresh.setRefreshing(false);
            }
            return;
        }
        eventsLoading = true;
        final int epoch = sessionEpoch;
        final int targetPage = reset ? 1 : feedPage + 1;
        final String token = store.getToken();
        if (TAB_FEED.equals(currentTab) && feedHandle != null) {
            updateFeedDynamicOnly();
        }
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.listEvents(targetPage, AppConfig.FEED_PAGE_SIZE, false, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (epoch != sessionEpoch) {
                            return;
                        }
                        eventsLoading = false;
                        if (res.isOk()) {
                            List<EventItem> batch = JsonCodec.parseEvents(res.body);
                            if (reset) {
                                feedEvents = batch;
                                feedPage = 1;
                            } else {
                                feedEvents.addAll(batch);
                                feedPage = targetPage;
                            }
                            hasMoreEvents = batch.size() >= AppConfig.FEED_PAGE_SIZE;
                        } else {
                            UiHelper.toast(MainActivity.this, res.messageOrDefault("Failed to load events"));
                        }
                        if (pullFeedPending) {
                            pullFeedPending = false;
                            pullRefresh.setRefreshing(false);
                        }
                        if (TAB_FEED.equals(currentTab) && feedHandle != null) {
                            updateFeedDynamicOnly();
                        } else {
                            renderCurrent();
                        }
                    }
                });
            }
        });
    }

    private void refreshTickets() {
        final String token = store.getToken();
        if (token.isEmpty()) {
            if (pullPassesPending) {
                pullPassesPending = false;
                pullRefresh.setRefreshing(false);
            }
            return;
        }
        final int epoch = sessionEpoch;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = TicketService.getMyTickets(token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (epoch != sessionEpoch) {
                            return;
                        }
                        if (res.isOk()) {
                            store.saveTicketsRaw(res.body);
                            myTickets = JsonCodec.parseTickets(res.body);
                            passesOffline = false;
                        } else if (res.statusCode == 0 && store.hasCachedTickets()) {
                            myTickets = store.loadCachedTickets();
                            passesOffline = true;
                        }
                        if (pullPassesPending) {
                            pullPassesPending = false;
                            pullRefresh.setRefreshing(false);
                        }
                        AppTheme theme = AppTheme.of(store.isDarkMode());
                        renderDock(theme, store.getUser());
                        if (TAB_PASSES.equals(currentTab)) {
                            renderCurrent();
                        } else if (TAB_FEED.equals(currentTab) && feedHandle != null) {
                            updateFeedDynamicOnly();
                        }
                    }
                });
            }
        });
    }

    private void loadMyEvents() {
        final String token = store.getToken();
        if (token.isEmpty() || organizerLoading) {
            if (pullOrganizerPending) {
                pullOrganizerPending = false;
                pullRefresh.setRefreshing(false);
            }
            return;
        }
        final int epoch = sessionEpoch;
        organizerLoading = true;
        if (!pullOrganizerPending) {
            renderCurrent();
        }
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.listEvents(1, AppConfig.ORGANIZER_LIMIT, true, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (epoch != sessionEpoch) {
                            return;
                        }
                        organizerLoading = false;
                        if (pullOrganizerPending) {
                            pullOrganizerPending = false;
                            pullRefresh.setRefreshing(false);
                        }
                        if (res.isOk()) {
                            myEvents = JsonCodec.parseEvents(res.body);
                        } else {
                            UiHelper.toast(MainActivity.this, res.messageOrDefault("Failed to load organizer events"));
                        }
                        renderCurrent();
                    }
                });
            }
        });
    }

    private FeedViewBuilder.Listener feedListener() {
        return new FeedViewBuilder.Listener() {
            @Override
            public void onOpenEvent(EventItem event) {
                openEvent(event);
            }

            @Override
            public void onCategorySelected(String category) {
                selectedCategory = category;
                updateFeedDynamicOnly();
            }

            @Override
            public void onSearchChanged(String query) {
                searchQuery = query;
                updateFeedDynamicOnly();
            }

            @Override
            public void onLoadMore() {
                loadFeedEvents(false);
            }

            @Override
            public void onOpenProfile() {
                if (store.getAccounts().isEmpty()) {
                    openAuth();
                } else {
                    AccountSwitcherDialog.show(MainActivity.this, AppTheme.of(store.isDarkMode()), store, new AccountSwitcherDialog.Listener() {
                        @Override
                        public void onSelectAccount(SavedAccount account) {
                            handleSelectAccount(account);
                        }

                        @Override
                        public void onAddAccount() {
                            openAddAccount("", "");
                        }
                    });
                }
            }
        };
    }

    private void updateFeedDynamicOnly() {
        if (feedHandle == null) {
            return;
        }
        AppTheme theme = AppTheme.of(store.isDarkMode());
        Set<String> joinedIds = new HashSet<String>();
        for (int i = 0; i < myTickets.size(); i++) {
            joinedIds.add(myTickets.get(i).eventId);
        }
        FeedViewBuilder.populateDynamic(this, feedHandle, theme, store.getUser(), feedEvents, joinedIds,
            selectedCategory, searchQuery, eventsLoading, hasMoreEvents, feedListener());
    }

    private void renderCurrent() {
        AppTheme theme = AppTheme.of(store.isDarkMode());
        rootFrame.setBackgroundColor(theme.bg);
        scrollView.setBackgroundColor(theme.bg);
        pullRefresh.applyTheme(theme);
        getWindow().setStatusBarColor(theme.bg);
        UserProfile user = store.getUser();

        if (TAB_ORGANIZER.equals(currentTab) && (user == null || !user.isOrganizer())) {
            currentTab = TAB_FEED;
        }

        boolean allowPull = TAB_FEED.equals(currentTab) || TAB_PASSES.equals(currentTab) || TAB_ORGANIZER.equals(currentTab);
        pullRefresh.setPullEnabled(allowPull);
        if (TAB_PASSES.equals(currentTab)) {
            pullRefresh.setIdleLabel("PULL TO REFRESH PASSES");
        } else if (TAB_ORGANIZER.equals(currentTab)) {
            pullRefresh.setIdleLabel("PULL TO REFRESH EVENTS");
        } else {
            pullRefresh.setIdleLabel("PULL TO REFRESH");
        }

        feedHandle = null;
        passesHandle = null;
        scrollView.removeAllViews();

        if (TAB_PASSES.equals(currentTab)) {
            passesHandle = PassesViewBuilder.build(this, theme, store.isLoggedIn(), passesOffline, myTickets,
                user != null ? user.name : "", new PassesViewBuilder.Listener() {
                    @Override
                    public void onDiscoverEvents() {
                        currentTab = TAB_FEED;
                        renderCurrent();
                    }

                    @Override
                    public void onLoginPrompt() {
                        openAuth();
                    }
                });
            scrollView.addView(passesHandle.root);
        } else if (TAB_ORGANIZER.equals(currentTab)) {
            scrollView.addView(OrganizerViewBuilder.build(this, theme, myEvents, organizerLoading, new OrganizerViewBuilder.Listener() {
                @Override
                public void onCreateEvent() {
                    startActivity(new Intent(MainActivity.this, EventFormActivity.class));
                }

                @Override
                public void onEditEvent(EventItem event) {
                    Intent intent = new Intent(MainActivity.this, EventFormActivity.class);
                    intent.putExtra("eventId", event.id);
                    startActivity(intent);
                }

                @Override
                public void onDeleteEvent(EventItem event) {
                    confirmDelete(event);
                }

                @Override
                public void onScanEvent(EventItem event) {
                    Intent intent = new Intent(MainActivity.this, ScannerActivity.class);
                    intent.putExtra("eventId", event.id);
                    intent.putExtra("eventTitle", event.title);
                    startActivity(intent);
                }

                @Override
                public void onOpenEvent(EventItem event) {
                    openEvent(event);
                }
            }));
        } else if (TAB_PROFILE.equals(currentTab)) {
            scrollView.addView(ProfileViewBuilder.build(this, theme, store, user, myTickets.size(), new ProfileViewBuilder.Listener() {
                @Override
                public void onSaveProfile(String name, String phone, String city) {
                    saveProfile(name, phone, city);
                }

                @Override
                public void onToggleDarkMode(boolean dark) {
                    store.setDarkMode(dark);
                    renderCurrent();
                }

                @Override
                public void onLogout() {
                    performLogout();
                }

                @Override
                public void onLogoutAll() {
                    performLogoutAll();
                }

                @Override
                public void onLogin() {
                    openAuth();
                }

                @Override
                public void onSelectAccount(SavedAccount account) {
                    handleSelectAccount(account);
                }

                @Override
                public void onAddAccount() {
                    openAddAccount("", "");
                }
            }));
        } else {
            Set<String> joinedIds = new HashSet<String>();
            for (int i = 0; i < myTickets.size(); i++) {
                joinedIds.add(myTickets.get(i).eventId);
            }
            feedHandle = FeedViewBuilder.buildShell(this, theme, user, feedEvents, joinedIds, selectedCategory,
                searchQuery, eventsLoading, hasMoreEvents, feedListener());
            scrollView.addView(feedHandle.root);
        }
        renderDock(theme, user);
        syncTickerState();
    }

    private void renderDock(AppTheme theme, UserProfile user) {
        dockHost.removeAllViews();
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setBackground(UiHelper.roundBorder(theme.dockBg, theme.borderStrong, UiHelper.dp(this, 1), UiHelper.dp(this, 999)));
        dock.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 6), UiHelper.dp(this, 8), UiHelper.dp(this, 6));
        dock.setElevation(UiHelper.dp(this, 8));

        dock.addView(dockItem(theme, TAB_FEED, "FEED", 0));
        dock.addView(dockItem(theme, TAB_PASSES, "PASSES", myTickets.size()));
        if (user != null && user.isOrganizer()) {
            dock.addView(dockItem(theme, TAB_ORGANIZER, "HOST", 0));
        }
        dock.addView(dockItem(theme, TAB_PROFILE, "ME", 0));
        dockHost.addView(dock);
    }

    private View dockItem(AppTheme theme, final String tab, String label, int badgeCount) {
        boolean active = tab.equals(currentTab);
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(UiHelper.roundBg(active ? theme.text : Color.TRANSPARENT, UiHelper.dp(this, 999)));
        btn.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 10), UiHelper.dp(this, 14), UiHelper.dp(this, 10));
        btn.addView(UiHelper.monoLabel(this, label, 10f, active ? theme.bg : theme.textSec, true));
        if (badgeCount > 0) {
            TextView badge = UiHelper.monoLabel(this, badgeCount > 9 ? "9+" : String.valueOf(badgeCount), 9f, Color.WHITE, true);
            badge.setBackground(UiHelper.roundBg(theme.accent, UiHelper.dp(this, 999)));
            badge.setPadding(UiHelper.dp(this, 5), UiHelper.dp(this, 1), UiHelper.dp(this, 5), UiHelper.dp(this, 1));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            bp.leftMargin = UiHelper.dp(this, 5);
            badge.setLayoutParams(bp);
            btn.addView(badge);
        }
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentTab = tab;
                if (TAB_ORGANIZER.equals(tab) && myEvents.isEmpty()) {
                    loadMyEvents();
                }
                renderCurrent();
                scrollView.scrollTo(0, 0);
            }
        });
        return btn;
    }

    private void openEvent(EventItem ev) {
        Intent intent = new Intent(this, EventDetailActivity.class);
        intent.putExtra("eventId", ev.id);
        startActivity(intent);
    }

    private void openAuth() {
        startActivity(new Intent(this, AuthActivity.class));
    }

    private void openAddAccount(String prefillEmail, String prefillRole) {
        if (prefillEmail.isEmpty() && !store.canAddMoreAccounts()) {
            UiHelper.toast(this, "Maximum " + SessionStore.MAX_ACCOUNTS + " accounts saved. Log out one first.");
            return;
        }
        Intent intent = new Intent(this, AuthActivity.class);
        intent.putExtra("addAccount", true);
        if (!prefillEmail.isEmpty()) {
            intent.putExtra("prefillEmail", prefillEmail);
        }
        if (!prefillRole.isEmpty()) {
            intent.putExtra("prefillRole", prefillRole);
        }
        startActivity(intent);
    }

    private void handleSelectAccount(SavedAccount account) {
        if (account == null) {
            return;
        }
        if (account.expired) {
            String email = account.user != null ? account.user.email : "";
            String role = account.user != null ? account.user.role : "user";
            openAddAccount(email, role);
            return;
        }
        if (account.userId.equals(store.getActiveAccountId())) {
            return;
        }
        if (!store.switchTo(account.userId)) {
            UiHelper.toast(this, "Could not switch account");
            return;
        }
        sessionEpoch++;
        eventsLoading = false;
        organizerLoading = false;
        feedEvents.clear();
        myEvents.clear();
        selectedCategory = "ALL";
        searchQuery = "";
        feedPage = 1;
        hasMoreEvents = true;
        passesOffline = false;
        myTickets = store.loadCachedTickets();
        UserProfile switched = store.getUser();
        currentTab = (switched != null && switched.isOrganizer()) ? TAB_ORGANIZER : TAB_FEED;
        UiHelper.toast(this, "Switched to " + (switched != null && !switched.name.isEmpty() ? switched.name : "account"));
        renderCurrent();
        syncInitialData();
    }

    private void saveProfile(final String name, final String phone, final String city) {
        final String token = store.getToken();
        if (token.isEmpty()) {
            return;
        }
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = AuthService.updateMe(token, name, phone, city);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            try {
                                JSONObject obj = new JSONObject(res.body);
                                UserProfile user = JsonCodec.parseUser(obj.getJSONObject("user"));
                                store.saveUser(user);
                                UiHelper.toast(MainActivity.this, "Profile saved");
                                renderCurrent();
                            } catch (Exception e) {
                                UiHelper.toast(MainActivity.this, "Profile updated");
                            }
                        } else {
                            UiHelper.toast(MainActivity.this, res.messageOrDefault("Update failed"));
                        }
                    }
                });
            }
        });
    }

    private void performLogout() {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                if (!token.isEmpty()) {
                    AuthService.logout(token);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        SavedAccount next = store.removeActiveAccount();
                        sessionEpoch++;
                        eventsLoading = false;
                        organizerLoading = false;
                        myEvents.clear();
                        feedEvents.clear();
                        selectedCategory = "ALL";
                        searchQuery = "";
                        myTickets = store.loadCachedTickets();
                        passesOffline = false;
                        if (next != null && !next.expired) {
                            currentTab = (next.user != null && next.user.isOrganizer()) ? TAB_ORGANIZER : TAB_FEED;
                            UiHelper.toast(MainActivity.this, "Switched to " + (next.user != null ? next.user.name : "next account"));
                            renderCurrent();
                            syncInitialData();
                        } else {
                            currentTab = TAB_FEED;
                            UiHelper.toast(MainActivity.this, "Logged out");
                            renderCurrent();
                            loadFeedEvents(true);
                        }
                    }
                });
            }
        });
    }

    private void performLogoutAll() {
        final List<SavedAccount> all = store.getAccounts();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < all.size(); i++) {
                    if (!all.get(i).token.isEmpty()) {
                        AuthService.logout(all.get(i).token);
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        store.clearAllAccounts();
                        sessionEpoch++;
                        eventsLoading = false;
                        organizerLoading = false;
                        myTickets.clear();
                        myEvents.clear();
                        feedEvents.clear();
                        selectedCategory = "ALL";
                        searchQuery = "";
                        currentTab = TAB_FEED;
                        UiHelper.toast(MainActivity.this, "Signed out of all accounts");
                        renderCurrent();
                        loadFeedEvents(true);
                    }
                });
            }
        });
    }

    private void confirmDelete(final EventItem event) {
        new AlertDialog.Builder(this)
            .setTitle("Delete event?")
            .setMessage("Remove \"" + event.title + "\" permanently?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    deleteEvent(event.id);
                }
            })
            .show();
    }

    private void deleteEvent(final String eventId) {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.deleteEvent(eventId, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            UiHelper.toast(MainActivity.this, "Event deleted");
                            loadMyEvents();
                            loadFeedEvents(true);
                        } else {
                            UiHelper.toast(MainActivity.this, res.messageOrDefault("Delete failed"));
                        }
                    }
                });
            }
        });
    }
}
