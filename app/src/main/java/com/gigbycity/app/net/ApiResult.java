/*
Purpose: Hold the HTTP status code, raw response body, and parsed error message.
Classes: ApiResult.
*/
package com.gigbycity.app.net;

import org.json.JSONObject;

public class ApiResult {
    public final int statusCode;
    public final String body;
    public final String error;

    public ApiResult(int statusCode, String body, String error) {
        this.statusCode = statusCode;
        this.body = body == null ? "" : body;
        this.error = error == null ? "" : error;
    }

    public boolean isOk() {
        return statusCode >= 200 && statusCode < 300;
    }

    public boolean isUnauthorized() {
        return statusCode == 401 || statusCode == 403;
    }

    public boolean isRateLimited() {
        return statusCode == 429;
    }

    public String messageOrDefault(String fallback) {
        if (!error.isEmpty()) {
            return error;
        }
        return fallback;
    }

    public static String extractError(String body, int statusCode) {
        if (body != null && !body.trim().isEmpty()) {
            try {
                JSONObject obj = new JSONObject(body);
                if (obj.has("error")) {
                    return obj.optString("error", "Request failed (" + statusCode + ")");
                }
            } catch (Exception ignored) {
            }
        }
        if (statusCode == 0) {
            return "Network unavailable";
        }
        if (statusCode == 429) {
            return "Too many requests. Please wait.";
        }
        return "Request failed (" + statusCode + ")";
    }
}
