package com.example.pdfmerger;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import org.json.*;
import java.io.*;
import java.util.*;

public class MergerApp extends Application {
    /** Same preference file as earlier versions, so selections and settings survive the update. */
    static final String PREFS = "MainActivity";

    final ArrayList<Entry> entries = new ArrayList<>();
    final Progress progress = new Progress();
    RunLog log;
    SharedPreferences prefs;
    Uri inputTree, outputTree, resultUri;
    boolean addedFiles;
    volatile boolean scanning;
    volatile Msg message = new Msg(R.string.msg_welcome);

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        log = new RunLog(this, prefs);
        PDFBoxResourceLoader.init(this);
        outputTree = parse(prefs.getString("outputTree", null));
        inputTree = parse(prefs.getString("inputTree", null));
        addedFiles = prefs.getBoolean("addedFiles", false);
        resultUri = parse(prefs.getString("lastResult", null));
        try {
            JSONArray list = new JSONArray(prefs.getString("selection", "[]"));
            for (int i = 0; i < list.length(); i++) entries.add(Entry.fromJson(list.getJSONObject(i)));
        } catch (Exception ex) { log.error("RESTORE SELECTION", ex); }
        if (prefs.getBoolean("running", false)) {
            String partial = prefs.getString("partialOutput", null);
            if (partial != null) try { getContentResolver().delete(Uri.parse(partial), null, null); }
            catch (Exception ex) { log.error("REMOVE INCOMPLETE OUTPUT", ex); }
            message = new Msg(R.string.msg_interrupted);
            log.info("INTERRUPTED", "The previous run was stopped by the system; input list restored");
            prefs.edit().putBoolean("running", false).remove("partialOutput").apply();
        }
        // Temporary job files contain no reusable state; interrupted work is restarted explicitly.
        File[] stale = getCacheDir().listFiles(f -> f.getName().startsWith("merge_job_"));
        if (stale != null) for (File file : stale) deleteTree(file);
        File[] requests = getFilesDir().listFiles(f -> f.getName().startsWith("merge_request_") && f.getName().endsWith(".json"));
        if (requests != null) for (File file : requests) file.delete();
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            log.error("UNCAUGHT / " + thread.getName(), error);
            if (previous != null) previous.uncaughtException(thread, error);
        });
        log.info("SETTINGS", "language=" + Lang.code(this) + "; bookmarks=" + prefs.getBoolean("bookmarks", true)
                + "; inputs=" + entries.size() + "; output=" + (outputTree == null ? "Downloads" : outputTree)
                + "; logMinutes=" + log.minutes() + "; manualLog=" + log.isManual());
    }

    static Uri parse(String text) { return text == null ? null : Uri.parse(text); }

    void saveSelection() {
        JSONArray list = new JSONArray();
        try { for (Entry e : entries) list.put(e.toJson()); }
        catch (JSONException ex) { log.error("SAVE SELECTION", ex); }
        SharedPreferences.Editor edit = prefs.edit().putString("selection", list.toString()).putBoolean("addedFiles", addedFiles);
        if (inputTree == null) edit.remove("inputTree"); else edit.putString("inputTree", inputTree.toString());
        edit.apply();
    }

    static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteTree(child);
        file.delete();
    }

    static String duration(Context c, long millis) {
        long s = Math.max(0, millis) / 1000, h = s / 3600, m = (s % 3600) / 60;
        return h > 0 ? c.getString(R.string.duration_hms, h, m, s % 60) : c.getString(R.string.duration_ms, m, s % 60);
    }

    static final class Entry {
        final Uri uri; final String name; final long size;
        Entry(Uri uri, String name, long size) { this.uri = uri; this.name = name; this.size = size; }
        JSONObject toJson() throws JSONException { return new JSONObject().put("uri", uri.toString()).put("name", name).put("size", size); }
        static Entry fromJson(JSONObject o) throws JSONException { return new Entry(Uri.parse(o.getString("uri")), o.getString("name"), o.optLong("size", -1)); }
    }

    static final class Progress {
        private boolean running, success;
        private double fraction;
        private long started, finished;
        private Msg phase = new Msg(R.string.phase_ready);
        synchronized void begin() { running = true; success = false; fraction = 0; started = SystemClock.elapsedRealtime(); finished = 0; phase = new Msg(R.string.phase_prepare); }
        synchronized void update(double value, Msg text) { fraction = Math.max(fraction, Math.min(.999, value)); phase = text; }
        synchronized void finish(boolean ok, Msg text) { running = false; success = ok; if (ok) fraction = 1; finished = SystemClock.elapsedRealtime(); phase = text; }
        synchronized void reset() { running = false; success = false; fraction = 0; started = finished = 0; phase = new Msg(R.string.phase_ready); }
        synchronized Snapshot snapshot() { return new Snapshot(running, success, fraction, started, finished, phase); }
    }

    static final class Snapshot {
        final boolean running, success; final double fraction; final long started, finished; final Msg phase;
        Snapshot(boolean running, boolean success, double fraction, long started, long finished, Msg phase) {
            this.running = running; this.success = success; this.fraction = fraction; this.started = started; this.finished = finished; this.phase = phase;
        }
        int percent() { return success ? 100 : Math.min(99, (int) (fraction * 100)); }
        long elapsed() { return started == 0 ? 0 : Math.max(0, (running ? SystemClock.elapsedRealtime() : finished) - started); }
        String remaining(Context c) {
            if (success) return duration(c, 0);
            if (!running) return "—";
            if (fraction < .02 || elapsed() < 1500) return c.getString(R.string.remaining_calc);
            long estimate = (long) (elapsed() * (1 - fraction) / fraction);
            return c.getString(R.string.remaining_approx, duration(c, Math.max(1000, estimate)));
        }
    }
}
