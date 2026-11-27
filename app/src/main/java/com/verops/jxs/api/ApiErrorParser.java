package com.verops.jxs.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.verops.jxs.utility.LogRedactor;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import okhttp3.ResponseBody;
import retrofit2.Response;

public final class ApiErrorParser {
    private ApiErrorParser() {}

    public static <T> ApiResult<T> fromResponse(Response<?> response, String fallbackDashboardUrl) {
        int code = response.code();
        String errCode = "HTTP_" + code;
        String message = "Request failed with HTTP " + code;
        boolean restricted = (code == 401 || code == 403 || code == 402);

        try {
            ResponseBody body = response.errorBody();
            if (body != null) {
                String raw = body.string();
                if (!raw.isEmpty()) {
                    JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
                    if (obj.has("error") && obj.get("error").isJsonObject()) {
                        JsonObject err = obj.getAsJsonObject("error");
                        if (err.has("code")) errCode = err.get("code").getAsString();
                        if (err.has("message")) message = err.get("message").getAsString();
                    } else if (obj.has("message")) {
                        message = obj.get("message").getAsString();
                    } else if (obj.has("description")) {
                        message = obj.get("description").getAsString();
                    }
                }
            }
        } catch (Exception ignored) {}

        if (code == 401) {
            message = "Authentication failed (401): Token is invalid, expired, or revoked. Update your Personal Access Token in Account Manager.";
        } else if (code == 403) {
            message = "Permission denied (403): Your token lacks required scope or Team access for this operation. (" + message + ")";
        } else if (code == 429) {
            String retryAfter = response.headers().get("Retry-After");
            message = "Rate limit exceeded (429). Please wait " + (retryAfter != null ? retryAfter + "s" : "briefly") + " before retrying.";
        } else if (code == 404) {
            message = "Resource not found or unavailable for this account/team scope (404). (" + message + ")";
        }

        return ApiResult.error(LogRedactor.redact(message), errCode, code, restricted, fallbackDashboardUrl);
    }

    public static <T> ApiResult<T> fromThrowable(Throwable t, String fallbackDashboardUrl) {
        if (t instanceof UnknownHostException) {
            return ApiResult.error("No internet connection or DNS lookup failed. Check network connectivity and retry.", "OFFLINE", 0, false, fallbackDashboardUrl);
        }
        if (t instanceof SocketTimeoutException) {
            return ApiResult.error("Request timed out while waiting for Vercel API. Check your connection and retry.", "TIMEOUT", 0, false, fallbackDashboardUrl);
        }
        if (t instanceof IOException) {
            return ApiResult.error("Network error: " + LogRedactor.redact(t.getMessage()), "NETWORK_IO", 0, false, fallbackDashboardUrl);
        }
        return ApiResult.error("Unexpected error: " + LogRedactor.redact(t.getMessage()), "UNKNOWN", 0, false, fallbackDashboardUrl);
    }
}
