/*
Purpose: Provide an organizer form to create or edit events with cover image upload.
Uses multipart POST or PUT with automatic JPEG compression under the 5 MB limit.
Classes: EventFormActivity.
*/
package com.gigbycity.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gigbycity.app.model.EventItem;
import com.gigbycity.app.net.ApiResult;
import com.gigbycity.app.net.EventService;
import com.gigbycity.app.net.JsonCodec;
import com.gigbycity.app.store.SessionStore;
import com.gigbycity.app.util.AppTheme;
import com.gigbycity.app.util.ImageLoader;
import com.gigbycity.app.util.ImagePrep;
import com.gigbycity.app.util.UiHelper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EventFormActivity extends Activity {
    private static final int REQ_PICK_IMAGE = 301;

    private SessionStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String editingEventId = null;
    private EventItem existing = null;
    private boolean busy = false;
    private byte[] selectedImageBytes = null;
    private Bitmap selectedImagePreview = null;
    private boolean preparingImage = false;

    private String draftTitle = "";
    private String draftDate = "";
    private String draftTime = "";
    private String draftLoc = "";
    private String draftCat = "PARTY";
    private String draftPrice = "0";
    private String draftMax = "100";
    private String draftAge = "All Ages";
    private String draftDesc = "";
    private String draftRules = "";
    private String draftTiers = "";
    private boolean draftAllowArtists = false;

    private EditText titleEt;
    private EditText dateEt;
    private EditText timeEt;
    private EditText locEt;
    private EditText catEt;
    private EditText priceEt;
    private EditText maxEt;
    private EditText ageEt;
    private EditText descEt;
    private EditText rulesEt;
    private EditText tiersEt;
    private CheckBox allowArtistsBox;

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
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            captureDraft();
            preparingImage = true;
            render();
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    final byte[] compressed = ImagePrep.prepareJpeg(getContentResolver(), uri);
                    final Bitmap preview = ImagePrep.decodePreview(compressed);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            preparingImage = false;
                            if (compressed == null || preview == null) {
                                UiHelper.toast(EventFormActivity.this, "Could not prepare image (must be under 5 MB)");
                            } else {
                                selectedImageBytes = compressed;
                                selectedImagePreview = preview;
                                UiHelper.toast(EventFormActivity.this, "Cover image ready (" + (compressed.length / 1024) + " KB)");
                            }
                            render();
                        }
                    });
                }
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (selectedImagePreview != null && !selectedImagePreview.isRecycled()) {
            selectedImagePreview.recycle();
        }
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
                            if (existing != null) {
                                draftTitle = existing.title;
                                draftDate = existing.date;
                                draftTime = existing.time;
                                draftLoc = existing.location;
                                draftCat = existing.category;
                                draftPrice = String.valueOf((int) existing.price);
                                draftMax = String.valueOf(existing.maxAttendees);
                                draftAge = existing.ageRestriction;
                                draftDesc = existing.description;
                                draftRules = existing.rules;
                                draftTiers = existing.ticketTiers.isEmpty() ? "" : JsonCodec.tiersToJsonString(existing.ticketTiers);
                                draftAllowArtists = existing.allowArtistApplications;
                            }
                        }
                        render();
                    }
                });
            }
        });
    }

    private void captureDraft() {
        if (titleEt == null) {
            return;
        }
        draftTitle = titleEt.getText().toString();
        draftDate = dateEt.getText().toString();
        draftTime = timeEt.getText().toString();
        draftLoc = locEt.getText().toString();
        draftCat = catEt.getText().toString();
        draftPrice = priceEt.getText().toString();
        draftMax = maxEt.getText().toString();
        draftAge = ageEt.getText().toString();
        draftDesc = descEt.getText().toString();
        draftRules = rulesEt.getText().toString();
        draftTiers = tiersEt.getText().toString();
        draftAllowArtists = allowArtistsBox.isChecked();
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

        root.addView(buildImageSection(theme));
        root.addView(UiHelper.spacer(this, 16));

        titleEt = addField(root, theme, "TITLE *", "Event Title", draftTitle);
        dateEt = addField(root, theme, "DATE (YYYY-MM-DD) *", "2026-12-31", draftDate);
        timeEt = addField(root, theme, "TIME (HH:MM)", "20:00", draftTime);
        locEt = addField(root, theme, "LOCATION", "Indiranagar, Bengaluru", draftLoc);
        catEt = addField(root, theme, "CATEGORY (GIG/PARTY/RUN/SHOW/MEET)", "PARTY", draftCat);
        priceEt = addField(root, theme, "BASE PRICE (INR) *", "0", draftPrice);
        priceEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        maxEt = addField(root, theme, "MAX ATTENDEES", "100", draftMax);
        maxEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        ageEt = addField(root, theme, "AGE RESTRICTION", "All Ages", draftAge);
        descEt = addField(root, theme, "DESCRIPTION", "Describe the event...", draftDesc);
        descEt.setMinLines(3);
        rulesEt = addField(root, theme, "RULES (ONE PER LINE)", "Carry valid ID", draftRules);
        rulesEt.setMinLines(2);
        tiersEt = addField(root, theme, "TICKET TIERS JSON (OPTIONAL)", "[{\"name\":\"VIP\",\"price\":1000}]", draftTiers);

        allowArtistsBox = new CheckBox(this);
        allowArtistsBox.setText("Allow artist applications");
        allowArtistsBox.setTextColor(theme.text);
        allowArtistsBox.setChecked(draftAllowArtists);
        root.addView(allowArtistsBox);
        root.addView(UiHelper.spacer(this, 16));

        Button save = UiHelper.actionButton(this, busy ? "Saving..." : (existing != null ? "Save Changes" : "Publish Event"), theme.accent, Color.WHITE);
        save.setEnabled(!busy && !preparingImage);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                captureDraft();
                Map<String, String> fields = new LinkedHashMap<String, String>();
                fields.put("title", draftTitle.trim());
                fields.put("date", draftDate.trim());
                fields.put("time", draftTime.trim());
                fields.put("location", draftLoc.trim());
                fields.put("category", draftCat.trim().toUpperCase());
                fields.put("price", draftPrice.trim());
                fields.put("maxAttendees", draftMax.trim());
                fields.put("ageRestriction", draftAge.trim());
                fields.put("description", draftDesc.trim());
                fields.put("rules", draftRules.trim());
                fields.put("allowArtistApplications", draftAllowArtists ? "true" : "false");
                String tiersVal = draftTiers.trim();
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

    private View buildImageSection(AppTheme theme) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(UiHelper.roundBorder(theme.surface, theme.border, UiHelper.dp(this, 1), UiHelper.dp(this, 16)));
        box.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14), UiHelper.dp(this, 14));

        box.addView(UiHelper.monoLabel(this, "COVER IMAGE (OPTIONAL, MAX 5 MB)", 10f, theme.textMuted, true));
        box.addView(UiHelper.spacer(this, 8));

        if (selectedImagePreview != null) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(selectedImagePreview);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 170)));
            box.addView(iv);
            box.addView(UiHelper.spacer(this, 8));
        } else if (existing != null && existing.image != null && existing.image.startsWith("https://")) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 170)));
            ImageLoader.load(existing.image, iv);
            box.addView(iv);
            box.addView(UiHelper.spacer(this, 6));
            box.addView(UiHelper.label(this, "Current cover image (choose a new image to replace).", 11f, theme.textSec, false));
            box.addView(UiHelper.spacer(this, 8));
        } else {
            TextView empty = UiHelper.label(this, preparingImage ? "Preparing image..." : "No image selected", 13f, theme.textSec, false);
            empty.setGravity(Gravity.CENTER);
            empty.setBackground(UiHelper.roundBorder(theme.sub, theme.borderStrong, UiHelper.dp(this, 1), UiHelper.dp(this, 12)));
            empty.setPadding(UiHelper.dp(this, 12), UiHelper.dp(this, 26), UiHelper.dp(this, 12), UiHelper.dp(this, 26));
            box.addView(empty);
            box.addView(UiHelper.spacer(this, 8));
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button pick = UiHelper.actionButton(this, preparingImage ? "Processing..." : (selectedImageBytes != null ? "Replace Image" : "Choose Image"), theme.text, theme.bg);
        pick.setEnabled(!preparingImage && !busy);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        pick.setLayoutParams(pp);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openImagePicker();
            }
        });
        btnRow.addView(pick);

        if (selectedImageBytes != null) {
            Button clear = UiHelper.actionButton(this, "Remove", theme.accentSoft, theme.accent);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.leftMargin = UiHelper.dp(this, 8);
            clear.setLayoutParams(cp);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    captureDraft();
                    selectedImageBytes = null;
                    if (selectedImagePreview != null && !selectedImagePreview.isRecycled()) {
                        selectedImagePreview.recycle();
                    }
                    selectedImagePreview = null;
                    render();
                }
            });
            btnRow.addView(clear);
        }

        box.addView(btnRow);
        return box;
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "Select Cover Image"), REQ_PICK_IMAGE);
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
        render();
        final String token = store.getToken();
        final byte[] imgBytes = selectedImageBytes;
        final String imgName = imgBytes != null ? "cover.jpg" : null;
        final String imgMime = imgBytes != null ? "image/jpeg" : null;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final ApiResult res = existing != null
                    ? EventService.updateEvent(existing.id, fields, imgBytes, imgName, imgMime, token)
                    : EventService.createEvent(fields, imgBytes, imgName, imgMime, token);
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
