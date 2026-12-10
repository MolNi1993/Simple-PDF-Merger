package com.example.pdfmerger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Settings: interface language (list collapsed by default) and debug-log control. */
public final class SettingsActivity extends Activity {
    /** Presets in minutes; "permanently" and a custom value are offered in addition. */
    static final int[] PRESETS = {1, 2, 3, 5, 10, 15, 30, 60, 120, 240, 480, 720, 1440};
    private MergerApp app;
    private TextView logStatus, durationValue;
    private Switch manual;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { @Override public void run() { updateLog(); main.postDelayed(this, 5000); } };

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        app = (MergerApp) getApplication();
        LinearLayout frame = Ui.frame(this);
        TextView title = Ui.text(this, getString(R.string.btn_settings), 23, Ui.INK, true);
        title.setPaddingRelative(dp(20), dp(18), dp(20), dp(10));
        frame.addView(title);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(dp(16), 0, dp(16), dp(20));

        // Language: the list of languages is collapsed until the row is tapped.
        LinearLayout language = Ui.card(this, body);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClickable(true);
        row.setFocusable(true);
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(Ui.text(this, getString(R.string.settings_language), 17, Ui.INK, true));
        labels.addView(Ui.text(this, getString(R.string.settings_language_expand), 12, Ui.MUTED, false));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = Ui.text(this, Lang.nativeName(Lang.code(this)) + "  ▾", 16, Ui.TEAL, true);
        row.addView(value);
        language.addView(row);
        RadioGroup list = new RadioGroup(this);
        list.setVisibility(View.GONE);
        list.setPadding(0, dp(8), 0, 0);
        String currentCode = Lang.code(this);
        for (int i = 0; i < Lang.CODES.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(Lang.NATIVE_NAMES[i]);
            option.setTextSize(16);
            option.setTextColor(Ui.INK);
            option.setButtonTintList(ColorStateList.valueOf(Ui.TEAL));
            option.setPadding(0, dp(6), 0, dp(6));
            list.addView(option);
            if (Lang.CODES[i].equals(currentCode)) option.setChecked(true);
            final String code = Lang.CODES[i];
            option.setOnClickListener(v -> choose(code));
        }
        language.addView(list);
        row.setOnClickListener(v -> {
            boolean open = list.getVisibility() != View.VISIBLE;
            list.setVisibility(open ? View.VISIBLE : View.GONE);
            value.setText(Lang.nativeName(Lang.code(this)) + (open ? "  ▴" : "  ▾"));
        });

        // Debug log.
        LinearLayout log = Ui.card(this, body);
        log.addView(Ui.text(this, getString(R.string.settings_log_section), 17, Ui.INK, true));
        TextView explain = Ui.text(this, getString(R.string.settings_log_explain), 13, Ui.MUTED, false);
        explain.setPadding(0, dp(6), 0, dp(6));
        log.addView(explain);
        logStatus = Ui.text(this, "", 14, Ui.TEAL, true);
        logStatus.setPadding(0, dp(4), 0, dp(8));
        log.addView(logStatus);
        manual = new Switch(this);
        manual.setText(R.string.settings_log_manual);
        manual.setTextSize(15);
        manual.setTextColor(Ui.INK);
        manual.setThumbTintList(ColorStateList.valueOf(Ui.TEAL));
        manual.setChecked(app.log.isManual());
        manual.setPadding(0, dp(6), 0, dp(6));
        manual.setOnCheckedChangeListener((view, checked) -> { if (checked != app.log.isManual()) { app.log.setManual(checked); updateLog(); } });
        log.addView(manual);
        LinearLayout durationRow = new LinearLayout(this);
        durationRow.setGravity(Gravity.CENTER_VERTICAL);
        durationRow.setClickable(true);
        durationRow.setFocusable(true);
        durationRow.setPadding(0, dp(10), 0, dp(10));
        durationRow.addView(Ui.text(this, getString(R.string.settings_log_duration), 15, Ui.INK, false), new LinearLayout.LayoutParams(0, -2, 1));
        durationValue = Ui.text(this, "", 15, Ui.TEAL, true);
        durationRow.addView(durationValue);
        durationRow.setOnClickListener(v -> chooseDuration());
        log.addView(durationRow);
        log.addView(Ui.text(this, getString(R.string.settings_log_retention), 12, Ui.MUTED, false));
        Button delete = Ui.button(this, getString(R.string.settings_log_delete), false);
        delete.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(R.string.settings_log_delete)
                .setMessage(R.string.settings_log_delete_confirm)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    int count = app.log.deleteAll();
                    Toast.makeText(this, getString(R.string.settings_log_deleted, count), Toast.LENGTH_LONG).show();
                    updateLog();
                })
                .setNegativeButton(R.string.dialog_cancel, null).show());
        log.addView(delete);

        Button back = Ui.button(this, getString(R.string.back), false);
        back.setOnClickListener(v -> finish());
        body.addView(back);
        TextView footer = Ui.text(this, getString(R.string.app_name) + " · " + BuildConfig.VERSION_NAME, 12, Ui.MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        footer.setPadding(0, dp(10), 0, dp(5));
        body.addView(footer);

        scroll.addView(body);
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(frame);
        updateLog();
    }

    @Override protected void onResume() { super.onResume(); main.removeCallbacks(tick); main.post(tick); }
    @Override protected void onPause() { main.removeCallbacks(tick); super.onPause(); }

    private int dp(float n) { return Ui.dp(this, n); }

    private void choose(String code) {
        if (code.equals(Lang.code(this))) return;
        Lang.set(this, code);
        app.log.info("SETTINGS", "Interface language=" + code);
        recreate();
    }

    private String minutesLabel(int minutes) {
        return minutes == RunLog.PERMANENT ? getString(R.string.log_permanent) : getString(R.string.minutes_value, minutes);
    }

    private void updateLog() {
        logStatus.setText(app.log.status(this));
        durationValue.setText(minutesLabel(app.log.minutes()));
        if (manual.isChecked() != app.log.isManual()) manual.setChecked(app.log.isManual());
    }

    private void chooseDuration() {
        int current = app.log.minutes();
        String[] labels = new String[PRESETS.length + 2];
        int checked = PRESETS.length + 1;
        for (int i = 0; i < PRESETS.length; i++) { labels[i] = minutesLabel(PRESETS[i]); if (PRESETS[i] == current) checked = i; }
        labels[PRESETS.length] = getString(R.string.log_permanent);
        if (current == RunLog.PERMANENT) checked = PRESETS.length;
        labels[PRESETS.length + 1] = getString(R.string.log_custom) + (checked == PRESETS.length + 1 ? " (" + minutesLabel(current) + ")" : "");
        new AlertDialog.Builder(this).setTitle(R.string.settings_log_duration)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    d.dismiss();
                    if (which < PRESETS.length) setMinutes(PRESETS[which]);
                    else if (which == PRESETS.length) setMinutes(RunLog.PERMANENT);
                    else customMinutes();
                })
                .setNegativeButton(R.string.dialog_cancel, null).show();
    }

    private void customMinutes() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        int current = app.log.minutes();
        if (current > 0) input.setText(String.valueOf(current));
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPaddingRelative(dp(22), dp(8), dp(22), 0);
        wrap.addView(input);
        new AlertDialog.Builder(this).setTitle(R.string.log_custom_title).setView(wrap)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    int minutes;
                    try { minutes = Integer.parseInt(input.getText().toString().trim()); } catch (NumberFormatException ex) { minutes = 0; }
                    if (minutes < 1 || minutes > 100000) Toast.makeText(this, R.string.log_custom_invalid, Toast.LENGTH_LONG).show();
                    else setMinutes(minutes);
                })
                .setNegativeButton(R.string.dialog_cancel, null).show();
    }

    private void setMinutes(int minutes) {
        app.log.setMinutes(minutes);
        updateLog();
    }
}
