/*
Purpose: Send HTTPS JSON and multipart requests to the GigByCity backend.
Attaches Authorization Bearer JWT tokens when provided.
Classes: ApiClient.
*/
package com.gigbycity.app.net;

import com.gigbycity.app.config.AppConfig;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class ApiClient {
    private static final int CONNECT_TIMEOUT_MS = 12000;
    private static final int READ_TIMEOUT_MS = 20000;

    private ApiClient() {
    }

    public static ApiResult get(String path, String token) {
        return request("GET", path, null, token);
    }

    public static ApiResult postJson(String path, String jsonBody, String token) {
        return request("POST", path, jsonBody == null ? "{}" : jsonBody, token);
    }

    public static ApiResult putJson(String path, String jsonBody, String token) {
        return request("PUT", path, jsonBody == null ? "{}" : jsonBody, token);
    }

    public static ApiResult delete(String path, String token) {
        return request("DELETE", path, null, token);
    }

    public static ApiResult sendMultipart(String method, String path, Map<String, String> fields, byte[] imageBytes, String imageName, String imageMime, String token) {
        HttpURLConnection conn = null;
        String boundary = "----GBC" + System.currentTimeMillis();
        try {
            URL url = new URL(AppConfig.BACKEND_URL + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            if (token != null && !token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }

            DataOutputStream out = new DataOutputStream(conn.getOutputStream());
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                out.writeBytes("--" + boundary + "\r\n");
                out.writeBytes("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"\r\n");
                out.writeBytes("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
                out.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                out.writeBytes("\r\n");
            }
            if (imageBytes != null && imageBytes.length > 0) {
                String safeName = (imageName == null || imageName.isEmpty()) ? "cover.jpg" : imageName;
                String safeMime = (imageMime == null || imageMime.isEmpty()) ? "image/jpeg" : imageMime;
                out.writeBytes("--" + boundary + "\r\n");
                out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"" + safeName + "\"\r\n");
                out.writeBytes("Content-Type: " + safeMime + "\r\n\r\n");
                out.write(imageBytes);
                out.writeBytes("\r\n");
            }
            out.writeBytes("--" + boundary + "--\r\n");
            out.flush();
            out.close();

            return readResponse(conn);
        } catch (Exception e) {
            return new ApiResult(0, "", e.getMessage() == null ? "Network error" : e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static ApiResult request(String method, String path, String jsonBody, String token) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(AppConfig.BACKEND_URL + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (token != null && !token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (jsonBody != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                conn.getOutputStream().write(bytes);
                conn.getOutputStream().flush();
                conn.getOutputStream().close();
            }
            return readResponse(conn);
        } catch (Exception e) {
            return new ApiResult(0, "", e.getMessage() == null ? "Network error" : e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static ApiResult readResponse(HttpURLConnection conn) {
        try {
            int code = conn.getResponseCode();
            InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String body = readStream(stream);
            String err = code >= 400 ? ApiResult.extractError(body, code) : "";
            return new ApiResult(code, body, err);
        } catch (Exception e) {
            return new ApiResult(0, "", e.getMessage() == null ? "Read error" : e.getMessage());
        }
    }

    private static String readStream(InputStream stream) {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
        return sb.toString().trim();
    }
}
