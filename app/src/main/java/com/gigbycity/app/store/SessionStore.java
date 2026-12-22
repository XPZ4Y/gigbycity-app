/*
Purpose: Persist JWT session, user profile, theme mode, and offline ticket cache.
Light Mode is the default theme.
Classes: SessionStore.
*/
package com.gigbycity.app.store;

import android.content.Context;
import android.content.SharedPreferences;

import com.gigbycity.app.model.MyTicket;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.net.JsonCodec;

import java.util.List;

public class SessionStore {
    private static final String PREF_NAME = "gigbycity_session";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USER_JSON = "user_json";
    private static final String KEY_TICKETS_JSON = "tickets_json";
    private static final String KEY_DARK_MODE = "dark_mode";

    private final SharedPreferences prefs;

    public SessionStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token == null ? "" : token).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public void saveUser(UserProfile user) {
        if (user == null) {
            prefs.edit().remove(KEY_USER_JSON).apply();
            return;
        }
        prefs.edit().putString(KEY_USER_JSON, JsonCodec.userToJsonString(user)).apply();
    }

    public UserProfile getUser() {
        String raw = prefs.getString(KEY_USER_JSON, "");
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        return JsonCodec.parseUserObject(raw);
    }

    public void saveTicketsRaw(String rawJson) {
        prefs.edit().putString(KEY_TICKETS_JSON, rawJson == null ? "[]" : rawJson).apply();
    }

    public List<MyTicket> loadCachedTickets() {
        String raw = prefs.getString(KEY_TICKETS_JSON, "[]");
        return JsonCodec.parseTickets(raw);
    }

    public boolean hasCachedTickets() {
        String raw = prefs.getString(KEY_TICKETS_JSON, "");
        return raw != null && raw.length() > 4;
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean dark) {
        prefs.edit().putBoolean(KEY_DARK_MODE, dark).apply();
    }

    public void clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USER_JSON)
            .remove(KEY_TICKETS_JSON)
            .apply();
    }
}
