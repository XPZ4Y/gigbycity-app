/*
Purpose: Persist up to three signed-in accounts, active selection, theme mode, and per-account ticket caches.
Auto-migrates legacy single-account keys from v1.3.0 and earlier.
Classes: SessionStore.
*/
package com.gigbycity.app.store;

import android.content.Context;
import android.content.SharedPreferences;

import com.gigbycity.app.model.MyTicket;
import com.gigbycity.app.model.SavedAccount;
import com.gigbycity.app.model.UserProfile;
import com.gigbycity.app.net.JsonCodec;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SessionStore {
    public static final int MAX_ACCOUNTS = 3;

    private static final String PREF_NAME = "gigbycity_session";
    private static final String KEY_ACCOUNTS_JSON = "accounts_json";
    private static final String KEY_ACTIVE_ID = "active_account_id";
    private static final String KEY_TICKETS_PREFIX = "tickets_json_";
    private static final String KEY_DARK_MODE = "dark_mode";

    private static final String LEGACY_KEY_TOKEN = "jwt_token";
    private static final String LEGACY_KEY_USER_JSON = "user_json";
    private static final String LEGACY_KEY_TICKETS_JSON = "tickets_json";

    private final SharedPreferences prefs;

    public SessionStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        migrateLegacyIfNeeded();
    }

    private void migrateLegacyIfNeeded() {
        if (prefs.contains(KEY_ACCOUNTS_JSON)) {
            return;
        }
        String legacyToken = prefs.getString(LEGACY_KEY_TOKEN, "");
        String legacyUserRaw = prefs.getString(LEGACY_KEY_USER_JSON, "");
        if (legacyToken == null || legacyToken.trim().isEmpty() || legacyUserRaw == null || legacyUserRaw.trim().isEmpty()) {
            return;
        }
        UserProfile user = JsonCodec.parseUserObject(legacyUserRaw);
        if (user == null || user.id.isEmpty()) {
            return;
        }
        List<SavedAccount> list = new ArrayList<SavedAccount>();
        list.add(new SavedAccount(user.id, legacyToken, user, false, System.currentTimeMillis()));
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_ACCOUNTS_JSON, serializeAccounts(list));
        editor.putString(KEY_ACTIVE_ID, user.id);
        String legacyTickets = prefs.getString(LEGACY_KEY_TICKETS_JSON, "");
        if (legacyTickets != null && !legacyTickets.isEmpty()) {
            editor.putString(KEY_TICKETS_PREFIX + user.id, legacyTickets);
        }
        editor.remove(LEGACY_KEY_TOKEN);
        editor.remove(LEGACY_KEY_USER_JSON);
        editor.remove(LEGACY_KEY_TICKETS_JSON);
        editor.apply();
    }

    public List<SavedAccount> getAccounts() {
        List<SavedAccount> out = new ArrayList<SavedAccount>();
        String raw = prefs.getString(KEY_ACCOUNTS_JSON, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String userId = obj.optString("userId", "");
                String token = obj.optString("token", "");
                boolean expired = obj.optBoolean("expired", false);
                long lastUsedAt = obj.optLong("lastUsedAt", 0L);
                JSONObject userObj = obj.optJSONObject("user");
                UserProfile user = userObj != null ? JsonCodec.parseUser(userObj) : null;
                if (userId.isEmpty() || user == null) {
                    continue;
                }
                out.add(new SavedAccount(userId, token, user, expired, lastUsedAt));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public String getActiveAccountId() {
        return prefs.getString(KEY_ACTIVE_ID, "");
    }

    public SavedAccount getActiveAccount() {
        String activeId = getActiveAccountId();
        List<SavedAccount> list = getAccounts();
        if (list.isEmpty()) {
            return null;
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).userId.equals(activeId)) {
                return list.get(i);
            }
        }
        return list.get(0);
    }

    public boolean canAddMoreAccounts() {
        return getAccounts().size() < MAX_ACCOUNTS;
    }

    public boolean canSaveAccount(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return false;
        }
        List<SavedAccount> list = getAccounts();
        for (int i = 0; i < list.size(); i++) {
            if (userId.equals(list.get(i).userId)) {
                return true;
            }
        }
        return list.size() < MAX_ACCOUNTS;
    }

    public boolean upsertAccount(String token, UserProfile user) {
        if (user == null || user.id.isEmpty() || token == null || token.trim().isEmpty()) {
            return false;
        }
        List<SavedAccount> list = getAccounts();
        int existingIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (user.id.equals(list.get(i).userId)) {
                existingIdx = i;
                break;
            }
        }
        if (existingIdx < 0 && list.size() >= MAX_ACCOUNTS) {
            return false;
        }
        SavedAccount updated = new SavedAccount(user.id, token, user, false, System.currentTimeMillis());
        if (existingIdx >= 0) {
            list.set(existingIdx, updated);
        } else {
            list.add(updated);
        }
        prefs.edit()
            .putString(KEY_ACCOUNTS_JSON, serializeAccounts(list))
            .putString(KEY_ACTIVE_ID, user.id)
            .apply();
        return true;
    }

    public boolean switchTo(String userId) {
        if (userId == null || userId.isEmpty()) {
            return false;
        }
        List<SavedAccount> list = getAccounts();
        for (int i = 0; i < list.size(); i++) {
            SavedAccount account = list.get(i);
            if (userId.equals(account.userId)) {
                if (account.expired || account.token.trim().isEmpty()) {
                    return false;
                }
                account.lastUsedAt = System.currentTimeMillis();
                prefs.edit()
                    .putString(KEY_ACCOUNTS_JSON, serializeAccounts(list))
                    .putString(KEY_ACTIVE_ID, userId)
                    .apply();
                return true;
            }
        }
        return false;
    }

    public void markActiveExpired() {
        SavedAccount active = getActiveAccount();
        if (active == null) {
            return;
        }
        List<SavedAccount> list = getAccounts();
        for (int i = 0; i < list.size(); i++) {
            if (active.userId.equals(list.get(i).userId)) {
                list.get(i).token = "";
                list.get(i).expired = true;
                break;
            }
        }
        prefs.edit().putString(KEY_ACCOUNTS_JSON, serializeAccounts(list)).apply();
    }

    public SavedAccount removeActiveAccount() {
        SavedAccount active = getActiveAccount();
        if (active == null) {
            return null;
        }
        List<SavedAccount> list = getAccounts();
        List<SavedAccount> remaining = new ArrayList<SavedAccount>();
        for (int i = 0; i < list.size(); i++) {
            if (!active.userId.equals(list.get(i).userId)) {
                remaining.add(list.get(i));
            }
        }
        SavedAccount next = null;
        for (int i = 0; i < remaining.size(); i++) {
            if (!remaining.get(i).expired && !remaining.get(i).token.trim().isEmpty()) {
                next = remaining.get(i);
                break;
            }
        }
        if (next == null && !remaining.isEmpty()) {
            next = remaining.get(0);
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove(KEY_TICKETS_PREFIX + active.userId);
        editor.putString(KEY_ACCOUNTS_JSON, serializeAccounts(remaining));
        editor.putString(KEY_ACTIVE_ID, next != null ? next.userId : "");
        editor.apply();
        return next;
    }

    public void clearAllAccounts() {
        List<SavedAccount> list = getAccounts();
        SharedPreferences.Editor editor = prefs.edit();
        for (int i = 0; i < list.size(); i++) {
            editor.remove(KEY_TICKETS_PREFIX + list.get(i).userId);
        }
        editor.remove(KEY_ACCOUNTS_JSON);
        editor.remove(KEY_ACTIVE_ID);
        editor.remove(LEGACY_KEY_TOKEN);
        editor.remove(LEGACY_KEY_USER_JSON);
        editor.remove(LEGACY_KEY_TICKETS_JSON);
        editor.apply();
    }

    public String getToken() {
        SavedAccount active = getActiveAccount();
        if (active == null || active.expired) {
            return "";
        }
        return active.token == null ? "" : active.token;
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public void saveUser(UserProfile user) {
        if (user == null || user.id.isEmpty()) {
            return;
        }
        List<SavedAccount> list = getAccounts();
        for (int i = 0; i < list.size(); i++) {
            if (user.id.equals(list.get(i).userId)) {
                list.get(i).user = user;
                prefs.edit().putString(KEY_ACCOUNTS_JSON, serializeAccounts(list)).apply();
                return;
            }
        }
    }

    public UserProfile getUser() {
        SavedAccount active = getActiveAccount();
        return active != null ? active.user : null;
    }

    public void saveTicketsRaw(String rawJson) {
        String activeId = getActiveAccountId();
        if (activeId.isEmpty()) {
            return;
        }
        prefs.edit().putString(KEY_TICKETS_PREFIX + activeId, rawJson == null ? "[]" : rawJson).apply();
    }

    public List<MyTicket> loadCachedTickets() {
        String activeId = getActiveAccountId();
        if (activeId.isEmpty()) {
            return new ArrayList<MyTicket>();
        }
        String raw = prefs.getString(KEY_TICKETS_PREFIX + activeId, "[]");
        return JsonCodec.parseTickets(raw);
    }

    public int countCachedTicketsFor(String userId) {
        if (userId == null || userId.isEmpty()) {
            return 0;
        }
        String raw = prefs.getString(KEY_TICKETS_PREFIX + userId, "[]");
        return JsonCodec.parseTickets(raw).size();
    }

    public boolean hasCachedTickets() {
        String activeId = getActiveAccountId();
        if (activeId.isEmpty()) {
            return false;
        }
        String raw = prefs.getString(KEY_TICKETS_PREFIX + activeId, "");
        return raw != null && raw.length() > 4;
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean dark) {
        prefs.edit().putBoolean(KEY_DARK_MODE, dark).apply();
    }

    public void clearSession() {
        removeActiveAccount();
    }

    private String serializeAccounts(List<SavedAccount> accounts) {
        JSONArray arr = new JSONArray();
        try {
            for (int i = 0; i < accounts.size(); i++) {
                SavedAccount a = accounts.get(i);
                JSONObject obj = new JSONObject();
                obj.put("userId", a.userId);
                obj.put("token", a.token == null ? "" : a.token);
                obj.put("expired", a.expired);
                obj.put("lastUsedAt", a.lastUsedAt);
                obj.put("user", new JSONObject(JsonCodec.userToJsonString(a.user)));
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        return arr.toString();
    }
}
