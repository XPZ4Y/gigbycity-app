/*
Purpose: Represent an authenticated user profile from the backend API.
Classes: UserProfile.
*/
package com.gigbycity.app.model;

import java.util.ArrayList;
import java.util.List;

public class UserProfile {
    public String id = "";
    public String name = "";
    public String email = "";
    public String picture = "";
    public String role = "user";
    public String phone = "";
    public String city = "";
    public List<String> joinedEvents = new ArrayList<String>();
    public List<String> appliedEvents = new ArrayList<String>();

    public boolean isOrganizer() {
        return "organizer".equals(role);
    }

    public boolean isArtist() {
        return "artist".equals(role);
    }

    public boolean isUser() {
        return "user".equals(role);
    }

    public boolean hasApplied(String eventId) {
        return eventId != null && appliedEvents.contains(eventId);
    }
}
