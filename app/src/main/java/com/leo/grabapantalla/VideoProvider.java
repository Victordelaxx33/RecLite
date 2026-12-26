/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Sirve los videos a otras apps (reproductor / compartir) sin permisos de almacenamiento. */
public class VideoProvider extends ContentProvider {
    public static final String AUTH = "com.leo.grabapantalla.files";

    public static Uri uri(File f) { if (f instanceof Folder.Linked) return ((Folder.Linked) f).doc; return Uri.parse("content://" + AUTH + "/" + Uri.encode(f.getName())); }

    /** APK de una actualizacion ya descargada (content://.../upd/RecLite-vX.apk) para que el instalador de Android lo lea. */
    public static Uri apkUri(File f) { return Uri.parse("content://" + AUTH + "/upd/" + Uri.encode(f.getName())); }

    boolean isApk(Uri u) {
        java.util.List<String> sg = u.getPathSegments();
        return sg != null && sg.size() == 2 && "upd".equals(sg.get(0));
    }

    File file(Uri u) throws FileNotFoundException {
        String n = u.getLastPathSegment();
        if (n == null || n.indexOf('/') >= 0 || n.indexOf("..") >= 0) throw new FileNotFoundException();
        File f = isApk(u) ? new File(Downloader.dir(getContext()), n)
                : (n.startsWith("Captura_") ? new File(Shots.dir(getContext()), n) : new File(Cfg.dir(getContext()), n));
        if (!f.exists() && !isApk(u)) {        // Android 9 o menor: grabaciones anteriores en la carpeta pública
            f = new File(new File(android.os.Environment.getExternalStoragePublicDirectory(n.startsWith("Captura_")
                    ? android.os.Environment.DIRECTORY_PICTURES : android.os.Environment.DIRECTORY_MOVIES), "GrabaPantalla"), n);
        }
        if (!f.exists()) throw new FileNotFoundException();
        return f;
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(file(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] proj, String sel, String[] args, String sort) {
        try {
            File f = file(u);
            MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[]{f.getName(), Long.valueOf(f.length())});
            return c;
        } catch (Exception e) { return null; }
    }

    @Override public String getType(Uri u) {
        if (isApk(u)) return "application/vnd.android.package-archive";
        String n = u.getLastPathSegment();
        if (n != null && n.startsWith("Captura_")) return n.endsWith(".jpg") ? "image/jpeg" : "image/png";
        return "video/mp4";
    }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
