package com.example.pdfmerger;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;
import java.util.Locale;

/** In-app language selection. Works the same on every supported Android version (API 29+). */
final class Lang {
    /** Order as shown in the settings: German, English, Mandarin, Hindi, Spanish, French, Arabic, Bengali, Portuguese, Russian, Urdu. */
    static final String[] CODES = {"de", "en", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur"};
    static final String[] NATIVE_NAMES = {
            "Deutsch", "English", "中文（普通话）", "हिन्दी", "Español", "Français",
            "العربية", "বাংলা", "Português", "Русский", "اردو"};
    static final String KEY = "language", KEY_CHOSEN = "languageChosen";

    private Lang() {}

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(MergerApp.PREFS, Context.MODE_PRIVATE);
    }

    static int index(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return i;
        return -1;
    }

    /** The selected language, or the edition's default language (see res/values/variant.xml). */
    static String code(Context context) {
        String fallback = context.getResources().getString(R.string.default_language);
        String value = prefs(context).getString(KEY, fallback);
        return index(value) >= 0 ? value : fallback;
    }

    static String nativeName(String code) {
        int i = index(code);
        return i < 0 ? code : NATIVE_NAMES[i];
    }

    static Locale locale(String code) {
        return "zh".equals(code) ? Locale.SIMPLIFIED_CHINESE : new Locale(code);
    }

    static void set(Context context, String code) {
        prefs(context).edit().putString(KEY, code).commit();
    }

    /** True only in an edition that asks for the language on first start, until a choice was made. */
    static boolean needsFirstChoice(Context context) {
        return context.getResources().getBoolean(R.bool.language_picker_on_first_start)
                && !prefs(context).getBoolean(KEY_CHOSEN, false);
    }

    static Context wrap(Context base) {
        Locale locale = locale(code(base));
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocales(new LocaleList(locale));
        config.setLayoutDirection(locale);
        return base.createConfigurationContext(config);
    }
}
