/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Arma el informe de soporte que se manda por correo: lo que cuenta la persona + datos del telefono. */
public class Report {
    public static final String MAIL = "victordelaxx33@gmail.com";

    public static final String[] TYPES = {"Error o se cierra", "Grabación mal", "Audio", "Video con tirones", "Sugerencia", "Otro"};
    public static final String[] FREQ = {"Siempre", "A veces", "Solo una vez"};

    /** Datos del equipo (sin nada personal: ni numero de serie, ni IMEI, ni cuentas). */
    public static String device(Context c) {
        StringBuilder s = new StringBuilder();
        s.append("Teléfono: ").append(cap(Build.MANUFACTURER)).append(' ').append(Build.MODEL);
        if (Build.BRAND != null && !Build.BRAND.equalsIgnoreCase(Build.MANUFACTURER)) s.append(" (").append(Build.BRAND).append(')');
        s.append('\n');
        s.append("Dispositivo: ").append(Build.DEVICE).append(" · ").append(Build.HARDWARE).append('\n');
        s.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        if (Build.DISPLAY != null) s.append("Versión del sistema (ROM): ").append(Build.DISPLAY).append('\n');
        if (Build.VERSION.SDK_INT >= 31) {
            try { s.append("Procesador: ").append(Build.SOC_MANUFACTURER).append(' ').append(Build.SOC_MODEL).append('\n'); } catch (Throwable e) {}
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SECURITY_PATCH != null) s.append("Parche de seguridad: ").append(Build.VERSION.SECURITY_PATCH).append('\n');
        try {
            String[] abis = Build.VERSION.SDK_INT >= 21 ? Build.SUPPORTED_ABIS : new String[]{Build.CPU_ABI};
            s.append("Arquitectura: ");
            for (int i = 0; i < abis.length; i++) s.append(i > 0 ? ", " : "").append(abis[i]);
            s.append('\n');
        } catch (Throwable e) {}
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.append("RAM total: ").append(Math.round(mi.totalMem / 1048576.0)).append(" MB\n");
        } catch (Throwable e) {}
        try {
            StatFs sf = new StatFs(Cfg.dir(c).getPath());
            long free = Build.VERSION.SDK_INT >= 18 ? sf.getAvailableBytes() : (long) sf.getAvailableBlocks() * sf.getBlockSize();
            long all = Build.VERSION.SDK_INT >= 18 ? sf.getTotalBytes() : (long) sf.getBlockCount() * sf.getBlockSize();
            s.append("Almacenamiento libre: ").append(Updater.mb(free)).append(" de ").append(Updater.mb(all)).append('\n');
        } catch (Throwable e) {}
        try {
            DisplayMetrics dm = new DisplayMetrics();
            ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
            s.append("Pantalla: ").append(dm.widthPixels).append('×').append(dm.heightPixels).append(" · ").append(Math.round(dm.density * 160)).append(" dpi · ").append(Cfg.refreshHz(c)).append(" Hz");
            String rr = rates(c);
            if (rr.length() > 0) s.append(" (admite: ").append(rr).append(")");
            s.append('\n');
        } catch (Throwable e) {}
        s.append("Equipo modesto (modo ligero): ").append(Cfg.lowEnd(c) ? "sí" : "no").append('\n');
        try { s.append("Gama detectada: ").append(Cfg.tierName(Cfg.tier(c))).append('\n'); } catch (Throwable e) {}
        try {
            int cl = Cfg.deviceClass(c);
            s.append("Clase del equipo: ").append(Cfg.CLASS_NAMES[cl]).append(" (").append(Cfg.deviceScore(c)).append(" puntos) · ").append(Cfg.deviceWhy(c)).append('\n');
            int lv = Cfg.recommendedLevel(c);
            s.append("Perfil recomendado: ").append(Cfg.LEVEL_NAMES[lv]).append(" (").append(Cfg.valsNums(Cfg.deviceProfiles(c)[lv])).append(")\n");
            int[][] dp = Cfg.deviceProfiles(c);
            s.append("Perfiles del equipo: Alto ").append(Cfg.valsNums(dp[0])).append(" · Medio ").append(Cfg.valsNums(dp[1])).append(" · Bajo ").append(Cfg.valsNums(dp[2])).append('\n');
        } catch (Throwable e) {}
        s.append("Idioma: ").append(Locale.getDefault().toString()).append('\n');
        return s.toString().trim();
    }

    /** Lo que RecLite puede grabar en este equipo (codificadores, sonido interno...). */
    public static String codecs(Context c) {
        try { return Cfg.deviceReport(c); } catch (Throwable e) { return "(no disponible)"; }
    }

    /** Ajustes actuales de la app. */
    public static String settings(Context c, SharedPreferences sp) {
        StringBuilder s = new StringBuilder();
        try {
            s.append("Resumen: ").append(Cfg.summary(c, sp)).append('\n');
            for (int i = 0; i < Cfg.KEYS.length; i++) {
                String[] o = L.orig(Cfg.OPTS[i]);
                int v = Cfg.get(sp, i);
                s.append(L.orig(Cfg.TITLES)[i]).append(": ").append(v >= 0 && v < o.length ? o[v] : String.valueOf(v)).append('\n');
            }
        } catch (Throwable e) {
            s.append("(no disponible)");
        }
        return s.toString().trim();
    }

    /** Estado de las funciones nuevas: segundo plano, copia de rescate, perfiles, idioma. */
    public static String state(Context c, SharedPreferences sp) {
        StringBuilder s = new StringBuilder();
        boolean bg = true;
        if (Build.VERSION.SDK_INT >= 23) {
            try { bg = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(c.getPackageName()); } catch (Throwable e) {}
        }
        s.append("Ejecutar en segundo plano (sin optimización de batería): ").append(bg ? "activado" : "NO activado").append('\n');
        s.append("Copia de rescate: ").append(sp.getBoolean("recov", true) ? "activada" : "desactivada").append('\n');
        try {
            int lm = L.mode(c);
            s.append("Idioma de la app: ").append(lm == 0 ? "automático" : L.CODES[Math.min(lm - 1, L.CODES.length - 1)]).append('\n');
        } catch (Throwable e) {}
        try {
            int mp = Cfg.matchPreset(sp);
            String act;
            ArrayList<Cfg.Mine> ms = Cfg.mine(sp);
            if (mp >= 0) act = "base: " + L.orig(Cfg.PRESET_NAMES)[mp];
            else {
                act = "ajustes manuales";
                for (int i = 0; i < ms.size(); i++) if (Cfg.matchMine(sp, ms.get(i))) act = "perfil propio";
            }
            s.append("Perfil activo: ").append(act).append('\n');
            s.append("Mis perfiles guardados: ").append(ms.size());
            for (int i = 0; i < ms.size(); i++) s.append(i == 0 ? " (" : "; ").append(nums(ms.get(i).v)).append(i == ms.size() - 1 ? ")" : "");
            s.append('\n');
        } catch (Throwable e) {}
        return s.toString().trim();
    }

    /** "720p · 30 fps · 4 Mbps" en español, sin traducir. */
    static String nums(int[] v) {
        return L.orig(Cfg.RES)[v[0]] + " · " + Cfg.FPS_V[v[1]] + " fps · " + (Cfg.BRM_V[v[4]] > 0 ? Cfg.BRM_V[v[4]] + " Mbps" : "Auto");
    }

    /** Últimos eventos internos de la app (arranque, codificador, errores, rescate): sin datos personales y recortado. */
    public static String events(Context c) {
        try {
            Diag.init(c);
            String t = Diag.tail(7000);
            if (t.length() == 0) return "(sin eventos)";
            String[] ls = t.split("\n");
            StringBuilder b = new StringBuilder();
            int from = Math.max(0, ls.length - 24);
            for (int i = from; i < ls.length; i++) {
                String l = ls[i].trim();
                if (l.length() == 0) continue;
                if (l.length() > 170) l = l.substring(0, 170) + "…";
                b.append(l).append('\n');
            }
            return b.length() == 0 ? "(sin eventos)" : b.toString().trim();
        } catch (Throwable e) { return "(no disponible)"; }
    }

    /** Permisos que mas problemas dan. */
    public static String perms(Context c) {
        StringBuilder s = new StringBuilder();
        try {
            boolean mic = c.checkCallingOrSelfPermission("android.permission.RECORD_AUDIO") == PackageManager.PERMISSION_GRANTED;
            boolean ov = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
            s.append("Micrófono: ").append(mic ? "permitido" : "NO permitido").append('\n');
            s.append("Mostrar sobre otras apps: ").append(ov ? "permitido" : "NO permitido");
        } catch (Throwable e) {}
        return s.toString().trim();
    }

    public static String subject(Context c, int type) {
        return "[RecLite v" + Updater.current(c) + "] " + (type >= 0 ? TYPES[type] : "Informe") + " - " + cap(Build.MANUFACTURER) + " " + Build.MODEL;
    }

    // ------------------------------------------------------------------ datos nuevos

    static String gb(long bytes) {
        return bytes >= 1073741824L ? String.format(Locale.US, "%.1f GB", bytes / 1073741824.0) : Math.round(bytes / 1048576.0) + " MB";
    }

    /** Bateria, ahorro de energia, temperatura y memoria: lo que mas influye en los tirones al grabar. */
    public static String power(Context c) {
        StringBuilder s = new StringBuilder();
        try {
            Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int lv = b.getIntExtra("level", -1), sc = b.getIntExtra("scale", 100), pl = b.getIntExtra("plugged", 0), tp = b.getIntExtra("temperature", -1);
                s.append("Batería: ").append(lv >= 0 ? Math.round(lv * 100f / Math.max(1, sc)) + " %" : "?")
                        .append(pl != 0 ? " (cargando)" : " (sin cargar)");
                if (tp > 0) s.append(" · ").append(String.format(Locale.US, "%.1f", tp / 10f)).append(" °C");
                s.append('\n');
            }
        } catch (Throwable e) {}
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (Build.VERSION.SDK_INT >= 21) s.append("Ahorro de batería del sistema: ").append(pm.isPowerSaveMode() ? "ACTIVADO" : "apagado").append('\n');
            if (Build.VERSION.SDK_INT >= 29) {
                int th = pm.getCurrentThermalStatus();
                String[] nm = {"normal", "leve", "moderada", "severa", "crítica", "emergencia", "apagado"};
                s.append("Temperatura del sistema: ").append(th >= 0 && th < nm.length ? nm[th] : String.valueOf(th)).append('\n');
            }
        } catch (Throwable e) {}
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.append("Memoria del teléfono: ").append(gb(mi.availMem)).append(" libres de ").append(gb(mi.totalMem))
                    .append(mi.lowMemory ? " · MEMORIA BAJA" : "").append('\n');
            Runtime rt = Runtime.getRuntime();
            s.append("Memoria que usa RecLite: ").append(Math.round((rt.totalMemory() - rt.freeMemory()) / 1048576.0)).append(" MB (java)");
            try { s.append(" + ").append(Math.round(android.os.Debug.getNativeHeapAllocatedSize() / 1048576.0)).append(" MB (nativa)"); } catch (Throwable e) {}
            s.append(" · límite por app ").append(am.getMemoryClass()).append(" MB\n");
            if (Build.VERSION.SDK_INT >= 19) s.append("Equipo de poca RAM (Android Go): ").append(am.isLowRamDevice() ? "sí" : "no").append('\n');
        } catch (Throwable e) {}
        try { s.append("Núcleos de CPU: ").append(Runtime.getRuntime().availableProcessors()).append('\n'); } catch (Throwable e) {}
        return s.toString().trim();
    }

    /** Videos de la biblioteca (sin nombres): cantidad, peso y datos del ultimo; y restos de grabaciones que no cerraron bien. */
    public static String videos(Context c) {
        StringBuilder s = new StringBuilder();
        try {
            File[] fs = Media.list(c);
            long tot = 0;
            for (int i = 0; i < fs.length; i++) tot += fs[i].length();
            s.append("Videos en RecLite: ").append(fs.length).append(" (").append(gb(tot)).append(")\n");
            int shown = 0;
            for (int i = 0; i < fs.length && shown < 3; i++, shown++) {
                android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
                try {
                    Folder.source(r, fs[i]);
                    long dur = Media.parse(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));
                    int w = (int) Media.parse(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
                    int h = (int) Media.parse(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
                    long br = Media.parse(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE));
                    s.append(i == 0 ? "Último video: " : "Anterior " + i + ": ").append(w).append('×').append(h).append(" · ")
                            .append(Media.time(dur / 1000)).append(" · ").append(gb(fs[i].length()))
                            .append(br > 0 ? String.format(Locale.US, " · %.1f Mbps", br / 1000000.0) : "")
                            .append(" · hace ").append(ago(System.currentTimeMillis() - fs[i].lastModified())).append('\n');
                } catch (Throwable e) {
                    s.append(i == 0 ? "Último video: " : "Anterior " + i + ": ").append("NO SE PUDO LEER (¿dañado?) · ").append(gb(fs[i].length())).append('\n');
                } finally {
                    try { r.release(); } catch (Throwable e) {}
                }
            }
            File[] all = Cfg.dir(c).listFiles();
            int part = 0, rlj = 0, rec = 0;
            if (all != null) for (int i = 0; i < all.length; i++) {
                String n = all[i].getName();
                if (n.endsWith(".mp4.part")) part++;
                else if (n.endsWith(".rlj")) rlj++;
                else if (n.endsWith("_recuperado.mp4")) rec++;
            }
            s.append("Restos de grabaciones sin cerrar (.part): ").append(part).append(" · copias de rescate (.rlj): ").append(rlj)
                    .append(" · videos reparados: ").append(rec).append('\n');
        } catch (Throwable e) {
            s.append("(no disponible)");
        }
        return s.toString().trim();
    }

    static String ago(long ms) {
        long m = Math.max(0, ms / 60000);
        if (m < 60) return m + " min";
        if (m < 1440) return (m / 60) + " h";
        return (m / 1440) + " días";
    }

    /** Version, instalacion y actualizacion de la app. */
    public static String install(Context c) {
        StringBuilder s = new StringBuilder();
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            s.append("RecLite ").append(pi.versionName).append(" (build ").append(pi.versionCode).append(")\n");
            s.append("Instalada: ").append(f.format(new Date(pi.firstInstallTime))).append(" · actualizada: ").append(f.format(new Date(pi.lastUpdateTime))).append('\n');
            s.append("Compilada para Android API ").append(c.getApplicationInfo().targetSdkVersion).append('\n');
            String inst = null;
            try { inst = c.getPackageManager().getInstallerPackageName(c.getPackageName()); } catch (Throwable e) {}
            s.append("Instalada desde: ").append(inst == null ? "APK suelto / otra fuente" : inst).append('\n');
        } catch (Throwable e) {}
        return s.toString().trim();
    }

    /** Frecuencias de pantalla que admite el telefono. */
    static String rates(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 23) return "";
            android.view.Display d = ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
            java.util.TreeSet<Integer> set = new java.util.TreeSet<Integer>();
            android.view.Display.Mode[] ms = d.getSupportedModes();
            for (int i = 0; i < ms.length; i++) set.add(Integer.valueOf(Math.round(ms[i].getRefreshRate())));
            StringBuilder b = new StringBuilder();
            for (Integer v : set) b.append(b.length() > 0 ? ", " : "").append(v);
            return b.toString();
        } catch (Throwable e) { return ""; }
    }

    /** Solo las lineas de ERROR del registro, mas legibles (la pila de llamadas separada por lineas). */
    public static String errors(Context c) {
        try {
            Diag.init(c);
            String t = Diag.tail(40000);
            if (t.length() == 0) return "(ninguno)";
            String[] ls = t.split("\n");
            ArrayList<String> out = new ArrayList<String>();
            for (int i = ls.length - 1; i >= 0 && out.size() < 5; i--) {
                String l = ls[i].trim();
                if (l.indexOf(" ERROR ") < 0) continue;
                String[] p = l.split("\\|");
                StringBuilder b = new StringBuilder(p[0].length() > 220 ? p[0].substring(0, 220) + "…" : p[0]);
                for (int k = 1; k < p.length && k < 4; k++) b.append("\n      ").append(p[k].trim().length() > 140 ? p[k].trim().substring(0, 140) + "…" : p[k].trim());
                out.add(0, b.toString());
            }
            if (out.isEmpty()) return "(ninguno)";
            StringBuilder r = new StringBuilder();
            for (int i = 0; i < out.size(); i++) r.append(out.get(i)).append('\n');
            return r.toString().trim();
        } catch (Throwable e) { return "(no disponible)"; }
    }

    /** Revision automatica: posibles causas ya detectadas en el telefono (para ir directo al grano). */
    public static String alerts(Context c, SharedPreferences sp) {
        ArrayList<String> a = new ArrayList<String>();
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            if (mi.totalMem < 3L * 1073741824L) a.add("Poca RAM (" + gb(mi.totalMem) + "): puede costarle al grabar en alta calidad");
            if (mi.lowMemory || mi.availMem < 400L * 1048576L) a.add("Memoria libre baja ahora mismo (" + gb(mi.availMem) + ")");
        } catch (Throwable e) {}
        try {
            StatFs sf = new StatFs(Cfg.dir(c).getPath());
            long free = sf.getAvailableBytes();
            if (free < 1073741824L) a.add("Poco espacio libre (" + gb(free) + ")");
        } catch (Throwable e) {}
        try {
            Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int tp = b.getIntExtra("temperature", -1);
                if (tp >= 420) a.add("Batería caliente (" + String.format(Locale.US, "%.1f", tp / 10f) + " °C)");
            }
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (Build.VERSION.SDK_INT >= 21 && pm.isPowerSaveMode()) a.add("Ahorro de batería activado: Android limita la CPU y las apps en segundo plano");
            if (Build.VERSION.SDK_INT >= 29 && pm.getCurrentThermalStatus() >= 2) a.add("El sistema reporta temperatura alta (el equipo baja su rendimiento)");
            if (Build.VERSION.SDK_INT >= 23 && !pm.isIgnoringBatteryOptimizations(c.getPackageName())) a.add("«Ejecutar en segundo plano» sin activar: Android puede cerrar la grabación");
        } catch (Throwable e) {}
        try {
            if (c.checkCallingOrSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) a.add("Sin permiso de micrófono");
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(c)) a.add("Sin permiso «Mostrar sobre otras apps» (no sale la cuenta atrás)");
            if (Build.VERSION.SDK_INT >= 33 && c.checkCallingOrSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) a.add("Notificaciones sin permitir: no se ve el aviso de grabación");
        } catch (Throwable e) {}
        try { if (Cfg.lowEnd(c)) a.add("Equipo modesto: RecLite usa el modo ligero"); } catch (Throwable e) {}
        try {
            File[] all = Cfg.dir(c).listFiles();
            int part = 0;
            if (all != null) for (int i = 0; i < all.length; i++) if (all[i].getName().endsWith(".mp4.part")) part++;
            if (part > 0) a.add(part + " grabación(es) quedaron sin cerrar");
        } catch (Throwable e) {}
        try { if (!"(ninguno)".equals(errors(c))) a.add("Hay errores recientes en el registro (abajo, en ERRORES)"); } catch (Throwable e) {}
        if (a.isEmpty()) return "Nada raro detectado.";
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < a.size(); i++) r.append("• ").append(a.get(i)).append('\n');
        return r.toString().trim();
    }

    static String sec(String title) {
        return "\n━━ " + title + " ━━\n";
    }

    /** Todo lo que se adjunta solo (sin lo que escribe la persona). Tarda un poco: llamarlo fuera del hilo de la interfaz. */
    public static String attachment(Context c, SharedPreferences sp) {
        StringBuilder s = new StringBuilder();
        s.append(sec("REVISIÓN AUTOMÁTICA")).append(alerts(c, sp)).append('\n');
        s.append(sec("APP")).append(install(c)).append('\n');
        s.append(sec("EQUIPO")).append(device(c)).append('\n');
        s.append(sec("BATERÍA, TEMPERATURA Y MEMORIA")).append(power(c)).append('\n');
        s.append(sec("VIDEOS Y ALMACENAMIENTO")).append(videos(c)).append('\n');
        s.append(sec("AJUSTES DE LA APP")).append(settings(c, sp)).append('\n');
        s.append(sec("ESTADO Y PERMISOS")).append(state(c, sp)).append('\n').append(perms(c)).append('\n');
        s.append(sec("LO QUE PUEDE GRABAR")).append(codecs(c)).append('\n');
        s.append(sec("ERRORES RECIENTES")).append(errors(c)).append('\n');
        s.append(sec("ÚLTIMOS EVENTOS")).append(events(c)).append('\n');
        return s.toString().trim();
    }

    /** Resumen de una linea por tema: lo primero que se lee en el correo. */
    static String quick(Context c, SharedPreferences sp, int type, int freq, String problem) {
        StringBuilder s = new StringBuilder();
        s.append("Problema: ").append(type >= 0 ? TYPES[type] : "(sin elegir)").append(" · ").append(freq >= 0 ? FREQ[freq].toLowerCase(Locale.US) : "sin decir cada cuánto").append('\n');
        s.append("Teléfono: ").append(cap(Build.MANUFACTURER)).append(' ').append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")");
        try {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
            s.append(" · ").append(gb(mi.totalMem)).append(" RAM");
        } catch (Throwable e) {}
        try { s.append(" · ").append(Cfg.tierName(Cfg.tier(c))); } catch (Throwable e) {}
        s.append('\n');
        s.append("App: RecLite ").append(Updater.current(c)).append(" (build ").append(build(c)).append(")");
        try { s.append(" · grabando a ").append(Cfg.summary(c, sp)); } catch (Throwable e) {}
        s.append('\n');
        return s.toString().trim();
    }

    public static String body(Context c, SharedPreferences sp, int type, int freq, String problem, String steps, String contact) {
        StringBuilder s = new StringBuilder();
        s.append("INFORME DE SOPORTE · RecLite v").append(Updater.current(c)).append('\n');
        s.append(new SimpleDateFormat("yyyy-MM-dd HH:mm (z)", Locale.US).format(new Date())).append("\n\n");
        s.append(quick(c, sp, type, freq, problem)).append('\n');
        s.append(sec("QUÉ PASA")).append(problem.trim()).append('\n');
        if (steps != null && steps.trim().length() > 0) s.append(sec("CÓMO REPRODUCIRLO")).append(steps.trim()).append('\n');
        if (contact != null && contact.trim().length() > 0) s.append(sec("CONTACTO / NOMBRE")).append(contact.trim()).append('\n');
        s.append(attachment(c, sp)).append('\n');
        return s.toString();
    }

    static int build(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; } catch (Throwable e) { return 0; }
    }

    static String cap(String s) {
        if (s == null || s.length() == 0) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
