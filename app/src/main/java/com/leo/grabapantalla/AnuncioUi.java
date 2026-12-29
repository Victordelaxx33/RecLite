/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.SpannedString;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

/** Pantallas de los anuncios: la ventana de un anuncio (con encuesta) y el buzon. Usa el mismo estilo que el resto de la app. */
class AnuncioUi {
    final MainActivity m;
    Dialog dlg, inbox;
    private Bitmap bmp;

    AnuncioUi(MainActivity m) { this.m = m; }

    boolean showing() { return dlg != null || inbox != null; }

    void close() {
        if (dlg != null) { try { dlg.dismiss(); } catch (Throwable e) {} }
        if (inbox != null) { try { inbox.dismiss(); } catch (Throwable e) {} }
    }

    // ---------- helpers ----------

    /** Texto del anuncio tal cual lo escribiste: no pasa por el traductor de la app. */
    private TextView raw(String s, int size, int color, int style) {
        TextView v = m.t("", size, color, style);
        v.setText(new SpannedString(s));
        return v;
    }

    static int hex(String s, int def) {
        return s.matches("#[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(s.substring(1), 16) : def;
    }

    static int radius(Anuncios.A a) {
        return a.esquinas.equals("rectas") ? 4 : a.esquinas.equals("suaves") ? 16 : 32;
    }

    static int btnRadius(Anuncios.A a) {
        return a.esquinas.equals("rectas") ? 4 : a.esquinas.equals("suaves") ? 11 : 20;
    }

    static int on(int c) {
        int lum = (((c >> 16) & 255) * 299 + ((c >> 8) & 255) * 587 + (c & 255) * 114) / 1000;
        return lum > 140 ? 0xFF14121A : 0xFFFFFFFF;
    }

    static String iconOf(Anuncios.A a) {
        if (AnuncioIcon.has(a.icono)) return a.icono;
        if (a.tipo.equals("encuesta")) return "encuesta";
        if (a.tipo.equals("importante")) return "alerta";
        if (a.tipo.equals("cierre")) return "cerrar";
        return "megafono";
    }

    /** Icono del anuncio en su placa de color. icono_forma: "" (cuadro redondeado), "circulo" o "anillo". */
    private FrameLayout plate(Anuncios.A a, int size) {
        int[] c = AnuncioStyle.colors(a);
        boolean ring = a.iconoForma.equals("anillo");
        float r = a.iconoForma.equals("circulo") || ring ? m.dp(size) / 2f : m.dp(size) * 0.34f;
        FrameLayout f = new FrameLayout(m);
        GradientDrawable g;
        if (ring) {
            g = m.shape(AnuncioStyle.tint(Theme.SURF, c[0], 0.20f), size / 2);
            g.setStroke(m.dp(2), c[0]);
        } else g = AnuncioStyle.gradient(c[0], c[1], r);
        f.setBackground(g);
        int color = ring ? AnuncioStyle.ink(c[0]) : on(Theme.mix(c[0], c[1], 0.5f));
        if (a.emoji.length() > 0) {
            TextView e = raw(a.emoji, size * 2 / 5, color, 0);
            e.setGravity(Gravity.CENTER);
            e.setSingleLine(true);
            f.addView(e, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.MATCH));
        } else {
            int s = m.dp(size * 3 / 5);
            f.addView(new AnuncioIcon(m, iconOf(a), color), new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        }
        return f;
    }

    /** La placa con un halo suave alrededor (es un fondo fijo, no se anima). */
    private FrameLayout halo(Anuncios.A a, int size) {
        FrameLayout f = new FrameLayout(m);
        int c = AnuncioStyle.colors(a)[0];
        int outer = size + 14;
        f.setBackground(m.shape(AnuncioStyle.alpha(c, 0x1F), a.iconoForma.length() > 0 ? outer / 2 : outer * 36 / 100));
        f.addView(plate(a, size), new FrameLayout.LayoutParams(m.dp(size), m.dp(size), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(m.dp(outer), m.dp(outer)));
        return f;
    }

    static String typeName(Anuncios.A a) {
        if (a.tipo.equals("encuesta")) return "Encuesta";
        if (a.tipo.equals("importante")) return "Importante";
        if (a.tipo.equals("cierre")) return "Aviso de cierre";
        return "Novedad";
    }

    private TextView wideButton(String text, boolean rawText, int fill, int color, View.OnClickListener l) {
        TextView b = rawText ? raw(text, 15, color, 1) : m.t(text, 15, color, 1);
        b.setGravity(Gravity.CENTER);
        b.setPadding(m.dp(14), m.dp(6), m.dp(14), m.dp(6));
        b.setBackground(m.rip(fill, 20));
        b.setOnClickListener(l);
        m.press(b);
        return b;
    }

    /**
     * Boton principal de los anuncios: burbuja con icono, texto y flecha.
     * estilo: "" (degradado), "plano", "tonal" o "borde". main = el boton destacado.
     */
    private LinearLayout button(Anuncios.A a, int icon, CharSequence label, boolean main, View.OnClickListener l) {
        int[] c = AnuncioStyle.colors(a);
        String style = a.botonesEstilo;
        int r = btnRadius(a);
        int fg;
        GradientDrawable bg;
        if (style.equals("borde")) {
            fg = Theme.TXT;
            bg = m.shape(main ? AnuncioStyle.alpha(c[0], 0x1F) : 0, r);
            bg.setStroke(m.dp(main ? 2 : 1), main ? c[0] : Theme.OUTLINE);
        } else if (style.equals("tonal") || !main) {
            fg = Theme.TXT;
            bg = m.shape(AnuncioStyle.tint(Theme.SURF2, c[0], main ? 0.34f : 0.10f), r);
        } else {
            int c2 = style.equals("plano") ? c[0] : c[1];
            fg = on(Theme.mix(c[0], c2, 0.5f));
            bg = AnuncioStyle.gradient(c[0], c2, m.dp(r));
        }
        LinearLayout row = m.hbox();
        row.setPadding(m.dp(9), m.dp(6), m.dp(14), m.dp(6));
        row.setBackground(m.rip(bg, r, Theme.RIPPLE));
        FrameLayout bubble = new FrameLayout(m);
        boolean solid = main && !style.equals("tonal") && !style.equals("borde");
        bubble.setBackground(m.shape(AnuncioStyle.alpha(solid ? fg : c[0], solid ? 0x2B : 0x40), Math.max(4, r - 6)));
        bubble.addView(new IconView(m, icon, solid ? fg : AnuncioStyle.ink(c[0])),
                new FrameLayout.LayoutParams(m.dp(18), m.dp(18), Gravity.CENTER));
        row.addView(bubble, new LinearLayout.LayoutParams(m.dp(34), m.dp(34)));
        TextView t = raw(label.toString(), 15, fg, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(m.dp(8), 0, m.dp(8), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1));
        IconView go = new IconView(m, IconView.CHEVRON, fg);
        go.setAlpha(0.7f);
        if (!a.botonFlecha.equals("no")) row.addView(go, new LinearLayout.LayoutParams(m.dp(18), m.dp(18)));
        row.setMinimumHeight(m.dp(main ? 54 : 48));
        row.setOnClickListener(l);
        m.press(row);
        return row;
    }

    /** Boton de enlace; si no le pusiste texto, usa uno segun el enlace. */
    private View linkButton(Anuncios.A a, final String[] b, boolean main) {
        String u = b[1].toLowerCase();
        String label = "Abrir enlace";
        int icon = IconView.OPEN;
        if (Anuncios.youtube(b[1]).length() > 0) { label = "Ver video"; icon = IconView.PLAY; }
        else if (u.startsWith("tg:") || u.startsWith("https://t.me/")) { label = "Abrir Telegram"; icon = IconView.TELEGRAM; }
        else if (u.contains("discord.gg/") || u.contains("discord.com/")) { label = "Unirme a Discord"; icon = IconView.DISCORD; }
        else if (u.contains("wa.me/") || u.contains("whatsapp.com/")) label = "Escribir por WhatsApp";
        else if (u.contains("tiktok.com/")) { label = "Ver en TikTok"; icon = IconView.TIKTOK; }
        else if (u.startsWith("mailto:")) { label = "Enviar correo"; icon = IconView.MAIL; }
        else if (u.endsWith(".apk") || u.contains("/releases")) { label = "Descargar"; icon = IconView.DOWNLOAD; }
        return button(a, icon, b[0].length() > 0 ? b[0] : L.tr(label), main, new View.OnClickListener() {
            public void onClick(View v) { m.openLink(b[1]); }
        });
    }

    /** Boton redondo de cerrar. */
    private FrameLayout closeButton(View.OnClickListener l) {
        FrameLayout x = m.circle(IconView.CLOSE, 34, 13, AnuncioStyle.alpha(Theme.TXT, 0x1C), Theme.TXT);
        x.setContentDescription(L.tr("Cerrar"));
        x.setOnClickListener(l);
        m.press(x);
        return x;
    }

    private static long left(String when) {
        try {
            return new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm", java.util.Locale.US).parse(when).getTime() - System.currentTimeMillis();
        } catch (Exception e) { return Long.MIN_VALUE; }
    }

    /** Cuenta atras en cuatro cajas (dias, horas, minutos, segundos), o null si la fecha esta mal. */
    private View countdown(Anuncios.A a) {
        if (left(a.cuentaAtras) == Long.MIN_VALUE) return null;
        int[] c = AnuncioStyle.colors(a);
        if (left(a.cuentaAtras) <= 0) {
            TextView t = m.t("¡Ya llegó el momento!", 17, Theme.TXT, 1);
            t.setGravity(Gravity.CENTER);
            t.setPadding(m.dp(12), m.dp(16), m.dp(12), m.dp(16));
            t.setBackground(m.shape(AnuncioStyle.tint(Theme.SURF2, c[0], 0.24f), btnRadius(a)));
            return t;
        }
        LinearLayout row = m.hbox();
        String[] names = {"DÍAS", "HORAS", "MIN", "SEG"};
        TextView[] num = new TextView[4];
        for (int i = 0; i < 4; i++) {
            LinearLayout box = m.column();
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.setPadding(0, m.dp(10), 0, m.dp(9));
            box.setBackground(m.shape(AnuncioStyle.tint(Theme.SURF2, c[0], 0.18f), btnRadius(a)));
            num[i] = raw("", 24, AnuncioStyle.ink(c[0]), 1);
            num[i].setGravity(Gravity.CENTER);
            box.addView(num[i]);
            TextView n = m.t(names[i], 10, Theme.TXT2, 1);
            n.setGravity(Gravity.CENTER);
            box.addView(n);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            if (i > 0) p.leftMargin = m.dp(8);
            row.addView(box, p);
        }
        setDigits(num, left(a.cuentaAtras));
        tick(row, num, a.cuentaAtras);
        return row;
    }

    private static void setDigits(TextView[] num, long ms) {
        long s = Math.max(0, ms) / 1000;
        long[] v = {s / 86400, s / 3600 % 24, s / 60 % 60, s % 60};
        for (int i = 0; i < 4; i++) num[i].setText(new SpannedString((v[i] < 10 ? "0" : "") + v[i]));
    }

    /** Actualiza la cuenta atras cada segundo mientras la ventana siga a la vista. */
    private void tick(final View row, final TextView[] num, final String when) {
        row.postDelayed(new Runnable() {
            public void run() {
                if (row.getWindowToken() == null) return;
                setDigits(num, left(when));
                tick(row, num, when);
            }
        }, 1000);
    }

    /** Menu de compartir de Android con el titulo, el mensaje y el primer enlace. */
    private void share(Anuncios.A a) {
        String text = a.titulo + (a.mensaje.length() > 0 ? "\n\n" + a.mensaje : "")
                + (a.botones.size() > 0 ? "\n\n" + a.botones.get(0)[1] : "");
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            m.startActivity(Intent.createChooser(i, L.tr("Compartir")));
        } catch (Exception e) { Diag.err("anuncio compartir", e); }
    }

    /** La imagen en grande; se cierra al tocarla. */
    private void zoom(Bitmap bm) {
        final Dialog z = new Dialog(m, android.R.style.Theme_Black_NoTitleBar);
        ImageView v = new ImageView(m);
        v.setImageBitmap(bm);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { z.dismiss(); }
        });
        z.setContentView(v);
        try { z.show(); } catch (Exception e) { Diag.err("anuncio zoom", e); }
    }

    /** Cuenta atras del boton Omitir: hasta que acaba no se puede cerrar la ventana. */
    private void countSkip(final Dialog d, final TextView b, final View x, final String label, final int left) {
        if (dlg != d) return;
        boolean ready = left <= 0;
        b.setText(new SpannedString(ready ? label : label + " (" + left + ")"));
        b.setEnabled(ready);
        b.setAlpha(ready ? 1f : 0.5f);
        x.setVisibility(ready ? View.VISIBLE : View.INVISIBLE);
        d.setCancelable(ready);
        d.setCanceledOnTouchOutside(ready);
        if (!ready) b.postDelayed(new Runnable() { public void run() { countSkip(d, b, x, label, left - 1); } }, 1000);
    }

    /** Dialogo base. estilo: "hoja" (desde abajo), "centro" o "completo". */
    private Dialog window(View content, String estilo, boolean cancel) {
        Dialog d = new Dialog(m);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(cancel);
        d.setCanceledOnTouchOutside(cancel);
        d.setContentView(content);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        return d;
    }

    private void open(Dialog d, View content, String estilo, boolean fx) {
        d.show();
        Window w = d.getWindow();
        int sw = m.getResources().getDisplayMetrics().widthPixels;
        if (estilo.equals("completo")) w.setLayout(MainActivity.MATCH, MainActivity.MATCH);
        else if (estilo.equals("centro")) w.setLayout((int) (sw * 0.92f), MainActivity.WRAP);
        else {
            w.setLayout(MainActivity.MATCH, MainActivity.WRAP);
            w.setGravity(Gravity.BOTTOM);
        }
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (!fx) return;
        content.setAlpha(0f);
        content.setTranslationY(m.dp(estilo.equals("hoja") ? 90 : 20));
        content.animate().alpha(1f).translationY(0f).setStartDelay(0).setDuration(300).setInterpolator(Theme.OUT).start();
    }

    private void open(Dialog d, View content, Anuncios.A a, boolean fx) {
        String k = a.animacionTipo;
        open(d, content, a.estilo, fx && !(k.equals("zoom") || k.equals("rebote") || k.equals("fundido")));
        if (!fx) return;
        if (k.equals("fundido")) {
            content.setAlpha(0f);
            content.animate().alpha(1f).setDuration(450).start();
        } else if (k.equals("zoom")) {
            content.setAlpha(0f);
            content.setScaleX(0.8f);
            content.setScaleY(0.8f);
            content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(Theme.OUT).start();
        } else if (k.equals("rebote")) {
            content.setTranslationY(m.dp(160));
            content.animate().translationY(0f).setDuration(520).setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
        }
    }

    private LinearLayout surface(String estilo, int radius) {
        LinearLayout box = m.column();
        GradientDrawable g = m.cardBg(Theme.SURF, radius);
        if (estilo.equals("completo")) g.setCornerRadius(0);
        else if (estilo.equals("hoja")) {
            float r = m.dp(radius);
            g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        }
        box.setBackground(g);
        if (Build.VERSION.SDK_INT >= 21) box.setClipToOutline(true);
        return box;
    }

    private int imageStroke;   // color del borde de la imagen (0 = sin borde)

    // ---------- ventana de un anuncio ----------

    void show(final Anuncios.A a) {
        if (dlg != null || m.isFinishing()) return;
        // lo que eliges en el anuncio se respeta tambien en telefonos modestos; ahi solo se quitan los adornos extra
        final boolean fx = a.animacion;
        final boolean modest = Cfg.lowEnd(m);
        final boolean full = a.estilo.equals("completo");
        final boolean center = a.alineacion.equals("centro");
        final int[] col = AnuncioStyle.colors(a);
        final int ac = col[0];
        final LinearLayout box = surface(a.estilo, radius(a));
        final int surf = a.fondoVentana.equals("tinte") ? AnuncioStyle.tint(Theme.SURF, ac, 0.10f) : Theme.SURF;
        if (surf != Theme.SURF) ((GradientDrawable) box.getBackground()).setColor(surf);
        imageStroke = a.bordeImagen.equals("si") ? AnuncioStyle.alpha(ac, 0x99) : 0;
        if (a.bordeVentana.equals("si")) {   // borde suave del color del anuncio
            ((GradientDrawable) box.getBackground()).setStroke(m.dp(2), AnuncioStyle.alpha(ac, 0x80));
            box.setPadding(m.dp(2), m.dp(2), m.dp(2), 0);
        }
        final View.OnClickListener dismiss = new View.OnClickListener() {
            public void onClick(View v) { if (dlg != null) dlg.dismiss(); }
        };

        // ----- cabecera -----
        final LinearLayout page = m.column();
        LinearLayout head = m.column();
        final AnuncioStyle.Header art = a.cabecera.equals("sin") ? null
                : new AnuncioStyle.Header(a.diseno, a.fondo, surf, col[0], col[1], a.cabecera.equals("solido"),
                        m.getResources().getDisplayMetrics().density);
        final boolean whole = a.fondo.equals("completo");   // el color baja por todo el contenido
        head.setPadding(m.dp(20), m.dp(10), m.dp(20), m.dp(18));
        if (art != null && !whole) head.setBackground(art);
        final float air = a.espaciado.equals("compacto") ? 0.6f : a.espaciado.equals("amplio") ? 1.5f : 1f;
        if (a.estilo.equals("hoja")) {   // asa de la hoja
            View grip = new View(m);
            grip.setBackground(m.shape(AnuncioStyle.alpha(Theme.TXT, 0x40), 3));
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(m.dp(38), m.dp(5));
            hp.gravity = Gravity.CENTER_HORIZONTAL;
            head.addView(grip, hp);
        }

        LinearLayout tags = m.column();
        String kind = a.etiqueta.length() > 0 ? a.etiqueta : L.tr(typeName(a));
        TextView tag = raw(kind.toUpperCase(L.locale()), 11, AnuncioStyle.ink(ac), 1);
        tag.setLetterSpacing(0.09f);
        tag.setPadding(m.dp(11), m.dp(5), m.dp(11), m.dp(5));
        if (a.etiquetaEstilo.equals("solida")) {
            tag.setTextColor(on(ac));
            tag.setBackground(m.shape(ac, 12));
        } else if (a.etiquetaEstilo.equals("borde")) {
            GradientDrawable tg = m.shape(0, 12);
            tg.setStroke(m.dp(1), ac);
            tag.setBackground(tg);
        } else if (a.etiquetaEstilo.equals("texto")) tag.setPadding(0, m.dp(2), 0, m.dp(2));
        else {   // relleno suave; el borde del mismo color se quita con "sinborde"
            GradientDrawable tg = m.shape(AnuncioStyle.tint(Theme.SURF, ac, 0.24f), 12);
            if (!a.etiquetaEstilo.equals("sinborde")) tg.setStroke(m.dp(1), AnuncioStyle.alpha(ac, 0x99));
            tag.setBackground(tg);
        }
        tags.addView(tag, new LinearLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP));
        if (a.mostrarFecha && a.fecha.length() > 0) tags.addView(raw(a.fecha, 12, Theme.TXT2, 0), m.lp(MainActivity.WRAP, MainActivity.WRAP, 5));

        final FrameLayout x = closeButton(dismiss);
        if (!a.omitible) x.setVisibility(View.GONE);

        final int icon = a.iconoTam.equals("grande") ? 72 : a.iconoTam.equals("chico") ? 44 : 56;
        if (center) {
            FrameLayout top = new FrameLayout(m);
            FrameLayout h = halo(a, icon + 6);
            if (!a.iconoVer.equals("no"))
                top.addView(h, new FrameLayout.LayoutParams(m.dp(icon + 20), m.dp(icon + 20), Gravity.CENTER_HORIZONTAL));
            top.addView(x, new FrameLayout.LayoutParams(m.dp(34), m.dp(34), Gravity.END | Gravity.TOP));
            head.addView(top, m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));
            tags.setGravity(Gravity.CENTER_HORIZONTAL);
            head.addView(tags, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        } else {
            LinearLayout top = m.hbox();
            if (!a.iconoVer.equals("no")) top.addView(halo(a, icon));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            gp.leftMargin = m.dp(a.iconoVer.equals("no") ? 0 : 12);
            top.addView(tags, gp);
            LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(m.dp(34), m.dp(34));
            xp.gravity = Gravity.TOP;
            top.addView(x, xp);
            head.addView(top, m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));
        }
        TextView title = raw(a.titulo, a.tituloTam.equals("enorme") ? 30 : a.tituloTam.equals("grande") ? 26 : 23,
                a.tituloColor.equals("color") ? AnuncioStyle.ink(ac) : Theme.TXT, 1);
        title.setTypeface(Fonts.bold);
        title.setLineSpacing(0, 1.02f);
        // reparte el titulo en lineas parejas para que no quede un emoji o una palabra sola abajo
        if (Build.VERSION.SDK_INT >= 23) title.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
        if (center) title.setGravity(Gravity.CENTER_HORIZONTAL);
        head.addView(title, m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(14 * air)));
        page.addView(head, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        // ----- contenido (se desliza si es largo); los botones quedan siempre a la vista -----
        final LinearLayout body = m.column();
        body.setPadding(m.dp(20), m.dp(2), m.dp(20), m.dp(6));
        final boolean hasImage = a.imagen.toLowerCase().startsWith("https://");
        final int imageMax = a.imagenTam.equals("grande") ? 250 : a.imagenTam.equals("chica") ? 165 : 195;
        final boolean imageBelow = a.imagenPos.equals("abajo");
        if (hasImage && !imageBelow) {
            View pic = imageBox(a.imagen);
            pic.setTag(imageMax);
            body.addView(pic, m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(12 * air)));
        }
        final String yt = Anuncios.youtube(a.video);
        if (a.video.toLowerCase().startsWith("https://")) {
            View.OnClickListener watch = new View.OnClickListener() {
                public void onClick(View v) { m.openLink(a.video); }
            };
            if ((yt.length() > 0 || Anuncios.tiktok(a.video)) && a.imagen.length() == 0) {
                FrameLayout cover = new FrameLayout(m);
                View shot = imageBox(yt.length() > 0 ? Anuncios.thumbnail(yt) : "tiktok:" + a.video);
                shot.setTag(imageMax);
                cover.addView(shot, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
                cover.addView(m.circle(IconView.PLAY, 58, 28, AnuncioStyle.alpha(ac, 0xF0), on(ac)), new FrameLayout.LayoutParams(m.dp(58), m.dp(58), Gravity.CENTER));
                cover.setMinimumHeight(m.dp(72));
                cover.setOnClickListener(watch);
                m.press(cover);
                body.addView(cover, m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));
            } else {
                body.addView(button(a, IconView.PLAY, L.tr("Ver video"), false, watch), m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));
            }
        }
        if (a.mensaje.length() > 0) {
            TextView msg = raw(a.mensaje, a.mensajeTam.equals("grande") ? 17 : a.mensajeTam.equals("pequeno") ? 14 : 15,
                    Theme.mix(Theme.TXT, Theme.TXT2, 0.35f), 0);
            msg.setLineSpacing(0, 1.32f);
            boolean middle = a.mensajeAlinear.equals("centro") || (center && !a.mensajeAlinear.equals("izquierda"));
            if (middle) msg.setGravity(Gravity.CENTER_HORIZONTAL);
            if (a.mensajeCaja.equals("si")) {
                msg.setPadding(m.dp(14), m.dp(12), m.dp(14), m.dp(12));
                msg.setBackground(m.cardBg(Theme.SURF2, 20));
            }
            body.addView(msg, m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(12 * air)));
        }
        if (hasImage && imageBelow) {
            View pic = imageBox(a.imagen);
            pic.setTag(imageMax);
            body.addView(pic, m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(12 * air)));
        }
        if (a.puntos.size() > 0) body.addView(points(a), m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(14 * air)));
        if (a.nota.length() > 0) {
            LinearLayout note = m.hbox();
            note.setPadding(m.dp(14), m.dp(12), m.dp(14), m.dp(12));
            GradientDrawable ng = m.shape(AnuncioStyle.tint(Theme.SURF, col[1], 0.16f), 16);
            ng.setStroke(m.dp(1), AnuncioStyle.alpha(col[1], 0x80));
            note.setBackground(ng);
            note.addView(new AnuncioIcon(m, "bombilla", AnuncioStyle.ink(col[1])), new LinearLayout.LayoutParams(m.dp(24), m.dp(24)));
            TextView nt = raw(a.nota, 14, Theme.TXT, 0);
            nt.setLineSpacing(0, 1.15f);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            np.leftMargin = m.dp(10);
            note.addView(nt, np);
            body.addView(note, m.lp(MainActivity.MATCH, MainActivity.WRAP, Math.round(14 * air)));
        }

        if (a.cuentaAtras.length() > 0) {
            View cd = countdown(a);
            if (cd != null) body.addView(cd, m.lp(MainActivity.MATCH, MainActivity.WRAP, 14));
        }
        if (a.codigo.length() > 0) body.addView(coupon(a), m.lp(MainActivity.MATCH, MainActivity.WRAP, 14));

        final boolean poll = a.opciones.size() > 0 || a.comentario;
        final boolean[] pick = new boolean[a.opciones.size()];
        final EditText[] note = new EditText[1];
        final boolean done = poll && Anuncios.voted(m, a);
        if (poll && done) {
            LinearLayout ok = m.hbox();
            ok.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(14));
            ok.setBackground(m.shape(AnuncioStyle.tint(Theme.SURF, ac, 0.20f), 18));
            ok.addView(m.circle(IconView.CHECK, 30, 16, ac, on(ac)));
            LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            op.leftMargin = m.dp(12);
            ok.addView(m.t("Ya respondiste esta encuesta. ¡Gracias!", 14, Theme.TXT, 1), op);
            body.addView(ok, m.lp(MainActivity.MATCH, MainActivity.WRAP, 16));
        } else if (poll) {
            if (a.pregunta.length() > 0) body.addView(raw(a.pregunta, 17, Theme.TXT, 1), m.lp(MainActivity.MATCH, MainActivity.WRAP, 18));
            if (a.multiple) body.addView(m.t("Puedes elegir varias", 12, Theme.TXT2, 0), m.lp(MainActivity.WRAP, MainActivity.WRAP, 2));
            final GradientDrawable[] bg = new GradientDrawable[pick.length];
            final GradientDrawable[] dot = new GradientDrawable[pick.length];
            final IconView[] ck = new IconView[pick.length];
            for (int i = 0; i < pick.length; i++) {
                final int k = i;
                LinearLayout r = m.hbox();
                r.setPadding(m.dp(12), m.dp(12), m.dp(14), m.dp(12));
                bg[i] = m.shape(Theme.SURF2, 18);
                bg[i].setStroke(m.dp(2), Theme.SURF2);
                r.setBackground(m.rip(bg[i], 18, Theme.RIPPLE));
                FrameLayout mark = new FrameLayout(m);
                dot[i] = m.shape(0, a.multiple ? 7 : 12);
                dot[i].setStroke(m.dp(2), Theme.TXT2);
                mark.setBackground(dot[i]);
                ck[i] = new IconView(m, IconView.CHECK, on(ac));
                ck[i].setVisibility(View.INVISIBLE);
                mark.addView(ck[i], new FrameLayout.LayoutParams(m.dp(15), m.dp(15), Gravity.CENTER));
                r.addView(mark, new LinearLayout.LayoutParams(m.dp(24), m.dp(24)));
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
                tp.leftMargin = m.dp(12);
                r.addView(raw(a.opciones.get(i), 15, Theme.TXT, 0), tp);
                r.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean now = !pick[k];
                        for (int j = 0; j < pick.length; j++) {
                            if (j == k) pick[j] = now; else if (!a.multiple) pick[j] = false;
                            bg[j].setColor(pick[j] ? AnuncioStyle.tint(Theme.SURF2, ac, 0.20f) : Theme.SURF2);
                            bg[j].setStroke(m.dp(2), pick[j] ? ac : Theme.SURF2);
                            dot[j].setColor(pick[j] ? ac : 0);
                            dot[j].setStroke(m.dp(2), pick[j] ? ac : Theme.TXT2);
                            ck[j].setVisibility(pick[j] ? View.VISIBLE : View.INVISIBLE);
                        }
                    }
                });
                body.addView(r, m.lp(MainActivity.MATCH, MainActivity.WRAP, 8));
            }
            if (a.comentario) {
                EditText e = new EditText(m);
                e.setHint(L.tr("Escribe aquí qué te gustaría ver"));
                e.setTextSize(15);
                e.setTypeface(Fonts.reg);
                e.setTextColor(Theme.TXT);
                e.setHintTextColor(Theme.TXT2);
                e.setMinLines(2);
                e.setMaxLines(4);
                e.setGravity(Gravity.TOP);
                e.setPadding(m.dp(16), m.dp(12), m.dp(16), m.dp(12));
                GradientDrawable eg = m.shape(Theme.SURF2, 18);
                eg.setStroke(m.dp(1), Theme.OUTLINE);
                e.setBackground(eg);
                note[0] = e;
                body.addView(e, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
            }
        }
        if (a.firma.length() > 0) body.addView(signature(a), signParams(a));
        page.addView(body, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        // con muchos botones se deja menos alto al contenido para que todo quepa en pantallas pequeñas
        final float maxH = a.botones.size() > 2 ? 0.46f : 0.57f;
        ScrollView sv = new ScrollView(m) {
            @Override protected void onMeasure(int w, int h) {
                if (!full) h = View.MeasureSpec.makeMeasureSpec((int) (getResources().getDisplayMetrics().heightPixels * maxH), View.MeasureSpec.AT_MOST);
                super.onMeasure(w, h);
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        if (art != null && whole) sv.setBackground(art);
        sv.addView(page, new ViewGroup.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MainActivity.MATCH, full ? 0 : MainActivity.WRAP, full ? 1 : 0));

        // ----- botones -----
        LinearLayout foot = m.column();
        foot.setPadding(m.dp(20), m.dp(10), m.dp(20), m.dp(16));
        if (poll && !done) {
            foot.addView(button(a, IconView.MAIL, L.tr("Enviar respuesta"), true, new View.OnClickListener() {
                public void onClick(View v) {
                    if (send(a, pick, note[0] == null ? "" : note[0].getText().toString().trim())) dlg.dismiss();
                }
            }), new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        }
        boolean main = !(poll && !done);
        for (int i = 0; i < a.botones.size(); i++) {
            boolean first = main && i == 0;
            foot.addView(linkButton(a, a.botones.get(i), first), m.lp(MainActivity.MATCH, MainActivity.WRAP, first ? 0 : 8));
        }
        TextView skip = null;
        final String skipLabel = a.omitirTexto.length() > 0 ? a.omitirTexto : L.tr("Omitir");
        LinearLayout last = m.hbox();
        if (a.compartir) {
            TextView sh = wideButton("Compartir", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
                public void onClick(View v) { share(a); }
            });
            last.addView(sh, new LinearLayout.LayoutParams(0, m.dp(44), 1));
        }
        if (a.omitible) {
            skip = wideButton(skipLabel, true, 0, Theme.TXT2, dismiss);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, m.dp(44), 1);
            if (a.compartir) sp.leftMargin = m.dp(8);
            last.addView(skip, sp);
        }
        if (last.getChildCount() > 0) foot.addView(last, m.lp(MainActivity.MATCH, MainActivity.WRAP, 6));
        box.addView(foot, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        View root = box;
        if (fx && a.efecto.length() > 0) {
            EffectLayout f = new EffectLayout(m, a.efecto, ac, col[1], modest);
            f.addView(box, new FrameLayout.LayoutParams(MainActivity.MATCH, full ? MainActivity.MATCH : MainActivity.WRAP));
            root = f;
        }
        dlg = window(root, a.estilo, a.omitible);
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) {
                dlg = null;
                if (bmp != null) { bmp = null; }   // se libera la imagen al cerrar
                m.anunDot();
            }
        });
        Anuncios.markSeen(m, a);
        open(dlg, root, a, fx);
        if (a.velo.length() > 0) dlg.getWindow().setDimAmount(a.velo.equals("fuerte") ? 0.85f : 0.3f);
        if (skip != null && a.espera > 0) countSkip(dlg, skip, x, skipLabel, a.espera);
    }

    /** Firma: pildora pequena con el nombre, o solo el texto (firma_estilo "texto"). */
    private View signature(Anuncios.A a) {
        boolean plain = a.firmaEstilo.equals("texto");
        TextView name = raw(a.firma, plain ? 13 : 12, plain ? AnuncioStyle.ink(AnuncioStyle.colors(a)[0]) : Theme.TXT2, 1);
        if (!plain) {
            name.setPadding(m.dp(12), m.dp(4), m.dp(12), m.dp(5));
            GradientDrawable pill = m.cardBg(Theme.SURF2, 16);
            if (a.firmaColor.equals("color")) {
                int c = AnuncioStyle.colors(a)[0];
                name.setTextColor(AnuncioStyle.ink(c));
                pill.setStroke(m.dp(1), AnuncioStyle.alpha(c, 0x80));
            }
            name.setBackground(pill);
        }
        return name;
    }

    private LinearLayout.LayoutParams signParams(Anuncios.A a) {
        LinearLayout.LayoutParams p = m.lp(MainActivity.WRAP, MainActivity.WRAP, 16);
        p.gravity = a.firmaPos.equals("izquierda") ? Gravity.START : a.firmaPos.equals("derecha") ? Gravity.END : Gravity.CENTER_HORIZONTAL;
        return p;
    }

    /** La lista de puntos dentro de una tarjeta. puntos_estilo: "" (check), "numeros" o "estrellas". */
    private View points(Anuncios.A a) {
        int[] c = AnuncioStyle.colors(a);
        LinearLayout card = m.column();
        if (!a.listaCaja.equals("no")) {
            card.setPadding(m.dp(14), m.dp(4), m.dp(14), m.dp(4));
            card.setBackground(m.cardBg(Theme.SURF2, 20));
        }
        for (int i = 0; i < a.puntos.size(); i++) {
            if (i > 0) {
                View line = new View(m);
                line.setBackgroundColor(AnuncioStyle.alpha(Theme.TXT, 0x14));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MainActivity.MATCH, Math.max(1, m.dp(1)));
                lp.leftMargin = m.dp(38);
                card.addView(line, lp);
            }
            LinearLayout r = m.hbox();
            r.setPadding(0, m.dp(10), 0, m.dp(10));
            FrameLayout mark = new FrameLayout(m);
            mark.setBackground(m.shape(AnuncioStyle.tint(Theme.SURF2, c[0], 0.38f), 9));
            if (a.puntosEstilo.equals("numeros")) {
                TextView n = raw(String.valueOf(i + 1), 12, Theme.TXT, 1);
                n.setGravity(Gravity.CENTER);
                mark.addView(n, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.MATCH));
            } else {
                int icon = a.puntosEstilo.equals("estrellas") ? IconView.STAR : IconView.CHECK;
                mark.addView(new IconView(m, icon, Theme.TXT), new FrameLayout.LayoutParams(m.dp(14), m.dp(14), Gravity.CENTER));
            }
            r.addView(mark, new LinearLayout.LayoutParams(m.dp(26), m.dp(26)));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            pp.leftMargin = m.dp(12);
            r.addView(raw(a.puntos.get(i), 15, Theme.TXT, 0), pp);
            card.addView(r);
        }
        return card;
    }

    /** Cupon con borde punteado: el codigo y su boton de copiar. */
    private View coupon(final Anuncios.A a) {
        int[] c = AnuncioStyle.colors(a);
        LinearLayout r = m.hbox();
        r.setPadding(m.dp(16), m.dp(12), m.dp(10), m.dp(12));
        GradientDrawable g = m.shape(AnuncioStyle.tint(Theme.SURF, c[0], 0.14f), btnRadius(a));
        g.setStroke(m.dp(2), c[0], m.dp(7), m.dp(5));
        r.setBackground(m.rip(g, btnRadius(a), Theme.RIPPLE));
        LinearLayout tx = m.column();
        TextView k = m.t("TU CÓDIGO", 10, Theme.TXT2, 1);
        k.setLetterSpacing(0.12f);
        tx.addView(k);
        TextView code = raw(a.codigo, 22, Theme.TXT, 1);
        code.setLetterSpacing(0.10f);
        tx.addView(code);
        r.addView(tx, new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1));
        r.addView(m.circle(IconView.COPY, 44, 21, c[0], on(c[0])));
        r.setContentDescription(L.tr("Copiar código"));
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ((android.content.ClipboardManager) m.getSystemService(android.content.Context.CLIPBOARD_SERVICE))
                        .setPrimaryClip(android.content.ClipData.newPlainText("RecLite", a.codigo));
                m.toast("Código copiado");
            }
        });
        m.press(r);
        return r;
    }

    /** Imagen con su aviso: "Cargando" y, si falla, un cuadro de error que al tocarlo reintenta. */
    private View imageBox(final String url) {
        final FrameLayout box = new FrameLayout(m);
        final TextView state = m.t("Cargando imagen…", 13, Theme.TXT2, 0);
        state.setGravity(Gravity.CENTER);
        state.setPadding(m.dp(14), m.dp(22), m.dp(14), m.dp(22));
        state.setBackground(m.shape(Theme.SURF2, 18));
        box.addView(state, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        state.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                state.setText(L.tr("Cargando imagen…"));
                state.setClickable(false);
                image(url, box, state);
            }
        });
        state.setClickable(false);
        image(url, box, state);
        return box;
    }

    private ImageView picture() {
        ImageView iv = new ImageView(m);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    /** Pone la imagen o el GIF centrado, con las esquinas redondeadas y sin nada detras. */
    private void showMedia(FrameLayout box, View media, int width, int height) {
        int max = box.getTag() instanceof Integer ? (Integer) box.getTag() : 195;
        float part = max >= 250 ? 1f : max <= 165 ? 0.66f : 0.84f;   // ancho segun el tamano elegido
        MediaBox frame = new MediaBox(m, width, height, m.dp(max), part);
        frame.setBackground(m.shape(0, 18));
        if (imageStroke != 0) {
            GradientDrawable line = m.shape(0, 18);
            line.setStroke(m.dp(2), imageStroke);
            frame.setForeground(line);
        }
        if (Build.VERSION.SDK_INT >= 21) frame.setClipToOutline(true);
        frame.addView(media, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.MATCH));
        box.addView(frame, new FrameLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP, Gravity.CENTER_HORIZONTAL));
    }

    private void imageError(TextView state) {
        state.setText(L.tr("Error: no se pudo cargar la imagen. Toca para reintentar."));
        state.setClickable(true);
    }

    /** Descarga la imagen reducida (max ~720 px de ancho, 16 bits) para gastar poca RAM. */
    private void image(final String url, final FrameLayout box, final TextView state) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    // si ya esta guardada en el telefono no se vuelve a descargar
                    byte[] data = ImgCache.get(m, url);
                    final boolean saved = data != null;
                    if (!saved) {
                        String from = url;
                        if (url.startsWith("tiktok:")) {   // TikTok dice cual es la portada del video
                            from = new org.json.JSONObject(Updater.get("https://www.tiktok.com/oembed?url="
                                    + java.net.URLEncoder.encode(url.substring(7), "UTF-8"))).getString("thumbnail_url");
                            if (!from.startsWith("https://")) throw new Exception("https");
                        }
                        HttpURLConnection c = (HttpURLConnection) new URL(from).openConnection();
                        c.setConnectTimeout(8000);
                        c.setReadTimeout(8000);
                        c.setRequestProperty("User-Agent", "RecLite");
                        if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
                        InputStream in = c.getInputStream();
                        ByteArrayOutputStream o = new ByteArrayOutputStream();
                        byte[] b = new byte[4096];
                        int n;
                        while ((n = in.read(b)) > 0) {
                            o.write(b, 0, n);
                            if (o.size() > 6 * 1024 * 1024) throw new Exception("imagen muy grande");
                        }
                        in.close();
                        c.disconnect();
                        data = o.toByteArray();
                    }
                    if (data.length > 3 && data[0] == 'G' && data[1] == 'I' && data[2] == 'F') {
                        final android.graphics.Movie gif = android.graphics.Movie.decodeByteArray(data, 0, data.length);
                        if (gif != null && gif.width() > 0 && gif.height() > 0 && (long) gif.width() * gif.height() <= 1280L * 1280L) {
                            if (!saved) ImgCache.put(m, url, data);
                            m.runOnUiThread(new Runnable() {
                                public void run() {
                                    if (dlg == null) return;
                                    state.setVisibility(View.GONE);
                                    showMedia(box, new GifView(m, gif), gif.width(), gif.height());
                                }
                            });
                            return;
                        }
                    }
                    // stickers WebP animados (Android 9 o mas; en versiones anteriores se ve el primer cuadro)
                    if (Build.VERSION.SDK_INT >= 28 && data.length > 12 && data[0] == 'R' && data[8] == 'W') {
                        final android.graphics.drawable.Drawable d = android.graphics.ImageDecoder.decodeDrawable(
                                android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(data)),
                                new android.graphics.ImageDecoder.OnHeaderDecodedListener() {
                                    public void onHeaderDecoded(android.graphics.ImageDecoder dec, android.graphics.ImageDecoder.ImageInfo info,
                                                                android.graphics.ImageDecoder.Source src) {
                                        int s = 1, w = info.getSize().getWidth(), h = info.getSize().getHeight();
                                        while (w / s > 720 || h / s > 1280) s *= 2;
                                        dec.setTargetSampleSize(s);
                                    }
                                });
                        if (d instanceof android.graphics.drawable.AnimatedImageDrawable) {
                            if (!saved) ImgCache.put(m, url, data);
                            m.runOnUiThread(new Runnable() {
                                public void run() {
                                    if (dlg == null) return;
                                    state.setVisibility(View.GONE);
                                    ImageView iv = picture();
                                    iv.setImageDrawable(d);
                                    showMedia(box, iv, d.getIntrinsicWidth(), d.getIntrinsicHeight());
                                    ((android.graphics.drawable.AnimatedImageDrawable) d).start();
                                }
                            });
                            return;
                        }
                    }
                    BitmapFactory.Options op = new BitmapFactory.Options();
                    op.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, op);
                    int s = 1;
                    while (op.outWidth / s > 720 || op.outHeight / s > 1280) s *= 2;
                    op.inJustDecodeBounds = false;
                    op.inSampleSize = s;
                    op.inPreferredConfig = Bitmap.Config.RGB_565;
                    final Bitmap bm = BitmapFactory.decodeByteArray(data, 0, data.length, op);
                    // solo se guarda lo que de verdad es una imagen; una copia danada se borra para bajarla de nuevo
                    if (bm == null) ImgCache.remove(m, url);
                    else if (!saved) ImgCache.put(m, url, data);
                    m.runOnUiThread(new Runnable() {
                        public void run() {
                            if (dlg == null) return;
                            if (bm == null) { imageError(state); return; }   // el enlace no es una imagen
                            bmp = bm;
                            state.setVisibility(View.GONE);
                            ImageView iv = picture();
                            if (!url.startsWith("https://img.youtube.com/") && !url.startsWith("tiktok:")) iv.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) { zoom(bm); }
                            });
                            iv.setImageBitmap(bm);
                            showMedia(box, iv, bm.getWidth(), bm.getHeight());
                        }
                    });
                } catch (Throwable e) {
                    Diag.err("anuncio img", e);
                    m.runOnUiThread(new Runnable() { public void run() { imageError(state); } });
                }
            }
        }, "rl-anun-img").start();
    }

    /** Envia el voto: por correo (lo manda el usuario) o abriendo tu enlace (formulario de Google, GitHub...). */
    private boolean send(Anuncios.A a, boolean[] pick, String note) {
        StringBuilder v = new StringBuilder();
        for (int i = 0; i < pick.length; i++) if (pick[i]) v.append(v.length() > 0 ? ", " : "").append(a.claves.get(i));
        if (v.length() == 0 && note.length() == 0) { m.toast("Elige una opción o escribe tu idea"); return false; }
        try {
            Intent i;
            if (a.envio.equals("enlace") && Anuncios.web(a.envioUrl)) {
                String u = a.envioUrl.replace("{voto}", Uri.encode(v.toString())).replace("{texto}", Uri.encode(note)).replace("{id}", Uri.encode(a.id));
                i = new Intent(Intent.ACTION_VIEW, Uri.parse(u));
            } else {
                String sub = "RecLite encuesta: " + a.id;
                String bodyTxt = "Voto: " + v + "\nComentario: " + note + "\nVersión: " + Updater.current(m);
                i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Report.MAIL + "?subject=" + Uri.encode(sub) + "&body=" + Uri.encode(bodyTxt)));
            }
            m.leftForLink = true;
            m.startActivity(i);
            Anuncios.markVoted(m, a);
            m.toast("Confirma el envío para que llegue tu respuesta");
            return true;
        } catch (Throwable e) {
            m.toast("No se pudo abrir la app para enviar");
            return false;
        }
    }

    // ---------- buzon ----------

    /** 0 todos, 1 sin leer, 2 novedades, 3 importantes (y cierre), 4 encuestas. */
    private int filter;
    private static final String[] FILTERS = {"Todos", "Sin leer", "Novedades", "Importante", "Encuesta"};

    private boolean matches(Anuncios.A a) {
        if (filter == 1) return !Anuncios.seen(m, a);
        if (filter == 2) return a.tipo.equals("novedad");
        if (filter == 3) return a.tipo.equals("importante") || a.tipo.equals("cierre");
        if (filter == 4) return a.tipo.equals("encuesta");
        return true;
    }

    void inbox() {
        if (inbox != null) return;
        final boolean fx = !Cfg.lowEnd(m);
        filter = 0;
        final LinearLayout box = surface("hoja", 32);
        box.setPadding(m.dp(16), m.dp(10), m.dp(16), m.dp(16));
        View grip = new View(m);
        grip.setBackground(m.shape(AnuncioStyle.alpha(Theme.TXT, 0x40), 3));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(m.dp(38), m.dp(5));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(grip, hp);

        LinearLayout top = m.hbox();
        FrameLayout logo = new FrameLayout(m);
        logo.setBackground(AnuncioStyle.gradient(Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), m.dp(17)));
        logo.addView(new AnuncioIcon(m, "megafono", Theme.ON_PRI_C), new FrameLayout.LayoutParams(m.dp(28), m.dp(28), Gravity.CENTER));
        top.addView(logo, new LinearLayout.LayoutParams(m.dp(50), m.dp(50)));
        LinearLayout tt = m.column();
        TextView h = m.t("Anuncios", 25, Theme.TXT, 1);
        tt.addView(h);
        final TextView sub = m.t("Buscando anuncios…", 12, Theme.TXT2, 0);
        tt.addView(sub);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
        tp.leftMargin = m.dp(12);
        top.addView(tt, tp);
        top.addView(closeButton(new View.OnClickListener() {
            public void onClick(View v) { if (inbox != null) inbox.dismiss(); }
        }));
        box.addView(top, m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));

        final LinearLayout list = m.column();
        final LinearLayout chips = m.hbox();
        final ArrayList<Anuncios.A>[] data = newHolder();
        data[0] = Anuncios.cached(m);
        final TextView[] chip = new TextView[FILTERS.length];
        for (int i = 0; i < FILTERS.length; i++) {
            final int k = i;
            chip[i] = m.t(FILTERS[i], 13, Theme.TXT, 1);
            chip[i].setPadding(m.dp(15), m.dp(8), m.dp(15), m.dp(8));
            chip[i].setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    filter = k;
                    paint(chip);
                    fill(list, data[0]);
                }
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP);
            if (i > 0) cp.leftMargin = m.dp(8);
            chips.addView(chip[i], cp);
        }
        paint(chip);
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(m);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        hs.addView(chips);
        box.addView(hs, m.lp(MainActivity.MATCH, MainActivity.WRAP, 14));

        ScrollView sv = new ScrollView(m) {
            @Override protected void onMeasure(int w, int h) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec((int) (getResources().getDisplayMetrics().heightPixels * 0.55f), View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        box.addView(sv, m.lp(MainActivity.MATCH, MainActivity.WRAP, 6));
        box.addView(wideButton("Marcar todo como leído", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
            public void onClick(View v) {
                Anuncios.markAllSeen(m, data[0]);
                fill(list, data[0]);
                m.anunDot();
            }
        }), m.lp(MainActivity.MATCH, m.dp(48), 12));

        inbox = window(box, "hoja", true);
        inbox.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { inbox = null; m.anunDot(); }
        });
        fill(list, data[0]);
        open(inbox, box, "hoja", fx);
        Anuncios.load(m, true, new Anuncios.Cb() {
            public void done(ArrayList<Anuncios.A> l, boolean online) {
                if (inbox == null) return;
                sub.setText(online ? "Avisos del creador de RecLite" : "Sin conexión: se muestran los guardados");
                data[0] = l;
                fill(list, l);
                m.anunDot();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Anuncios.A>[] newHolder() { return new ArrayList[1]; }

    private void paint(TextView[] chip) {
        for (int i = 0; i < chip.length; i++) {
            boolean on = i == filter;
            chip[i].setTextColor(on ? Theme.ON_PRI : Theme.TXT2);
            chip[i].setBackground(m.rip(on ? Theme.PRI : Theme.SURF2, 18));
        }
    }

    private void fill(final LinearLayout list, final ArrayList<Anuncios.A> l) {
        list.removeAllViews();
        int shown = 0;
        for (int i = 0; i < l.size(); i++) {
            final Anuncios.A a = l.get(i);
            if (!matches(a)) continue;
            shown++;
            int ac = AnuncioStyle.colors(a)[0];
            boolean seen = Anuncios.seen(m, a);
            final LinearLayout r = m.hbox();
            r.setPadding(m.dp(12), m.dp(12), m.dp(12), m.dp(12));
            final GradientDrawable bg = m.cardBg(seen ? Theme.SURF2 : AnuncioStyle.tint(Theme.SURF2, ac, 0.12f), 22);
            if (!seen) bg.setStroke(m.dp(1), AnuncioStyle.alpha(ac, 0xB0));
            r.setBackground(m.rip(bg, 22, Theme.RIPPLE));
            r.addView(plate(a, 48), new LinearLayout.LayoutParams(m.dp(48), m.dp(48)));
            LinearLayout tx = m.column();
            LinearLayout meta = m.hbox();
            String kind = a.etiqueta.length() > 0 ? a.etiqueta : L.tr(typeName(a));
            TextView kt = raw(kind.toUpperCase(L.locale()), 10, AnuncioStyle.ink(ac), 1);
            kt.setLetterSpacing(0.08f);
            meta.addView(kt);
            if (a.fecha.length() > 0) meta.addView(raw("  ·  " + a.fecha, 11, Theme.TXT2, 0));
            tx.addView(meta);
            tx.addView(raw(a.titulo, 16, Theme.TXT, 1));
            if (a.mensaje.length() > 0) {
                TextView pre = raw(a.mensaje.replace('\n', ' '), 13, Theme.TXT2, 0);
                pre.setMaxLines(2);
                pre.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tx.addView(pre);
            }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            p.leftMargin = m.dp(12);
            p.rightMargin = m.dp(6);
            r.addView(tx, p);
            final View dot = new View(m);
            dot.setBackground(m.shape(ac, 5));
            dot.setVisibility(seen ? View.INVISIBLE : View.VISIBLE);
            r.addView(dot, new LinearLayout.LayoutParams(m.dp(9), m.dp(9)));
            r.addView(new IconView(m, IconView.CHEVRON, Theme.TXT2), new LinearLayout.LayoutParams(m.dp(16), m.dp(16)));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    dot.setVisibility(View.INVISIBLE);
                    bg.setColor(Theme.SURF2);
                    bg.setStroke(Theme.AMO ? m.dp(1) : 0, Theme.OUTLINE);
                    show(a);
                }
            });
            m.press(r);
            list.addView(r, m.lp(MainActivity.MATCH, MainActivity.WRAP, 8));
        }
        if (shown == 0) {
            LinearLayout empty = m.column();
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(0, m.dp(30), 0, m.dp(30));
            empty.addView(new AnuncioIcon(m, "campana", Theme.TXT2), new LinearLayout.LayoutParams(m.dp(48), m.dp(48)));
            TextView e = m.t(l.isEmpty() ? "Por ahora no hay anuncios." : "Nada en este filtro.", 14, Theme.TXT2, 0);
            e.setGravity(Gravity.CENTER);
            empty.addView(e, m.lp(MainActivity.MATCH, MainActivity.WRAP, 8));
            list.addView(empty, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        }
    }
}
