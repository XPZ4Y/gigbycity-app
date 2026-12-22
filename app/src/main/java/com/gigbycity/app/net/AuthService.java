/*
Purpose: Wrap all /api/auth/* endpoints from gigbycity-rust/contract.md.
Classes: AuthService.
*/
package com.gigbycity.app.net;

import org.json.JSONObject;

public final class AuthService {
    private AuthService() {
    }

    public static ApiResult getConfig() {
        return ApiClient.get("/api/auth/config", null);
    }

    public static ApiResult signup(String name, String email, String password, String role) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("email", email);
            obj.put("password", password);
            obj.put("role", role);
            return ApiClient.postJson("/api/auth/signup", obj.toString(), null);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode request");
        }
    }

    public static ApiResult login(String email, String password) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("email", email);
            obj.put("password", password);
            return ApiClient.postJson("/api/auth/login", obj.toString(), null);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode request");
        }
    }

    public static ApiResult loginGoogle(String idToken, String role) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("token", idToken);
            obj.put("role", role);
            return ApiClient.postJson("/api/auth/google", obj.toString(), null);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode Google login");
        }
    }

    public static ApiResult logout(String token) {
        return ApiClient.postJson("/api/auth/logout", "{}", token);
    }

    public static ApiResult getMe(String token) {
        return ApiClient.get("/api/auth/me", token);
    }

    public static ApiResult updateMe(String token, String name, String phone, String city) {
        try {
            JSONObject obj = new JSONObject();
            if (name != null && !name.trim().isEmpty()) {
                obj.put("name", name.trim());
            }
            if (phone != null && !phone.trim().isEmpty()) {
                obj.put("phone", phone.trim());
            }
            if (city != null && !city.trim().isEmpty()) {
                obj.put("city", city.trim());
            }
            return ApiClient.putJson("/api/auth/me", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode request");
        }
    }
}
