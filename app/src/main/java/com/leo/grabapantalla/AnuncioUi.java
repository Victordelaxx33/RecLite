/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia CC BY-NC-ND 4.0 (atribucion, sin uso comercial, sin obras derivadas).
 * Ver el archivo LICENSE o https://creativecommons.org/licenses/by-nc-nd/4.0/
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

    static int accent(Anuncios.A a) {
        if (a.color.matches("#[0-9a-fA-F]{6}")) return 0xFF000000 | Integer.parseInt(a.color.substring(1), 16);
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
        f.addView(new AnuncioIcon(m, iconOf(a), color), new FrameLayout.LayoutParams(m.dp(icon), m.dp(icon), Gravity.CENTER));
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

    private LinearLayout surface(String estilo) {
        LinearLayout box = m.column();
        GradientDrawable g = m.cardBg(Theme.SURF3, 30);
        if (estilo.equals("completo")) g.setCornerRadius(0);
        else if (estilo.equals("hoja")) {
            float r = m.dp(30);
            g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        }
        box.setBackground(g);
        if (Build.VERSION.SDK_INT >= 21) box.setClipToOutline(true);
        return box;
    }

    // ---------- ventana de un anuncio ----------

    void show(final Anuncios.A a) {
        if (dlg != null || m.isFinishing()) return;
        final boolean fx = a.animacion && !Cfg.lowEnd(m);
        final boolean full = a.estilo.equals("completo");
        final int ac = accent(a);
        final LinearLayout box = surface(a.estilo);

        // contenido (se desliza si es largo); los botones quedan siempre a la vista
        final LinearLayout page = m.column();
        LinearLayout head = m.column();
        head.setPadding(m.dp(22), m.dp(22), m.dp(22), m.dp(18));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.SURF3, ac, 0.34f), Theme.mix(Theme.SURF3, ac, 0.10f)}));
        LinearLayout top = m.hbox();
        FrameLayout badge = new FrameLayout(m);
        if (fx) badge.addView(new Rings(m, ac, 0.6f, 2), new FrameLayout.LayoutParams(m.dp(72), m.dp(72), Gravity.CENTER));
        badge.addView(plate(a, 54, 32, ac, on(ac)), new FrameLayout.LayoutParams(m.dp(52), m.dp(52), Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(m.dp(72), m.dp(72)));
        LinearLayout tags = m.column();
        TextView tag = a.etiqueta.length() > 0 ? raw(a.etiqueta, 11, on(ac), 1) : m.t(typeName(a), 11, on(ac), 1);
        tag.setPadding(m.dp(10), m.dp(4), m.dp(10), m.dp(4));
        tag.setBackground(m.shape(ac, 12));
        tags.addView(tag, new LinearLayout.LayoutParams(MainActivity.WRAP, MainActivity.WRAP));
        if (a.fecha.length() > 0) tags.addView(raw(a.fecha, 12, Theme.TXT2, 0), m.lp(MainActivity.WRAP, MainActivity.WRAP, 6));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, MainActivity.WRAP, 1);
        gp.leftMargin = m.dp(8);
        top.addView(tags, gp);
        head.addView(top);
        head.addView(raw(a.titulo, 23, Theme.TXT, 1), m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
        page.addView(head, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        final LinearLayout body = m.column();
        body.setPadding(m.dp(22), m.dp(6), m.dp(22), m.dp(4));
        if (a.imagen.toLowerCase().startsWith("https://")) {
            ImageView iv = new ImageView(m);
            iv.setAdjustViewBounds(true);
            iv.setMaxHeight(m.dp(200));
            iv.setVisibility(View.GONE);
            body.addView(iv, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
            image(a.imagen, iv);
        }
        final String yt = Anuncios.youtube(a.video);
        if (a.video.toLowerCase().startsWith("https://")) {
            if (yt.length() > 0 && a.imagen.length() == 0) {
                FrameLayout cover = new FrameLayout(m);
                ImageView iv = new ImageView(m);
                iv.setAdjustViewBounds(true);
                iv.setMaxHeight(m.dp(200));
                iv.setVisibility(View.GONE);
                cover.addView(iv, new FrameLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));
                cover.addView(m.circle(IconView.PLAY, 56, 28, 0xCC000000, 0xFFFFFFFF), new FrameLayout.LayoutParams(m.dp(56), m.dp(56), Gravity.CENTER));
                cover.setMinimumHeight(m.dp(72));
                cover.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { m.openLink(a.video); }
                });
                m.press(cover);
                body.addView(cover, m.lp(MainActivity.MATCH, MainActivity.WRAP, 10));
                image("https://img.youtube.com/vi/" + yt + "/mqdefault.jpg", iv);
            } else {
                body.addView(wideButton("Ver video", false, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
                    public void onClick(View v) { m.openLink(a.video); }
                }), m.lp(MainActivity.MATCH, m.dp(46), 10));
            }
        }
        if (a.mensaje.length() > 0) {
            TextView msg = raw(a.mensaje, 14, Theme.TXT2, 0);
            msg.setLineSpacing(0, 1.15f);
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
        if (a.boton.length() > 0 && Anuncios.web(a.enlace)) {
            foot.addView(wideButton(a.boton, true, main ? ac : Theme.SURF2, main ? on(ac) : Theme.TXT, new View.OnClickListener() {
                public void onClick(View v) { m.openLink(a.enlace); }
            }), m.lp(MainActivity.MATCH, m.dp(50), main ? 0 : 8));
        }
        if (a.boton2.length() > 0 && Anuncios.web(a.enlace2)) {
            foot.addView(wideButton(a.boton2, true, Theme.SURF2, Theme.TXT, new View.OnClickListener() {
                public void onClick(View v) { m.openLink(a.enlace2); }
            }), m.lp(MainActivity.MATCH, m.dp(46), 8));
        }
        if (a.omitible) {
            boolean own = a.omitirTexto.length() > 0;
            foot.addView(wideButton(own ? a.omitirTexto : "Omitir", own, 0, Theme.TXT2, new View.OnClickListener() {
                public void onClick(View v) { dlg.dismiss(); }
            }), m.lp(MainActivity.MATCH, m.dp(44), 6));
        }
        box.addView(foot, new LinearLayout.LayoutParams(MainActivity.MATCH, MainActivity.WRAP));

        dlg = window(box, a.estilo, a.omitible);
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) {
                dlg = null;
                if (bmp != null) { bmp = null; }   // se libera la imagen al cerrar
                m.anunDot();
            }
        });
        Anuncios.markSeen(m, a);
        open(dlg, box, a.estilo, fx);
    }

    /** Descarga la imagen reducida (max ~720 px de ancho, 16 bits) para gastar poca RAM. */
    private void image(final String url, final ImageView iv) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    InputStream in = c.getInputStream();
                    ByteArrayOutputStream o = new ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) {
                        o.write(b, 0, n);
                        if (o.size() > 3 * 1024 * 1024) throw new Exception("imagen muy grande");
                    }
                    in.close();
                    c.disconnect();
                    byte[] data = o.toByteArray();
                    BitmapFactory.Options op = new BitmapFactory.Options();
                    op.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, op);
                    int s = 1;
                    while (op.outWidth / s > 720 || op.outHeight / s > 1280) s *= 2;
                    op.inJustDecodeBounds = false;
                    op.inSampleSize = s;
                    op.inPreferredConfig = Bitmap.Config.RGB_565;
                    final Bitmap bm = BitmapFactory.decodeByteArray(data, 0, data.length, op);
                    m.runOnUiThread(new Runnable() {
                        public void run() {
                            if (bm == null || dlg == null) return;
                            bmp = bm;
                            iv.setImageBitmap(bm);
                            iv.setVisibility(View.VISIBLE);
                        }
                    });
                } catch (Throwable e) { Diag.err("anuncio img", e); }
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

    void inbox() {
        if (inbox != null) return;
        final boolean fx = !Cfg.lowEnd(m);
        final LinearLayout box = surface("hoja");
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
