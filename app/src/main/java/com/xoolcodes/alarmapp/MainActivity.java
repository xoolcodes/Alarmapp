package com.xoolcodes.alarmapp;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends android.app.Activity {
    private static final int REQUEST_NOTIFICATIONS = 51;
    private static final int REQUEST_EXACT_ALARM = 52;
    private static final int BACKGROUND = Color.rgb(17, 21, 16);
    private static final int PANEL = Color.rgb(29, 35, 27);
    private static final int MUTED = Color.rgb(153, 163, 147);
    private static final int ACCENT = Color.rgb(184, 243, 107);

    private NfcAdapter nfcAdapter;
    private SharedPreferences preferences;
    private boolean scanningForCard;
    private boolean schedulePending;
    private int selectedHour;
    private int selectedMinute;
    private LinearLayout content;
    private TextView selectedTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        }

        preferences = getSharedPreferences(AlarmContract.PREFS, MODE_PRIVATE);
        selectedHour = preferences.getInt(AlarmContract.KEY_HOUR, 7);
        selectedMinute = preferences.getInt(AlarmContract.KEY_MINUTE, 0);
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(BACKGROUND);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(28), dp(24), dp(32));
        scrollView.addView(content);
        setContentView(scrollView);
        scrollView.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets systemBars =
                        insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(
                        systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            }
            return insets;
        });
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (scanningForCard) {
            enableNfcDispatch();
        }
        if (schedulePending) {
            scheduleAlarm();
        }
    }

    @Override
    protected void onPause() {
        disableNfcDispatch();
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!scanningForCard || !NfcAdapter.ACTION_TAG_DISCOVERED.equals(intent.getAction())) {
            return;
        }
        Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
        String id = tag == null ? null : toHex(tag.getId());
        if (id == null || id.isEmpty()) {
            Toast.makeText(this, "This tag did not expose a readable NFC identifier.", Toast.LENGTH_LONG).show();
            return;
        }
        preferences.edit().putString(AlarmContract.KEY_TAG_ID, id).apply();
        scanningForCard = false;
        disableNfcDispatch();
        render();
        Toast.makeText(this, "Alarm card saved.", Toast.LENGTH_SHORT).show();
    }

    private void render() {
        content.removeAllViews();

        TextView eyebrow = text("WAKE UP, ON YOUR TERMS", 12, ACCENT, true);
        eyebrow.setLetterSpacing(0.13f);
        content.addView(eyebrow, params(LinearLayout.LayoutParams.WRAP_CONTENT, dp(20)));

        TextView title = text("Tap to\nWake.", 48, Color.WHITE, true);
        title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        title.setLineSpacing(0, 0.94f);
        LinearLayout.LayoutParams titleParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(15);
        content.addView(title, titleParams);

        TextView subtitle = text(
                "A little distance between you and snooze.", 15, MUTED, false);
        LinearLayout.LayoutParams subtitleParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(10);
        content.addView(subtitle, subtitleParams);

        LinearLayout alarmCard = card();
        LinearLayout.LayoutParams cardParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(30);
        content.addView(alarmCard, cardParams);

        TextView cardLabel = text("NEXT ALARM", 11, MUTED, true);
        cardLabel.setLetterSpacing(0.12f);
        alarmCard.addView(cardLabel);

        selectedTime = text(formatTime(selectedHour, selectedMinute), 50, Color.WHITE, true);
        LinearLayout.LayoutParams timeParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        timeParams.topMargin = dp(12);
        alarmCard.addView(selectedTime, timeParams);

        TextView timing = text(alarmTimingLabel(), 14, MUTED, false);
        LinearLayout.LayoutParams timingParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        timingParams.topMargin = dp(2);
        alarmCard.addView(timing, timingParams);

        Button timeButton = button("Choose time", false);
        LinearLayout.LayoutParams timeButtonParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        timeButtonParams.topMargin = dp(22);
        alarmCard.addView(timeButton, timeButtonParams);
        timeButton.setOnClickListener(view -> chooseTime());

        LinearLayout cardSection = card();
        LinearLayout.LayoutParams sectionParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sectionParams.topMargin = dp(14);
        content.addView(cardSection, sectionParams);

        TextView sectionLabel = text("YOUR ALARM KEY", 11, MUTED, true);
        sectionLabel.setLetterSpacing(0.12f);
        cardSection.addView(sectionLabel);

        String tagId = preferences.getString(AlarmContract.KEY_TAG_ID, null);
        TextView cardStatus = text(tagId == null
                        ? "No card paired yet"
                        : "Card paired  ·  " + shortenId(tagId),
                17, Color.WHITE, true);
        LinearLayout.LayoutParams cardStatusParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardStatusParams.topMargin = dp(12);
        cardSection.addView(cardStatus, cardStatusParams);

        TextView cardHint = text(
                scanningForCard
                        ? "Hold your NFC card to the back of your phone."
                        : "Scan a compatible NFC card to dismiss your alarm.",
                13, MUTED, false);
        LinearLayout.LayoutParams hintParams = params(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(7);
        cardSection.addView(cardHint, hintParams);

        Button scanButton = button(
                scanningForCard ? "Listening for card…" : (tagId == null ? "Pair an NFC card" : "Change card"),
                false);
        LinearLayout.LayoutParams scanParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        scanParams.topMargin = dp(20);
        cardSection.addView(scanButton, scanParams);
        scanButton.setOnClickListener(view -> beginCardScan());

        Button setAlarmButton = button(
                preferences.getBoolean(AlarmContract.KEY_ENABLED, false) ? "UPDATE ALARM" : "SET MY ALARM",
                true);
        LinearLayout.LayoutParams setParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        setParams.topMargin = dp(22);
        content.addView(setAlarmButton, setParams);
        setAlarmButton.setOnClickListener(view -> scheduleAlarm());

        TextView footnote = text(
                "Your alarm keeps ringing until your paired card is tapped.",
                12, MUTED, false);
        footnote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footnoteParams = params(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footnoteParams.topMargin = dp(16);
        content.addView(footnote, footnoteParams);

        if (nfcAdapter == null || !getPackageManager().hasSystemFeature(PackageManager.FEATURE_NFC)) {
            scanButton.setEnabled(false);
            cardHint.setText(getString(R.string.no_nfc_hardware));
            cardHint.setTextColor(Color.rgb(255, 166, 142));
        } else if (!nfcAdapter.isEnabled()) {
            cardHint.setText(getString(R.string.enable_nfc_hint));
        }
        scanButton.setEnabled(!scanningForCard && nfcAdapter != null && nfcAdapter.isEnabled());
    }

    private void chooseTime() {
        new TimePickerDialog(
                this,
                (picker, hour, minute) -> {
                    selectedHour = hour;
                    selectedMinute = minute;
                    preferences.edit()
                            .putInt(AlarmContract.KEY_HOUR, hour)
                            .putInt(AlarmContract.KEY_MINUTE, minute)
                            .apply();
                    render();
                },
                selectedHour,
                selectedMinute,
                false).show();
    }

    private void beginCardScan() {
        if (nfcAdapter == null) {
            Toast.makeText(this, "This phone does not support NFC.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!nfcAdapter.isEnabled()) {
            startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
            return;
        }
        scanningForCard = true;
        render();
        enableNfcDispatch();
        Toast.makeText(this, "Hold the card to the back of your phone.", Toast.LENGTH_LONG).show();
    }

    private void enableNfcDispatch() {
        if (nfcAdapter == null || !nfcAdapter.isEnabled()) {
            return;
        }
        Intent intent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        try {
            nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
        } catch (IllegalStateException exception) {
            scanningForCard = false;
            Toast.makeText(this, "Could not start NFC scanning. Please try again.", Toast.LENGTH_LONG).show();
        }
    }

    private void disableNfcDispatch() {
        if (nfcAdapter != null) {
            try {
                nfcAdapter.disableForegroundDispatch(this);
            } catch (IllegalStateException ignored) {
                // The activity may be leaving before NFC dispatch was enabled.
            }
        }
    }

    private void scheduleAlarm() {
        if (preferences.getString(AlarmContract.KEY_TAG_ID, null) == null) {
            Toast.makeText(this, "Pair an NFC card before setting your alarm.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            schedulePending = true;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }

        AlarmManager manager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (manager == null) {
            Toast.makeText(this, "Alarm service is unavailable on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!AlarmContract.canScheduleExactAlarms(manager)) {
            schedulePending = true;
            Intent permissionIntent = new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse(AlarmContract.settingsUri(this)));
            startActivityForResult(permissionIntent, REQUEST_EXACT_ALARM);
            return;
        }

        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, selectedHour);
        next.set(Calendar.MINUTE, selectedMinute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }

        try {
            AlarmContract.schedule(this, next.getTimeInMillis());
            schedulePending = false;
            preferences.edit()
                    .putBoolean(AlarmContract.KEY_ENABLED, true)
                    .putLong(AlarmContract.KEY_AT, next.getTimeInMillis())
                    .apply();
            render();
            Toast.makeText(this, "Alarm set for " + formatTime(selectedHour, selectedMinute), Toast.LENGTH_LONG).show();
        } catch (SecurityException exception) {
            schedulePending = false;
            Toast.makeText(this, "Allow exact alarms in Settings, then try again.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS && schedulePending) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                scheduleAlarm();
            } else {
                schedulePending = false;
                Toast.makeText(this, "Allow notifications so the alarm can alert you.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private String alarmTimingLabel() {
        if (!preferences.getBoolean(AlarmContract.KEY_ENABLED, false)) {
            return "Not set";
        }
        long at = preferences.getLong(AlarmContract.KEY_AT, 0);
        if (at <= System.currentTimeMillis()) {
            return "Ready when you are";
        }
        return "Next up · " + new SimpleDateFormat("EEE, MMM d", Locale.getDefault())
                .format(new Date(at));
    }

    private String formatTime(int hour, int minute) {
        return new SimpleDateFormat("h:mm a", Locale.getDefault())
                .format(calendarFor(hour, minute).getTime());
    }

    private Calendar calendarFor(int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        return calendar;
    }

    private String toHex(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            result.append(String.format(Locale.US, "%02X", value & 0xFF));
        }
        return result.toString();
    }

    private String shortenId(String id) {
        return id.length() > 10 ? id.substring(0, 10) + "…" : id;
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(20), dp(20), dp(20));
        layout.setBackground(roundRect(PANEL, dp(22)));
        return layout;
    }

    private Button button(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(18), 0, dp(18), 0);
        button.setTextColor(primary ? BACKGROUND : Color.WHITE);
        button.setBackground(roundRect(primary ? ACCENT : Color.rgb(48, 56, 44), dp(16)));
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
