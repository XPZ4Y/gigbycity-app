/*
Purpose: Scan ticket QR codes using the camera and ZXing with manual ticketId fallback.
Requests CAMERA runtime permission for Android 6.0 and newer.
Classes: ScannerActivity.
*/
package com.gigbycity.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.QrHelper;
import com.gigbycity.app.util.UiHelper;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressWarnings("deprecation")
public class ScannerActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private static final int REQ_CAMERA = 101;

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MultiFormatReader reader = new MultiFormatReader();

    private String eventId = "";
    private String eventTitle = "";
    private Camera camera;
    private SurfaceView surfaceView;
    private TextView statusBanner;
    private boolean checkingIn = false;
    private long lastDecodeAt = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        eventId = getIntent().getStringExtra("eventId");
        eventTitle = getIntent().getStringExtra("eventTitle");
        if (eventId == null || eventId.isEmpty()) {
            finish();
            return;
        }

        AppTheme theme = AppTheme.of(store.isDarkMode());
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(this);
        root.addView(surfaceView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        View frame = new View(this);
        frame.setBackground(UiHelper.roundBorder(Color.TRANSPARENT, theme.accent, UiHelper.dp(this, 3), UiHelper.dp(this, 18)));
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(UiHelper.dp(this, 240), UiHelper.dp(this, 240), Gravity.CENTER);
        root.addView(frame, fp);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 18), UiHelper.dp(this, 16), UiHelper.dp(this, 10));
        Button back = UiHelper.actionButton(this, "Close", Color.argb(170, 24, 24, 27), Color.WHITE);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        topBar.addView(back);
        TextView title = UiHelper.label(this, "  " + (eventTitle == null ? "Check-In" : eventTitle), 15f, Color.WHITE, true);
        topBar.addView(title);
        root.addView(topBar, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackgroundColor(Color.argb(220, 9, 9, 11));
        bottom.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 14), UiHelper.dp(this, 16), UiHelper.dp(this, 20));

        statusBanner = UiHelper.monoLabel(this, "ALIGN QR CODE IN FRAME", 12f, Color.WHITE, true);
        statusBanner.setGravity(Gravity.CENTER);
        statusBanner.setPadding(0, 0, 0, UiHelper.dp(this, 10));
        bottom.addView(statusBanner);

        LinearLayout manualRow = new LinearLayout(this);
        manualRow.setOrientation(LinearLayout.HORIZONTAL);
        final EditText manual = UiHelper.inputField(this, "Or enter ticketId / QR text", AppTheme.of(true));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mp.rightMargin = UiHelper.dp(this, 8);
        manual.setLayoutParams(mp);
        manualRow.addView(manual);
        Button submit = UiHelper.actionButton(this, "Check In", theme.accent, Color.WHITE);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleRawInput(manual.getText().toString().trim());
            }
        });
        manualRow.addView(submit);
        bottom.addView(manualRow);
        root.addView(bottom, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        setContentView(root);
        ensureCameraPermission();
    }

    private void ensureCameraPermission() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_CAMERA);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera(surfaceView.getHolder());
        } else {
            statusBanner.setText("CAMERA DENIED. USE MANUAL INPUT BELOW.");
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera(holder);
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopCamera();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopCamera();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopCamera();
        executor.shutdownNow();
    }

    private void startCamera(SurfaceHolder holder) {
        try {
            stopCamera();
            camera = Camera.open();
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();
        } catch (Exception e) {
            statusBanner.setText("CAMERA UNAVAILABLE. USE MANUAL INPUT.");
        }
    }

    private void stopCamera() {
        if (camera != null) {
            try {
                camera.setPreviewCallback(null);
                camera.stopPreview();
                camera.release();
            } catch (Exception ignored) {
            }
            camera = null;
        }
    }

    @Override
    public void onPreviewFrame(byte[] data, Camera cam) {
        if (checkingIn || System.currentTimeMillis() - lastDecodeAt < 900L) {
            return;
        }
        try {
            Camera.Size size = cam.getParameters().getPreviewSize();
            PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(data, size.width, size.height, 0, 0, size.width, size.height, false);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = reader.decodeWithState(bitmap);
            reader.reset();
            if (result != null && result.getText() != null) {
                lastDecodeAt = System.currentTimeMillis();
                handleRawInput(result.getText());
            }
        } catch (Exception ignored) {
            reader.reset();
        }
    }

    private void handleRawInput(String raw) {
        if (checkingIn || raw.isEmpty()) {
            return;
        }
        String[] parsed = QrHelper.parsePayload(raw);
        if (parsed != null) {
            if (!eventId.equals(parsed[0])) {
                showBanner("WRONG EVENT QR", Color.parseColor("#E61919"));
                return;
            }
            performCheckin(parsed[0], parsed[1]);
        } else if (QrHelper.isObjectId(raw)) {
            performCheckin(eventId, raw);
        } else {
            showBanner("INVALID QR / TICKET ID", Color.parseColor("#F59E0B"));
        }
    }

    private void performCheckin(final String evId, final String ticketId) {
        checkingIn = true;
        showBanner("VERIFYING...", Color.WHITE);
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.checkin(evId, ticketId, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            String label = "ACCESS GRANTED";
                            try {
                                JSONObject t = new JSONObject(res.body).optJSONObject("ticket");
                                if (t != null) {
                                    label = "GRANTED: " + t.optString("name", "Guest") + " (" + t.optString("tierName", "Pass") + ")";
                                }
                            } catch (Exception ignored) {
                            }
                            showBanner(label, Color.parseColor("#10B981"));
                        } else if (res.statusCode == 409) {
                            showBanner("ALREADY SCANNED", Color.parseColor("#F59E0B"));
                        } else if (res.statusCode == 403) {
                            showBanner("UNAUTHORIZED (NOT OWNER)", Color.parseColor("#E61919"));
                        } else {
                            showBanner(res.messageOrDefault("CHECK-IN FAILED").toUpperCase(), Color.parseColor("#E61919"));
                        }
                        checkingIn = false;
                    }
                });
            }
        });
    }

    private void showBanner(final String text, final int color) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusBanner.setText(text);
                statusBanner.setTextColor(color);
            }
        });
    }
}
