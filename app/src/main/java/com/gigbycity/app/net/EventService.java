/*
Purpose: Wrap all /api/events/* endpoints from gigbycity-rust/contract.md.
Classes: EventService.
*/
package com.gigbycity.app.net;

import org.json.JSONObject;

import java.util.Map;

public final class EventService {
    private EventService() {
    }

    public static ApiResult listEvents(int page, int limit, boolean mine, String token) {
        String path = "/api/events?page=" + page + "&limit=" + limit + (mine ? "&mine=true" : "");
        return ApiClient.get(path, token);
    }

    public static ApiResult getEvent(String eventId, String token) {
        return ApiClient.get("/api/events/" + eventId, token);
    }

    public static ApiResult createEvent(Map<String, String> fields, byte[] imageBytes, String imageName, String imageMime, String token) {
        return ApiClient.sendMultipart("POST", "/api/events", fields, imageBytes, imageName, imageMime, token);
    }

    public static ApiResult updateEvent(String eventId, Map<String, String> fields, byte[] imageBytes, String imageName, String imageMime, String token) {
        return ApiClient.sendMultipart("PUT", "/api/events/" + eventId, fields, imageBytes, imageName, imageMime, token);
    }

    public static ApiResult deleteEvent(String eventId, String token) {
        return ApiClient.delete("/api/events/" + eventId, token);
    }

    public static ApiResult createOrder(String eventId, int quantity, Integer tierIndex, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("eventId", eventId);
            obj.put("quantity", quantity);
            if (tierIndex != null && tierIndex >= 0) {
                obj.put("tierIndex", tierIndex.intValue());
            }
            return ApiClient.postJson("/api/events/create-order", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode order");
        }
    }

    public static ApiResult verifyPayment(String orderId, String paymentId, String signature, String eventId, int quantity, Integer tierIndex, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("razorpay_order_id", orderId);
            obj.put("razorpay_payment_id", paymentId);
            obj.put("razorpay_signature", signature);
            obj.put("eventId", eventId);
            obj.put("quantity", quantity);
            if (tierIndex != null && tierIndex >= 0) {
                obj.put("tierIndex", tierIndex.intValue());
            }
            return ApiClient.postJson("/api/events/verify-payment", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode payment");
        }
    }

    public static ApiResult joinFree(String eventId, int quantity, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("eventId", eventId);
            obj.put("quantity", quantity);
            return ApiClient.postJson("/api/events/join", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode join");
        }
    }

    public static ApiResult checkin(String eventId, String ticketId, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("eventId", eventId);
            obj.put("ticketId", ticketId);
            return ApiClient.postJson("/api/events/checkin", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode check-in");
        }
    }

    public static ApiResult applyArtist(String eventId, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("eventId", eventId);
            return ApiClient.postJson("/api/events/apply", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode application");
        }
    }

    public static ApiResult addComment(String eventId, String text, String token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("eventId", eventId);
            obj.put("text", text);
            return ApiClient.postJson("/api/events/comment", obj.toString(), token);
        } catch (Exception e) {
            return new ApiResult(0, "", "Failed to encode comment");
        }
    }

    public static ApiResult deleteComment(String eventId, String commentId, String token) {
        return ApiClient.delete("/api/events/" + eventId + "/comments/" + commentId, token);
    }
}
