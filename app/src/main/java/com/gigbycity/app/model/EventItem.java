/*
Purpose: Represent an event returned by GET /api/events and GET /api/events/{id}.
Classes: EventItem.
*/
package com.gigbycity.app.model;

import java.util.ArrayList;
import java.util.List;

public class EventItem {
    public String id = "";
    public String title = "";
    public String date = "";
    public String time = "";
    public String location = "";
    public String category = "EVENT";
    public String description = "";
    public long maxAttendees = 100L;
    public String mode = "offline";
    public double price = 0.0;
    public String creatorId = "";
    public String creatorName = "";
    public String image = "";
    public String rules = "";
    public String ageRestriction = "";
    public String createdAt = "";
    public boolean allowArtistApplications = false;
    public List<TicketTier> ticketTiers = new ArrayList<TicketTier>();
    public List<RedactedAttendee> attendees = new ArrayList<RedactedAttendee>();
    public List<EventComment> comments = new ArrayList<EventComment>();

    public int attendeeCount() {
        return attendees.size();
    }

    public boolean isSoldOut() {
        return maxAttendees > 0 && attendees.size() >= maxAttendees;
    }

    public boolean isUnlimited() {
        return maxAttendees >= 1000000000L;
    }

    public boolean isOnline() {
        return "online".equalsIgnoreCase(mode);
    }

    public int countRules() {
        if (rules == null || rules.trim().isEmpty()) {
            return 0;
        }
        int total = 0;
        String[] lines = rules.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].trim().isEmpty()) {
                total++;
            }
        }
        return total;
    }
}
