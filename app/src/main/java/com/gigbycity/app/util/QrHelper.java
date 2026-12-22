/*
Purpose: Format, validate, parse, and render <eventId>-<ticketId> QR code payloads.
Classes: QrHelper.
*/
package com.gigbycity.app.util;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public final class QrHelper {
    private QrHelper() {
    }

    public static String formatPayload(String eventId, String ticketId) {
        return safe(eventId) + "-" + safe(ticketId);
    }

    public static String[] parsePayload(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        int idx = trimmed.indexOf('-');
        if (idx <= 0 || idx >= trimmed.length() - 1) {
            return null;
        }
        String eventId = trimmed.substring(0, idx).trim();
        String ticketId = trimmed.substring(idx + 1).trim();
        if (!isObjectId(eventId) || !isObjectId(ticketId)) {
            return null;
        }
        return new String[] { eventId, ticketId };
    }

    public static boolean isObjectId(String value) {
        if (value == null || value.length() != 24) {
            return false;
        }
        for (int i = 0; i < 24; i++) {
            char c = value.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    public static Bitmap encodeQrBitmap(String payload, int sizePx, boolean muted) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            int dark = muted ? Color.parseColor("#71717A") : Color.parseColor("#18181B");
            int light = Color.WHITE;
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? dark : light;
                }
            }
            Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bmp.setPixels(pixels, 0, width, 0, 0, width, height);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
