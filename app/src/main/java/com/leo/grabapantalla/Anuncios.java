/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia CC BY-NC-ND 4.0 (atribucion, sin uso comercial, sin obras derivadas).
 * Ver el archivo LICENSE o https://creativecommons.org/licenses/by-nc-nd/4.0/
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Anuncios que publica el creador desde GitHub: se leen del archivo anuncios.json del repositorio.
 * Se crean con el panel anuncios.html (ver ANUNCIOS.md). Aqui solo estan los datos; la pantalla es AnuncioUi.
 */
public class Anuncios {
    static final String URL_JSON = "https://raw.githubusercontent.com/" + Updater.REPO + "/HEAD/anuncios.json";
    static final long EVERY = 10L * 60L * 1000L;

    public static class A {
        public String id = "", tipo = "novedad", color = "", icono = "", imagen = "", estilo = "hoja", repetir = "una_vez",
                envio = "correo", envioUrl = "", titulo = "", mensaje = "", etiqueta = "", boton = "", enlace = "",
                boton2 = "", enlace2 = "", video = "", omitirTexto = "", pregunta = "", fecha = "";
        public boolean omitible = true, animacion = true, multiple, comentario;
        public int prioridad;
        public ArrayList<String> puntos = new ArrayList<String>();
        public ArrayList<String> opciones = new ArrayList<String>();   // en el idioma del usuario
        public ArrayList<String> claves = new ArrayList<String>();     // en español: es lo que te llega como voto
    }

    public interface Cb { void done(ArrayList<A> list, boolean online); }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("anun", 0); }

    /** Texto que puede venir como "hola" o como {"es":"hola","en":"hi","pt":"oi"}. */
    static String txt(Object v, String lang) {
        if (v instanceof JSONObject) {
            JSONObject o = (JSONObject) v;
            String s = o.optString(lang, "");
            if (s.length() == 0) s = o.optString("es", "");
            if (s.length() == 0) s = o.optString("en", "");
            return s.trim();
        }
        return v == null || v == JSONObject.NULL ? "" : String.valueOf(v).trim();
    }

    public static boolean web(String u) {
        String l = u.toLowerCase(Locale.US);
        return l.startsWith("https://") || l.startsWith("http://");
    }

    /** Id del video si es un enlace de YouTube, o "". */
    static String youtube(String u) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^https://(?:www\\.|m\\.)?(?:youtu\\.be/|youtube\\.com/(?:watch\\?v=|shorts/|live/))([A-Za-z0-9_-]{11})").matcher(u);
        return m.find() ? m.group(1) : "";
    }

    public static void markAllSeen(Context c, ArrayList<A> l) {
        for (int i = 0; i < l.size(); i++) markSeen(c, l.get(i));
    }

    static ArrayList<A> parse(Context c, String json) throws Exception {
        ArrayList<A> out = new ArrayList<A>();
        JSONArray arr = new JSONObject(json).optJSONArray("anuncios");
        if (arr == null) return out;
        String lang = L.CODES[Math.max(0, Math.min(L.lang, L.CODES.length - 1))];
        String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String ver = Updater.current(c);
        for (int i = 0; i < arr.length() && i < 40; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optBoolean("activo", true)) continue;
            String desde = o.optString("desde", ""), hasta = o.optString("hasta", "");
            if (desde.length() > 0 && hoy.compareTo(desde) < 0) continue;
            if (hasta.length() > 0 && hoy.compareTo(hasta) > 0) continue;
            String min = o.optString("version_min", ""), max = o.optString("version_max", "");
            if (min.length() > 0 && Updater.cmp(ver, min) < 0) continue;
            if (max.length() > 0 && Updater.cmp(ver, max) > 0) continue;
            String idiomas = o.optString("idiomas", "");
            if (idiomas.length() > 0 && idiomas.indexOf(lang) < 0) continue;
            A a = new A();
            a.id = o.optString("id", "");
            a.titulo = txt(o.opt("titulo"), lang);
            if (a.id.length() == 0 || a.titulo.length() == 0) continue;
            a.tipo = o.optString("tipo", "novedad");
            a.color = o.optString("color", "");
            a.icono = o.optString("icono", "");
            a.imagen = o.optString("imagen", "");
            a.video = o.optString("video", "");
            // un enlace de YouTube puesto como imagen se trata como video
            if (youtube(a.imagen).length() > 0) { if (a.video.length() == 0) a.video = a.imagen; a.imagen = ""; }
            a.estilo = o.optString("estilo", "hoja");
            a.repetir = o.optString("repetir", "una_vez");
            a.fecha = o.optString("fecha", "");
            a.mensaje = txt(o.opt("mensaje"), lang);
            a.etiqueta = txt(o.opt("etiqueta"), lang);
            a.boton = txt(o.opt("boton"), lang);
            a.enlace = o.optString("enlace", "");
            a.boton2 = txt(o.opt("boton2"), lang);
            a.enlace2 = o.optString("enlace2", "");
            a.omitirTexto = txt(o.opt("omitir_texto"), lang);
            a.omitible = o.optBoolean("omitible", true);
            a.animacion = o.optBoolean("animacion", true);
            a.prioridad = o.optInt("prioridad", 0);
            a.multiple = o.optBoolean("multiple", false);
            a.comentario = o.optBoolean("comentario", false);
            a.pregunta = txt(o.opt("pregunta"), lang);
            a.envio = o.optString("envio", "correo");
            a.envioUrl = o.optString("envio_url", "");
            JSONArray p = o.optJSONArray("puntos");
            if (p != null) for (int k = 0; k < p.length() && k < 20; k++) {
                String s = txt(p.opt(k), lang);
                if (s.length() > 0) a.puntos.add(s);
            }
            JSONArray op = o.optJSONArray("opciones");
            if (op != null) for (int k = 0; k < op.length() && k < 12; k++) {
                String s = txt(op.opt(k), lang);
                if (s.length() > 0) { a.opciones.add(s); a.claves.add(txt(op.opt(k), "es")); }
            }
            out.add(a);
        }
        Collections.sort(out, new Comparator<A>() {
            public int compare(A x, A y) { return y.prioridad - x.prioridad; }
        });
        return out;
    }

    /** Lo guardado de la ultima vez (sin red). */
    public static ArrayList<A> cached(Context c) {
        try { return parse(c, prefs(c).getString("json", "{}")); }
        catch (Throwable e) { return new ArrayList<A>(); }
    }

    public static void load(final Activity a, final boolean force, final Cb cb) {
        final SharedPreferences p = prefs(a);
        if (!force && p.contains("json") && System.currentTimeMillis() - p.getLong("t", 0) < EVERY) {
            cb.done(cached(a), true);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                boolean ok = false;
                try {
                    String s = Updater.get(URL_JSON);
                    parse(a, s);   // si el archivo esta mal escrito no se pisa la copia buena
                    p.edit().putString("json", s).putLong("t", System.currentTimeMillis()).apply();
                    ok = true;
                } catch (Throwable e) { Diag.err("anuncios", e); }
                final boolean online = ok;
                a.runOnUiThread(new Runnable() { public void run() { if (!a.isFinishing()) cb.done(cached(a), online); } });
            }
        }, "rl-anun").start();
    }

    public static boolean seen(Context c, A a) { return prefs(c).contains("v_" + a.id); }

    public static void markSeen(Context c, A a) { prefs(c).edit().putLong("v_" + a.id, System.currentTimeMillis()).apply(); }

    public static boolean voted(Context c, A a) { return prefs(c).getBoolean("voto_" + a.id, false); }

    public static void markVoted(Context c, A a) { prefs(c).edit().putBoolean("voto_" + a.id, true).apply(); }

    public static int unread(Context c, ArrayList<A> l) {
        int n = 0;
        for (int i = 0; i < l.size(); i++) if (!seen(c, l.get(i))) n++;
        return n;
    }

    /** El que toca mostrar solo al abrir la app (o null). */
    public static A pending(Context c, ArrayList<A> l) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < l.size(); i++) {
            A a = l.get(i);
            long t = prefs(c).getLong("v_" + a.id, 0);
            if (!a.omitible || t == 0) return a;
            if (a.repetir.equals("siempre")) return a;
            if (a.repetir.equals("diario") && now - t > 24L * 3600L * 1000L) return a;
        }
        return null;
    }
}
