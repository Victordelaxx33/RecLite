/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.LruCache;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/** Capturas de pantalla: carpeta propia, copia opcional a la galería (Pictures/GrabaPantalla) y miniaturas ligeras. */
public class Shots {
    public static final String K_GAL = "shot_gal";

    public static File dir(Context c) {
        File d = new File(Cfg.dir(c), "Capturas");
        d.mkdirs();
        return d;
    }

    public static File[] list(Context c) {
        File[] fs = dir(c).listFiles(new FilenameFilter() {
            public boolean accept(File d, String n) { return n.startsWith("Captura_") && (n.endsWith(".png") || n.endsWith(".jpg")) && new File(d, n).length() > 0; }
        });
        java.util.ArrayList<File> all = new java.util.ArrayList<File>();
        if (fs != null) all.addAll(Arrays.asList(fs));
        all.addAll(Folder.images(c));
        return Media.byNewest(all.toArray(new File[0]));
    }

    public static Uri uri(File f) { return VideoProvider.uri(f); }

    /** Guarda el cuadro (bloqueante, llamar fuera del hilo de la interfaz). Devuelve el archivo o null si falló. */
    public static File save(Context c, Bitmap b) {
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File f = new File(dir(c), "Captura_" + stamp + ".png");
            for (int n = 2; f.exists() && n < 50; n++) f = new File(dir(c), "Captura_" + stamp + "_" + n + ".png");
            // se escribe a un temporal y se renombra: la biblioteca nunca ve un archivo a medias (salía una miniatura vacía)
            File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
            boolean ok;
            FileOutputStream o = new FileOutputStream(tmp);
            try { ok = b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
            if (!ok || tmp.length() == 0 || !tmp.renameTo(f)) { tmp.delete(); return null; }
            if (c.getSharedPreferences("cfg", 0).getBoolean(K_GAL, true)) toGallery(c, f);
            return f;
        } catch (Throwable e) {
            Diag.err("shot.save", e);
            return null;
        }
    }

    /** Copia a Pictures/GrabaPantalla para que se vea en la galería. */
    static boolean toGallery(Context c, File f) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, f.getName());
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put("relative_path", "Pictures/GrabaPantalla");
                v.put("is_pending", 1);
                Uri u = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) return false;
                boolean ok = false;
                try {
                    OutputStream o = c.getContentResolver().openOutputStream(u);
                    InputStream in = new FileInputStream(f);
                    try {
                        byte[] buf = new byte[64 * 1024];
                        int n;
                        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
                        ok = true;
                    } finally { in.close(); o.close(); }
                } finally {
                    if (ok) {
                        ContentValues d = new ContentValues();
                        d.put("is_pending", 0);
                        c.getContentResolver().update(u, d, null, null);
                    } else {
                        try { c.getContentResolver().delete(u, null, null); } catch (Throwable x) {}
                    }
                }
                return ok;
            } else {
                File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "GrabaPantalla");
                d.mkdirs();
                File out = new File(d, f.getName());
                InputStream in = new FileInputStream(f);
                OutputStream o = new FileOutputStream(out);
                try {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
                } finally { in.close(); o.close(); }
                MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()}, new String[]{"image/png"}, null);
                return true;
            }
        } catch (Throwable e) {
            Diag.err("shot.gallery", e);
            return false;
        }
    }

    /** ¿Ya hay una copia con ese nombre en Pictures/GrabaPantalla? (para no duplicar al guardar varias veces) */
    static boolean inGallery(Context c, File f) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                android.database.Cursor q = c.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        new String[]{MediaStore.Images.Media._ID}, "_display_name=? AND relative_path LIKE ?",
                        new String[]{f.getName(), "Pictures/GrabaPantalla%"}, null);
                if (q == null) return false;
                try { return q.moveToFirst(); } finally { q.close(); }
            }
            return new File(new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "GrabaPantalla"), f.getName()).exists();
        } catch (Throwable e) { return false; }
    }

    /** Copia a la galería si aún no está. 1 = copiada, 0 = ya estaba, -1 = falló. Bloqueante: llamar fuera del hilo de la interfaz. */
    public static int toGalleryOnce(Context c, File f) {
        if (Folder.external(f) || inGallery(c, f)) return 0;
        return toGallery(c, f) ? 1 : -1;
    }

    // ---------- miniaturas (512 px de ancho, ~0,65 MB c/u, acotadas a 5 MB) ----------

    public interface Cb { void done(Bitmap b); }
    /** Limitada por MEMORIA (5 MB) y no por cantidad: cada miniatura RGB_565 pesa ~150 KB. */
    static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(5 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b == null ? 0 : b.getByteCount(); }
    };
    static final int TW = 512;                 // ancho exacto de la miniatura (≈ el ancho real de una tarjeta de 2 columnas en pantalla: nítida sin pasarse)
    public static final float TALL = 1.3f;    // alto / ancho de las celdas de la biblioteca

    public static void thumb(final File f, final Cb cb) {
        final String k = f.getAbsolutePath() + "|" + f.lastModified();
        Bitmap c = CACHE.get(k);
        if (c != null) { cb.done(c); return; }
        // igual que con los videos: mientras se graba no se decodifica nada (compite con el codificador)
        if (RecorderService.recording && !RecorderService.finishing) { cb.done(null); return; }
        Media.EX.execute(new Runnable() {
            public void run() {
                Bitmap out = null;
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    Folder.decode(f, o);
                    // se decodifica con la reducción de potencia de 2 más grande que aún deja el lado corto >= TW (menos RAM al decodificar)...
                    int sm = Math.max(1, Integer.highestOneBit(Math.max(1, Math.min(o.outWidth, o.outHeight) / TW)));
                    BitmapFactory.Options d = new BitmapFactory.Options();
                    d.inSampleSize = sm;
                    d.inPreferredConfig = Bitmap.Config.RGB_565;
                    Bitmap b = Folder.decode(f, d);
                    if (b != null) {
                        float r = 1f / TALL;                          // ancho / alto de la celda
                        int cw = b.getWidth(), ch = b.getHeight();
                        if ((float) cw / ch > r) cw = Math.max(1, Math.round(ch * r)); else ch = Math.max(1, Math.round(cw / r));
                        // ...se recorta primero (solo lo que se ve)...
                        Bitmap cr = Bitmap.createBitmap(b, (b.getWidth() - cw) / 2, (b.getHeight() - ch) / 2, cw, ch);
                        if (cr != b) b.recycle();
                        // ...y se ajusta al ancho exacto TW, así todas pesan igual (512×666 en RGB_565 ≈ 0,65 MB)
                        if (cr.getWidth() > TW * 1.1f) {
                            Bitmap sc = Bitmap.createScaledBitmap(cr, TW, Math.max(1, Math.round(TW * TALL)), true);
                            if (sc != cr) cr.recycle();
                            cr = sc;
                        }
                        out = cr;
                    }
                } catch (Throwable e) {}
                if (out != null) CACHE.put(k, out);
                final Bitmap res = out;
                Media.UI.post(new Runnable() { public void run() { cb.done(res); } });
            }
        });
    }
}
