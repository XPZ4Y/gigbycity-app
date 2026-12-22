/*
Purpose: Parse and serialize JSON payloads matching gigbycity-rust/contract.md.
Uses org.json built into the Android SDK.
Classes: JsonCodec.
*/
package com.gigbycity.app.net;

import com.gigbycity.app.model.EventComment;
import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.model.MyTicket;
import com.gigbycity.app.model.RedactedAttendee;
import com.gigbycity.app.model.TicketTier;
import com.gigbycity.app.model.UserProfile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class JsonCodec {
    private JsonCodec() {
    }

    public static UserProfile parseUserObject(String raw) {
        try {
            return parseUser(new JSONObject(raw));
        } catch (Exception e) {
            return null;
        }
    }

    public static UserProfile parseUser(JSONObject obj) {
        UserProfile user = new UserProfile();
        user.id = obj.optString("_id", "");
        user.name = obj.optString("name", "");
        user.email = obj.optString("email", "");
        user.picture = obj.optString("picture", "");
        user.role = obj.optString("role", "user");
        user.phone = obj.optString("phone", "");
        user.city = obj.optString("city", "");
        user.joinedEvents = parseStringArray(obj.optJSONArray("joinedEvents"));
        user.appliedEvents = parseStringArray(obj.optJSONArray("appliedEvents"));
        return user;
    }

    public static String userToJsonString(UserProfile user) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("_id", user.id);
            obj.put("name", user.name);
            obj.put("email", user.email);
            obj.put("picture", user.picture);
            obj.put("role", user.role);
            obj.put("phone", user.phone);
            obj.put("city", user.city);
            obj.put("joinedEvents", new JSONArray(user.joinedEvents));
            obj.put("appliedEvents", new JSONArray(user.appliedEvents));
            return obj.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    public static List<EventItem> parseEvents(String raw) {
        List<EventItem> list = new ArrayList<EventItem>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    list.add(parseEvent(obj));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static EventItem parseEventObject(String raw) {
        try {
            return parseEvent(new JSONObject(raw));
        } catch (Exception e) {
            return null;
        }
    }

    public static EventItem parseEvent(JSONObject obj) {
        EventItem item = new EventItem();
        item.id = obj.optString("_id", "");
        item.title = obj.optString("title", "Untitled Event");
        item.date = obj.optString("date", "");
        item.time = obj.optString("time", "");
        item.location = obj.optString("location", "");
        item.category = obj.optString("category", "EVENT");
        if (item.category.trim().isEmpty()) {
            item.category = "EVENT";
        }
        item.description = obj.optString("description", "");
        item.maxAttendees = obj.optLong("maxAttendees", 100L);
        item.mode = obj.optString("mode", "offline");
        item.price = obj.optDouble("price", 0.0);
        item.creatorId = obj.optString("creatorId", "");
        item.creatorName = obj.optString("creatorName", "");
        item.image = obj.optString("image", "");
        item.rules = obj.optString("rules", "");
        item.ageRestriction = obj.optString("ageRestriction", "");
        item.createdAt = obj.optString("createdAt", "");
        item.allowArtistApplications = obj.optBoolean("allowArtistApplications", false);

        JSONArray tiers = obj.optJSONArray("ticketTiers");
        if (tiers != null) {
            for (int i = 0; i < tiers.length(); i++) {
                JSONObject t = tiers.optJSONObject(i);
                if (t != null) {
                    item.ticketTiers.add(new TicketTier(t.optString("name", "Tier"), t.optDouble("price", 0.0)));
                }
            }
        }

        JSONArray attendees = obj.optJSONArray("attendees");
        if (attendees != null) {
            for (int i = 0; i < attendees.length(); i++) {
                JSONObject a = attendees.optJSONObject(i);
                if (a != null) {
                    RedactedAttendee ra = new RedactedAttendee();
                    ra.userId = a.optString("userId", "");
                    ra.name = a.optString("name", "Guest");
                    ra.status = a.optString("status", "paid");
                    ra.tierName = a.optString("tierName", "");
                    ra.joinedAt = a.optString("joinedAt", "");
                    item.attendees.add(ra);
                }
            }
        }

        JSONArray comments = obj.optJSONArray("comments");
        if (comments != null) {
            for (int i = 0; i < comments.length(); i++) {
                JSONObject c = comments.optJSONObject(i);
                if (c != null) {
                    EventComment ec = new EventComment();
                    ec.id = c.optString("_id", "");
                    ec.userId = c.optString("userId", "");
                    ec.userName = c.optString("userName", "User");
                    ec.text = c.optString("text", "");
                    ec.timestamp = c.optString("timestamp", "");
                    item.comments.add(ec);
                }
            }
        }
        return item;
    }

    public static List<MyTicket> parseTickets(String raw) {
        List<MyTicket> list = new ArrayList<MyTicket>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                MyTicket t = new MyTicket();
                t.ticketId = obj.optString("ticketId", "");
                t.eventId = obj.optString("eventId", "");
                t.status = obj.optString("status", "paid");
                t.tierName = obj.optString("tierName", "");
                t.unitPrice = obj.optDouble("unitPrice", 0.0);
                t.joinedAt = obj.optString("joinedAt", "");
                JSONObject ev = obj.optJSONObject("event");
                if (ev != null) {
                    t.eventTitle = ev.optString("title", "Deleted Event");
                    t.eventDate = ev.optString("date", "");
                    t.eventTime = ev.optString("time", "");
                    t.eventLocation = ev.optString("location", "");
                    t.eventImage = ev.optString("image", "");
                } else {
                    t.eventTitle = "Deleted Event";
                }
                list.add(t);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static String tiersToJsonString(List<TicketTier> tiers) {
        JSONArray arr = new JSONArray();
        try {
            for (int i = 0; i < tiers.size(); i++) {
                TicketTier tier = tiers.get(i);
                JSONObject obj = new JSONObject();
                obj.put("name", tier.name);
                obj.put("price", tier.price);
                arr.put(obj);
            }
        } catch (Exception ignored) {
        }
        return arr.toString();
    }

    private static List<String> parseStringArray(JSONArray arr) {
        List<String> out = new ArrayList<String>();
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.length(); i++) {
            String value = arr.optString(i, "");
            if (!value.isEmpty()) {
                out.add(value);
            }
        }
        return out;
    }
}
