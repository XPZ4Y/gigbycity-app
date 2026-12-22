/*
Purpose: Provide an organizer form to create or edit events via multipart POST or PUT.
Classes: EventFormActivity.
*/
package com.gigbycity.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.net.JsonCodec;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.UiHelper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EventFormActivity extends Activity {
    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String editingEventId = null;
    private EventItem existing = null;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);
        editingEventId = getIntent().getStringExtra("eventId");
        if (editingEventId != null && !editingEventId.isEmpty()) {
            loadExisting();
        } else {
            render();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void loadExisting() {
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = EventService.getEvent(editingEventId, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (res.isOk()) {
                            existing = JsonCodec.parseEventObject(res.body);
                        }
                        render();
                    }
                });
            }
        });
    }

    private void render() {
        AppTheme theme = AppTheme.of(store.isDarkMode());
        getWindow().setStatusBarColor(theme.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 16), UiHelper.dp(this, 16), UiHelper.dp(this, 36));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = UiHelper.actionButton(this, "\u2190", theme.surface, theme.text);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(back);
        header.addView(UiHelper.label(this, existing != null ? "  Edit Event" : "  Create Event", 22f, theme.text, true));
        root.addView(header);
        root.addView(UiHelper.spacer(this, 16));

        final EditText titleEt = addField(root, theme, "TITLE *", "Event Title", existing != null ? existing.title : "");
        final EditText dateEt = addField(root, theme, "DATE (YYYY-MM-DD) *", "2026-12-31", existing != null ? existing.date : "");
        final EditText timeEt = addField(root, theme, "TIME (HH:MM)", "20:00", existing != null ? existing.time : "");
        final EditText locEt = addField(root, theme, "LOCATION", "Indiranagar, Bengaluru", existing != null ? existing.location : "");
        final EditText catEt = addField(root, theme, "CATEGORY (GIG/PARTY/RUN/SHOW/MEET)", "PARTY", existing != null ? existing.category : "PARTY");
        final EditText priceEt = addField(root, theme, "BASE PRICE (INR) *", "0", existing != null ? String.valueOf((int) existing.price) : "0");
        priceEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText maxEt = addField(root, theme, "MAX ATTENDEES", "100", existing != null ? String.valueOf(existing.maxAttendees) : "100");
        maxEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText ageEt = addField(root, theme, "AGE RESTRICTION", "All Ages", existing != null ? existing.ageRestriction : "All Ages");
        final EditText descEt = addField(root, theme, "DESCRIPTION", "Describe the event...", existing != null ? existing.description : "");
        descEt.setMinLines(3);
        final EditText rulesEt = addField(root, theme, "RULES (ONE PER LINE)", "Carry valid ID", existing != null ? existing.rules : "");
        rulesEt.setMinLines(2);

        String tiersDefault = existing != null && !existing.ticketTiers.isEmpty() ? JsonCodec.tiersToJsonString(existing.ticketTiers) : "";
        final EditText tiersEt = addField(root, theme, "TICKET TIERS JSON (OPTIONAL)", "[{\"name\":\"VIP\",\"price\":1000}]", tiersDefault);

        final CheckBox allowArtists = new CheckBox(this);
        allowArtists.setText("Allow artist applications");
        allowArtists.setTextColor(theme.text);
        allowArtists.setChecked(existing != null && existing.allowArtistApplications);
        root.addView(allowArtists);
        root.addView(UiHelper.spacer(this, 16));

        Button save = UiHelper.actionButton(this, busy ? "Saving..." : (existing != null ? "Save Changes" : "Publish Event"), theme.accent, Color.WHITE);
        save.setEnabled(!busy);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Map<String, String> fields = new LinkedHashMap<String, String>();
                fields.put("title", titleEt.getText().toString().trim());
                fields.put("date", dateEt.getText().toString().trim());
                fields.put("time", timeEt.getText().toString().trim());
                fields.put("location", locEt.getText().toString().trim());
                fields.put("category", catEt.getText().toString().trim().toUpperCase());
                fields.put("price", priceEt.getText().toString().trim());
                fields.put("maxAttendees", maxEt.getText().toString().trim());
                fields.put("ageRestriction", ageEt.getText().toString().trim());
                fields.put("description", descEt.getText().toString().trim());
                fields.put("rules", rulesEt.getText().toString().trim());
                fields.put("allowArtistApplications", allowArtists.isChecked() ? "true" : "false");
                String tiersVal = tiersEt.getText().toString().trim();
                if (!tiersVal.isEmpty()) {
                    fields.put("ticketTiers", tiersVal);
                }
                submit(fields);
            }
        });
        root.addView(save);

        scroll.addView(root);
        setContentView(scroll);
    }

    private EditText addField(LinearLayout parent, AppTheme theme, String label, String hint, String value) {
        parent.addView(UiHelper.monoLabel(this, label, 10f, theme.textMuted, true));
        parent.addView(UiHelper.spacer(this, 4));
        EditText et = UiHelper.inputField(this, hint, theme);
        et.setText(value == null ? "" : value);
        parent.addView(et);
        parent.addView(UiHelper.spacer(this, 12));
        return et;
    }

    private void submit(final Map<String, String> fields) {
        if (fields.get("title").isEmpty() || fields.get("date").isEmpty() || fields.get("price").isEmpty()) {
            UiHelper.toast(this, "Title, date, and price are required");
            return;
        }
        busy = true;
        final String token = store.getToken();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = existing != null
                    ? EventService.updateEvent(existing.id, fields, null, null, null, token)
                    : EventService.createEvent(fields, null, null, null, token);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (res.isOk()) {
                            UiHelper.toast(EventFormActivity.this, existing != null ? "Event updated" : "Event created");
                            finish();
                        } else {
                            UiHelper.toast(EventFormActivity.this, res.messageOrDefault("Save failed"));
                            render();
                        }
                    }
                });
            }
        });
    }
}
