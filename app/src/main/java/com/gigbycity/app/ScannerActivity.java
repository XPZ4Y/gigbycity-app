/*
Purpose: Scan ticket QR codes with continuous autofocus, tap-to-focus, torch toggle, centered crop, and manual fallback.
Requests CAMERA runtime permission for Android 6.0 and newer.
Classes: ScannerActivity.
*/
package com.gigbycity.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Rect;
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
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressWarnings("deprecation")
public class ScannerActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private static final int REQ_CAMERA = 101;
    private static final long DECODE_COOLDOWN_MS = 450L;

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MultiFormatReader reader = new MultiFormatReader();

    private String eventId = "";
    private String eventTitle = "";
    private Camera camera;
    private SurfaceView surfaceView;
    private TextView statusBanner;
    private Button torchBtn;
    private boolean checkingIn = false;
    private boolean torchOn = false;
    private boolean torchSupported = false;
    private boolean autofocusBusy = false;
    private String preferredContinuousFocus = null;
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

        Map<DecodeHintType, Object> hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        reader.setHints(hints);

        AppTheme theme = AppTheme.of(store.isDarkMode());
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(this);
        surfaceView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerTapFocus();
            }
        });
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
        title.setSingleLine(true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(title);

        torchBtn = UiHelper.actionButton(this, "Torch", Color.argb(170, 24, 24, 27), Color.WHITE);
        torchBtn.setVisibility(View.GONE);
        torchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleTorch();
            }
        });
        topBar.addView(torchBtn);

        root.addView(topBar, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackgroundColor(Color.argb(220, 9, 9, 11));
        bottom.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 14), UiHelper.dp(this, 16), UiHelper.dp(this, 20));

        statusBanner = UiHelper.monoLabel(this, "ALIGN QR IN FRAME \u00B7 TAP TO FOCUS", 11f, Color.WHITE, true);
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
            configureCameraParameters(camera);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();
            if (torchBtn != null) {
                torchBtn.setVisibility(torchSupported ? View.VISIBLE : View.GONE);
                torchBtn.setText("Torch");
            }
        } catch (Exception e) {
            statusBanner.setText("CAMERA UNAVAILABLE. USE MANUAL INPUT.");
        }
    }

    private void configureCameraParameters(Camera cam) {
        preferredContinuousFocus = null;
        torchSupported = false;
        torchOn = false;
        try {
            Camera.Parameters params = cam.getParameters();
            Camera.Size best = choosePreviewSize(params.getSupportedPreviewSizes());
            if (best != null) {
                params.setPreviewSize(best.width, best.height);
            }

            List<String> focusModes = params.getSupportedFocusModes();
            if (focusModes != null) {
                if (focusModes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO)) {
                    preferredContinuousFocus = Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO;
                    params.setFocusMode(preferredContinuousFocus);
                } else if (focusModes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
                    preferredContinuousFocus = Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE;
                    params.setFocusMode(preferredContinuousFocus);
                } else if (focusModes.contains(Camera.Parameters.FOCUS_MODE_AUTO)) {
                    params.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
                }
            }

            List<Camera.Area> centerAreas = new ArrayList<Camera.Area>();
            centerAreas.add(new Camera.Area(new Rect(-350, -350, 350, 350), 1000));
            if (params.getMaxNumFocusAreas() > 0) {
                params.setFocusAreas(centerAreas);
            }
            if (params.getMaxNumMeteringAreas() > 0) {
                params.setMeteringAreas(centerAreas);
            }

            List<String> flashModes = params.getSupportedFlashModes();
            torchSupported = flashModes != null && flashModes.contains(Camera.Parameters.FLASH_MODE_TORCH);

            cam.setParameters(params);
        } catch (Exception ignored) {
        }
    }

    private Camera.Size choosePreviewSize(List<Camera.Size> sizes) {
        if (sizes == null || sizes.isEmpty()) {
            return null;
        }
        int targetPixels = 1280 * 720;
        Camera.Size best = sizes.get(0);
        int bestDiff = Math.abs((best.width * best.height) - targetPixels);
        for (int i = 1; i < sizes.size(); i++) {
            Camera.Size s = sizes.get(i);
            int diff = Math.abs((s.width * s.height) - targetPixels);
            if (diff < bestDiff) {
                best = s;
                bestDiff = diff;
            }
        }
        return best;
    }

    private void triggerTapFocus() {
        if (camera == null || autofocusBusy) {
            return;
        }
        try {
            autofocusBusy = true;
            Camera.Parameters params = camera.getParameters();
            List<String> focusModes = params.getSupportedFocusModes();
            if (focusModes != null && focusModes.contains(Camera.Parameters.FOCUS_MODE_AUTO)) {
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
                camera.setParameters(params);
            }
            camera.cancelAutoFocus();
            camera.autoFocus(new Camera.AutoFocusCallback() {
                @Override
                public void onAutoFocus(boolean success, Camera cam) {
                    autofocusBusy = false;
                    restoreContinuousFocus(cam);
                }
            });
        } catch (Exception e) {
            autofocusBusy = false;
        }
    }

    private void restoreContinuousFocus(Camera cam) {
        if (cam == null || preferredContinuousFocus == null) {
            return;
        }
        try {
            Camera.Parameters params = cam.getParameters();
            params.setFocusMode(preferredContinuousFocus);
            cam.setParameters(params);
        } catch (Exception ignored) {
        }
    }

    private void toggleTorch() {
        if (camera == null || !torchSupported) {
            return;
        }
        try {
            Camera.Parameters params = camera.getParameters();
            torchOn = !torchOn;
            params.setFlashMode(torchOn ? Camera.Parameters.FLASH_MODE_TORCH : Camera.Parameters.FLASH_MODE_OFF);
            camera.setParameters(params);
            torchBtn.setText(torchOn ? "Torch ON" : "Torch");
            torchBtn.setBackground(UiHelper.roundBg(torchOn ? Color.parseColor("#E61919") : Color.argb(170, 24, 24, 27), UiHelper.dp(this, 12)));
        } catch (Exception ignored) {
            torchOn = false;
        }
    }

    private void stopCamera() {
        autofocusBusy = false;
        torchOn = false;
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
        if (checkingIn || System.currentTimeMillis() - lastDecodeAt < DECODE_COOLDOWN_MS) {
            return;
        }
        try {
            Camera.Size size = cam.getParameters().getPreviewSize();
            int w = size.width;
            int h = size.height;
            int cropSize = (int) (Math.min(w, h) * 0.70f);
            int left = Math.max(0, (w - cropSize) / 2);
            int top = Math.max(0, (h - cropSize) / 2);
            PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(data, w, h, left, top, cropSize, cropSize, false);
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
