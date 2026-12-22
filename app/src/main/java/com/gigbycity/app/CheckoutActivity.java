/*
Purpose: Handle paid Razorpay checkout through a lightweight WebView bridge.
Creates the order on the backend and verifies the signed payment response.
Classes: CheckoutActivity.
*/
package com.gigbycity.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.UiHelper;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CheckoutActivity extends Activity {
    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private WebView webView;
    private String eventId;
    private int quantity;
    private Integer tierIndex;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        eventId = getIntent().getStringExtra("eventId");
        quantity = getIntent().getIntExtra("quantity", 1);
        int rawTier = getIntent().getIntExtra("tierIndex", -1);
        tierIndex = rawTier >= 0 ? Integer.valueOf(rawTier) : null;

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new Bridge(), "AndroidCheckout");
        setContentView(webView);

        createOrder();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void createOrder() {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.createOrder(eventId, quantity, tierIndex, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!res.isOk()) {
                            UiHelper.toast(CheckoutActivity.this, res.messageOrDefault("Order failed"));
                            setResult(RESULT_CANCELED);
                            finish();
                            return;
                        }
                        try {
                            JSONObject obj = new JSONObject(res.body);
                            String orderId = obj.getString("orderId");
                            int amount = obj.getInt("amount");
                            String key = obj.getString("key");
                            String title = obj.optString("eventTitle", "GigByCity Pass");
                            String userName = obj.optString("userName", "Guest");
                            launchRazorpay(key, amount, orderId, title, userName);
                        } catch (Exception e) {
                            UiHelper.toast(CheckoutActivity.this, "Invalid order response");
                            setResult(RESULT_CANCELED);
                            finish();
                        }
                    }
                });
            }
        });
    }

    private void launchRazorpay(String key, int amount, String orderId, String title, String userName) {
        String safeTitle = JSONObject.quote(title);
        String safeName = JSONObject.quote(userName);
        String safeKey = JSONObject.quote(key);
        String safeOrder = JSONObject.quote(orderId);
        String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<script src='https://checkout.razorpay.com/v1/checkout.js'></script></head>"
            + "<body style='background:#F2F2F4;font-family:sans-serif;text-align:center;padding-top:80px;'>"
            + "<h3>Opening secure checkout...</h3>"
            + "<script>"
            + "var opts={key:" + safeKey + ",amount:" + amount + ",currency:'INR',name:'GigByCity',description:" + safeTitle
            + ",order_id:" + safeOrder + ",prefill:{name:" + safeName + "},theme:{color:'#E61919'},"
            + "handler:function(r){AndroidCheckout.onSuccess(r.razorpay_order_id,r.razorpay_payment_id,r.razorpay_signature);},"
            + "modal:{ondismiss:function(){AndroidCheckout.onCancel();}}};"
            + "try{new Razorpay(opts).open();}catch(e){AndroidCheckout.onError(String(e));}"
            + "</script></body></html>";
        webView.loadDataWithBaseURL("https://checkout.razorpay.com", html, "text/html", "UTF-8", null);
    }

    private class Bridge {
        @JavascriptInterface
        public void onSuccess(final String orderId, final String paymentId, final String signature) {
            final String token = store.getToken();
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    final ApiResult res = EventService.verifyPayment(orderId, paymentId, signature, eventId, quantity, tierIndex, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (res.isOk() || res.statusCode == 409) {
                                setResult(RESULT_OK);
                            } else {
                                UiHelper.toast(CheckoutActivity.this, res.messageOrDefault("Verification failed"));
                                setResult(RESULT_CANCELED);
                            }
                            finish();
                        }
                    });
                }
            });
        }

        @JavascriptInterface
        public void onCancel() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    UiHelper.toast(CheckoutActivity.this, "Payment cancelled");
                    setResult(RESULT_CANCELED);
                    finish();
                }
            });
        }

        @JavascriptInterface
        public void onError(final String message) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    UiHelper.toast(CheckoutActivity.this, "Checkout error: " + message);
                    setResult(RESULT_CANCELED);
                    finish();
                }
            });
        }
    }
}
