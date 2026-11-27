package com.verops.jxs.utility;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class TimeFormatter {
    private TimeFormatter() {}

    public static String relativeTime(long epochMillis) {
        if (epochMillis <= 0) return "Unknown";
        long diff = System.currentTimeMillis() - epochMillis;
        if (diff < 0) return "Just now";
        long seconds = diff / 1000L;
        if (seconds < 60) return seconds + "s ago";
        long minutes = seconds / 60L;
        if (minutes < 60) return minutes + "m ago";
        long hours = minutes / 60L;
        if (hours < 24) return hours + "h ago";
        long days = hours / 24L;
        if (days < 30) return days + "d ago";
        return formatDateTime(epochMillis);
    }

    public static String formatDateTime(long epochMillis) {
        if (epochMillis <= 0) return "—";
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, HH:mm", Locale.US);
        return sdf.format(new Date(epochMillis));
    }

    public static String formatDurationMs(long startMs, long endMs) {
        if (startMs <= 0 || endMs <= startMs) return "—";
        long sec = (endMs - startMs) / 1000L;
        if (sec < 60) return sec + "s";
        return (sec / 60) + "m " + (sec % 60) + "s";
    }

    public static String humanizeCron(String cron) {
        if (cron == null || cron.trim().isEmpty()) return "Custom schedule";
        String c = cron.trim();
        if ("* * * * *".equals(c)) return "Every minute";
        if ("0 * * * *".equals(c)) return "Every hour at :00";
        if ("0 0 * * *".equals(c)) return "Daily at 00:00 UTC";
        if ("0 0 * * 0".equals(c)) return "Weekly on Sunday 00:00 UTC";
        if (c.startsWith("*/")) {
            String[] parts = c.split("\\s+");
            if (parts.length == 5) {
                return "Every " + parts[0].substring(2) + " minutes";
            }
        }
        return "Cron (" + c + " UTC)";
    }
}
