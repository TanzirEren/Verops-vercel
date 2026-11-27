package com.verops.jxs.utility;

import java.util.regex.Pattern;

public final class InputValidator {
    private static final Pattern PROJECT_NAME_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9._-]{0,98}$");
    private static final Pattern ENV_KEY_PATTERN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final Pattern DOMAIN_PATTERN = Pattern.compile("^(?=.{1,253}$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}$");

    private InputValidator() {}

    public static boolean isValidProjectName(String name) {
        return name != null && PROJECT_NAME_PATTERN.matcher(name.trim()).matches();
    }

    public static boolean isValidEnvKey(String key) {
        return key != null && ENV_KEY_PATTERN.matcher(key.trim()).matches();
    }

    public static boolean isValidDomain(String domain) {
        return domain != null && DOMAIN_PATTERN.matcher(domain.trim()).matches();
    }

    public static boolean isValidHttpsUrl(String url) {
        return url != null && url.trim().toLowerCase().startsWith("https://") && url.trim().length() > 10;
    }

    public static boolean isLikelyVercelToken(String token) {
        return token != null && token.trim().length() >= 16 && !token.contains(" ");
    }

    public static boolean isLikelyTelegramBotToken(String token) {
        return token != null && token.trim().matches("^[0-9]{6,15}:[A-Za-z0-9_-]{20,}$");
    }
}
