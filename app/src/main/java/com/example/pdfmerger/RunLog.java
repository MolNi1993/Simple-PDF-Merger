package com.example.pdfmerger;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Local UTF-8 debug logs (English, for comparable bug reports). Nothing is uploaded, PDF contents are never logged.
 *
 * Logging is active
 *  - during the first 24 hours after the first installation,
 *  - afterwards for the configured period after each app start (default: 1 minute; up to permanently),
 *  - while manually switched on in the menu or the settings,
 *  - until the end of a merge that started while logging was active.
 * A new .txt file is started for every app start and for every merge (only while logging is active).
 */
public final class RunLog {
    static final int PERMANENT = -1;
    static final String KEY_MANUAL = "logManual", KEY_MINUTES = "logMinutesAfterStart";
    static final int MAX_FILES = 100;
    private static final long INSTALL_WINDOW_MS = 24L * 60 * 60 * 1000, MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000;

    private final File directory;
    private final SharedPreferences prefs;
    private final Context english;
    private final long installTime, processStart;
    private long sessionStart;
    private boolean firstUiStart = true, mergeHold;
    private File current;

    RunLog(Context context, SharedPreferences prefs) {
        this.prefs = prefs;
        directory = new File(context.getFilesDir(), "logs");
        directory.mkdirs();
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(Locale.ENGLISH);
        english = context.createConfigurationContext(config);
        long installed = 0;
        try { installed = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).firstInstallTime; }
        catch (Exception ignored) { }
        installTime = installed;
        processStart = sessionStart = System.currentTimeMillis();
        cleanup();
        info("SESSION", "Process started");
    }

    // ----- Policy -----

    private String reason() {
        long now = System.currentTimeMillis();
        if (prefs.getBoolean(KEY_MANUAL, false)) return "switched on manually";
        if (installTime > 0 && now >= installTime && now < installTime + INSTALL_WINDOW_MS) return "first 24 hours after installation";
        int minutes = minutes();
        if (minutes == PERMANENT) return "permanently";
        if (now < sessionStart + minutes * 60_000L) return minutes + " min after app start";
        if (mergeHold) return "merge started while logging was active";
        return null;
    }

    synchronized boolean isActive() { return reason() != null; }
    synchronized boolean isManual() { return prefs.getBoolean(KEY_MANUAL, false); }

    synchronized int minutes() {
        int value = prefs.getInt(KEY_MINUTES, 1);
        return value == PERMANENT || value > 0 ? value : 1;
    }

    synchronized void setMinutes(int value) {
        boolean before = isActive();
        prefs.edit().putInt(KEY_MINUTES, value).commit();
        String text = "Logging after app start: " + (value == PERMANENT ? "permanently" : value + " min");
        if (before || isActive()) write("INFO", "SETTINGS", text, null, true);
    }

    synchronized void setManual(boolean on) {
        if (on) { prefs.edit().putBoolean(KEY_MANUAL, true).commit(); info("LOGGING", "Manual logging switched on"); }
        else { info("LOGGING", "Manual logging switched off"); prefs.edit().putBoolean(KEY_MANUAL, false).commit(); }
    }

    /** A user-visible app start (launcher, notification). The first one right after process start is the same session. */
    synchronized void markAppStart(String how) {
        long now = System.currentTimeMillis();
        boolean sameSession = firstUiStart && now - processStart < 5000;
        firstUiStart = false;
        if (!sameSession) { sessionStart = now; current = null; }
        info("SESSION", "App opened (" + how + ")");
    }

    /** Starts a separate file for a merge and keeps logging until {@link #endMerge()} if logging is active now. */
    synchronized void beginMerge() {
        if (!isActive()) return;
        current = null;
        mergeHold = true;
        info("SESSION", "Merge run");
    }

    synchronized void endMerge() { mergeHold = false; }

    // ----- Writing -----

    synchronized void info(String tag, String message) { write("INFO", tag, message, null, false); }

    synchronized void error(String tag, Throwable error) {
        String text = error instanceof UserException ? ((UserException) error).msg.render(english) : error.toString();
        write("ERROR", tag, text, error, false);
    }

    private void write(String level, String tag, String message, Throwable error, boolean force) {
        String why = reason();
        if (why == null && !force) return;
        if (current == null) {
            current = new File(directory, "PDF_Merger_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT).format(new Date()) + ".txt");
            append(line("INFO", "LOG", english.getString(R.string.app_name) + " " + BuildConfig.VERSION_NAME + " (" + BuildConfig.APPLICATION_ID
                    + "); Android " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT + "; device " + Build.MANUFACTURER + " " + Build.MODEL
                    + "; logging active: " + (why == null ? "settings change" : why)));
        }
        String text = line(level, tag, message);
        if (error != null) text += Log.getStackTraceString(error) + "\n";
        append(text);
    }

    private static String line(String level, String tag, String message) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(new Date()) + " [" + level + "] " + tag + ": " + message + "\n";
    }

    private void append(String text) {
        try (FileOutputStream out = new FileOutputStream(current, true)) { out.write(text.getBytes(StandardCharsets.UTF_8)); }
        catch (IOException ex) { Log.e("PDFMergerLog", "Log could not be written", ex); }
    }

    // ----- Files -----

    synchronized File current() { return current != null && current.isFile() ? current : null; }

    synchronized File[] files() {
        File[] files = directory.listFiles(f -> f.isFile() && f.getName().endsWith(".txt"));
        if (files == null) return new File[0];
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return files;
    }

    /** Removes logs older than 30 days and keeps at most {@link #MAX_FILES} files. */
    private void cleanup() {
        File[] files = files();
        long limit = System.currentTimeMillis() - MAX_AGE_MS;
        for (int i = 0; i < files.length; i++) if (i >= MAX_FILES || files[i].lastModified() < limit) files[i].delete();
    }

    synchronized int deleteAll() {
        int count = 0;
        for (File file : files()) if (file.delete()) count++;
        current = null;
        info("LOGGING", "All logs deleted by the user (" + count + ")");
        return count;
    }

    // ----- Status for the settings screen -----

    synchronized String status(Context c) {
        long now = System.currentTimeMillis();
        Locale locale = c.getResources().getConfiguration().getLocales().get(0);
        if (prefs.getBoolean(KEY_MANUAL, false)) return c.getString(R.string.log_status_manual);
        int minutes = minutes();
        if (minutes == PERMANENT) return c.getString(R.string.log_status_permanent);
        if (installTime > 0 && now >= installTime && now < installTime + INSTALL_WINDOW_MS)
            return c.getString(R.string.log_status_install, when(installTime + INSTALL_WINDOW_MS, now, locale));
        long until = sessionStart + minutes * 60_000L;
        if (now < until) return c.getString(R.string.log_status_until, when(until, now, locale));
        if (mergeHold) return c.getString(R.string.log_status_merge);
        return c.getString(R.string.log_status_inactive);
    }

    private static String when(long time, long now, Locale locale) {
        DateFormat format = time - now < 12L * 60 * 60 * 1000
                ? DateFormat.getTimeInstance(DateFormat.SHORT, locale)
                : DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale);
        return format.format(new Date(time));
    }
}
