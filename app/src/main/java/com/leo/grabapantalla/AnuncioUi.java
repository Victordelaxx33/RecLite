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
        return a.esquinas.equals("rectas") ? 4 : a.esquinas.equals("suaves") ? 16 : 30;
    }

    static int accent(Anuncios.A a) {
        if (a.color.matches("#[0-9a-fA-F]{6}")) return hex(a.color, 0);
        if (a.tipo.equals("cierre")) return Theme.REC;
        if (a.tipo.equals("importante")) return Theme.LIGHT ? 0xFF8A5100 : 0xFFFFB95C;
        return Theme.PRI;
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

    /** Icono del anuncio dentro de una placa redondeada. */
    private FrameLayout plate(Anuncios.A a, int size, int icon, int fill, int color) {
        FrameLayout f = new FrameLayout(m);
        f.setBackground(m.shape(fill, size / 3));
        if (a.emoji.length() > 0) {
            TextView e = raw(a.emoji, icon * 3 / 4, color, 0);
            e.setGravity(Gravity.CENTER);
            e.setSingleLine(true);
            f.addView(e, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.MATCH));
        } else f.addView(new AnuncioIcon(m, iconOf(a), color), new FrameLayout.LayoutParams(m.dp(icon), m.dp(icon), Gravity.CENTER));
        return f;
    }

    static String typeName(Anuncios.A a) {
        if (a.tipo.equals("encuesta")) return "Encuesta";
        if (a.tipo.equals("importante")) return "Importante";
        if (a.tipo.equals("cierre")) return "Aviso de cierre";
        return "Novedad";
    }

    private View wideButton(String text, boolean rawText, int fill, int color, View.OnClickListener l) {
        TextView b = rawText ? raw(text, 15, color, 1) : m.t(text, 15, color, 1);
        b.setGravity(Gravity.CENTER);
        b.setPadding(m.dp(14), m.dp(6), m.dp(14), m.dp(6));
        b.setBackground(m.rip(fill, 24));
        b.setOnClickListener(l);
        m.press(b);
        return b;
    }

    /** Boton de enlace con icono; si no le pusiste texto, usa uno segun el enlace. */
    private View linkButton(final String[] b, String style, boolean main, int ac) {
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
        int fill = main ? ac : Theme.SURF2, fg = main ? on(ac) : Theme.TXT;
        if (style.equals("tonal")) { fill = Theme.mix(Theme.SURF3, ac, main ? 0.34f : 0.16f); fg = Theme.TXT; }
        LinearLayout r = m.hbox();
        r.setGravity(Gravity.CENTER);
        r.setPadding(m.dp(14), m.dp(6), m.dp(14), m.dp(6));
        if (style.equals("borde")) {
            fg = Theme.TXT;
            r.setBackground(m.rip(m.outline(main ? ac : Theme.OUTLINE, 24), 24, Theme.RIPPLE));
        } else r.setBackground(m.rip(fill, 24));
        r.addView(new IconView(m, icon, fg), new LinearLayout.LayoutParams(m.dp(18), m.dp(18)));
        TextView t = b[0].length() > 0 ? raw(b[0], 15, fg, 1) : m.t(label, 15, fg, 1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP);
        lp.leftMargin = m.dp(8);
        r.addView(t, lp);
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { m.openLink(b[1]); }
        });
        m.press(r);
        return r;
    }

    /** "Faltan 2 d 3 h 5 min" hasta la fecha "2026-12-31T23:59" (hora del telefono). */
    private String countdown(String when) {
        try {
            long left = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm", java.util.Locale.US).parse(when).getTime() - System.currentTimeMillis();
            if (left <= 0) return L.tr("¡Ya llegó el momento!");
            long min = left / 60000L, d = min / 1440, h = min / 60 % 24;
            return L.tr("Faltan") + " " + (d > 0 ? d + " d " : "") + (d > 0 || h > 0 ? h + " h " : "") + min % 60 + " min " + left / 1000 % 60 + " s";
        } catch (Exception e) { return ""; }
    }

    /** Actualiza la cuenta atras cada segundo mientras la ventana siga a la vista. */
    private void tick(final TextView v, final String when) {
        v.postDelayed(new Runnable() {
            public void run() {
                if (v.getWindowToken() == null) return;
                v.setText(new SpannedString(countdown(when)));
                tick(v, when);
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
    private void countSkip(final Dialog d, final TextView b, final String label, final int left) {
        if (dlg != d) return;
        boolean ready = left <= 0;
        b.setText(new SpannedString(ready ? label : label + " (" + left + ")"));
        b.setEnabled(ready);
        b.setAlpha(ready ? 1f : 0.5f);
        d.setCancelable(ready);
        d.setCanceledOnTouchOutside(ready);
        if (!ready) b.postDelayed(new Runnable() { public void run() { countSkip(d, b, label, left - 1); } }, 1000);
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
        GradientDrawable g = m.cardBg(Theme.SURF3, radius);
        if (estilo.equals("completo")) g.setCornerRadius(0);
        else if (estilo.equals("hoja")) {
            float r = m.dp(radius);
            g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        }
        box.setBackground(g);
        if (Build.VERSION.SDK_INT >= 21) box.setClipToOutline(true);
        return box;
    }

    // ---------- ventana de un anuncio ----------

    void show(final Anuncios.A a) {
        if (dlg != null || m.isFinishing()) return;
        // lo que eliges en el anuncio se respeta tambien en telefonos modestos; ahi solo se quitan los adornos extra
        final boolean fx = a.animacion;
        final boolean modest = Cfg.lowEnd(m);
        final boolean full = a.estilo.equals("completo");
        final int ac = accent(a);
        final LinearLayout box = surface(a.estilo, radius(a));

        // contenido (se desliza si es largo); los botones quedan siempre a la vista
        final LinearLayout page = m.column();
        LinearLayout head = m.column();
        head.setPadding(m.dp(22), m.dp(22), m.dp(22), m.dp(18));
        final boolean center = a.alineacion.equals("centro");
        if (!a.cabecera.equals("sin")) {
            int c1 = Theme.mix(Theme.SURF3, ac, 0.34f);
            int c2 = a.cabecera.equals("solido") ? c1 : a.color2.length() > 0
                    ? Theme.mix(Theme.SURF3, hex(a.color2, ac), 0.34f) : Theme.mix(Theme.SURF3, ac, 0.10f);
            head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2}));
        }
        LinearLayout top = m.hbox();
        FrameLayout badge = new FrameLayout(m);
        if (fx && !modest) badge.addView(new Rings(m, ac, 0.6f, 2), new FrameLayout.LayoutParams(m.dp(72), m.dp(72), Gravity.CENTER));
        badge.addView(plate(a, 54, 32, ac, on(ac)), new FrameLayout.LayoutParams(m.dp(52), m.dp(52), Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(m.dp(72), m.dp(72)));
        LinearLayout tags = m.column();
        TextView tag = a.etiqueta.length() > 0 ? raw(a.etiqueta, 11, on(ac), 1) : m.t(typeName(a), 11, on(ac), 1);
        tag.setPadding(m.dp(10), m.dp(4), m.dp(10), m.dp(4));
        tag.setBackground(m.shape(ac, 12));
        tags.addView(tag, new LinearLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP));
        if (a.mostrarFecha && a.fecha.length() > 0) tags.addView(raw(a.fecha, 12, Theme.TXT2, 0), m.lp(MainActivity.WRAP, MainActivity.WRAP, 6));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
        gp.leftMargin = m.dp(8);
        top.addView(tags, gp);
        if (center) {
            top.removeAllViews();
            top.setOrientation(LinearLayout.VERTICAL);
            top.setGravity(Gravity.CENTER_HORIZONTAL);
            top.addView(badge, new LinearLayout.LayoutParams(m.dp(72), m.dp(72)));
            tags.setGravity(Gravity.CENTER_HORIZONTAL);
            top.addView(tags, m.lp(MainActivity.WRAP, MainActivity.WRAP, 6));
        }
        head.addView(top);
        TextView title = raw(a.titulo, a.tituloTam.equals("enorme") ? 32 : a.tituloTam.equals("grande") ? 27 : 23, Theme.TXT, 1);
        if (center) title.setGravity(Gravity.CENTER_HORIZONTAL);
        head.addView(title, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        page.addView(head, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        final LinearLayout body = m.column();
        body.setPadding(m.dp(22), m.dp(6), m.dp(22), m.dp(4));
        if (a.imagen.toLowerCase().startsWith("https://")) {
            body.addView(imageBox(a.imagen), m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        }
        final String yt = Anuncios.youtube(a.video);
        if (a.video.toLowerCase().startsWith("https://")) {
            if (yt.length() > 0 && a.imagen.length() == 0) {
                FrameLayout cover = new FrameLayout(m);
                cover.addView(imageBox(Anuncios.thumbnail(yt)), new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
                cover.addView(m.circle(IconView.PLAY, 56, 28, 0xCC000000, 0xFFFFFFFF), new FrameLayout.LayoutParams(m.dp(56), m.dp(56), Gravity.CENTER));
                cover.setMinimumHeight(m.dp(72));
                cover.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { m.openLink(a.video); }
                });
                m.press(cover);
                body.addView(cover, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
            } else {
                body.addView(wideButton("Ver video", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
                    public void onClick(View v) { m.openLink(a.video); }
                }), m.lp(MainActivity.MATCH, m.dp(46), 10));
            }
        }
        if (a.mensaje.length() > 0) {
            TextView msg = raw(a.mensaje, 14, Theme.TXT2, 0);
            msg.setLineSpacing(0, 1.15f);
            if (center) msg.setGravity(Gravity.CENTER_HORIZONTAL);
            body.addView(msg, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        }
        for (int i = 0; i < a.puntos.size(); i++) {
            LinearLayout r = m.hbox();
            r.setGravity(Gravity.TOP);
            r.addView(m.circle(IconView.CHECK, 24, 13, Theme.mix(Theme.SURF3, ac, 0.28f), Theme.TXT));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            pp.leftMargin = m.dp(12);
            pp.topMargin = m.dp(2);
            r.addView(raw(a.puntos.get(i), 14, Theme.TXT, 0), pp);
            body.addView(r, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        }

        String falta = a.cuentaAtras.length() > 0 ? countdown(a.cuentaAtras) : "";
        if (falta.length() > 0) {
            TextView cd = raw(falta, 18, Theme.TXT, 1);
            cd.setGravity(Gravity.CENTER);
            cd.setPadding(m.dp(12), m.dp(12), m.dp(12), m.dp(12));
            cd.setBackground(m.shape(Theme.mix(Theme.SURF3, ac, 0.22f), 18));
            body.addView(cd, m.lp(MainActivity.MATCH, MainActivity.WRAP, 14));
            tick(cd, a.cuentaAtras);
        }
        if (a.codigo.length() > 0) {
            TextView code = raw(a.codigo, 20, Theme.TXT, 1);
            code.setGravity(Gravity.CENTER);
            code.setPadding(m.dp(12), m.dp(12), m.dp(12), m.dp(12));
            code.setBackground(m.rip(m.outline(ac, 18), 18, Theme.RIPPLE));
            View.OnClickListener copy = new View.OnClickListener() {
                public void onClick(View v) {
                    ((android.content.ClipboardManager) m.getSystemService(android.content.Context.CLIPBOARD_SERVICE))
                            .setPrimaryClip(android.content.ClipData.newPlainText("RecLite", a.codigo));
                    m.toast("Código copiado");
                }
            };
            code.setOnClickListener(copy);
            body.addView(code, m.lp(MainActivity.MATCH, MainActivity.WRAP, 14));
            body.addView(wideButton("Copiar código", false, Theme.SURF2, Theme.TXT, copy), m.lp(MainActivity.MATCH, m.dp(44), 8));
        }

        final boolean poll = a.opciones.size() > 0 || a.comentario;
        final boolean[] pick = new boolean[a.opciones.size()];
        final EditText[] note = new EditText[1];
        final boolean done = poll && Anuncios.voted(m, a);
        if (poll && done) {
            body.addView(m.t("Ya respondiste esta encuesta. ¡Gracias!", 14, Theme.TXT, 1), m.lp(MainActivity.MATCH, MainActivity.WRAP, 16));
        } else if (poll) {
            if (a.pregunta.length() > 0) body.addView(raw(a.pregunta, 16, Theme.TXT, 1), m.lp(MainActivity.MATCH, MainActivity.WRAP, 16));
            if (a.multiple) body.addView(m.t("Puedes elegir varias", 12, Theme.TXT2, 0), m.lp(MainActivity.WRAP, MainActivity.WRAP, 4));
            final GradientDrawable[] bg = new GradientDrawable[pick.length];
            final IconView[] ck = new IconView[pick.length];
            for (int i = 0; i < pick.length; i++) {
                final int k = i;
                LinearLayout r = m.hbox();
                r.setPadding(m.dp(16), m.dp(12), m.dp(14), m.dp(12));
                bg[i] = m.shape(Theme.SURF2, 18);
                bg[i].setStroke(m.dp(2), Theme.SURF2);
                r.setBackground(m.rip(bg[i], 18, Theme.RIPPLE));
                r.addView(raw(a.opciones.get(i), 14, Theme.TXT, 0), new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1));
                ck[i] = new IconView(m, IconView.CHECK, ac);
                ck[i].setVisibility(View.INVISIBLE);
                r.addView(ck[i], new LinearLayout.LayoutParams(m.dp(20), m.dp(20)));
                r.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean now = !pick[k];
                        for (int j = 0; j < pick.length; j++) {
                            if (j == k) pick[j] = now; else if (!a.multiple) pick[j] = false;
                            bg[j].setStroke(m.dp(2), pick[j] ? ac : Theme.SURF2);
                            ck[j].setVisibility(pick[j] ? View.VISIBLE : View.INVISIBLE);
                        }
                    }
                });
                body.addView(r, m.lp(MainActivity.MATCH, MainActivity.WRAP, 8));
            }
            if (a.comentario) {
                EditText e = new EditText(m);
                e.setHint(L.tr("Escribe aquí qué te gustaría ver"));
                e.setTextSize(14);
                e.setTypeface(Fonts.reg);
                e.setTextColor(Theme.TXT);
                e.setHintTextColor(Theme.TXT2);
                e.setMinLines(2);
                e.setMaxLines(4);
                e.setGravity(Gravity.TOP);
                e.setPadding(m.dp(16), m.dp(12), m.dp(16), m.dp(12));
                e.setBackground(m.shape(Theme.SURF2, 18));
                note[0] = e;
                body.addView(e, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
            }
        }
        page.addView(body, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        ScrollView sv = new ScrollView(m) {
            @Override protected void onMeasure(int w, int h) {
                if (!full) h = View.MeasureSpec.makeMeasureSpec((int) (getResources().getDisplayMetrics().heightPixels * 0.58f), View.MeasureSpec.AT_MOST);
                super.onMeasure(w, h);
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(page, new ViewGroup.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MainActivity.MATCH, full ? 0 : MainActivity.WRAP, full ? 1 : 0));

        LinearLayout foot = m.column();
        foot.setPadding(m.dp(22), m.dp(12), m.dp(22), m.dp(18));
        if (poll && !done) {
            foot.addView(wideButton("Enviar respuesta", false, ac, on(ac), new View.OnClickListener() {
                public void onClick(View v) {
                    if (send(a, pick, note[0] == null ? "" : note[0].getText().toString().trim())) dlg.dismiss();
                }
            }), new LinearLayout.LayoutParams(MainActivity.MATCH, m.dp(50)));
        }
        boolean main = !(poll && !done);
        for (int i = 0; i < a.botones.size(); i++) {
            boolean first = main && i == 0;
            foot.addView(linkButton(a.botones.get(i), a.botonesEstilo, first, ac),
                    m.lp(MainActivity.MATCH, m.dp(first ? 50 : 46), first ? 0 : 8));
        }
        if (a.compartir) foot.addView(wideButton("Compartir", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
            public void onClick(View v) { share(a); }
        }), m.lp(MainActivity.MATCH, m.dp(44), 8));
        TextView skip = null;
        String skipLabel = a.omitirTexto.length() > 0 ? a.omitirTexto : L.tr("Omitir");
        if (a.omitible) {
            skip = (TextView) wideButton(skipLabel, true, 0, Theme.TXT2, new View.OnClickListener() {
                public void onClick(View v) { dlg.dismiss(); }
            });
            foot.addView(skip, m.lp(MainActivity.MATCH, m.dp(44), 6));
        }
        box.addView(foot, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        View root = box;
        if (fx && a.efecto.length() > 0) {
            EffectLayout f = new EffectLayout(m, a.efecto, ac, hex(a.color2, Theme.PRI), modest);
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
        if (skip != null && a.espera > 0) countSkip(dlg, skip, skipLabel, a.espera);
    }

    /** Imagen con su aviso: "Cargando" y, si falla, un cuadro de error que al tocarlo reintenta. */
    private View imageBox(final String url) {
        FrameLayout box = new FrameLayout(m);
        final ImageView iv = new ImageView(m);
        iv.setAdjustViewBounds(true);
        iv.setMaxHeight(m.dp(200));
        iv.setVisibility(View.GONE);
        final TextView state = m.t("Cargando imagen…", 13, Theme.TXT2, 0);
        state.setGravity(Gravity.CENTER);
        state.setPadding(m.dp(14), m.dp(22), m.dp(14), m.dp(22));
        state.setBackground(m.shape(Theme.SURF2, 18));
        box.addView(state, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        box.addView(iv, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        state.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                state.setText(L.tr("Cargando imagen…"));
                state.setClickable(false);
                image(url, iv, state);
            }
        });
        state.setClickable(false);
        image(url, iv, state);
        return box;
    }

    private void imageError(TextView state) {
        state.setText(L.tr("Error: no se pudo cargar la imagen. Toca para reintentar."));
        state.setClickable(true);
    }

    /** Descarga la imagen reducida (max ~720 px de ancho, 16 bits) para gastar poca RAM. */
    private void image(final String url, final ImageView iv, final TextView state) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    // si ya esta guardada en el telefono no se vuelve a descargar
                    byte[] data = ImgCache.get(m, url);
                    final boolean saved = data != null;
                    if (!saved) {
                        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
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
                                    FrameLayout box = (FrameLayout) iv.getParent();
                                    box.addView(new GifView(m, gif), new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
                                    state.setVisibility(View.GONE);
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
                                    iv.setImageDrawable(d);
                                    iv.setVisibility(View.VISIBLE);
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
                            if (!url.startsWith("https://img.youtube.com/")) iv.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) { zoom(bm); }
                            });
                            iv.setImageBitmap(bm);
                            iv.setVisibility(View.VISIBLE);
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
        if (a.envio.equals("google") && a.envioUrl.startsWith("https://")) {
            sendSheet(a, v.toString(), note);
            return true;
        }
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

    private static final java.util.HashSet<String> sending = new java.util.HashSet<String>();

    /** Voto directo a la hoja de Google del autor (ver encuestas/LEEME.md). No abre otra app. */
    private void sendSheet(final Anuncios.A a, final String vote, final String note) {
        if (!sending.add(a.id)) return;
        m.toast("Enviando tu voto…");
        final String version = Updater.current(m), device = deviceCode();
        new Thread(new Runnable() {
            public void run() {
                boolean ok = false;
                HttpURLConnection c = null;
                try {
                    byte[] data = ("id=" + Uri.encode(a.id) + "&voto=" + Uri.encode(vote) + "&texto=" + Uri.encode(note)
                            + "&version=" + Uri.encode(version) + "&equipo=" + Uri.encode(device)).getBytes("UTF-8");
                    c = (HttpURLConnection) new URL(a.envioUrl).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                    c.setFixedLengthStreamingMode(data.length);
                    java.io.OutputStream out = c.getOutputStream();
                    out.write(data);
                    out.close();
                    int code = c.getResponseCode();
                    // Apps Script responde con una redireccion a la pagina que trae el texto
                    if (code == 302 || code == 303) {
                        String next = c.getHeaderField("Location");
                        c.disconnect();
                        c = (HttpURLConnection) new URL(next).openConnection();
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(30000);
                        code = c.getResponseCode();
                    }
                    if (code == 200) {
                        InputStream in = c.getInputStream();
                        byte[] buf = new byte[16];
                        int n = 0, r;
                        while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
                        in.close();
                        ok = new String(buf, 0, n, "UTF-8").trim().equals("ok");
                    }
                } catch (Throwable e) { Diag.err("voto", e); }
                finally { if (c != null) c.disconnect(); }
                final boolean sent = ok;
                m.runOnUiThread(new Runnable() {
                    public void run() {
                        sending.remove(a.id);
                        if (sent) Anuncios.markVoted(m, a);
                        m.toast(sent ? "¡Voto enviado! Gracias" : "No se pudo enviar tu voto. Revisa tu internet e inténtalo otra vez");
                    }
                });
            }
        }, "rl-voto").start();
    }

    /** Codigo al azar de esta instalacion, solo para contar un voto por telefono. */
    private String deviceCode() {
        android.content.SharedPreferences p = Anuncios.prefs(m);
        String id = p.getString("equipo", "");
        if (id.length() == 0) {
            id = java.util.UUID.randomUUID().toString();
            p.edit().putString("equipo", id).apply();
        }
        return id;
    }

    // ---------- buzon ----------

    void inbox() {
        if (inbox != null) return;
        final boolean fx = !Cfg.lowEnd(m);
        final LinearLayout box = surface("hoja", 30);
        box.setPadding(m.dp(18), m.dp(20), m.dp(18), m.dp(18));
        LinearLayout top = m.hbox();
        top.addView(m.circle(IconView.ANNOUNCE, 46, 24, Theme.PRI_C, Theme.ON_PRI_C));
        LinearLayout tt = m.column();
        tt.addView(m.t("Anuncios", 24, Theme.TXT, 1));
        final TextView sub = m.t("Buscando anuncios…", 12, Theme.TXT2, 0);
        tt.addView(sub);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
        tp.leftMargin = m.dp(12);
        top.addView(tt, tp);
        box.addView(top);

        final LinearLayout list = m.column();
        ScrollView sv = new ScrollView(m) {
            @Override protected void onMeasure(int w, int h) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec((int) (getResources().getDisplayMetrics().heightPixels * 0.55f), View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
        box.addView(sv, m.lp(MainActivity.MATCH, MainActivity.WRAP, 12));
        box.addView(wideButton("Marcar todo como leído", false, 0, Theme.TXT2, new View.OnClickListener() {
            public void onClick(View v) {
                ArrayList<Anuncios.A> all = Anuncios.cached(m);
                Anuncios.markAllSeen(m, all);
                fill(list, all);
                m.anunDot();
            }
        }), m.lp(MainActivity.MATCH, m.dp(40), 10));
        box.addView(wideButton("Cerrar", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
            public void onClick(View v) { inbox.dismiss(); }
        }), m.lp(MainActivity.MATCH, m.dp(46), 6));

        inbox = window(box, "hoja", true);
        inbox.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { inbox = null; m.anunDot(); }
        });
        fill(list, Anuncios.cached(m));
        open(inbox, box, "hoja", fx);
        Anuncios.load(m, true, new Anuncios.Cb() {
            public void done(ArrayList<Anuncios.A> l, boolean online) {
                if (inbox == null) return;
                sub.setText(online ? "Avisos del creador de RecLite" : "Sin conexión: se muestran los guardados");
                fill(list, l);
                m.anunDot();
            }
        });
    }

    private void fill(LinearLayout list, ArrayList<Anuncios.A> l) {
        list.removeAllViews();
        if (l.isEmpty()) {
            TextView e = m.t("Por ahora no hay anuncios.", 14, Theme.TXT2, 0);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, m.dp(28), 0, m.dp(28));
            list.addView(e, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
            return;
        }
        for (int i = 0; i < l.size(); i++) {
            final Anuncios.A a = l.get(i);
            int ac = accent(a);
            final LinearLayout r = m.hbox();
            r.setPadding(m.dp(12), m.dp(12), m.dp(14), m.dp(12));
            r.setBackground(m.rip(Theme.SURF2, 20));
            r.addView(plate(a, 46, 28, Theme.mix(Theme.SURF2, ac, 0.28f), Theme.TXT), new LinearLayout.LayoutParams(m.dp(46), m.dp(46)));
            LinearLayout tx = m.column();
            tx.addView(raw(a.titulo, 15, Theme.TXT, 1));
            if (a.mensaje.length() > 0) {
                TextView pre = raw(a.mensaje.replace('\n', ' '), 12, Theme.TXT2, 0);
                pre.setSingleLine(true);
                pre.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tx.addView(pre);
            }
            LinearLayout meta = m.hbox();
            meta.addView(a.etiqueta.length() > 0 ? raw(a.etiqueta, 11, ac, 1) : m.t(typeName(a), 11, ac, 1));
            if (a.fecha.length() > 0) meta.addView(raw("  ·  " + a.fecha, 11, Theme.TXT2, 0));
            tx.addView(meta);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
            p.leftMargin = m.dp(12);
            r.addView(tx, p);
            final View dot = new View(m);
            dot.setBackground(m.shape(Theme.REC, 5));
            dot.setVisibility(Anuncios.seen(m, a) ? View.GONE : View.VISIBLE);
            r.addView(dot, new LinearLayout.LayoutParams(m.dp(10), m.dp(10)));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { dot.setVisibility(View.GONE); show(a); }
            });
            m.press(r);
            list.addView(r, m.lp(MainActivity.MATCH, MainActivity.WRAP, 8));
        }
    }
}
