/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.LruCache;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Media {
    public static class Info { public boolean deferred; public Bitmap thumb; public long dur, bitrate; public int w, h, fps; public String codec = ""; }
    public interface Cb { void done(Info i); }
    public interface Done { void done(boolean ok); }

    /** Un solo hilo y en segundo plano: leer miniaturas nunca debe quitarle CPU al codificador ni a la interfaz. */
    static final ExecutorService EX = mkExec(new java.util.concurrent.ThreadFactory() {
        public Thread newThread(final Runnable r) {
            return new Thread(new Runnable() {
                public void run() {
                    try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND); } catch (Throwable e) {}
                    r.run();
                }
            }, "rl-media");
        }
    });
    /** Un hilo que se apaga solo tras 8 s sin trabajo (no deja un hilo dormido ocupando memoria). */
    static ExecutorService mkExec(java.util.concurrent.ThreadFactory f) {
        java.util.concurrent.ThreadPoolExecutor t = new java.util.concurrent.ThreadPoolExecutor(1, 1, 8, java.util.concurrent.TimeUnit.SECONDS,
                new java.util.concurrent.LinkedBlockingQueue<Runnable>(), f);
        t.allowCoreThreadTimeOut(true);
        return t;
    }

    static final Handler UI = new Handler(Looper.getMainLooper());
    /**
     * Miniaturas de 400 px en el lado largo (~180 KB c/u en RGB_565). La caché ahora se limita por MEMORIA (3 MB) y no por cantidad:
     * antes 40 entradas podían sumar 4 MB o más si las miniaturas eran grandes. Se vacía al ocultarse la app.
     */
    static final int TH = 400;
    static final LruCache<String, Info> CACHE = new LruCache<String, Info>(3 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Info v) {
            int n = 256;
            if (v != null && v.thumb != null) n += v.thumb.getByteCount();
            return n;
        }
    };


    /** Por debajo de este brillo medio (0-255) un cuadro se considera «negro». */
    static final float DARK = 14f;

    /** Un cuadro del video en el instante dado (microsegundos), ya reducido a TH px. Devuelve null si el sistema no puede decodificarlo. */
    static Bitmap grab(MediaMetadataRetriever r, long us) {
        Bitmap b = null;
        // API 27+: el cuadro se decodifica YA reducido (menos memoria y menos tiempo, sin riesgo de OOM con 4K)
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            try { b = r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, TH, TH); } catch (Throwable x) { b = null; }
        }
        if (b == null) { try { b = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC); } catch (Throwable x) { b = null; } }
        if (b == null) return null;
        int m = Math.max(b.getWidth(), b.getHeight());
        if (m > TH) {
            float sc = (float) TH / m;
            Bitmap big = b;
            b = Bitmap.createScaledBitmap(big, Math.max(1, Math.round(big.getWidth() * sc)),
                    Math.max(1, Math.round(big.getHeight() * sc)), true);
            if (b != big) { try { big.recycle(); } catch (Throwable x) {} }   // suelta el cuadro grande ya, no cuando pase el GC
        }
        return b;
    }

    /** Brillo medio (0-255) de una rejilla de 12×12 puntos: 144 lecturas, nada que se note. */
    static float luma(Bitmap b) {
        try {
            int w = b.getWidth(), h = b.getHeight();
            long sum = 0;
            int n = 0;
            for (int y = 0; y < 12; y++) {
                for (int x = 0; x < 12; x++) {
                    int p = b.getPixel(Math.min(w - 1, (x * 2 + 1) * w / 24), Math.min(h - 1, (y * 2 + 1) * h / 24));
                    sum += (((p >> 16) & 255) * 299 + ((p >> 8) & 255) * 587 + (p & 255) * 114) / 1000;
                    n++;
                }
            }
            return n == 0 ? 0f : sum / (float) n;
        } catch (Throwable e) { return 255f; }     // si no se puede medir, se da por buena
    }

    static String key(File f) { return f.getAbsolutePath() + "|" + f.lastModified() + "|" + f.length(); }

    public static void load(final File f, final Cb cb) {
        final String k = key(f);
        Info c = CACHE.get(k);
        if (c != null) { cb.done(c); return; }
        // mientras se graba NO se decodifica nada: el decodificador compite con el codificador y causa tirones
        if (RecorderService.recording && !RecorderService.finishing) {
            Info d = new Info();
            d.deferred = true;
            cb.done(d);
            return;
        }
        EX.execute(new Runnable() {
            public void run() {
                final Info i = new Info();
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try {
                    Folder.source(r, f);
                    i.dur = parse(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
                    i.w = (int) parse(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
                    i.h = (int) parse(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
                    i.bitrate = parse(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE));
                    if (android.os.Build.VERSION.SDK_INT >= 28 && i.dur > 0) {
                        long fc = parse(r.extractMetadata(32));   // METADATA_KEY_VIDEO_FRAME_COUNT
                        if (fc > 0) i.fps = (int) Math.round(fc * 1000.0 / i.dur);
                    }
                    try {
                        MediaExtractor ex = new MediaExtractor();
                        try {
                            Folder.source(ex, f);
                            for (int t = 0; t < ex.getTrackCount(); t++) {
                                String mm = ex.getTrackFormat(t).getString(MediaFormat.KEY_MIME);
                                if (mm != null && mm.startsWith("video/")) {
                                    i.codec = mm.contains("hevc") ? "HEVC" : (mm.contains("avc") ? "H.264" : mm.substring(6).toUpperCase(Locale.US));
                                    if (i.fps == 0 && ex.getTrackFormat(t).containsKey(MediaFormat.KEY_FRAME_RATE))
                                        i.fps = ex.getTrackFormat(t).getInteger(MediaFormat.KEY_FRAME_RATE);
                                    break;
                                }
                            }
                        } finally { try { ex.release(); } catch (Throwable x) {} }
                    } catch (Throwable x) {}
                    // El cuadro de 0,3 s solía ser negro (el arranque de una grabación de pantalla empieza oscuro). Ahora se prueban
                    // hasta 4 momentos repartidos por el video (mitad, cuarto, tres cuartos, 1 s, inicio) y se queda con el primero que no sea oscuro;
                    // si todos lo son (un juego muy oscuro), se usa el menos oscuro. Se decodifica reducido y en segundo plano.
                    long[] at = i.dur > 1500
                            ? new long[]{i.dur * 500L, i.dur * 250L, i.dur * 750L, 1000000L}
                            : new long[]{i.dur * 500L, 0L};
                    Bitmap best = null;
                    float bestL = -1f;
                    for (int q = 0; q < at.length; q++) {
                        Bitmap b = grab(r, at[q]);
                        if (b == null) continue;
                        float l = luma(b);
                        if (l > bestL) {
                            if (best != null) { try { best.recycle(); } catch (Throwable x) {} }
                            best = b;
                            bestL = l;
                        } else { try { b.recycle(); } catch (Throwable x) {} }
                        if (bestL >= DARK) break;               // ya hay un cuadro con imagen: no se decodifican más
                    }
                    // RGB_565: la mitad de memoria por miniatura, y a este tamaño no se nota
                    if (best != null && best.getConfig() != Bitmap.Config.RGB_565) {
                        try {
                            Bitmap lite = best.copy(Bitmap.Config.RGB_565, false);
                            if (lite != null) { best.recycle(); best = lite; }
                        } catch (Throwable x) {}
                    }
                    i.thumb = best;
                } catch (Throwable e) {
                } finally {
                    try { r.release(); } catch (Throwable e) {}
                }
                if (i.dur > 0 || i.thumb != null) CACHE.put(k, i);
                UI.post(new Runnable() { public void run() { cb.done(i); } });
            }
        });
    }

    /** "1080×2400 · 60 fps · HEVC · 12.4 Mbps" con lo que se pueda saber del archivo. */
    public static String spec(Info i) {
        StringBuilder b = new StringBuilder();
        if (i.w > 0) b.append(i.w).append("×").append(i.h);
        if (i.fps > 0) b.append(b.length() > 0 ? " · " : "").append(i.fps).append(" fps");
        if (i.codec.length() > 0) b.append(b.length() > 0 ? " · " : "").append(i.codec);
        if (i.bitrate > 0) b.append(b.length() > 0 ? " · " : "").append(String.format(Locale.US, "%.1f", i.bitrate / 1000000.0)).append(" Mbps");
        return b.toString();
    }

    static long parse(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return 0; }
    }

    public static File[] list(Context c) {
        File[] fs = Cfg.dir(c).listFiles(new FilenameFilter() {
            public boolean accept(File d, String n) { return n.endsWith(".mp4"); }
        });
        ArrayList<File> all = new ArrayList<File>();
        if (fs != null) all.addAll(Arrays.asList(fs));
        all.addAll(Folder.videos(c));                 // las que ya estaban en el teléfono (carpeta elegida)
        return byNewest(all.toArray(new File[0]));
    }

    static class FT { File f; long t; }

    /**
     * Ordena del más nuevo al más viejo leyendo la fecha de cada archivo UNA sola vez
     * (antes se consultaba al disco en cada comparación: n·log n llamadas en el hilo de la interfaz).
     */
    static File[] byNewest(File[] fs) {
        int n = fs.length;
        if (n < 2) return fs;
        FT[] a = new FT[n];
        for (int i = 0; i < n; i++) { FT k = new FT(); k.f = fs[i]; k.t = fs[i].lastModified(); a[i] = k; }
        Arrays.sort(a, new Comparator<FT>() {
            public int compare(FT x, FT y) { return x.t < y.t ? 1 : (x.t > y.t ? -1 : 0); }
        });
        File[] r = new File[n];
        for (int i = 0; i < n; i++) r[i] = a[i].f;
        return r;
    }

    public static boolean canExport(Context c) {
        return android.os.Build.VERSION.SDK_INT >= 29 || android.os.Build.VERSION.SDK_INT < 23
                || c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
    }

    // ---------- ¿está el video en la galería? ----------
    // Una sola consulta por vez a Movies/GrabaPantalla (nombres de archivo); la lista se guarda y se reutiliza para todas las tarjetas.

    public interface GalCb { void done(boolean inGallery); }

    static HashSet<String> galNames;                       // null = sin cargar (se protege con galWait)
    static boolean galBusy;
    static final ArrayList<Object[]> galWait = new ArrayList<Object[]>();

    /** Olvida la lista: la próxima consulta vuelve a leer la galería (al armar la biblioteca). */
    public static void galReset() {
        synchronized (galWait) { galNames = null; }
    }

    static void galAdd(String name) {
        synchronized (galWait) { if (galNames != null) galNames.add(name); }
    }

    /** Pregunta si hay una copia de ese video en la galería. Responde siempre en el hilo de la interfaz. */
    public static void inGallery(final Context c, final File f, final GalCb cb) {
        final String name = f.getName();
        final HashSet<String> have;
        synchronized (galWait) {
            have = galNames;
            if (have == null) {
                galWait.add(new Object[]{name, cb});
                if (galBusy) return;
                galBusy = true;
            }
        }
        if (have != null) { cb.done(have.contains(name)); return; }
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                final HashSet<String> s = loadGallery(app);
                final ArrayList<Object[]> w;
                synchronized (galWait) {
                    galNames = s;
                    galBusy = false;
                    w = new ArrayList<Object[]>(galWait);
                    galWait.clear();
                }
                UI.post(new Runnable() {
                    public void run() {
                        for (int i = 0; i < w.size(); i++) {
                            Object[] o = w.get(i);
                            try { ((GalCb) o[1]).done(s.contains((String) o[0])); } catch (Throwable e) {}
                        }
                    }
                });
            }
        }, "rl-gal").start();
    }

    static HashSet<String> loadGallery(Context c) {
        HashSet<String> s = new HashSet<String>();
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.database.Cursor q = c.getContentResolver().query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        new String[]{"_display_name"}, "relative_path LIKE ?", new String[]{"Movies/GrabaPantalla%"}, null);
                if (q != null) {
                    try { while (q.moveToNext()) { String n = q.getString(0); if (n != null) s.add(n); } } finally { q.close(); }
                }
            } else {
                String[] l = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "GrabaPantalla").list();
                if (l != null) for (int i = 0; i < l.length; i++) s.add(l[i]);
            }
        } catch (Throwable e) {}
        return s;
    }

    // ---------- ¿está la captura en la galería? (copia del motor de los videos, pero en Pictures/GrabaPantalla) ----------

    static HashSet<String> galNamesI;                       // null = sin cargar (se protege con galWaitI)
    static boolean galBusyI;
    static final ArrayList<Object[]> galWaitI = new ArrayList<Object[]>();

    /** Olvida la lista: la próxima consulta vuelve a leer la galería (al armar la biblioteca). */
    public static void galResetImg() {
        synchronized (galWaitI) { galNamesI = null; }
    }

    static void galAddImg(String name) {
        synchronized (galWaitI) { if (galNamesI != null) galNamesI.add(name); }
    }

    /** Pregunta si hay una copia de esa captura en la galería. Responde siempre en el hilo de la interfaz. */
    public static void inGalleryImg(final Context c, final File f, final GalCb cb) {
        final String name = f.getName();
        final HashSet<String> have;
        synchronized (galWaitI) {
            have = galNamesI;
            if (have == null) {
                galWaitI.add(new Object[]{name, cb});
                if (galBusyI) return;
                galBusyI = true;
            }
        }
        if (have != null) { cb.done(have.contains(name)); return; }
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                final HashSet<String> s = loadGalleryImg(app);
                final ArrayList<Object[]> w;
                synchronized (galWaitI) {
                    galNamesI = s;
                    galBusyI = false;
                    w = new ArrayList<Object[]>(galWaitI);
                    galWaitI.clear();
                }
                UI.post(new Runnable() {
                    public void run() {
                        for (int i = 0; i < w.size(); i++) {
                            Object[] o = w.get(i);
                            try { ((GalCb) o[1]).done(s.contains((String) o[0])); } catch (Throwable e) {}
                        }
                    }
                });
            }
        }, "rl-galimg").start();
    }

    static HashSet<String> loadGalleryImg(Context c) {
        HashSet<String> s = new HashSet<String>();
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.database.Cursor q = c.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        new String[]{"_display_name"}, "relative_path LIKE ?", new String[]{"Pictures/GrabaPantalla%"}, null);
                if (q != null) {
                    try { while (q.moveToNext()) { String n = q.getString(0); if (n != null) s.add(n); } } finally { q.close(); }
                }
            } else {
                String[] l = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "GrabaPantalla").list();
                if (l != null) for (int i = 0; i < l.length; i++) s.add(l[i]);
            }
        } catch (Throwable e) {}
        return s;
    }

    /** Copia a Movies/GrabaPantalla (bloqueante). Cierra todo aunque falle y no deja entradas "pendientes" huérfanas. */
    public static void exportSync(Context c, File f) throws Exception {
        if (Folder.external(f)) return;               // ya está en el almacenamiento del teléfono: no se duplica
        OutputStream os = null;
        InputStream is = null;
        File o = null;
        Uri u = null;
        boolean done = false;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put("_display_name", f.getName());
                v.put("mime_type", "video/mp4");
                v.put("relative_path", "Movies/GrabaPantalla");
                v.put("is_pending", 1);
                u = c.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) throw new Exception("insert");
                os = c.getContentResolver().openOutputStream(u);
            } else {
                File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "GrabaPantalla");
                d.mkdirs();
                o = new File(d, f.getName());
                os = new FileOutputStream(o);
            }
            if (os == null) throw new Exception("stream");
            is = new FileInputStream(f);
            byte[] buf = new byte[262144];
            int n;
            while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            os.flush();
            done = true;
        } finally {
            try { if (is != null) is.close(); } catch (Throwable e) {}
            try { if (os != null) os.close(); } catch (Throwable e) {}
            if (!done) {
                try { if (u != null) c.getContentResolver().delete(u, null, null); } catch (Throwable e) {}
                try { if (o != null) o.delete(); } catch (Throwable e) {}
            }
        }
        if (u != null) {
            ContentValues v = new ContentValues();
            v.put("is_pending", 0);
            c.getContentResolver().update(u, v, null, null);
        }
        if (o != null) MediaScannerConnection.scanFile(c, new String[]{o.getPath()}, null, null);
        galAdd(f.getName());
    }

    public static void export(final Context c, final File f, final Done cb) {
        new Thread(new Runnable() {
            public void run() {
                boolean ok;
                try { exportSync(c, f); ok = true; } catch (Exception e) { ok = false; }
                final boolean r = ok;
                UI.post(new Runnable() { public void run() { cb.done(r); } });
            }
        }).start();
    }

    // ---------- formatos ----------

    public static String bytes(long b) {
        if (b >= 1073741824L) return String.format(Locale.US, "%.1f GB", b / 1073741824.0);
        return String.format(Locale.US, "%.0f MB", b / 1048576.0);
    }

    public static String time(long s) {
        return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
                : String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    public static String when(long ts) {
        Calendar a = Calendar.getInstance(), b = Calendar.getInstance();
        b.setTimeInMillis(ts);
        String hm = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(ts));
        int d = a.get(Calendar.DAY_OF_YEAR) - b.get(Calendar.DAY_OF_YEAR);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR)) {
            if (d == 0) return "Hoy " + hm;
            if (d == 1) return "Ayer " + hm;
        }
        return new SimpleDateFormat("d MMM HH:mm", L.locale()).format(new Date(ts));
    }
}
