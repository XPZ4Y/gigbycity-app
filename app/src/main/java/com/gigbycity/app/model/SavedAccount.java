/*
Purpose: Represent one saved signed-in account entry in multi-account local storage.
Classes: SavedAccount.
*/
package com.gigbycity.app.model;

public class SavedAccount {
    public String userId = "";
    public String token = "";
    public UserProfile user = new UserProfile();
    public boolean expired = false;
    public long lastUsedAt = 0L;

    public SavedAccount() {
    }

    public SavedAccount(String userId, String token, UserProfile user, boolean expired, long lastUsedAt) {
        this.userId = userId == null ? "" : userId;
        this.token = token == null ? "" : token;
        this.user = user == null ? new UserProfile() : user;
        this.expired = expired;
        this.lastUsedAt = lastUsedAt;
    }

    public String roleLabel() {
        if (expired) {
            return "RE-LOGIN";
        }
        if (user != null && user.isOrganizer()) {
            return "HOST";
        }
        if (user != null && user.isArtist()) {
            return "ARTIST";
        }
        return "FAN";
    }
}
