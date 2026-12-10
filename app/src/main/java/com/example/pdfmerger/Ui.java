package com.example.pdfmerger;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers for the programmatic layouts shared by all screens. */
final class Ui {
    static final int INK = 0xff172f43, MUTED = 0xff617384, TEAL = 0xff087f83, BACKGROUND = 0xfff4f7fa;

    private Ui() {}

    static int dp(Context c, float n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, CharSequence value, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(dp(c, 3), 1);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    static Button button(Context c, CharSequence label, boolean primary) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(primary ? 0xffffffff : TEAL);
        b.setBackgroundTintList(ColorStateList.valueOf(primary ? TEAL : 0xffe7f1f2));
        return b;
    }

    static LinearLayout card(Context c, LinearLayout parent) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPaddingRelative(dp(c, 17), dp(c, 17), dp(c, 17), dp(c, 15));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xffffffff);
        shape.setCornerRadius(dp(c, 20));
        card.setBackground(shape);
        card.setElevation(dp(c, 1));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(c, 5), 0, dp(c, 13));
        parent.addView(card, params);
        return card;
    }

    /** Root layout that keeps content clear of system bars and display cutouts (edge-to-edge on Android 15). */
    static LinearLayout frame(Activity a) {
        LinearLayout frame = new LinearLayout(a);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackgroundColor(BACKGROUND);
        frame.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        return frame;
    }
}
