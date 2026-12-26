/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Descarga el APK de una version nueva DENTRO de la app y lo deja listo para instalar.
 * Es estatico a proposito: si la pantalla se recrea (cambio de tema, giro) la descarga sigue y el menu se vuelve a enganchar.
 *
 * Nota: Android siempre pide una confirmacion al instalar un APK (no hay forma de saltarsela sin root).
 * Aqui se abre el instalador solo, en cuanto termina la descarga; el usuario solo toca "Instalar".
 */
public class Downloader {
    public static final int IDLE = 0, CONNECTING = 1, DOWNLOADING = 2, DONE = 3, ERROR = 4;

    public interface Listener { void changed(); }

    public static volatile int state = IDLE;
    public static volatile long got, total;
    public static volatile float speed;          // bytes por segundo (suavizado)
    public static volatile String error = "";
    public static volatile String ver = "";
    public static volatile String apkUrl = "";
    public static volatile Listener lis;
    static volatile boolean cancel;
    static volatile HttpURLConnection live;
    static File file;

    static final Handler UI = new Handler(Looper.getMainLooper());

    public static boolean busy() { return state == CONNECTING || state == DOWNLOADING; }

    /** true si ya hay un APK bajado y valido de esa version. */
    public static boolean readyFor(String v) { return state == DONE && ver.equals(v) && file != null && file.exists(); }

    public static File dir(Context c) {
        File d = new File(c.getCacheDir(), "upd");
        d.mkdirs();
        return d;
    }

    public static File apk() { return file; }

    /** Borra APK viejos (cuando ya estas en la version nueva o antes de bajar otro). */
    public static void cleanup(Context c) {
        if (busy()) return;
        try {
            File[] fs = dir(c).listFiles();
            if (fs != null) for (int i = 0; i < fs.length; i++) fs[i].delete();
        } catch (Throwable e) {}
        if (state == DONE || state == ERROR) { state = IDLE; file = null; }
    }

    public static boolean canInstall(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    public static Intent installIntent() {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(VideoProvider.apkUri(file), "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }

    public static void cancel() {
        if (!busy()) return;
        cancel = true;
        // corta la conexion para que la descarga pare ya (leer un socket detenido puede tardar segundos)
        new Thread(new Runnable() {
            public void run() { try { HttpURLConnection c = live; if (c != null) c.disconnect(); } catch (Throwable e) {} }
        }).start();
    }

    static void post(int st, String err) {
        state = st;
        if (err != null) error = err;
        notifyUi();
    }

    static long lastNote;

    static void notifyUi() {
        UI.post(new Runnable() { public void run() { Listener l = lis; if (l != null) l.changed(); } });
    }

    public static void start(final Context ctx, final Updater.Rel r) {
        if (busy()) return;
        final Context app = ctx.getApplicationContext();
        cancel = false;
        got = 0;
        total = r.size;
        speed = 0;
        error = "";
        ver = Updater.ver(r);
        apkUrl = r.apk;
        file = null;
        state = CONNECTING;
        notifyUi();
        new Thread(new Runnable() { public void run() { work(app, r); } }).start();
    }

    /** Solo se baja por https y desde GitHub (la web del release y sus servidores de archivos). Se revisa en cada salto de redireccion. */
    static boolean trustedUrl(String u) {
        try {
            URL x = new URL(u);
            if (!"https".equalsIgnoreCase(x.getProtocol())) return false;
            String h = x.getHost();
            if (h == null) return false;
            h = h.toLowerCase(java.util.Locale.US);
            return h.equals("github.com") || h.endsWith(".github.com")
                || h.equals("githubusercontent.com") || h.endsWith(".githubusercontent.com");
        } catch (Throwable e) { return false; }
    }

    /** false solo si el APK bajado esta firmado con una clave DISTINTA a la de la app instalada (Android no lo dejaria instalar). Si no se puede comprobar, true. */
    @SuppressWarnings("deprecation")
    static boolean sameSigner(Context app, String apkPath) {
        try {
            PackageManager pm = app.getPackageManager();
            PackageInfo a = pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES);
            PackageInfo b = pm.getPackageInfo(app.getPackageName(), PackageManager.GET_SIGNATURES);
            if (a == null || b == null || a.signatures == null || b.signatures == null) return true;
            if (a.signatures.length == 0 || b.signatures.length == 0) return true;
            for (int i = 0; i < a.signatures.length; i++)
                for (int j = 0; j < b.signatures.length; j++)
                    if (a.signatures[i].equals(b.signatures[j])) return true;
            return false;
        } catch (Throwable e) { return true; }
    }

    static void work(Context app, Updater.Rel r) {
        File part = null;
        HttpURLConnection c = null;
        try {
            cleanup(app);
            state = CONNECTING;
            String u = r.apk;
            for (int hop = 0; hop < 7; hop++) {
                if (!trustedUrl(u)) {
                    post(ERROR, L.tr("La dirección de descarga no es de GitHub: no se descargó nada por seguridad."));
                    return;
                }
                c = (HttpURLConnection) new URL(u).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(12000);
                c.setReadTimeout(15000);
                c.setRequestProperty("User-Agent", "RecLite");
                int code = c.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String loc = c.getHeaderField("Location");
                    c.disconnect();
                    if (loc == null) throw new Exception("redirect");
                    u = new URL(new URL(u), loc).toString();
                    c = null;
                    continue;
                }
                if (code != 200) throw new Exception("HTTP " + code);
                break;
            }
            if (c == null) throw new Exception("redirect");
            live = c;
            long len = -1;
            try { len = Long.parseLong(c.getHeaderField("Content-Length")); } catch (Throwable e) {}
            if (len > 0) total = len;

            File dir = dir(app);
            if (total > 0) {
                try {
                    StatFs sf = new StatFs(dir.getPath());
                    long free = Build.VERSION.SDK_INT >= 18 ? sf.getAvailableBytes() : (long) sf.getAvailableBlocks() * sf.getBlockSize();
                    if (free < total + 8L * 1048576L) {
                        post(ERROR, "No hay espacio suficiente en el teléfono. Libera unos " + Updater.mb(total + 8L * 1048576L - free) + " e inténtalo de nuevo.");
                        return;
                    }
                } catch (Throwable e) {}
            }

            part = new File(dir, "RecLite-v" + ver + ".apk.part");
            InputStream in = c.getInputStream();
            FileOutputStream out = new FileOutputStream(part);
            byte[] buf = new byte[32768];
            int n;
            long t0 = System.currentTimeMillis(), lastT = t0, lastG = 0;
            state = DOWNLOADING;
            notifyUi();
            while ((n = in.read(buf)) > 0) {
                if (cancel) break;
                out.write(buf, 0, n);
                got += n;
                long now = System.currentTimeMillis();
                if (now - lastT >= 400) {
                    float inst = (got - lastG) * 1000f / (now - lastT);
                    speed = speed <= 0 ? inst : speed * 0.6f + inst * 0.4f;
                    lastT = now;
                    lastG = got;
                }
                if (now - lastNote >= 70) { lastNote = now; notifyUi(); }
            }
            out.flush();
            out.close();
            in.close();
            c.disconnect();
            if (cancel) {
                part.delete();
                state = IDLE;
                notifyUi();
                return;
            }
            if (total > 0 && got != total) {
                part.delete();
                post(ERROR, "La descarga se cortó antes de terminar. Revisa tu conexión e inténtalo otra vez.");
                return;
            }
            File fin = new File(dir, "RecLite-v" + ver + ".apk");
            fin.delete();
            if (!part.renameTo(fin)) throw new Exception("rename");

            // verificacion: tiene que ser un APK valido, de esta misma app y mas nuevo que el instalado
            PackageInfo pi = app.getPackageManager().getPackageArchiveInfo(fin.getPath(), 0);
            if (pi == null) {
                fin.delete();
                post(ERROR, "El archivo descargado está dañado. Inténtalo de nuevo.");
                return;
            }
            if (!app.getPackageName().equals(pi.packageName)) {
                fin.delete();
                post(ERROR, "El archivo descargado no es de RecLite.");
                return;
            }
            if (!sameSigner(app, fin.getPath())) {
                fin.delete();
                post(ERROR, L.tr("El APK no está firmado con la misma clave que la app instalada: Android no lo dejaría instalar."));
                return;
            }
            try {
                int cur = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
                if (pi.versionCode <= cur) {
                    fin.delete();
                    post(ERROR, "Ese APK no es más nuevo que la versión que ya tienes instalada.");
                    return;
                }
            } catch (Throwable e) {}
            file = fin;
            got = total > 0 ? total : got;
            post(DONE, null);
        } catch (Throwable e) {
            try { if (part != null) part.delete(); } catch (Throwable x) {}
            if (cancel) { state = IDLE; notifyUi(); return; }
            String m = String.valueOf(e.getMessage());
            boolean net = e instanceof java.io.IOException;
            post(ERROR, net ? "No se pudo descargar. Revisa tu conexión a internet e inténtalo de nuevo." : "No se pudo descargar la actualización (" + m + ").");
        } finally {
            live = null;
            try { if (c != null) c.disconnect(); } catch (Throwable x) {}
        }
    }
}
