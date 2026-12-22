/*
Purpose: Format prices, dates, times, greetings, and countdowns using API 23-safe JDK classes.
Classes: Formatters.
*/
package com.gigbycity.app.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class Formatters {
    private Formatters() {
    }

    public static String formatPrice(double price) {
        if (price <= 0.0) {
            return "FREE";
        }
        if (Math.floor(price) == price) {
            return "\u20B9" + ((long) price);
        }
        return String.format(Locale.US, "\u20B9%.2f", price);
    }

    public static String formatShortDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return "TBA";
        }
        String clean = dateStr.trim();
        if (clean.length() > 10) {
            clean = clean.substring(0, 10);
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date parsed = in.parse(clean);
            if (parsed == null) {
                return clean;
            }
            SimpleDateFormat out = new SimpleDateFormat("MMM dd", Locale.US);
            out.setTimeZone(TimeZone.getTimeZone("UTC"));
            return out.format(parsed);
        } catch (Exception e) {
            return clean;
        }
    }

    public static String formatGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) {
            return "GOOD MORNING";
        }
        if (hour < 17) {
            return "GOOD AFTERNOON";
        }
        return "GOOD EVENING";
    }

    public static long[] countdownParts(String dateStr, String timeStr, long nowMillis) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        try {
            String cleanDate = dateStr.trim();
            if (cleanDate.length() > 10) {
                cleanDate = cleanDate.substring(0, 10);
            }
            String cleanTime = (timeStr == null || timeStr.trim().isEmpty()) ? "00:00" : timeStr.trim();
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            Date target = fmt.parse(cleanDate + " " + cleanTime);
            if (target == null) {
                return null;
            }
            long diff = target.getTime() - nowMillis;
            if (diff <= 0) {
                return null;
            }
            long days = diff / 86400000L;
            long hours = (diff % 86400000L) / 3600000L;
            long mins = (diff % 3600000L) / 60000L;
            long secs = (diff % 60000L) / 1000L;
            return new long[] { days, hours, mins, secs };
        } catch (Exception e) {
            return null;
        }
    }

    public static String countdownChip(String dateStr, String timeStr, long nowMillis) {
        long[] p = countdownParts(dateStr, timeStr, nowMillis);
        if (p == null) {
            return "";
        }
        if (p[0] == 0 && p[1] < 6) {
            return p[1] + "h " + p[2] + "m";
        }
        if (p[0] == 0) {
            return p[1] + "h left";
        }
        if (p[0] <= 2) {
            return p[0] + "d " + p[1] + "h";
        }
        if (p[0] <= 7) {
            return p[0] + " days";
        }
        return "";
    }

    public static boolean isWithinDays(String dateStr, int maxDays, long nowMillis) {
        long[] p = countdownParts(dateStr, "23:59", nowMillis);
        return p != null && p[0] <= maxDays;
    }

    public static String pad2(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    public static String todayIsoUtc() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(new Date());
    }
}
