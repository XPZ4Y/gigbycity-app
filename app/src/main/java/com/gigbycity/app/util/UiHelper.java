/*
Purpose: Provide programmatic UI helpers for spacing, rounded drawables, text, and inputs.
Classes: UiHelper.
*/
package com.gigbycity.app.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class UiHelper {
    private UiHelper() {
    }

    public static int dp(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    public static GradientDrawable roundBg(int fillColor, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable roundBorder(int fillColor, int strokeColor, int strokePx, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setStroke(strokePx, strokeColor);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable gradientBg(int startColor, int endColor, int radiusPx) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] { startColor, endColor });
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static GradientDrawable dashedDivider(int color, int strokePx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.LINE);
        d.setStroke(strokePx, color, strokePx * 4, strokePx * 4);
        return d;
    }

    public static TextView label(Context ctx, String text, float sizeSp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return tv;
    }

    public static TextView monoLabel(Context ctx, String text, float sizeSp, int color, boolean bold) {
        TextView tv = label(ctx, text, sizeSp, color, bold);
        tv.setTypeface(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL);
        return tv;
    }

    public static TextView pill(Context ctx, String text, int bgColor, int fgColor) {
        TextView tv = monoLabel(ctx, text, 10f, fgColor, true);
        tv.setBackground(roundBg(bgColor, dp(ctx, 999)));
        tv.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        return tv;
    }

    public static Button actionButton(Context ctx, String text, int bgColor, int fgColor) {
        Button btn = new Button(ctx);
        btn.setText(text);
        btn.setAllCaps(true);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        btn.setTextColor(fgColor);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setBackground(roundBg(bgColor, dp(ctx, 12)));
        btn.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        btn.setStateListAnimator(null);
        return btn;
    }

    public static EditText inputField(Context ctx, String hint, AppTheme theme) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(theme.textMuted);
        et.setTextColor(theme.text);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        et.setBackground(roundBorder(theme.surface, theme.borderStrong, dp(ctx, 1), dp(ctx, 12)));
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        return et;
    }

    public static View spacer(Context ctx, int heightDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, heightDp)));
        return v;
    }

    public static View ripDivider(Context ctx, AppTheme theme) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(theme.surface);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 20)));

        View leftNotch = new View(ctx);
        leftNotch.setBackground(roundBg(theme.bg, dp(ctx, 10)));
        LinearLayout.LayoutParams lnp = new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18));
        lnp.leftMargin = -dp(ctx, 9);
        leftNotch.setLayoutParams(lnp);

        View dash = new View(ctx);
        dash.setBackground(dashedDivider(theme.borderStrong, dp(ctx, 1)));
        dash.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        LinearLayout.LayoutParams dnp = new LinearLayout.LayoutParams(0, dp(ctx, 2), 1f);
        dnp.setMargins(dp(ctx, 6), 0, dp(ctx, 6), 0);
        dash.setLayoutParams(dnp);

        View rightNotch = new View(ctx);
        rightNotch.setBackground(roundBg(theme.bg, dp(ctx, 10)));
        LinearLayout.LayoutParams rnp = new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18));
        rnp.rightMargin = -dp(ctx, 9);
        rightNotch.setLayoutParams(rnp);

        row.addView(leftNotch);
        row.addView(dash);
        row.addView(rightNotch);
        return row;
    }

    public static int darken(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[2] = Math.max(0.18f, hsv[2] * 0.42f);
        return Color.HSVToColor(hsv);
    }

    public static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }
}
