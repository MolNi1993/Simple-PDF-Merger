package com.example.pdfmerger;

import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** A deliberately narrow read-only provider for explicitly shared .txt logs. */
public final class LogProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    private File resolve(Uri uri) throws FileNotFoundException {
        File root = new File(getContext().getFilesDir(),"logs");
        String name=uri.getLastPathSegment();
        if(name==null || !name.endsWith(".txt") || uri.getPathSegments().size()!=1) throw new FileNotFoundException();
        File file=new File(root,name);
        try { if (!file.getCanonicalFile().getParentFile().equals(root.getCanonicalFile()) || !file.isFile()) throw new FileNotFoundException(); }
        catch(IOException ex) { throw new FileNotFoundException(); }
        return file;
    }
    @Override public String getType(Uri uri) { return "text/plain"; }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException {
        if(!"r".equals(mode)) throw new FileNotFoundException("Nur lesend");
        return ParcelFileDescriptor.open(resolve(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] selectionArgs,String sortOrder) {
        try {
            File file=resolve(uri);
            String[] columns=projection==null ? new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE} : projection;
            MatrixCursor result=new MatrixCursor(columns);
            Object[] row=new Object[columns.length];
            for(int i=0;i<columns.length;i++) {
                if(OpenableColumns.DISPLAY_NAME.equals(columns[i]))row[i]=file.getName();
                else if(OpenableColumns.SIZE.equals(columns[i]))row[i]=file.length();
            }
            result.addRow(row);return result;
        } catch(FileNotFoundException ex) { return null; }
    }
    @Override public Uri insert(Uri u,ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u,ContentValues v,String s,String[] a) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u,String s,String[] a) { throw new UnsupportedOperationException(); }
}
