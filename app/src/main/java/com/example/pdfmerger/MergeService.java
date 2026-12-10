package com.example.pdfmerger;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility;
import com.tom_roush.pdfbox.pdmodel.*;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CancellationException;

/**
 * Owns the entire merge, independently of the Activity's lifecycle. Runs as a foreground service of type dataSync;
 * Android 15 limits such services to about 6 hours per day, which {@link #onTimeout(int, int)} handles.
 */
public final class MergeService extends Service {
    static final String CHANNEL = "pdf_merge_progress", ACTION_CANCEL = "com.example.pdfmerger.CANCEL";
    private static final int NOTIFICATION = 30;
    private MergerApp app;
    private Handler main;
    private Thread worker;
    private volatile boolean cancelled, timedOut;
    private PowerManager.WakeLock wake;
    private final Runnable notificationTick = new Runnable() {
        @Override public void run() {
            if (app.progress.snapshot().running) {
                getSystemService(NotificationManager.class).notify(NOTIFICATION, notification(false));
                main.postDelayed(this, 2000);
            }
        }
    };

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override public void onCreate() {
        super.onCreate();
        app = (MergerApp) getApplication();
        main = new Handler(Looper.getMainLooper());
        NotificationChannel channel = new NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.notif_channel_desc));
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_CANCEL.equals(intent.getAction())) {
            cancelled = true;
            if (worker != null) worker.interrupt();
            app.log.info("CANCEL", "Requested by the user");
            if (worker == null) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
            return START_NOT_STICKY;
        }
        if (worker != null) return START_NOT_STICKY;
        // A foreground notification is posted before reading files or opening PDFs.
        startForeground(NOTIFICATION, notification(false), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        if (intent == null || intent.getStringExtra("request") == null) {
            fail(new UserException(R.string.err_no_job));
            app.log.endMerge();
            stopForeground(STOP_FOREGROUND_REMOVE); stopSelf();
            return START_NOT_STICKY;
        }
        wake = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PDFMerger:Merge");
        wake.acquire(6L * 60 * 60 * 1000);
        String request = intent.getStringExtra("request");
        worker = new Thread(() -> {
            try { process(new File(request)); }
            catch (CancellationException ex) { cancelledResult(); }
            catch (Throwable ex) { if (cancelled) cancelledResult(); else fail(ex); }
            finally {
                app.prefs.edit().putBoolean("running", false).remove("partialOutput").commit();
                new File(request).delete();
                if (wake != null && wake.isHeld()) wake.release();
                app.log.endMerge();
                main.post(() -> {
                    main.removeCallbacks(notificationTick);
                    stopForeground(STOP_FOREGROUND_REMOVE);
                    if (!cancelled) getSystemService(NotificationManager.class).notify(NOTIFICATION, notification(true));
                    stopSelf();
                });
            }
        }, "PDF-Merge");
        worker.start();
        main.post(notificationTick);
        return START_NOT_STICKY;
    }

    private void cancelledResult() {
        if (timedOut) return; // the time-limit message set in onTimeout stays visible
        app.message = new Msg(R.string.msg_cancelled);
        app.progress.finish(false, app.message);
        app.log.info("CANCELLED", "Merge cancelled; input list kept");
    }

    private void fail(Throwable ex) {
        Msg detail;
        if (ex instanceof UserException) detail = ((UserException) ex).msg;
        else if (ex instanceof OutOfMemoryError) detail = new Msg(R.string.err_oom);
        else detail = Msg.raw(ex.getMessage() == null ? ex.toString() : ex.getMessage());
        app.message = new Msg(R.string.msg_error, detail);
        app.progress.finish(false, app.message);
        app.log.error("MERGE", ex);
    }

    private Notification notification(boolean done) {
        MergerApp.Snapshot state = app.progress.snapshot();
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String percent = getString(R.string.percent, state.percent());
        String summary = getString(R.string.notif_summary, percent, MergerApp.duration(this, state.elapsed()), state.remaining(this));
        String message = app.message.render(this);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification).setColor(Ui.TEAL)
                .setContentTitle(done ? getString(state.success ? R.string.notif_done_ok : R.string.notif_done_other)
                        : getString(R.string.app_name) + " · " + percent)
                .setContentText(done ? message : summary)
                .setStyle(new Notification.BigTextStyle().bigText(done ? message : state.phase.render(this) + "\n" + summary))
                .setContentIntent(content).setOnlyAlertOnce(true).setOngoing(!done).setAutoCancel(done)
                .setCategory(Notification.CATEGORY_PROGRESS);
        if (!done) {
            b.setProgress(100, state.percent(), false);
            PendingIntent cancel = PendingIntent.getService(this, 1, new Intent(this, MergeService.class).setAction(ACTION_CANCEL),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            b.addAction(new Notification.Action.Builder(null, getString(R.string.cancel_yes), cancel).build());
        }
        return b.build();
    }

    private void check() { if (cancelled || Thread.currentThread().isInterrupted()) throw new CancellationException(); }
    private void update(double fraction, Msg phase) { check(); app.progress.update(fraction, phase); }

    private void process(File request) throws Exception {
        JSONObject config;
        try (InputStream in = new FileInputStream(request)) { config = new JSONObject(readUtf8(in)); }
        JSONArray array = config.getJSONArray("files");
        ArrayList<MergerApp.Entry> selected = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) selected.add(MergerApp.Entry.fromJson(array.getJSONObject(i)));
        if (selected.isEmpty()) throw new UserException(R.string.err_no_inputs);
        Collections.sort(selected, Comparator.comparing((MergerApp.Entry e) -> e.name.toLowerCase(Locale.ROOT)).thenComparing(e -> e.uri.toString()));
        Uri tree = MergerApp.parse(config.optString("output", null));
        boolean outline = config.optBoolean("bookmarks", true);
        int n = selected.size();
        app.log.info("JOB", "PDFs=" + n + "; bookmarks=" + outline + "; target=" + (tree == null ? "Downloads" : tree));
        File work = new File(getCacheDir(), "merge_job_" + System.currentTimeMillis());
        if (!work.mkdirs()) throw new UserException(R.string.err_tempdir);
        Uri output = null; boolean published = false;
        try {
            ArrayList<File> copies = new ArrayList<>();
            long known = 0; int knownCount = 0;
            for (MergerApp.Entry e : selected) if (e.size > 0) { known += e.size; knownCount++; }
            long average = knownCount == 0 ? 1024 * 1024 : Math.max(1, known / knownCount);
            double total = 0, completed = 0;
            for (MergerApp.Entry e : selected) total += e.size > 0 ? e.size : average;
            for (int i = 0; i < n; i++) {
                check();
                MergerApp.Entry e = selected.get(i);
                Msg phase = new Msg(R.string.phase_read, i + 1, n, e.name);
                app.log.info("READ", (i + 1) + ". " + e.name + "; bytes=" + e.size + "; uri=" + e.uri);
                File copy = new File(work, "input_" + i + ".pdf");
                double weight = e.size > 0 ? e.size : average;
                try (InputStream in = getContentResolver().openInputStream(e.uri); OutputStream out = new FileOutputStream(copy)) {
                    if (in == null) throw new UserException(R.string.err_unreadable, e.name);
                    byte[] buffer = new byte[65536]; int read; long bytes = 0, last = 0;
                    while ((read = in.read(buffer)) != -1) {
                        check(); out.write(buffer, 0, read); bytes += read;
                        if (SystemClock.elapsedRealtime() - last > 150) {
                            double part = e.size > 0 ? Math.min(1, (double) bytes / e.size) : 0;
                            update(.25 * (completed + weight * part) / total, phase); last = SystemClock.elapsedRealtime();
                        }
                    }
                }
                copies.add(copy); completed += weight; update(.25 * completed / total, phase);
            }
            File result = new File(work, "merged.pdf");
            ArrayList<Integer> starts = new ArrayList<>();
            int expectedPages = 0; completed = 0;
            MemoryUsageSetting memory = MemoryUsageSetting.setupTempFileOnly().setTempDir(work);
            try (PDDocument document = new PDDocument(memory)) {
                PDFMergerUtility merger = new PDFMergerUtility();
                for (int i = 0; i < n; i++) {
                    check();
                    MergerApp.Entry e = selected.get(i);
                    Msg phase = new Msg(R.string.phase_merge, i + 1, n, e.name);
                    update(.25 + .60 * completed / total, phase);
                    try (PDDocument source = PDDocument.load(copies.get(i), MemoryUsageSetting.setupTempFileOnly().setTempDir(work))) {
                        int pages = source.getNumberOfPages();
                        if (pages == 0) throw new UserException(R.string.err_no_pages, e.name);
                        starts.add(document.getNumberOfPages()); expectedPages += pages;
                        merger.appendDocument(document, source);
                        app.log.info("IMPORT", e.name + "; pages=" + pages + "; firstPage=" + (starts.get(i) + 1));
                    }
                    completed += e.size > 0 ? e.size : average;
                    update(.25 + .60 * completed / total, phase);
                    copies.get(i).delete();
                }
                check();
                if (document.getNumberOfPages() != expectedPages) throw new UserException(R.string.err_page_count);
                // Explicitly replace imported outlines, or remove them entirely when disabled.
                PDDocumentCatalog catalog = document.getDocumentCatalog();
                catalog.setDocumentOutline(null); catalog.setPageMode(PageMode.USE_NONE);
                if (outline) {
                    PDDocumentOutline root = new PDDocumentOutline();
                    for (int i = 0; i < n; i++) {
                        PDOutlineItem item = new PDOutlineItem();
                        String title = bookmarkName(selected.get(i).name);
                        item.setTitle(title.isEmpty() ? getString(R.string.bookmark_fallback, i + 1) : title);
                        PDPageFitDestination dest = new PDPageFitDestination(); dest.setPage(document.getPage(starts.get(i)));
                        item.setDestination(dest); root.addLast(item);
                    }
                    root.openNode(); catalog.setDocumentOutline(root); catalog.setPageMode(PageMode.USE_OUTLINES);
                }
                update(.85, new Msg(R.string.phase_save));
                app.log.info("SAVE", "pages=" + expectedPages + "; bookmarks=" + outline);
                document.save(result);
            }
            check(); update(.93, new Msg(R.string.phase_write));
            String name = getString(R.string.output_prefix) + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ROOT).format(new Date()) + ".pdf";
            output = createOutput(tree, name);
            app.prefs.edit().putString("partialOutput", output.toString()).commit();
            try (InputStream in = new FileInputStream(result); OutputStream out = getContentResolver().openOutputStream(output, "w")) {
                if (out == null) throw new UserException(R.string.err_output_open);
                byte[] buffer = new byte[65536]; int read; long bytes = 0, last = 0;
                Msg phase = new Msg(R.string.phase_write_file, name);
                while ((read = in.read(buffer)) != -1) {
                    check(); out.write(buffer, 0, read); bytes += read;
                    if (SystemClock.elapsedRealtime() - last > 150) {
                        update(.93 + .069 * bytes / Math.max(1.0, result.length()), phase); last = SystemClock.elapsedRealtime();
                    }
                }
                out.flush();
            }
            check();
            if (tree == null) {
                ContentValues visible = new ContentValues(); visible.put(MediaStore.MediaColumns.IS_PENDING, 0);
                if (getContentResolver().update(output, visible, null, null) < 1) throw new UserException(R.string.err_publish);
            }
            published = true; app.resultUri = output;
            app.prefs.edit().putString("lastResult", output.toString()).remove("partialOutput").commit();
            app.message = new Msg(R.string.msg_done, name, n, expectedPages);
            app.progress.finish(true, new Msg(R.string.phase_done, name));
            app.log.info("DONE", name + "; PDFs=" + n + "; pages=" + expectedPages + "; uri=" + output
                    + "; duration=" + MergerApp.duration(this, app.progress.snapshot().elapsed()));
        } finally {
            if (!published && output != null) try { getContentResolver().delete(output, null, null); }
            catch (Exception ex) { app.log.error("REMOVE INCOMPLETE OUTPUT", ex); }
            MergerApp.deleteTree(work);
        }
    }

    /** Bookmark title from a file name: letters and digits are kept, every other character becomes a space. */
    static String bookmarkName(String filename) {
        return filename.replaceAll("(?i)(?:\\.mht)?\\.pdf$", "").replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll(" +", " ");
    }

    private Uri createOutput(Uri tree, String name) throws Exception {
        if (tree != null) {
            Uri root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            Uri created = DocumentsContract.createDocument(getContentResolver(), root, "application/pdf", name);
            if (created == null) throw new UserException(R.string.err_output_not_writable);
            return created;
        }
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/");
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri created = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (created == null) throw new UserException(R.string.err_downloads_not_writable);
        return created;
    }

    static String readUtf8(InputStream in) throws IOException {
        ByteArrayOutputStream text = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int n;
        while ((n = in.read(buffer)) != -1) text.write(buffer, 0, n);
        return new String(text.toByteArray(), StandardCharsets.UTF_8);
    }

    @Override public void onTimeout(int startId, int type) {
        app.log.info("SYSTEM TIME LIMIT", "Android reached the time limit for this foreground service type");
        timedOut = true; cancelled = true;
        if (worker != null) worker.interrupt();
        app.message = new Msg(R.string.msg_timeout);
        app.progress.finish(false, app.message);
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf();
    }

    @Override public void onDestroy() {
        main.removeCallbacks(notificationTick);
        if (worker != null && worker.isAlive() && app.progress.snapshot().running) { cancelled = true; worker.interrupt(); }
        if (wake != null && wake.isHeld()) wake.release();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
