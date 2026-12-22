/*
Purpose: Decode, downscale, and compress selected cover images into JPEG bytes under 4.5 MB.
Classes: ImagePrep.
*/
package com.gigbycity.app.util;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public final class ImagePrep {
    public static final int MAX_DIMENSION_PX = 1600;
    public static final int MAX_UPLOAD_BYTES = 4500000;

    private ImagePrep() {
    }

    public static int calculateSampleSize(int width, int height, int maxDimension) {
        int sample = 1;
        if (width <= 0 || height <= 0 || maxDimension <= 0) {
            return sample;
        }
        int largest = Math.max(width, height);
        while ((largest / sample) > maxDimension) {
            sample *= 2;
        }
        return sample;
    }

    public static byte[] prepareJpeg(ContentResolver resolver, Uri uri) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream boundStream = null;
        try {
            boundStream = resolver.openInputStream(uri);
            if (boundStream == null) {
                return null;
            }
            BitmapFactory.decodeStream(boundStream, null, bounds);
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(boundStream);
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX);
        Bitmap bitmap = null;
        InputStream dataStream = null;
        try {
            dataStream = resolver.openInputStream(uri);
            if (dataStream == null) {
                return null;
            }
            bitmap = BitmapFactory.decodeStream(dataStream, null, opts);
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(dataStream);
        }

        if (bitmap == null) {
            return null;
        }

        Bitmap scaled = scaleDownIfNeeded(bitmap, MAX_DIMENSION_PX);
        byte[] out = compressUnderLimit(scaled);
        if (scaled != bitmap) {
            scaled.recycle();
        }
        bitmap.recycle();
        return out;
    }

    public static Bitmap decodePreview(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length == 0) {
            return null;
        }
        return BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);
    }

    private static Bitmap scaleDownIfNeeded(Bitmap source, int maxDimension) {
        int w = source.getWidth();
        int h = source.getHeight();
        int largest = Math.max(w, h);
        if (largest <= maxDimension) {
            return source;
        }
        float ratio = (float) maxDimension / (float) largest;
        int targetW = Math.max(1, Math.round(w * ratio));
        int targetH = Math.max(1, Math.round(h * ratio));
        return Bitmap.createScaledBitmap(source, targetW, targetH, true);
    }

    private static byte[] compressUnderLimit(Bitmap bitmap) {
        int[] qualities = { 85, 78, 70, 60 };
        for (int i = 0; i < qualities.length; i++) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, qualities[i], baos);
            byte[] bytes = baos.toByteArray();
            if (bytes.length <= MAX_UPLOAD_BYTES) {
                return bytes;
            }
        }
        return null;
    }

    private static void closeQuietly(InputStream stream) {
        if (stream != null) {
            try {
                stream.close();
            } catch (Exception ignored) {
            }
        }
    }
}
