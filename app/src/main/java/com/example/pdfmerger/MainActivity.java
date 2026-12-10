package com.example.pdfmerger;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MainActivity extends Activity {
    static final String EXTRA_FROM_LANGUAGE_SCREEN = "fromLanguageScreen";
    private static final int PICK_FOLDER = 1, PICK_FILES = 2, PICK_OUTPUT = 3, EXPORT_LOG = 4, NOTIFICATIONS = 5;
    private MergerApp app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Button folderButton, filesButton, outputButton, outputResetButton, mergeButton, clearButton, openButton, cancelButton;
    private CheckBox bookmarks;
    private ProgressBar progress;
    private TextView inputLabel, outputLabel, status, percent, elapsed, remaining, phase;
    private File pendingLog;
    private boolean startAfterPermission, ui;
    private String lastInput = "", shownLanguage;
    private final Runnable refresh = new Runnable() { @Override public void run() { render(); main.postDelayed(this, 500); } };

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Lang.wrap(base)); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        app = (MergerApp) getApplication();
        if (Lang.needsFirstChoice(this)) {
            startActivity(new Intent(this, LanguageActivity.class));
            finish();
            return;
        }
        if (state != null) {
            String pending = state.getString("pendingLog");
            if (pending != null) pendingLog = new File(pending);
            startAfterPermission = state.getBoolean("startAfterPermission", false);
        } else if (!getIntent().getBooleanExtra(EXTRA_FROM_LANGUAGE_SCREEN, false)) app.log.markAppStart("main screen");
        shownLanguage = Lang.code(this);
        app.log.info("UI", "Main screen created; language=" + shownLanguage + "; backgroundRun=" + app.progress.snapshot().running);

        LinearLayout frame = Ui.frame(this);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPaddingRelative(dp(20), dp(15), dp(12), dp(10));
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        header.addView(icon, new LinearLayout.LayoutParams(dp(50), dp(50)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPaddingRelative(dp(12), 0, 0, 0);
        titles.addView(text(getString(R.string.app_name), 23, Ui.INK, true));
        titles.addView(text(getString(R.string.app_tagline), 12, Ui.MUTED, false));
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        Button menu = button("⋮", false);
        menu.setTextSize(25); menu.setMinWidth(0); menu.setMinimumWidth(0);
        menu.setContentDescription(getString(R.string.menu_desc));
        header.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(48)));
        menu.setOnClickListener(v -> showMenu(menu));
        frame.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(dp(16), 0, dp(16), dp(20));

        LinearLayout input = Ui.card(this, body);
        input.addView(text(getString(R.string.sec_input), 12, Ui.TEAL, true));
        input.addView(text(getString(R.string.input_title), 19, Ui.INK, true));
        TextView order = text(getString(R.string.input_order), 13, Ui.MUTED, false);
        order.setPadding(0, dp(5), 0, dp(8)); input.addView(order);
        LinearLayout inputButtons = new LinearLayout(this);
        inputButtons.setOrientation(LinearLayout.HORIZONTAL); input.addView(inputButtons);
        folderButton = button(getString(R.string.btn_folder), false); addHalf(inputButtons, folderButton);
        filesButton = button(getString(R.string.btn_files), false); addHalf(inputButtons, filesButton);
        folderButton.setOnClickListener(v -> chooseFolder(PICK_FOLDER));
        filesButton.setOnClickListener(v -> chooseFiles());
        inputLabel = text("", 14, Ui.INK, false);
        inputLabel.setTextIsSelectable(true); inputLabel.setPadding(0, dp(8), 0, dp(8)); input.addView(inputLabel);
        clearButton = button(getString(R.string.btn_clear), false); input.addView(clearButton);
        clearButton.setOnClickListener(v -> {
            app.entries.clear(); app.inputTree = null; app.addedFiles = false; app.saveSelection(); app.progress.reset();
            app.message = new Msg(R.string.msg_cleared);
            app.log.info("RESET", "Input list cleared; output folder and settings kept");
            render();
        });

        LinearLayout output = Ui.card(this, body);
        output.addView(text(getString(R.string.sec_output), 12, Ui.TEAL, true));
        outputLabel = text("", 15, Ui.INK, true);
        outputLabel.setPadding(0, dp(8), 0, dp(6)); output.addView(outputLabel);
        outputButton = button(getString(R.string.btn_output), false); output.addView(outputButton);
        outputButton.setOnClickListener(v -> chooseFolder(PICK_OUTPUT));
        outputResetButton = button(getString(R.string.btn_output_reset), false); output.addView(outputResetButton);
        outputResetButton.setOnClickListener(v -> {
            app.outputTree = null; app.prefs.edit().remove("outputTree").apply();
            app.message = new Msg(R.string.msg_output_downloads);
            app.log.info("OUTPUT", "Downloads (default)"); render();
        });
        bookmarks = new CheckBox(this);
        bookmarks.setText(R.string.chk_bookmarks); bookmarks.setTextSize(15); bookmarks.setTextColor(Ui.INK);
        bookmarks.setButtonTintList(ColorStateList.valueOf(Ui.TEAL));
        bookmarks.setChecked(app.prefs.getBoolean("bookmarks", true)); output.addView(bookmarks);
        bookmarks.setOnCheckedChangeListener((view, checked) -> {
            app.prefs.edit().putBoolean("bookmarks", checked).apply();
            app.log.info("BOOKMARKS", checked ? "on" : "off (no outline in the output)");
        });
        output.addView(text(getString(R.string.bookmarks_note), 12, Ui.MUTED, false));

        mergeButton = button(getString(R.string.btn_merge), true);
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(-1, dp(56));
        startParams.setMargins(0, dp(4), 0, dp(14)); body.addView(mergeButton, startParams);
        mergeButton.setOnClickListener(v -> requestStart());

        LinearLayout processing = Ui.card(this, body);
        processing.addView(text(getString(R.string.sec_progress), 12, Ui.TEAL, true));
        percent = text("", 38, Ui.INK, true); processing.addView(percent);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setProgressTintList(ColorStateList.valueOf(Ui.TEAL));
        processing.addView(progress, new LinearLayout.LayoutParams(-1, dp(12)));
        phase = text("", 14, Ui.INK, true); phase.setPadding(0, dp(12), 0, dp(8)); processing.addView(phase);
        elapsed = text("", 14, Ui.MUTED, false); processing.addView(elapsed);
        remaining = text("", 14, Ui.MUTED, false); processing.addView(remaining);
        status = text("", 14, Ui.INK, false); status.setPadding(0, dp(12), 0, dp(4)); status.setTextIsSelectable(true); processing.addView(status);
        TextView background = text(getString(R.string.background_note), 12, Ui.MUTED, false);
        background.setPadding(0, dp(8), 0, 0); processing.addView(background);
        cancelButton = button(getString(R.string.btn_cancel_run), false); processing.addView(cancelButton);
        cancelButton.setOnClickListener(v -> confirmCancel());
        openButton = button(getString(R.string.btn_open), false); processing.addView(openButton);
        openButton.setOnClickListener(v -> openResult());

        Button settings = button(getString(R.string.btn_settings), false); body.addView(settings);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        Button logs = button(getString(R.string.btn_logs), false); body.addView(logs);
        logs.setOnClickListener(v -> listLogs());
        Button exit = button(getString(R.string.btn_exit), false); body.addView(exit);
        exit.setOnClickListener(v -> exitApp());
        TextView footer = text(getString(R.string.footer, BuildConfig.VERSION_NAME), 12, Ui.MUTED, false);
        footer.setGravity(Gravity.CENTER); footer.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        footer.setPadding(0, dp(10), 0, dp(5)); body.addView(footer);

        scroll.addView(body);
        frame.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(frame);
        ui = true;
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!ui) return;
        if (!Lang.code(this).equals(shownLanguage)) { recreate(); return; }
        main.removeCallbacks(refresh); main.post(refresh);
    }

    @Override protected void onPause() { main.removeCallbacks(refresh); super.onPause(); }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (pendingLog != null) state.putString("pendingLog", pendingLog.getAbsolutePath());
        state.putBoolean("startAfterPermission", startAfterPermission);
    }

    private int dp(float n) { return Ui.dp(this, n); }
    private TextView text(String value, int size, int color, boolean bold) { return Ui.text(this, value, size, color, bold); }
    private Button button(String label, boolean primary) { return Ui.button(this, label, primary); }
    private void addHalf(LinearLayout row, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(2), 0, dp(2), 0); row.addView(child, p);
    }

    private void render() {
        if (!ui) return;
        MergerApp.Snapshot state = app.progress.snapshot();
        boolean busy = state.running || app.scanning;
        for (Button b : new Button[]{folderButton, filesButton, outputButton, outputResetButton, clearButton}) b.setEnabled(!busy);
        mergeButton.setEnabled(!busy && !app.entries.isEmpty());
        bookmarks.setEnabled(!busy);
        int count = app.entries.size();
        String summary;
        if (app.inputTree != null && app.addedFiles) summary = getString(R.string.input_summary_folder_files, count, folderName(app.inputTree));
        else if (app.inputTree != null) summary = getString(R.string.input_summary_folder, count, folderName(app.inputTree));
        else if (app.addedFiles) summary = getString(R.string.input_summary_files, count);
        else summary = getString(R.string.input_summary_plain, count);
        StringBuilder input = new StringBuilder(summary);
        ArrayList<MergerApp.Entry> display = new ArrayList<>(app.entries);
        display.sort(Comparator.comparing(e -> e.name.toLowerCase(Locale.ROOT)));
        for (int i = 0; i < Math.min(6, display.size()); i++) input.append("\n").append(i + 1).append(". ").append(display.get(i).name);
        if (display.size() > 6) input.append("\n").append(getString(R.string.input_more, display.size() - 6));
        if (!lastInput.equals(input.toString())) { lastInput = input.toString(); inputLabel.setText(lastInput); }
        outputLabel.setText(app.outputTree == null ? getString(R.string.output_default) : getString(R.string.output_folder, folderName(app.outputTree)));
        percent.setText(getString(R.string.percent, state.percent()));
        progress.setProgress(state.percent(), true);
        phase.setText(app.scanning ? getString(R.string.phase_scanning) : state.phase.render(this));
        elapsed.setText(getString(R.string.elapsed, MergerApp.duration(this, state.elapsed())));
        remaining.setText(getString(R.string.remaining, state.remaining(this)));
        status.setText(app.message.render(this));
        cancelButton.setVisibility(state.running ? View.VISIBLE : View.GONE);
        openButton.setVisibility(app.resultUri != null && !busy ? View.VISIBLE : View.GONE);
    }

    private String folderName(Uri uri) {
        try { return DocumentsContract.getTreeDocumentId(uri); } catch (Exception e) { return uri.toString(); }
    }

    private void chooseFolder(int request) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        Uri initial = request == PICK_OUTPUT ? app.outputTree : app.inputTree;
        if (initial != null) i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        app.log.info("FOLDER DIALOG", request == PICK_OUTPUT ? "output folder" : "input folder");
        startActivityForResult(i, request);
    }

    private void chooseFiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/pdf"); i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        app.log.info("FILE DIALOG", "PDF selection");
        startActivityForResult(i, PICK_FILES);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null) { app.log.info("SELECTION", "Dialog cancelled"); return; }
        try {
            if (code == EXPORT_LOG) { if (data.getData() != null && pendingLog != null) exportLog(pendingLog, data.getData()); return; }
            if (code == PICK_OUTPUT) {
                Uri uri = data.getData(); if (uri == null) return;
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                app.outputTree = uri; app.prefs.edit().putString("outputTree", uri.toString()).apply();
                app.message = new Msg(R.string.msg_output_saved);
                app.log.info("OUTPUT", uri.toString()); render();
            } else if (code == PICK_FOLDER) {
                Uri tree = data.getData(); if (tree == null) return;
                getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                app.scanning = true; app.message = new Msg(R.string.msg_scanning); render();
                new Thread(() -> {
                    try {
                        ArrayList<MergerApp.Entry> found = new ArrayList<>();
                        collectTree(tree, DocumentsContract.getTreeDocumentId(tree), found, new HashSet<>());
                        main.post(() -> {
                            app.entries.clear(); app.entries.addAll(found); app.inputTree = tree; app.addedFiles = false; app.saveSelection(); app.scanning = false;
                            app.progress.reset(); app.message = new Msg(R.string.msg_folder_selected, found.size());
                            app.log.info("INPUT FOLDER", tree + "; PDFs=" + found.size());
                        });
                    } catch (Exception ex) { main.post(() -> { app.scanning = false; error(ex); }); }
                }, "PDF-Folder-Scan").start();
            } else if (code == PICK_FILES) {
                ArrayList<Uri> uris = new ArrayList<>();
                if (data.getClipData() != null) for (int j = 0; j < data.getClipData().getItemCount(); j++) uris.add(data.getClipData().getItemAt(j).getUri());
                else if (data.getData() != null) uris.add(data.getData());
                for (Uri uri : uris) {
                    try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                    catch (SecurityException ex) { app.log.error("PERSISTABLE FILE ACCESS", ex); }
                    MergerApp.Entry entry = readFile(uri); if (entry == null) continue;
                    boolean exists = false;
                    for (MergerApp.Entry old : app.entries) if (old.uri.equals(uri)) { exists = true; break; }
                    if (!exists) app.entries.add(entry);
                }
                if (!uris.isEmpty()) app.addedFiles = true;
                app.saveSelection(); app.progress.reset();
                app.message = new Msg(R.string.msg_files_selected, app.entries.size());
                app.log.info("FILE SELECTION", uris.size() + " chosen; list=" + app.entries.size()); render();
            }
        } catch (Exception ex) { error(ex); }
    }

    private MergerApp.Entry readFile(Uri uri) {
        String name = "document.pdf"; long size = -1;
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst()) { name = c.getString(0); if (!c.isNull(1)) size = c.getLong(1); }
        }
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(".pdf") ? new MergerApp.Entry(uri, name, size) : null;
    }

    private void collectTree(Uri tree, String parent, ArrayList<MergerApp.Entry> out, Set<String> visited) throws IOException {
        if (!visited.add(parent)) return;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent);
        try (Cursor c = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE}, null, null, null)) {
            if (c == null) throw new UserException(R.string.err_folder_unreadable);
            while (c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) collectTree(tree, id, out, visited);
                else if (name != null && name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    out.add(new MergerApp.Entry(DocumentsContract.buildDocumentUriUsingTree(tree, id), name, c.isNull(3) ? -1 : c.getLong(3)));
            }
        }
    }

    private void requestStart() {
        if (app.scanning || app.progress.snapshot().running || app.entries.isEmpty()) return;
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !app.prefs.getBoolean("notificationAsked", false)) {
            app.prefs.edit().putBoolean("notificationAsked", true).apply();
            startAfterPermission = true;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATIONS);
            return;
        }
        startMerge();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == NOTIFICATIONS && startAfterPermission) {
            startAfterPermission = false;
            app.log.info("NOTIFICATIONS", results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED ? "allowed" : "not allowed; processing still possible");
            startMerge();
        }
    }

    private void startMerge() {
        if (app.scanning || app.progress.snapshot().running || app.entries.isEmpty()) return;
        File request = null;
        try {
            app.log.beginMerge();
            JSONArray files = new JSONArray();
            for (MergerApp.Entry e : app.entries) files.put(e.toJson());
            JSONObject job = new JSONObject().put("files", files).put("bookmarks", bookmarks.isChecked());
            if (app.outputTree != null) job.put("output", app.outputTree.toString());
            request = File.createTempFile("merge_request_", ".json", getFilesDir());
            try (FileOutputStream out = new FileOutputStream(request)) { out.write(job.toString().getBytes(StandardCharsets.UTF_8)); }
            app.progress.begin();
            app.message = new Msg(R.string.msg_started);
            app.prefs.edit().putBoolean("running", true).commit();
            app.log.info("START", app.entries.size() + " PDF(s); output=" + (app.outputTree == null ? "Downloads" : app.outputTree));
            startForegroundService(new Intent(this, MergeService.class).putExtra("request", request.getAbsolutePath()));
            render();
        } catch (Exception ex) {
            if (request != null) request.delete();
            app.progress.finish(false, new Msg(R.string.phase_failed));
            app.prefs.edit().putBoolean("running", false).apply();
            app.log.endMerge();
            error(ex);
        }
    }

    private void confirmCancel() {
        new AlertDialog.Builder(this).setTitle(R.string.cancel_title).setMessage(R.string.cancel_message)
                .setPositiveButton(R.string.cancel_yes, (d, w) -> {
                    app.log.info("UI", "Cancel confirmed");
                    startService(new Intent(this, MergeService.class).setAction(MergeService.ACTION_CANCEL));
                })
                .setNegativeButton(R.string.cancel_no, null).show();
    }

    private void openResult() {
        try { startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(app.resultUri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); }
        catch (Exception ex) { error(ex); }
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, R.string.btn_settings);
        menu.getMenu().add(0, 2, 1, R.string.btn_logs);
        menu.getMenu().add(0, 3, 2, R.string.menu_export_current);
        menu.getMenu().add(0, 4, 3, app.log.isManual() ? R.string.menu_log_off : R.string.menu_log_on);
        menu.getMenu().add(0, 5, 4, R.string.menu_about);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: startActivity(new Intent(this, SettingsActivity.class)); break;
                case 2: listLogs(); break;
                case 3: {
                    File current = app.log.current();
                    if (current == null) toast(getString(R.string.log_none_current)); else chooseLogExport(current);
                    break;
                }
                case 4: {
                    boolean on = !app.log.isManual();
                    app.log.setManual(on);
                    toast(getString(on ? R.string.log_manual_on_toast : R.string.log_manual_off_toast));
                    break;
                }
                default:
                    new AlertDialog.Builder(this).setTitle(getString(R.string.app_name) + " · " + BuildConfig.VERSION_NAME)
                            .setMessage(R.string.about_message).setPositiveButton(R.string.ok, null).show();
            }
            return true;
        });
        menu.show();
    }

    private void listLogs() {
        File[] files = app.log.files();
        if (files.length == 0) {
            new AlertDialog.Builder(this).setTitle(R.string.logs_title).setMessage(R.string.logs_empty).setPositiveButton(R.string.close, null).show();
            return;
        }
        String[] names = new String[files.length];
        for (int i = 0; i < files.length; i++) names[i] = files[i].getName() + "\n" + getString(R.string.log_size_kb, Math.max(1, (files[i].length() + 1023) / 1024));
        new AlertDialog.Builder(this).setTitle(R.string.logs_title).setItems(names, (d, which) -> showLog(files[which]))
                .setNegativeButton(R.string.close, null).show();
    }

    private void showLog(File file) {
        try {
            String content;
            try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
                long start = Math.max(0, in.length() - 262144); in.seek(start);
                byte[] bytes = new byte[(int) (in.length() - start)]; in.readFully(bytes);
                content = (start > 0 ? getString(R.string.log_truncated) + "\n\n" : "") + new String(bytes, StandardCharsets.UTF_8);
            }
            TextView view = text(content, 12, Ui.INK, false);
            view.setTypeface(Typeface.MONOSPACE); view.setTextIsSelectable(true);
            view.setTextDirection(View.TEXT_DIRECTION_LTR); view.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_START);
            view.setPadding(dp(14), dp(10), dp(14), dp(10));
            ScrollView scroll = new ScrollView(this); scroll.addView(view);
            new AlertDialog.Builder(this).setTitle(file.getName()).setView(scroll)
                    .setPositiveButton(R.string.log_export, (d, w) -> chooseLogExport(file))
                    .setNeutralButton(R.string.log_share, (d, w) -> shareLog(file))
                    .setNegativeButton(R.string.close, null).show();
        } catch (Exception ex) { error(ex); }
    }

    private void chooseLogExport(File file) {
        pendingLog = file;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE, file.getName());
        startActivityForResult(i, EXPORT_LOG);
    }

    private void exportLog(File file, Uri uri) {
        new Thread(() -> {
            try (InputStream in = new FileInputStream(file); OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
                if (out == null) throw new UserException(R.string.err_log_target);
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                app.log.info("LOG EXPORTED", file.getName());
                main.post(() -> toast(getString(R.string.log_exported)));
            } catch (Exception ex) { main.post(() -> error(ex)); }
        }, "Log-Export").start();
    }

    private void shareLog(File file) {
        try {
            Uri uri = new Uri.Builder().scheme("content").authority(getPackageName() + ".logs").appendPath(file.getName()).build();
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(file.getName(), uri));
            startActivity(Intent.createChooser(send, getString(R.string.log_share_chooser)));
        } catch (Exception ex) { error(ex); }
    }

    private void exitApp() {
        if (app.progress.snapshot().running) {
            new AlertDialog.Builder(this).setTitle(R.string.exit_title).setMessage(R.string.exit_message)
                    .setPositiveButton(R.string.exit_background, (d, w) -> { app.log.info("UI CLOSED", "Background processing continues"); finishAndRemoveTask(); })
                    .setNeutralButton(R.string.exit_cancel, (d, w) -> {
                        app.log.info("APP EXIT", "Cancel requested");
                        startService(new Intent(this, MergeService.class).setAction(MergeService.ACTION_CANCEL));
                        finishAndRemoveTask();
                    })
                    .setNegativeButton(R.string.back, null).show();
        } else { app.log.info("APP EXIT", "UI closed"); finishAndRemoveTask(); }
    }

    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    private void error(Throwable ex) {
        app.log.error("UI", ex);
        Msg detail = ex instanceof UserException ? ((UserException) ex).msg : Msg.raw(ex.getMessage() == null ? ex.toString() : ex.getMessage());
        app.message = new Msg(R.string.msg_error, detail);
        toast(app.message.render(this));
        render();
    }
}
