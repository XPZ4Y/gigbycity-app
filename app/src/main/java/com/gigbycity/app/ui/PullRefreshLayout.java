/*
Purpose: Provide a zero-dependency pull-down-to-refresh container with a Crimson Elastic Pill indicator.
Intercepts downward drags only when the child ScrollView is at scroll position zero.
Classes: PullRefreshLayout.
*/
package com.gigbycity.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.UiHelper;

public class PullRefreshLayout extends FrameLayout {
    public interface OnRefreshListener {
        void onRefresh();
    }

    private final ScrollView scrollView;
    private final LinearLayout pill;
    private final ProgressBar spinner;
    private final TextView label;
    private final int touchSlop;
    private final int triggerPx;
    private final int maxPullPx;

    private OnRefreshListener listener;
    private boolean enabled = true;
    private boolean refreshing = false;
    private boolean dragging = false;
    private float startX = 0f;
    private float startY = 0f;
    private float pullOffset = 0f;
    private String idleText = "PULL TO REFRESH";
    private String refreshingText = "REFRESHING...";

    public PullRefreshLayout(Context context, ScrollView scrollView, AppTheme theme) {
        super(context);
        this.scrollView = scrollView;
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.triggerPx = UiHelper.dp(context, 68);
        this.maxPullPx = UiHelper.dp(context, 108);

        addView(scrollView, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(UiHelper.dp(context, 14), UiHelper.dp(context, 8), UiHelper.dp(context, 16), UiHelper.dp(context, 8));
        pill.setElevation(UiHelper.dp(context, 8));
        pill.setVisibility(GONE);

        spinner = new ProgressBar(context);
        spinner.setIndeterminate(true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(UiHelper.dp(context, 16), UiHelper.dp(context, 16));
        sp.rightMargin = UiHelper.dp(context, 8);
        spinner.setLayoutParams(sp);
        pill.addView(spinner);

        label = UiHelper.monoLabel(context, idleText, 10f, theme.accent, true);
        pill.addView(label);

        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        pp.topMargin = UiHelper.dp(context, 12);
        addView(pill, pp);

        applyTheme(theme);
    }

    public void applyTheme(AppTheme theme) {
        setBackgroundColor(theme.bg);
        pill.setBackground(UiHelper.roundBorder(theme.surface, Color.argb(60, 230, 25, 25), UiHelper.dp(getContext(), 1), UiHelper.dp(getContext(), 999)));
        spinner.getIndeterminateDrawable().setColorFilter(theme.accent, PorterDuff.Mode.SRC_IN);
        label.setTextColor(theme.accent);
    }

    public void setOnRefreshListener(OnRefreshListener listener) {
        this.listener = listener;
    }

    public void setPullEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled && !refreshing) {
            collapse();
        }
    }

    public void setIdleLabel(String text) {
        this.idleText = text;
        if (!refreshing && pullOffset < triggerPx) {
            label.setText(text);
        }
    }

    public void setRefreshing(boolean active) {
        if (active) {
            refreshing = true;
            pill.setVisibility(VISIBLE);
            spinner.setVisibility(VISIBLE);
            label.setText(refreshingText);
            pill.setTranslationY(UiHelper.dp(getContext(), 48));
            scrollView.setTranslationY(UiHelper.dp(getContext(), 56));
            return;
        }
        if (!refreshing) {
            collapse();
            return;
        }
        refreshing = false;
        spinner.setVisibility(GONE);
        label.setText("UPDATED");
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!refreshing && !dragging) {
                    collapse();
                }
            }
        }, 420L);
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!enabled || refreshing) {
            return false;
        }
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            startX = ev.getX();
            startY = ev.getY();
            dragging = false;
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (scrollView.getScrollY() > 0) {
                return false;
            }
            float dx = ev.getX() - startX;
            float dy = ev.getY() - startY;
            if (dy > touchSlop && dy > Math.abs(dx) * 1.4f) {
                dragging = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!enabled || refreshing) {
            return false;
        }
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            float rawDy = Math.max(0f, ev.getY() - startY);
            pullOffset = Math.min(maxPullPx, rawDy * 0.55f);
            updatePullVisuals(pullOffset);
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            dragging = false;
            if (pullOffset >= triggerPx && listener != null) {
                setRefreshing(true);
                listener.onRefresh();
            } else {
                collapse();
            }
            return true;
        }
        return super.onTouchEvent(ev);
    }

    private void updatePullVisuals(float offsetPx) {
        if (offsetPx <= 4f) {
            pill.setVisibility(GONE);
            scrollView.setTranslationY(0f);
            return;
        }
        pill.setVisibility(VISIBLE);
        spinner.setVisibility(GONE);
        label.setText(offsetPx >= triggerPx ? "RELEASE TO REFRESH" : idleText);
        pill.setTranslationY(Math.min(offsetPx * 0.72f, UiHelper.dp(getContext(), 54)));
        scrollView.setTranslationY(offsetPx * 0.65f);
    }

    private void collapse() {
        pullOffset = 0f;
        dragging = false;
        scrollView.animate().translationY(0f).setDuration(220L).start();
        pill.animate().translationY(-UiHelper.dp(getContext(), 20)).setDuration(180L).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (!refreshing && !dragging) {
                    pill.setVisibility(GONE);
                    pill.setTranslationY(0f);
                    label.setText(idleText);
                }
            }
        }).start();
    }
}
