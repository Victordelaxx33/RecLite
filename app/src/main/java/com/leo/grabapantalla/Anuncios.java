/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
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
                envio = "correo", envioUrl = "", titulo = "", mensaje = "", etiqueta = "", 
                video = "",
                color2 = "", cabecera = "", alineacion = "", esquinas = "", tituloTam = "", botonesEstilo = "", emoji = "",
                animacionTipo = "", codigo = "", diseno = "", iconoForma = "", puntosEstilo = "", nota = "", firma = "", cuentaAtras = "", omitirTexto = "", pregunta = "", fecha = "",
                fondo = "", firmaEstilo = "", firmaPos = "", mensajeTam = "",
                iconoTam = "", tituloColor = "", etiquetaEstilo = "", mensajeAlinear = "", mensajeCaja = "",
                imagenPos = "", imagenTam = "", espaciado = "",
                bordeVentana = "", bordeImagen = "", firmaColor = "",
                iconoVer = "", fondoVentana = "", botonFlecha = "", listaCaja = "", velo = "";
        public boolean omitible = true, animacion = true, mostrarFecha = true, multiple, comentario, confeti, compartir;
        public String efecto = "";
        public int prioridad, espera;
        public ArrayList<String[]> botones = new ArrayList<String[]>();   // {texto (puede ir vacio), enlace}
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
        return l.startsWith("https://") || l.startsWith("http://") || l.startsWith("mailto:") || l.startsWith("tg:");
    }

    /** Completa enlaces escritos a medias: correo, telefono con + (WhatsApp) o dominio sin https. */
    static String link(String u) {
        u = u.trim();
        if (u.length() == 0 || web(u)) return u;
        if (u.matches("[^\\s@/]+@[^\\s@/]+\\.[A-Za-z]{2,}")) return "mailto:" + u;
        if (u.matches("\\+[0-9][0-9 ()-]{6,}")) return "https://wa.me/" + u.replaceAll("[^0-9]", "");
        if (u.matches("[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(/\\S*)?")) return "https://" + u;
        return u;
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

    /** Convierte la pagina de una imagen (GitHub o Drive) en el enlace directo al archivo. */
    static String directImage(String u) {
        java.util.regex.Matcher g = java.util.regex.Pattern.compile("^https://github\\.com/([^/]+)/([^/]+)/(?:blob|raw)/([^?#]+)").matcher(u);
        if (g.find()) return "https://raw.githubusercontent.com/" + g.group(1) + "/" + g.group(2) + "/" + g.group(3);
        java.util.regex.Matcher d = java.util.regex.Pattern.compile("^https://drive\\.google\\.com/file/d/([A-Za-z0-9_-]+)").matcher(u);
        if (d.find()) return "https://drive.google.com/uc?export=view&id=" + d.group(1);
        java.util.regex.Matcher y = java.util.regex.Pattern.compile("^https://(?:www\\.)?giphy\\.com/gifs/(?:[^/?#]*-)?([A-Za-z0-9]+)/?(?:[?#].*)?$").matcher(u);
        if (y.find()) return "https://i.giphy.com/" + y.group(1) + ".gif";
        return u;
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
            a.imagen = directImage(link(o.optString("imagen", "")));
            a.video = link(o.optString("video", ""));
            // un enlace de YouTube puesto como imagen se trata como video
            if (youtube(a.imagen).length() > 0) { if (a.video.length() == 0) a.video = a.imagen; a.imagen = ""; }
            a.estilo = o.optString("estilo", "hoja");
            a.repetir = o.optString("repetir", "una_vez");
            a.fecha = o.optString("fecha", "");
            a.mensaje = txt(o.opt("mensaje"), lang);
            a.etiqueta = txt(o.opt("etiqueta"), lang);
            for (int k = 1; k <= 4; k++) {
                String n = k == 1 ? "" : String.valueOf(k);
                String u = link(o.optString("enlace" + n, ""));
                if (web(u)) a.botones.add(new String[]{txt(o.opt("boton" + n), lang), u});
            }
            a.color2 = o.optString("color2", "");
            a.cabecera = o.optString("cabecera", "");
            a.alineacion = o.optString("alineacion", "");
            a.esquinas = o.optString("esquinas", "");
            a.tituloTam = o.optString("titulo_tam", "");
            a.botonesEstilo = o.optString("botones_estilo", "");
            a.emoji = o.optString("emoji", "").trim();
            a.animacionTipo = o.optString("animacion_tipo", "");
            a.codigo = o.optString("codigo", "").trim();
            a.cuentaAtras = o.optString("cuenta_atras", "");
            a.diseno = o.optString("diseno", "");
            a.fondo = o.optString("fondo", "");
            a.firmaEstilo = o.optString("firma_estilo", "");
            a.firmaPos = o.optString("firma_pos", "");
            a.mensajeTam = o.optString("mensaje_tam", "");
            a.iconoTam = o.optString("icono_tam", "");
            a.tituloColor = o.optString("titulo_color", "");
            a.etiquetaEstilo = o.optString("etiqueta_estilo", "");
            a.mensajeAlinear = o.optString("mensaje_alinear", "");
            a.mensajeCaja = o.optString("mensaje_caja", "");
            a.imagenPos = o.optString("imagen_pos", "");
            a.imagenTam = o.optString("imagen_tam", "");
            a.espaciado = o.optString("espaciado", "");
            a.bordeVentana = o.optString("borde_ventana", "");
            a.bordeImagen = o.optString("borde_imagen", "");
            a.firmaColor = o.optString("firma_color", "");
            a.iconoVer = o.optString("icono_ver", "");
            a.fondoVentana = o.optString("fondo_ventana", "");
            a.botonFlecha = o.optString("boton_flecha", "");
            a.listaCaja = o.optString("lista_caja", "");
            a.velo = o.optString("velo", "");
            a.iconoForma = o.optString("icono_forma", "");
            a.puntosEstilo = o.optString("puntos_estilo", "");
            a.nota = txt(o.opt("nota"), lang);
            a.firma = txt(o.opt("firma"), lang);
            a.confeti = o.optBoolean("confeti", false);
            a.compartir = o.optBoolean("compartir", false);
            a.efecto = o.optString("efecto", a.confeti ? "confeti" : "");
            a.mostrarFecha = o.optBoolean("mostrar_fecha", true);
            a.espera = Math.max(0, Math.min(15, o.optInt("espera", 0)));
            a.omitirTexto = txt(o.opt("omitir_texto"), lang);
            a.omitible = o.optBoolean("omitible", true);
            a.animacion = o.optBoolean("animacion", true);
            a.prioridad = o.optInt("prioridad", 0);
            a.multiple = o.optBoolean("multiple", false);
            a.comentario = o.optBoolean("comentario", false);
            a.pregunta = txt(o.opt("pregunta"), lang);
            a.envio = o.optString("envio", "correo");
            a.envioUrl = link(o.optString("envio_url", ""));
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
                    ArrayList<A> fresh = parse(a, s);   // si el archivo esta mal escrito no se pisa la copia buena
                    p.edit().putString("json", s).putLong("t", System.currentTimeMillis()).apply();
                    cleanImages(a, fresh);
                    ok = true;
                } catch (Throwable e) { Diag.err("anuncios", e); }
                final boolean online = ok;
                a.runOnUiThread(new Runnable() { public void run() { if (!a.isFinishing()) cb.done(cached(a), online); } });
            }
        }, "rl-anun").start();
    }

    /** Borra las imagenes guardadas de anuncios que ya no estan (quitados, pausados, vencidos o cambiados). */
    private static void cleanImages(Context c, ArrayList<A> list) {
        ArrayList<String> urls = new ArrayList<String>();
        for (int i = 0; i < list.size(); i++) {
            A a = list.get(i);
            if (a.imagen.length() > 0) urls.add(a.imagen);
            String yt = youtube(a.video);
            if (yt.length() > 0) urls.add(thumbnail(yt));
            if (tiktok(a.video)) urls.add("tiktok:" + a.video);
        }
        ImgCache.keep(c, urls);
    }

    static boolean tiktok(String u) {
        return u.matches("(?i)^https://(www\\.|m\\.|vm\\.|vt\\.)?tiktok\\.com/.+");
    }

    static String thumbnail(String youtubeId) { return "https://img.youtube.com/vi/" + youtubeId + "/mqdefault.jpg"; }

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
