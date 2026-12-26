/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaExtractor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Grabaciones y capturas que ya estaban en el teléfono (por ejemplo, tras reinstalar la app).
 *
 * Android no deja que una app reinstalada vea sus archivos viejos sin permiso de galería. La excepción es el selector
 * de carpetas del sistema: se elige la carpeta una vez y queda el acceso solo a ESA carpeta, sin pedir ningún permiso.
 * En Android 9 o menor basta el permiso de almacenamiento que la app ya tenía.
 */
public class Folder {
    static final String K_VID = "tree_v", K_IMG = "tree_s", K_HIDDEN = "tree_hidden";

    static volatile Context app;
    private static ArrayList<File> vids, imgs;                              // null = hay que volver a leer
    private static final HashMap<String, Linked> KNOWN = new HashMap<String, Linked>();

    /** Un archivo de la carpeta elegida. Se comporta como un File para el resto de la app. */
    public static class Linked extends File {
        public final Uri doc;
        private final long size, time;
        private boolean gone;

        Linked(Uri doc, String id, String name, long size, long time) {
            super("/reclite-ext/" + Uri.encode(id) + "/" + name);
            this.doc = doc;
            this.size = size;
            this.time = time;
        }

        @Override public long length() { return gone ? 0 : size; }
        @Override public long lastModified() { return time; }
        @Override public boolean exists() { return !gone; }
        @Override public boolean isFile() { return !gone; }
        @Override public boolean isDirectory() { return false; }
        @Override public File getParentFile() { return Cfg.dir(app); }       // los recortes se guardan en la carpeta de la app

        @Override public boolean delete() {
            try {
                if (!DocumentsContract.deleteDocument(app.getContentResolver(), doc)) return false;
            } catch (Throwable e) { Diag.err("folder.delete", e); return false; }
            gone = true;
            invalidate();
            return true;
        }

        @Override public boolean renameTo(File dest) {
            try {
                if (DocumentsContract.renameDocument(app.getContentResolver(), doc, dest.getName()) == null) return false;
            } catch (Throwable e) { Diag.err("folder.rename", e); return false; }
            invalidate();
            return true;
        }
    }

    static void init(Context c) { if (app == null) app = c.getApplicationContext(); }

    static SharedPreferences sp() { return app.getSharedPreferences("cfg", 0); }

    /** true si el archivo NO está en la carpeta privada de la app (borrarlo lo borra del teléfono). */
    public static boolean external(File f) {
        if (f instanceof Linked) return true;
        if (app == null) return false;
        return !f.getAbsolutePath().startsWith(Cfg.dir(app).getAbsolutePath() + "/");
    }

    /** true si tiene sentido ofrecer el botón para elegir la carpeta. */
    public static boolean canPick(Context c, boolean images) {
        init(c);
        return Build.VERSION.SDK_INT >= 29 && sp().getString(images ? K_IMG : K_VID, null) == null;
    }

    public static void pick(Activity a, int req, boolean images) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 26) {        // el selector se abre ya en la carpeta donde RecLite copia a la galería
            i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", images ? "primary:Pictures/GrabaPantalla" : "primary:Movies/GrabaPantalla"));
        }
        a.startActivityForResult(i, req);
    }

    public static boolean picked(Context c, Intent d, boolean images) {
        init(c);
        try {
            Uri tree = d.getData();
            app.getContentResolver().takePersistableUriPermission(tree,
                    d.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
            sp().edit().putString(images ? K_IMG : K_VID, tree.toString()).remove(K_HIDDEN).apply();
            invalidate();
            return true;
        } catch (Throwable e) {
            Diag.err("folder.picked", e);
            return false;
        }
    }

    public static synchronized void invalidate() { vids = null; imgs = null; }

    /** Al borrar una grabación propia, su copia en la carpeta elegida no debe reaparecer en la lista. */
    public static void hide(File f) {
        if (app == null || external(f)) return;
        HashSet<String> h = new HashSet<String>(sp().getStringSet(K_HIDDEN, new HashSet<String>()));
        h.add(f.getName());
        sp().edit().putStringSet(K_HIDDEN, h).apply();
        invalidate();
    }

    public static synchronized ArrayList<File> videos(Context c) {
        init(c);
        if (vids == null) scan();
        return vids;
    }

    public static synchronized ArrayList<File> images(Context c) {
        init(c);
        if (imgs == null) scan();
        return imgs;
    }

    /** El File que corresponde a una ruta guardada (selección múltiple, visor de capturas...). */
    public static File file(Context c, String path) {
        init(c);
        if (!path.startsWith("/reclite-ext/")) return new File(path);
        Linked l;
        synchronized (Folder.class) {
            l = KNOWN.get(path);
            if (l == null) { scan(); l = KNOWN.get(path); }
        }
        return l != null ? l : new File(path);
    }

    private static void scan() {
        ArrayList<File> v = new ArrayList<File>(), s = new ArrayList<File>();
        HashSet<String> seen = new HashSet<String>(sp().getStringSet(K_HIDDEN, new HashSet<String>()));
        // las propias de la app mandan: no se muestran dos veces las que además están copiadas a la galería
        addNames(seen, Cfg.dir(app));
        addNames(seen, new File(Cfg.dir(app), "Capturas"));
        KNOWN.clear();
        if (Build.VERSION.SDK_INT >= 29) {
            String[] keys = {K_VID, K_IMG};
            for (int i = 0; i < keys.length; i++) {
                String t = sp().getString(keys[i], null);
                if (t == null) continue;
                try {
                    Uri tree = Uri.parse(t);
                    walk(tree, DocumentsContract.getTreeDocumentId(tree), 0, seen, v, s);
                } catch (Throwable e) { Diag.err("folder.scan", e); }   // carpeta borrada o acceso retirado
            }
        } else {
            plain(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), seen, v, s);
            plain(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), seen, v, s);
        }
        vids = v;
        imgs = s;
    }

    private static void addNames(HashSet<String> set, File dir) {
        String[] l = dir.list();
        if (l != null) for (int i = 0; i < l.length; i++) set.add(l[i]);
    }

    private static boolean isVideo(String n) { return n.endsWith(".mp4"); }

    private static boolean isShot(String n) { return n.startsWith("Captura_") && (n.endsWith(".png") || n.endsWith(".jpg")); }

    private static void walk(Uri tree, String dirId, int depth, HashSet<String> seen, ArrayList<File> v, ArrayList<File> s) {
        Cursor q = app.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, dirId),
                new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE,
                        DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null);
        if (q == null) return;
        try {
            while (q.moveToNext()) {
                String id = q.getString(0), n = q.getString(1), mime = q.getString(2);
                if (id == null || n == null || n.startsWith(".")) continue;
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    if (depth < 2) walk(tree, id, depth + 1, seen, v, s);
                    continue;
                }
                boolean vid = isVideo(n);
                if ((!vid && !isShot(n)) || q.getLong(3) <= 0 || !seen.add(n)) continue;
                Linked f = new Linked(DocumentsContract.buildDocumentUriUsingTree(tree, id), id, n, q.getLong(3), q.getLong(4));
                KNOWN.put(f.getAbsolutePath(), f);
                (vid ? v : s).add(f);
            }
        } finally { q.close(); }
    }

    /** Android 9 o menor: la carpeta pública GrabaPantalla se lee directamente. */
    private static void plain(File parent, HashSet<String> seen, ArrayList<File> v, ArrayList<File> s) {
        File[] fs = new File(parent, "GrabaPantalla").listFiles();
        if (fs == null) return;
        for (int i = 0; i < fs.length; i++) {
            String n = fs[i].getName();
            boolean vid = isVideo(n);
            if ((!vid && !isShot(n)) || fs[i].length() <= 0 || !seen.add(n)) continue;
            (vid ? v : s).add(fs[i]);
        }
    }

    // ---------- abrir el contenido, sea un archivo normal o uno de la carpeta elegida ----------

    public static void source(MediaMetadataRetriever r, File f) {
        if (f instanceof Linked) r.setDataSource(app, ((Linked) f).doc);
        else r.setDataSource(f.getAbsolutePath());
    }

    public static void source(MediaExtractor ex, File f) throws IOException {
        if (f instanceof Linked) ex.setDataSource(app, ((Linked) f).doc, null);
        else ex.setDataSource(f.getAbsolutePath());
    }

    public static Uri videoUri(File f) { return f instanceof Linked ? ((Linked) f).doc : Uri.fromFile(f); }

    public static Bitmap decode(File f, BitmapFactory.Options o) {
        if (!(f instanceof Linked)) return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        try {
            InputStream in = app.getContentResolver().openInputStream(((Linked) f).doc);
            try { return BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
        } catch (Throwable e) { return null; }
    }

    public static InputStream open(File f) throws IOException {
        if (f instanceof Linked) return app.getContentResolver().openInputStream(((Linked) f).doc);
        return new java.io.FileInputStream(f);
    }
}
