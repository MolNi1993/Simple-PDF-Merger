package com.example.pdfmerger;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Language selection shown on first start in editions with language_picker_on_first_start = true. */
public final class LanguageActivity extends Activity {
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        MergerApp app = (MergerApp) getApplication();
        if (state == null) app.log.markAppStart("first-start language screen");
        LinearLayout frame = Ui.frame(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPaddingRelative(Ui.dp(this, 24), Ui.dp(this, 28), Ui.dp(this, 24), Ui.dp(this, 24));
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        body.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72)));
        TextView name = Ui.text(this, getString(R.string.app_name), 22, Ui.INK, true);
        name.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        name.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 14));
        body.addView(name);
        TextView title = Ui.text(this, getString(R.string.lang_pick_title), 19, Ui.INK, true);
        title.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        body.addView(title);
        TextView hint = Ui.text(this, getString(R.string.lang_pick_hint), 13, Ui.MUTED, false);
        hint.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        hint.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 14));
        body.addView(hint);
        String current = Lang.code(this);
        for (int i = 0; i < Lang.CODES.length; i++) {
            String code = Lang.CODES[i];
            Button option = Ui.button(this, Lang.NATIVE_NAMES[i], code.equals(current));
            option.setTextSize(16);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
            params.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            body.addView(option, params);
            option.setOnClickListener(v -> {
                Lang.set(this, code);
                Lang.prefs(this).edit().putBoolean(Lang.KEY_CHOSEN, true).commit();
                app.log.info("LANGUAGE", "First-start choice=" + code);
                startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_FROM_LANGUAGE_SCREEN, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
            });
        }
        scroll.addView(body);
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(frame);
    }
}
