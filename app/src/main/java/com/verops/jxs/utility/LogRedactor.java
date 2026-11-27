package com.verops.jxs.utility;

import java.util.regex.Pattern;

public final class LogRedactor {
    private static final Pattern BEARER_PATTERN = Pattern.compile("(?i)(Bearer\\s+)[A-Za-z0-9._\\-+/=]+");
    private static final Pattern TELEGRAM_URL_PATTERN = Pattern.compile("(/bot)[0-9]{6,}:[A-Za-z0-9_\\-]+");
    private static final Pattern VERCEL_TOKEN_PATTERN = Pattern.compile("\\b(?:vcp_|vercel_)[A-Za-z0-9_\\-]{10,}\\b");
    private static final Pattern SECRET_KV_PATTERN = Pattern.compile("(?i)((?:token|secret|password|api_key|apikey)\\s*[=:]\\s*)([^\\s,;\"']+)");

    private LogRedactor() {}

    public static String redact(String input) {
        if (input == null) return "";
        String out = BEARER_PATTERN.matcher(input).replaceAll("$1[REDACTED]");
        out = TELEGRAM_URL_PATTERN.matcher(out).replaceAll("$1[REDACTED_BOT_TOKEN]");
        out = VERCEL_TOKEN_PATTERN.matcher(out).replaceAll("[REDACTED_VERCEL_TOKEN]");
        out = SECRET_KV_PATTERN.matcher(out).replaceAll("$1[REDACTED]");
        return out;
    }
}
