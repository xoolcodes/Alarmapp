package com.xoolcodes.alarmapp;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.window.OnBackInvokedDispatcher;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class AlarmActivity extends android.app.Activity {
    private NfcAdapter nfcAdapter;
    private TextView status;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {});
        }
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfcAdapter != null && nfcAdapter.isEnabled()) {
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this,
                    2,
                    new Intent(this, AlarmActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            try {
                nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
            } catch (IllegalStateException exception) {
                status.setText(getString(R.string.keep_alarm_screen_open));
            }
        }
    }

    @Override
    protected void onPause() {
        if (nfcAdapter != null) {
            try {
                nfcAdapter.disableForegroundDispatch(this);
            } catch (IllegalStateException ignored) {
                // The activity may be leaving before NFC dispatch was enabled.
            }
        }
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!NfcAdapter.ACTION_TAG_DISCOVERED.equals(intent.getAction())) {
            return;
        }
        Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
        String scannedId = tag == null ? null : toHex(tag.getId());
        SharedPreferences preferences =
                getSharedPreferences(AlarmContract.PREFS, MODE_PRIVATE);
        String pairedId = preferences.getString(AlarmContract.KEY_TAG_ID, null);
        if (scannedId != null && scannedId.equals(pairedId)) {
            dismissAlarm(preferences);
        } else {
            status.setText(getString(R.string.wrong_card_hint));
            Toast.makeText(this, getString(R.string.wrong_card_toast), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        // Dismissal is intentionally available only through the paired NFC card.
    }

    private void render() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(30), dp(36), dp(30), dp(36));
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(39, 49, 31), Color.rgb(17, 21, 16)}));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                Insets systemBars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(
                        dp(30) + systemBars.left,
                        dp(36) + systemBars.top,
                        dp(30) + systemBars.right,
                        dp(36) + systemBars.bottom);
            }
            return insets;
        });

        TextView icon = new TextView(this);
        icon.setText("◉");
        icon.setTextSize(62);
        icon.setTextColor(Color.rgb(184, 243, 107));
        icon.setGravity(Gravity.CENTER);
        root.addView(icon, new LinearLayout.LayoutParams(-1, dp(86)));

        TextView heading = new TextView(this);
        heading.setText(getString(R.string.alarm_heading));
        heading.setTextSize(13);
        heading.setTextColor(Color.rgb(184, 243, 107));
        heading.setLetterSpacing(0.18f);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(18);
        root.addView(heading, headingParams);

        TextView title = new TextView(this);
        title.setText(getString(R.string.alarm_title));
        title.setTextSize(38);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(14);
        root.addView(title, titleParams);

        TextView instruction = new TextView(this);
        instruction.setText(getString(R.string.alarm_instruction));
        instruction.setTextSize(16);
        instruction.setTextColor(Color.rgb(192, 201, 185));
        instruction.setGravity(Gravity.CENTER);
        instruction.setLineSpacing(dp(6), 1.0f);
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(-1, -2);
        instructionParams.topMargin = dp(14);
        root.addView(instruction, instructionParams);

        status = new TextView(this);
        status.setText(nfcAdapter == null || !nfcAdapter.isEnabled()
                ? "Turn on NFC to scan your alarm card."
                : "Waiting for your card…");
        status.setTextSize(14);
        status.setTextColor(Color.rgb(184, 243, 107));
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(38);
        root.addView(status, statusParams);

        TextView bottom = new TextView(this);
        bottom.setText(getString(R.string.alarm_footer));
        bottom.setTextSize(11);
        bottom.setTextColor(Color.rgb(132, 144, 126));
        bottom.setLetterSpacing(0.13f);
        bottom.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bottomParams = new LinearLayout.LayoutParams(-1, -2);
        bottomParams.topMargin = dp(56);
        root.addView(bottom, bottomParams);
        setContentView(root);
    }

    private void dismissAlarm(SharedPreferences preferences) {
        preferences.edit().putBoolean(AlarmContract.KEY_ENABLED, false).apply();
        AlarmContract.cancel(this);
        startService(new Intent(this, AlarmService.class).setAction(AlarmService.ACTION_STOP));
        Toast.makeText(this, "Alarm off. Nice work.", Toast.LENGTH_SHORT).show();
        Intent home = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(home);
        finish();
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
