/*
Purpose: Provide Login and Signup with role selection (Fan, Artist, Organizer).
Classes: AuthActivity.
*/
package com.gigbycity.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.AuthService;
import com.gigbycity.app.net.JsonCodec;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.UiHelper;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuthActivity extends Activity {
    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String role = "user";
    private boolean signupMode = false;
    private boolean busy = false;
    private String errorText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        render();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void render() {
        AppTheme theme = AppTheme.of(store.isDarkMode());
        getWindow().setStatusBarColor(theme.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(theme.bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiHelper.dp(this, 22), UiHelper.dp(this, 36), UiHelper.dp(this, 22), UiHelper.dp(this, 32));

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.brand_logo);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiHelper.dp(this, 38), UiHelper.dp(this, 38));
        lp.rightMargin = UiHelper.dp(this, 10);
        logo.setLayoutParams(lp);
        brand.addView(logo);
        brand.addView(UiHelper.label(this, "GigByCity", 24f, theme.text, true));
        root.addView(brand);

        TextView head = UiHelper.label(this, "Find your crowd.\nSign in to go out.", 28f, theme.text, true);
        head.setPadding(0, UiHelper.dp(this, 22), 0, UiHelper.dp(this, 6));
        root.addView(head);
        root.addView(UiHelper.label(this, "Choose Fan, Artist, or Organizer for new accounts.", 13f, theme.textSec, false));

        LinearLayout roles = new LinearLayout(this);
        roles.setOrientation(LinearLayout.HORIZONTAL);
        roles.setBackground(UiHelper.roundBorder(theme.sub, theme.border, UiHelper.dp(this, 1), UiHelper.dp(this, 14)));
        roles.setPadding(UiHelper.dp(this, 4), UiHelper.dp(this, 4), UiHelper.dp(this, 4), UiHelper.dp(this, 4));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.setMargins(0, UiHelper.dp(this, 18), 0, UiHelper.dp(this, 14));
        roles.setLayoutParams(rp);
        roles.addView(roleButton(theme, "user", "Fan"));
        roles.addView(roleButton(theme, "artist", "Artist"));
        roles.addView(roleButton(theme, "organizer", "Organizer"));
        root.addView(roles);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setPadding(0, 0, 0, UiHelper.dp(this, 14));
        modeRow.addView(modeButton(theme, false, "Sign In"));
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(this, 16), 1));
        modeRow.addView(gap);
        modeRow.addView(modeButton(theme, true, "Create Account"));
        root.addView(modeRow);

        final EditText nameEt = UiHelper.inputField(this, "Full Name", theme);
        if (signupMode) {
            root.addView(nameEt);
            root.addView(UiHelper.spacer(this, 10));
        }

        final EditText emailEt = UiHelper.inputField(this, "Email Address", theme);
        emailEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        root.addView(emailEt);
        root.addView(UiHelper.spacer(this, 10));

        final EditText passEt = UiHelper.inputField(this, "Password", theme);
        passEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(passEt);
        root.addView(UiHelper.spacer(this, 12));

        if (!errorText.isEmpty()) {
            TextView err = UiHelper.label(this, errorText, 13f, theme.accent, true);
            err.setBackground(UiHelper.roundBg(theme.accentSoft, UiHelper.dp(this, 10)));
            err.setPadding(UiHelper.dp(this, 12), UiHelper.dp(this, 10), UiHelper.dp(this, 12), UiHelper.dp(this, 10));
            root.addView(err);
            root.addView(UiHelper.spacer(this, 12));
        }

        Button submit = UiHelper.actionButton(this, busy ? "Please wait..." : (signupMode ? "Create Account" : "Sign In"), theme.accent, Color.WHITE);
        submit.setEnabled(!busy);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitAuth(signupMode ? nameEt.getText().toString().trim() : "", emailEt.getText().toString().trim(), passEt.getText().toString());
            }
        });
        root.addView(submit);
        root.addView(UiHelper.spacer(this, 14));

        Button guest = UiHelper.actionButton(this, "Browse as Guest", theme.surface, theme.textSec);
        guest.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        root.addView(guest);

        scroll.addView(root);
        setContentView(scroll);
    }

    private View roleButton(AppTheme theme, final String value, String label) {
        boolean active = value.equals(role);
        TextView btn = UiHelper.label(this, label, 13f, active ? theme.text : theme.textSec, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(active ? UiHelper.roundBg(theme.surface, UiHelper.dp(this, 10)) : null);
        btn.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 10));
        btn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                role = value;
                render();
            }
        });
        return btn;
    }

    private View modeButton(AppTheme theme, final boolean isSignup, String label) {
        boolean active = signupMode == isSignup;
        TextView tv = UiHelper.label(this, label, 14f, active ? theme.accent : theme.textMuted, true);
        tv.setPadding(0, UiHelper.dp(this, 4), 0, UiHelper.dp(this, 6));
        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                signupMode = isSignup;
                errorText = "";
                render();
            }
        });
        return tv;
    }

    private void submitAuth(final String name, final String email, final String password) {
        if (email.isEmpty() || password.isEmpty() || (signupMode && name.isEmpty())) {
            errorText = "Please fill in all required fields.";
            render();
            return;
        }
        busy = true;
        errorText = "";
        render();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = signupMode
                    ? AuthService.signup(name, email, password, role)
                    : AuthService.login(email, password);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (!res.isOk()) {
                            errorText = res.messageOrDefault("Authentication failed");
                            render();
                            return;
                        }
                        try {
                            JSONObject obj = new JSONObject(res.body);
                            String token = obj.getString("token");
                            UserProfile user = JsonCodec.parseUser(obj.getJSONObject("user"));
                            store.saveToken(token);
                            store.saveUser(user);
                            Intent intent = new Intent(AuthActivity.this, MainActivity.class);
                            intent.putExtra("tab", user.isOrganizer() ? "organizer" : "feed");
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                            finish();
                        } catch (Exception e) {
                            errorText = "Invalid response from server.";
                            render();
                        }
                    }
                });
            }
        });
    }
}
