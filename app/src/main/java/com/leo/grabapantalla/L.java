/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Idiomas. Los textos de la app están escritos en español (la llave); este traductor los cambia a inglés o
 * portugués usando assets/lang.txt (columnas: es, en, pt). Se aplica de forma central (TextView propio, avisos,
 * notificación), así que no hay que tocar cada texto. Un texto sin traducción se queda en español.
 *
 * Para agregar un idioma: añade una columna a lang.txt, un código en CODES y un nombre en NAMES.
 */
public class L {
    public static final String KEY = "lang";                      // 0 = automático, 1.. = idioma
    public static final String[] CODES = {"es", "en", "pt"};     // columna 0, 1, 2 de lang.txt
    public static final String[] NAMES = {"Automático", "Español", "English", "Português"};

    static int lang = 0;                       // índice en CODES (0 = español, no se traduce)
    static boolean loaded;
    static final HashMap<String, String[]> D = new HashMap<String, String[]>();
    static ArrayList<String[]> frags = new ArrayList<String[]>();
    static final Map<String, String> CACHE = new LinkedHashMap<String, String>(256, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 600; }
    };
    static final IdentityHashMap<String[], String[]> ORIG = new IdentityHashMap<String[], String[]>();

    /** Llamar al abrir la app / el servicio. Es barato si no cambió nada. */
    public static synchronized void init(Context c) {
        Context a = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        SharedPreferences sp = a.getSharedPreferences("cfg", 0);
        int mode = sp.getInt(KEY, 0);
        int nl = 0;
        if (mode >= 1 && mode <= CODES.length) nl = mode - 1;
        else {
            String d = Locale.getDefault().getLanguage();
            nl = "es".equals(d) ? 0 : ("pt".equals(d) ? 2 : 1);
        }
        // en español no se traduce nada: el diccionario (57 KB de texto = cientos de KB de RAM) solo se carga si de verdad hace falta
        if (nl != 0 && !loaded) load(a);
        if (nl != lang || !arraysDone) {
            lang = nl;
            synchronized (CACHE) { CACHE.clear(); }
            translateArrays();
        }
    }

    static boolean arraysDone;

    public static int mode(Context c) { return c.getSharedPreferences("cfg", 0).getInt(KEY, 0); }

    public static void setMode(Context c, int m) { c.getSharedPreferences("cfg", 0).edit().putInt(KEY, m).apply(); }

    public static Locale locale() {
        return new Locale(CODES[Math.max(0, Math.min(lang, CODES.length - 1))]);
    }

    static void load(Context a) {
        loaded = true;
        try {
            InputStream in = a.getAssets().open("lang.txt");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String ln;
            while ((ln = r.readLine()) != null) {
                if (ln.length() == 0 || ln.charAt(0) == '#') continue;
                String[] c = ln.split("\t", -1);
                if (c.length < 2) continue;
                String es = c[0].replace("\\n", "\n");
                String[] tr = new String[CODES.length];
                tr[0] = es;
                for (int i = 1; i < CODES.length; i++) {
                    tr[i] = i < c.length && c[i].length() > 0 ? c[i].replace("\\n", "\n") : es;
                }
                D.put(es, tr);
            }
            r.close();
        } catch (Throwable e) { Diag.err("lang", e); }
        frags = new ArrayList<String[]>();
        for (Map.Entry<String, String[]> e : D.entrySet()) {
            if (e.getKey().length() >= 5) frags.add(new String[]{e.getKey()});
        }
        Collections.sort(frags, new Comparator<String[]>() {
            public int compare(String[] a, String[] b) { return b[0].length() - a[0].length(); }
        });
    }

    static boolean hasLetters(String s) {
        for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i))) return true;
        return false;
    }

    /** Traduce un texto en español al idioma actual (o lo deja igual). */
    public static String tr(String s) {
        if (s == null || lang == 0 || s.length() < 2) return s;
        String c;
        synchronized (CACHE) { c = CACHE.get(s); }
        if (c != null) return c;
        String out = s;
        if (hasLetters(s)) {
            String[] t = D.get(s);
            if (t != null) out = t[lang];
            else {
                // texto compuesto (con números, nombres...): se traducen los pedazos conocidos, del más largo al más corto
                for (int i = 0; i < frags.size(); i++) {
                    String k = frags.get(i)[0];
                    if (out.indexOf(k) >= 0) out = out.replace(k, D.get(k)[lang]);
                }
            }
        }
        synchronized (CACHE) { CACHE.put(s, out); }
        return out;
    }

    /** Plantilla con %d / %s: se traduce la plantilla y luego se rellena. */
    public static String f(String es, Object... a) {
        try { return String.format(Locale.US, tr(es), a); } catch (Throwable e) { return es; }
    }

    // ---- listas de opciones de Cfg/Theme (arreglos estáticos): se traducen en su lugar, siempre desde el original ----

    static void tarr(String[] a) {
        if (a == null) return;
        String[] o = ORIG.get(a);
        if (o == null) { o = a.clone(); ORIG.put(a, o); }
        for (int i = 0; i < a.length; i++) a[i] = tr(o[i]);
    }

    /** Lista de opciones en su idioma original (español), sin traducir: para el informe de soporte, que lo leo yo. */
    public static String[] orig(String[] a) {
        String[] o = ORIG.get(a);
        return o != null ? o : a;
    }

    static void translateArrays() {
        arraysDone = true;
        tarr(Cfg.TITLES); tarr(Cfg.DESCS); tarr(Cfg.RES); tarr(Cfg.FPS); tarr(Cfg.BUF); tarr(Cfg.COD); tarr(Cfg.AUD);
        tarr(Cfg.CNT); tarr(Cfg.LIM); tarr(Cfg.NOYES); tarr(Cfg.ORI); tarr(Cfg.BRM); tarr(Cfg.SIZ); tarr(Cfg.MOD);
        tarr(Cfg.AUD_TITLE); tarr(Cfg.AUD_DESC); tarr(Cfg.PRESET_NAMES); tarr(Cfg.PRESET_DESC); tarr(Theme.NAMES);
    }

    /** TextView que traduce solo (todo lo que se le ponga con setText pasa por aquí). */
    public static class LT extends android.widget.TextView {
        public LT(Context c) { super(c); }
        @Override public void setText(CharSequence t, BufferType bt) {
            super.setText(t instanceof String ? tr((String) t) : t, bt);
        }
    }
}
