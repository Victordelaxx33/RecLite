/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Registro de diagnóstico: guarda los eventos importantes de la grabación (equipo, codificador, errores, cierre)
 * en un archivo pequeño que el usuario puede enviarte con "Enviar informe". No registra nada por cuadro: costo casi cero.
 */
public class Diag {
    static File f;
    static final Object LK = new Object();
    static final long MAX = 160000L;
    static final SimpleDateFormat FMT = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

    public static void init(Context c) {
        if (f != null) return;
        try {
            f = new File(c.getApplicationContext().getFilesDir(), "rl_log.txt");
            if (f.length() > MAX) f.delete();
        } catch (Throwable e) { f = null; }
    }

    public static void log(String s) {
        File ff = f;
        if (ff == null) return;
        synchronized (LK) {
            try {
                if (ff.length() > MAX) {
                    // rotación: se queda con la mitad más reciente
                    String t = tail(MAX / 2);
                    FileWriter w = new FileWriter(ff, false);
                    w.write(t);
                    w.close();
                }
                FileWriter w = new FileWriter(ff, true);
                w.write(FMT.format(new Date()) + " " + s + "\n");
                w.close();
            } catch (Throwable e) {}
        }
    }

    public static void err(String where, Throwable e) {
        String m;
        try {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            m = sw.toString();
            if (m.length() > 900) m = m.substring(0, 900);
        } catch (Throwable x) { m = String.valueOf(e); }
        log("ERROR " + where + ": " + m.replace('\n', '|'));
    }

    /** Últimos bytes del registro. */
    public static String tail(long max) {
        File ff = f;
        if (ff == null || !ff.exists()) return "";
        try {
            FileInputStream in = new FileInputStream(ff);
            long len = ff.length();
            long skip = Math.max(0, len - max);
            in.skip(skip);
            byte[] b = new byte[(int) (len - skip)];
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            in.close();
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable e) { return ""; }
    }

    /** Informe completo para enviar: equipo + capacidades + registro. */
    public static String report(Context c) {
        StringBuilder b = new StringBuilder();
        b.append("RecLite ").append(Updater.current(c)).append("\n");
        b.append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        try { b.append(Cfg.deviceReport(c)).append("\n"); } catch (Throwable e) {}
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            b.append("RAM: ").append(mi.totalMem / 1048576L).append(" MB total · ").append(mi.availMem / 1048576L).append(" MB libres\n");
        } catch (Throwable e) {}
        b.append("---- registro ----\n").append(tail(40000));
        return b.toString();
    }
}
