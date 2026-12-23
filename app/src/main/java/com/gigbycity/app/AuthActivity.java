/*
Purpose: Provide email login, signup, and Google Sign-In with role selection (Fan, Artist, Organizer).
Fetches the Web OAuth client ID dynamically from GET /api/auth/config and verifies ID tokens via POST /api/auth/google.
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
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuthActivity extends Activity {
    private static final int REQ_GOOGLE_SIGNIN = 401;

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String role = "user";
    private String prefillEmail = "";
    private boolean addAccountMode = false;
    private boolean signupMode = false;
    private boolean busy = false;
    private String errorText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        addAccountMode = getIntent().getBooleanExtra("addAccount", false);
        String extraEmail = getIntent().getStringExtra("prefillEmail");
        if (extraEmail != null) {
            prefillEmail = extraEmail;
        }
        String extraRole = getIntent().getStringExtra("prefillRole");
        if (extraRole != null && !extraRole.trim().isEmpty()) {
            role = extraRole;
        }
        render();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_GOOGLE_SIGNIN) {
            return;
        }
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            String idToken = account != null ? account.getIdToken() : null;
            if (idToken == null || idToken.trim().isEmpty()) {
                busy = false;
                errorText = "Google did not return an ID token.";
                render();
                return;
            }
            submitGoogleToken(idToken);
        } catch (ApiException e) {
            busy = false;
            int code = e.getStatusCode();
            if (code == 12501) {
                errorText = "Google Sign-In cancelled.";
            } else if (code == 10) {
                errorText = "Google OAuth config mismatch (SHA-1 or package name).";
            } else {
                errorText = "Google Sign-In failed (code " + code + "). Use email and password.";
            }
            render();
        }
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
        if (addAccountMode) {
            Button back = UiHelper.actionButton(this, "\u2190 Back", theme.surface, theme.text);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            bp.rightMargin = UiHelper.dp(this, 10);
            back.setLayoutParams(bp);
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
            brand.addView(back);
        } else {
            ImageView logo = new ImageView(this);
            logo.setImageResource(R.drawable.brand_logo);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiHelper.dp(this, 38), UiHelper.dp(this, 38));
            lp.rightMargin = UiHelper.dp(this, 10);
            logo.setLayoutParams(lp);
            brand.addView(logo);
        }
        brand.addView(UiHelper.label(this, addAccountMode ? "Add Account" : "GigByCity", 24f, theme.text, true));
        root.addView(brand);

        String headline = addAccountMode ? "Add another account\n(" + store.getAccounts().size() + " / " + SessionStore.MAX_ACCOUNTS + " saved)" : "Find your crowd.\nSign in to go out.";
        TextView head = UiHelper.label(this, headline, 26f, theme.text, true);
        head.setPadding(0, UiHelper.dp(this, 22), 0, UiHelper.dp(this, 6));
        root.addView(head);
        String subtitle = addAccountMode ? "Existing signed-in accounts stay saved on this phone." : "Choose Fan, Artist, or Organizer for new accounts.";
        root.addView(UiHelper.label(this, subtitle, 13f, theme.textSec, false));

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
        if (!prefillEmail.isEmpty()) {
            emailEt.setText(prefillEmail);
        }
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
        root.addView(UiHelper.spacer(this, 12));

        root.addView(buildGoogleButton(theme));
        root.addView(UiHelper.spacer(this, 12));

        Button guest = UiHelper.actionButton(this, "Browse as Guest", theme.surface, theme.textSec);
        guest.setEnabled(!busy);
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

    private View buildGoogleButton(AppTheme theme) {
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(UiHelper.roundBorder(Color.WHITE, Color.parseColor("#D4D4D8"), UiHelper.dp(this, 1), UiHelper.dp(this, 12)));
        btn.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 12), UiHelper.dp(this, 16), UiHelper.dp(this, 12));
        btn.setAlpha(busy ? 0.6f : 1f);
        btn.setEnabled(!busy);

        ImageView gIcon = new ImageView(this);
        gIcon.setImageResource(R.drawable.ic_google_g);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(UiHelper.dp(this, 20), UiHelper.dp(this, 20));
        ip.rightMargin = UiHelper.dp(this, 10);
        gIcon.setLayoutParams(ip);
        btn.addView(gIcon);

        btn.addView(UiHelper.label(this, "Sign in with Google", 14f, Color.parseColor("#18181B"), true));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!busy) {
                    startGoogleSignIn();
                }
            }
        });
        return btn;
    }

    private void startGoogleSignIn() {
        int availability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this);
        if (availability != ConnectionResult.SUCCESS) {
            errorText = "Google Play Services unavailable. Use email and password.";
            render();
            return;
        }
        busy = true;
        errorText = "";
        render();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = AuthService.getConfig();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!res.isOk()) {
                            busy = false;
                            errorText = res.messageOrDefault("Could not load Google Sign-In config.");
                            render();
                            return;
                        }
                        try {
                            String clientId = new JSONObject(res.body).optString("googleClientId", "").trim();
                            if (clientId.isEmpty()) {
                                busy = false;
                                errorText = "Google Client ID is not configured on backend.";
                                render();
                                return;
                            }
                            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestEmail()
                                .requestIdToken(clientId)
                                .build();
                            final GoogleSignInClient client = GoogleSignIn.getClient(AuthActivity.this, gso);
                            client.signOut().addOnCompleteListener(AuthActivity.this, new OnCompleteListener<Void>() {
                                @Override
                                public void onComplete(Task<Void> ignored) {
                                    startActivityForResult(client.getSignInIntent(), REQ_GOOGLE_SIGNIN);
                                }
                            });
                        } catch (Exception e) {
                            busy = false;
                            errorText = "Invalid Google configuration response.";
                            render();
                        }
                    }
                });
            }
        });
    }

    private void submitGoogleToken(final String idToken) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = AuthService.loginGoogle(idToken, role);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        handleAuthResponse(res, "Google Sign-In failed");
                    }
                });
            }
        });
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
                        handleAuthResponse(res, "Authentication failed");
                    }
                });
            }
        });
    }

    private void handleAuthResponse(ApiResult res, String fallbackError) {
        busy = false;
        if (!res.isOk()) {
            errorText = res.messageOrDefault(fallbackError);
            render();
            return;
        }
        try {
            JSONObject obj = new JSONObject(res.body);
            String token = obj.getString("token");
            UserProfile user = JsonCodec.parseUser(obj.getJSONObject("user"));
            boolean saved = store.upsertAccount(token, user);
            if (!saved) {
                errorText = "Maximum " + SessionStore.MAX_ACCOUNTS + " accounts saved. Log out one account first.";
                render();
                return;
            }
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
}
