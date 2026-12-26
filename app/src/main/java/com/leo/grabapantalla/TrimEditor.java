/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.File;
import java.util.Arrays;

/**
 * Editor de recorte a pantalla completa (reemplaza a los dos deslizadores de antes):
 *  - vista previa del video que se ve en vivo al mover los extremos,
 *  - linea de tiempo con miniaturas y dos manijas para Inicio y Fin (arrastrables), mas una linea blanca de reproduccion,
 *  - el inicio se ajusta al cuadro clave mas cercano, asi lo que ves es exactamente lo que se guarda (sin recodificar),
 *  - botones para ajustar +-1 s, y para poner Inicio / Fin justo donde esta la reproduccion,
 *  - reproduce solo la parte elegida,
 *  - tamaño estimado del resultado, barra de avance al guardar,
 *  - "Guardar copia" (el original no se toca) o "Reemplazar el original".
 */
public class TrimEditor {
    public interface Done { void saved(File out, boolean replaced); }

    static final int THUMBS = 12;

    final MainActivity a;
    final File file;
    final long dur;            // ms
    final Done cb;

    Dialog d;
    VideoView vv;
    MediaPlayer mp;
    TrimBar bar;
    TextView tvPos, tvS, tvE, tvD, tvInfo, tvProg;
    View tileS, tileE, playBtn, saveBox, progBox;
    IconView playIc;
    ProgressBar pb;

    long s = 0, e;             // seleccion en ms
    int active = 0;            // 0 = inicio, 1 = fin
    long[] kf = new long[0];   // cuadros clave en ms
    boolean prepared, closed, cutting, dragging;
    long lastSeekAt;

    public TrimEditor(MainActivity act, File f, long durMs, Done done) {
        a = act;
        file = f;
        dur = Math.max(1, durMs);
        e = dur;
        cb = done;
    }

    int dp(int v) { return a.dp(v); }

    static String fmt(long ms) {
        ms = Math.max(0, ms);
        return Media.time(ms / 1000) + "." + ((ms % 1000) / 100);
    }

    static String size(long b) {
        if (b < 1048576L) return "<1 MB";
        return Media.bytes(b);
    }

    long gap() { return Math.min(1000, dur / 2); }

    // ---------------------------------------------------------------- construccion

    public void show() {
        d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.BG);
        root.setKeepScreenOn(true);

        // ----- barra superior
        LinearLayout top = a.hbox();
        top.setPadding(dp(14), dp(30), dp(14), dp(8));
        TextView x = a.t("✕", 18, Theme.TXT, 1);
        x.setGravity(Gravity.CENTER);
        x.setBackground(a.rip(Theme.SURF3, 22));
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!cutting) d.dismiss(); } });
        a.press(x);
        top.addView(x, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout tt = a.column();
        tt.addView(a.t("Recortar video", 18, Theme.TXT, 1));
        TextView nm = a.t(file.getName(), 12, Theme.TXT2, 0);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tt.addView(nm);
        LinearLayout.LayoutParams ttp = new LinearLayout.LayoutParams(0, -2, 1);
        ttp.leftMargin = dp(12);
        top.addView(tt, ttp);
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));

        // ----- vista previa
        FrameLayout vf = new FrameLayout(a);
        vf.setBackgroundColor(0xFF000000);
        if (Build.VERSION.SDK_INT >= 21) {
            vf.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(20)); }
            });
            vf.setClipToOutline(true);
        }
        vv = new VideoView(a);
        vf.addView(vv, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        final FrameLayout big = new FrameLayout(a);
        big.setBackground(a.shape(0x99000000, 34));
        IconView bigIc = new IconView(a, IconView.PLAY, 0xFFFFFFFF);
        big.addView(bigIc, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
        vf.addView(big, new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
        playBtn = big;
        vf.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggle(); } });
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, 0, 1);
        vp.leftMargin = dp(14);
        vp.rightMargin = dp(14);
        vf.setMinimumHeight(dp(120));
        root.addView(vf, vp);

        // ----- panel inferior
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout panel = a.vbox(16);
        panel.setPadding(dp(16), dp(14), dp(16), dp(22));
        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(Theme.SURF2);
        float r = dp(28);
        pbg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        panel.setBackground(pbg);
        sv.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(-1, -2);
        svp.topMargin = dp(12);
        root.addView(sv, svp);

        // reproducir + tiempo
        LinearLayout row = a.hbox();
        FrameLayout pbtn = new FrameLayout(a);
        pbtn.setBackground(a.rip(Theme.PRI, 24));
        playIc = new IconView(a, IconView.PLAY, Theme.ON_PRI);
        pbtn.addView(playIc, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        pbtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggle(); } });
        a.press(pbtn);
        row.addView(pbtn, new LinearLayout.LayoutParams(dp(48), dp(48)));
        tvPos = a.t(fmt(0), 20, Theme.TXT, 1);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = dp(14);
        row.addView(tvPos, tp);
        TextView tot = a.t("/ " + fmt(dur), 14, Theme.TXT2, 0);
        LinearLayout.LayoutParams tp2 = new LinearLayout.LayoutParams(-2, -2);
        tp2.leftMargin = dp(8);
        row.addView(tot, tp2);
        panel.addView(row);

        // linea de tiempo
        bar = new TrimBar();
        panel.addView(bar, a.lp(-1, dp(64), 14));

        // Inicio / Fin / Duracion
        LinearLayout tiles = a.hbox();
        tileS = tile("Inicio", 0);
        tileE = tile("Fin", 1);
        LinearLayout td = tileBox();
        td.addView(a.t("Duración", 11, Theme.TXT2, 0));
        tvD = a.t("", 15, Theme.TXT, 1);
        td.addView(tvD);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, -2, 1);
        l2.leftMargin = dp(8);
        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(0, -2, 1);
        l3.leftMargin = dp(8);
        tiles.addView(tileS, l1);
        tiles.addView(tileE, l2);
        tiles.addView(td, l3);
        panel.addView(tiles, a.lp(-1, -2, 12));

        // ajustes finos
        LinearLayout fine = a.hbox();
        fine.addView(chipBtn("−1 s", new Runnable() { public void run() { nudge(-1000); } }), cw(false));
        fine.addView(chipBtn("+1 s", new Runnable() { public void run() { nudge(1000); } }), cw(true));
        fine.addView(chipBtn("Inicio aquí", new Runnable() { public void run() { setHere(0); } }), cw(true));
        fine.addView(chipBtn("Fin aquí", new Runnable() { public void run() { setHere(1); } }), cw(true));
        panel.addView(fine, a.lp(-1, dp(40), 10));

        tvInfo = a.t("", 13, Theme.TXT, 1);
        panel.addView(tvInfo, a.lp(-2, -2, 12));
        panel.addView(a.t("Sin recodificar: no pierde calidad y es rápido. El inicio se ajusta al cuadro clave más cercano. Toca Inicio o Fin y usa ±1 s, o arrastra las manijas.", 11, Theme.TXT2, 0), a.lp(-1, -2, 4));

        // botones de guardar / avance
        saveBox = a.vbox(0);
        LinearLayout sb = (LinearLayout) saveBox;
        TextView save = a.t("Guardar copia", 15, Theme.ON_PRI, 1);
        save.setGravity(Gravity.CENTER);
        save.setBackground(a.rip(Theme.PRI, 26));
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askSave(false); } });
        a.press(save);
        sb.addView(save, a.lp(-1, dp(52), 0));
        TextView rep = a.t("Reemplazar el original", 14, Theme.TXT2, 1);
        rep.setGravity(Gravity.CENTER);
        rep.setBackground(a.rip(a.outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        rep.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askSave(true); } });
        a.press(rep);
        sb.addView(rep, a.lp(-1, dp(44), 8));
        panel.addView(saveBox, a.lp(-1, -2, 16));

        progBox = a.vbox(0);
        LinearLayout pg = (LinearLayout) progBox;
        tvProg = a.t("Recortando… 0 %", 14, Theme.TXT, 1);
        pg.addView(tvProg);
        pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        try { pb.setProgressTintList(ColorStateList.valueOf(Theme.PRI)); } catch (Throwable t) {}
        pg.addView(pb, a.lp(-1, dp(12), 10));
        progBox.setVisibility(View.GONE);
        panel.addView(progBox, a.lp(-1, -2, 16));

        // video
        vv.setVideoURI(Folder.videoUri(file));
        vv.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            public void onPrepared(MediaPlayer m) {
                mp = m;
                prepared = true;
                seek(s);
            }
        });
        vv.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer m) { seek(s); updIcon(); }
        });
        vv.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer m, int what, int extra) {
                a.toast("No se pudo abrir el video para recortar");
                d.dismiss();
                return true;
            }
        });

        d.setContentView(root);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) {
                closed = true;
                try { vv.stopPlayback(); } catch (Throwable t) {}
                bar.recycle();
            }
        });
        d.show();
        if (!Cfg.lowEnd(a)) {
            // entrada: el video aparece y el panel sube desde abajo
            vf.setAlpha(0f);
            vf.setScaleX(0.96f);
            vf.setScaleY(0.96f);
            vf.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(60).setDuration(320).setInterpolator(Theme.OUT).start();
            sv.setAlpha(0f);
            sv.setTranslationY(dp(80));
            sv.animate().alpha(1f).translationY(0f).setStartDelay(0).setDuration(360).setInterpolator(Theme.OUT).start();
            pbtn.setScaleX(0.4f);
            pbtn.setScaleY(0.4f);
            pbtn.animate().scaleX(1f).scaleY(1f).setStartDelay(260).setDuration(450).setInterpolator(Theme.OUT).start();
        }
        refresh();
        loadExtras();
        tick();
    }

    LinearLayout.LayoutParams cw(boolean margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        if (margin) p.leftMargin = dp(8);
        return p;
    }

    LinearLayout tileBox() {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        t.setBackground(a.shape(Theme.SURF3, 16));
        return t;
    }

    View tile(String label, final int which) {
        LinearLayout t = tileBox();
        t.addView(a.t(label, 11, Theme.TXT2, 0));
        TextView v = a.t("", 15, Theme.TXT, 1);
        t.addView(v);
        if (which == 0) tvS = v; else tvE = v;
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View vw) {
                active = which;
                refresh();
                seek(which == 0 ? s : e);
            }
        });
        a.press(t);
        return t;
    }

    View chipBtn(String label, final Runnable r) {
        TextView c = a.t(label, 13, Theme.ON_SEC_C, 1);
        c.setGravity(Gravity.CENTER);
        c.setBackground(a.rip(Theme.SEC_C, 20));
        c.setSingleLine(true);
        c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        a.press(c);
        return c;
    }

    /** Miniaturas y cuadros clave, en segundo plano (si se esta grabando no se decodifica nada para no causar tirones). */
    void loadExtras() {
        final boolean light = RecorderService.recording && !RecorderService.finishing;
        Thread t = new Thread(new Runnable() {
            public void run() {
                try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND); } catch (Throwable x) {}
                if (!light) {
                    final long[] k = Trim.keyframes(file);
                    Arrays.sort(k);
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            if (closed) return;
                            kf = new long[k.length];
                            for (int i = 0; i < k.length; i++) kf[i] = k[i] / 1000;
                            if (kf.length > 0) { s = snap(s, e - gap()); }
                            refresh();
                        }
                    });
                    MediaMetadataRetriever r = new MediaMetadataRetriever();
                    try {
                        Folder.source(r, file);
                        for (int i = 0; i < THUMBS && !closed; i++) {
                            long us = (long) (dur * 1000.0 * (i + 0.5) / THUMBS);
                            Bitmap b = null;
                            // API 27+: el cuadro sale YA reducido (un cuadro 4K completo ocupa ~33 MB de RAM de golpe)
                            if (android.os.Build.VERSION.SDK_INT >= 27) {
                                try { b = r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 200, 200); } catch (Throwable x) { b = null; }
                            }
                            if (b == null) { try { b = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC); } catch (Throwable x) {} }
                            if (b == null) continue;
                            int m = Math.max(b.getWidth(), b.getHeight());
                            if (m > 200) {
                                float sc = 200f / m;
                                Bitmap sm = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * sc)), Math.max(1, Math.round(b.getHeight() * sc)), true);
                                if (sm != b) b.recycle();
                                b = sm;
                            }
                            final int idx = i;
                            final Bitmap fb = b;
                            a.runOnUiThread(new Runnable() { public void run() { if (!closed) bar.setThumb(idx, fb); } });
                        }
                    } catch (Throwable x) {
                    } finally {
                        try { r.release(); } catch (Throwable x) {}
                    }
                }
            }
        }, "rl-trim");
        t.start();
    }

    // ---------------------------------------------------------------- logica

    /** Cuadro clave mas cercano a ms (sin pasar de max). Si aun no se conocen, deja el valor. */
    long snap(long ms, long max) {
        if (kf.length == 0) return ms;
        long best = -1, bd = Long.MAX_VALUE;
        for (int i = 0; i < kf.length; i++) {
            if (kf[i] > max) break;
            long dd = Math.abs(kf[i] - ms);
            if (dd < bd) { bd = dd; best = kf[i]; }
        }
        return best < 0 ? Math.max(0, Math.min(ms, max)) : best;
    }

    void seek(long ms) {
        if (!prepared) return;
        ms = Math.max(0, Math.min(dur, ms));
        try {
            if (Build.VERSION.SDK_INT >= 26 && mp != null) mp.seekTo((int) ms, MediaPlayer.SEEK_CLOSEST);
            else vv.seekTo((int) ms);
        } catch (Throwable t) {
            try { vv.seekTo((int) ms); } catch (Throwable t2) {}
        }
        bar.pos = ms;
        bar.invalidate();
        tvPos.setText(fmt(ms));
    }

    void toggle() {
        if (!prepared || cutting) return;
        if (vv.isPlaying()) {
            vv.pause();
        } else {
            int p = vv.getCurrentPosition();
            if (p < s || p >= e - 100) seek(s);
            vv.start();
        }
        updIcon();
    }

    void updIcon() {
        boolean pl = prepared && vv.isPlaying();
        playIc.setType(pl ? IconView.PAUSE : IconView.PLAY);
        playBtn.animate().cancel();
        playBtn.animate().alpha(pl ? 0f : 1f).setDuration(160).start();
    }

    void tick() {
        if (closed) return;
        if (prepared && !dragging && !cutting) {
            int p = 0;
            try { p = vv.getCurrentPosition(); } catch (Throwable t) {}
            if (vv.isPlaying()) {
                if (p >= e) { vv.pause(); seek(s); updIcon(); }
                else { bar.pos = p; bar.invalidate(); tvPos.setText(fmt(p)); }
            }
        }
        bar.postDelayed(new Runnable() { public void run() { tick(); } }, (prepared && vv.isPlaying()) || dragging ? 60 : 250);
    }

    /** Muestra un cuadro del video mientras se arrastra (maximo uno cada 70 ms). */
    void previewSeek(long ms, boolean force) {
        long now = SystemClock.uptimeMillis();
        if (force || now - lastSeekAt > 70) { lastSeekAt = now; seek(ms); }
    }

    void onBar(int which, long ms, boolean fin) {
        if (which == 0) {
            s = Math.max(0, Math.min(ms, e - gap()));
            active = 0;
            if (fin) s = snap(s, e - gap());
            previewSeek(s, fin);
        } else if (which == 1) {
            e = Math.max(s + gap(), Math.min(ms, dur));
            active = 1;
            previewSeek(e, fin);
        } else {
            previewSeek(ms, fin);
        }
        if (prepared && vv.isPlaying() && which != 2) { vv.pause(); updIcon(); }
        refresh();
    }

    void nudge(long delta) {
        if (cutting) return;
        if (active == 0) {
            long old = s;
            long t = Math.max(0, Math.min(s + delta, e - gap()));
            long n = snap(t, e - gap());
            if (n == old && kf.length > 0) {
                // el cuadro clave mas cercano es el mismo: salta al anterior / siguiente
                long best = old;
                if (delta > 0) { for (int i = 0; i < kf.length; i++) if (kf[i] > old && kf[i] <= e - gap()) { best = kf[i]; break; } }
                else { for (int i = kf.length - 1; i >= 0; i--) if (kf[i] < old) { best = kf[i]; break; } }
                n = best;
            }
            s = n;
            seek(s);
        } else {
            e = Math.max(s + gap(), Math.min(e + delta, dur));
            seek(e);
        }
        refresh();
    }

    void setHere(int which) {
        if (cutting || !prepared) return;
        long p = vv.getCurrentPosition();
        if (which == 0) {
            if (p > e - gap()) { a.toast("El inicio tiene que quedar antes del final"); return; }
            s = snap(p, e - gap());
            active = 0;
            seek(s);
        } else {
            if (p < s + gap()) { a.toast("El final tiene que quedar después del inicio"); return; }
            e = Math.min(dur, p);
            active = 1;
        }
        refresh();
    }

    void refresh() {
        tvS.setText(fmt(s));
        tvE.setText(fmt(e));
        tvD.setText(fmt(e - s));
        tileS.setBackground(a.shape(active == 0 ? Theme.PRI_C : Theme.SURF3, 16));
        tileE.setBackground(a.shape(active == 1 ? Theme.PRI_C : Theme.SURF3, 16));
        long est = (long) (file.length() * ((double) (e - s) / dur));
        tvInfo.setText("Quedará de " + fmt(e - s) + " · ≈ " + size(est));
        bar.s = s;
        bar.e = e;
        bar.invalidate();
    }

    // ---------------------------------------------------------------- guardar

    void askSave(final boolean replace) {
        if (cutting) return;
        if (e - s < 500) { a.toast("El recorte es muy corto"); return; }
        if (!replace) { go(false); return; }
        a.dlg("¿Reemplazar el original?",
                "El video original se sustituye por el recorte y lo que quitaste no se puede recuperar. Si ya lo habías guardado en la galería, esa copia no cambia.",
                null, "Reemplazar", true, new Runnable() { public void run() { go(true); } });
    }

    void go(boolean wanted) {
        // un video de la carpeta del teléfono no se reemplaza: el recorte se guarda como copia en RecLite
        final boolean replace = wanted && !Folder.external(file);
        cutting = true;
        try { if (vv.isPlaying()) vv.pause(); } catch (Throwable t) {}
        updIcon();
        d.setCancelable(false);
        saveBox.setVisibility(View.GONE);
        progBox.setVisibility(View.VISIBLE);
        pb.setProgress(0);
        final long su = s * 1000, eu = e * 1000;
        new Thread(new Runnable() {
            public void run() {
                String n = file.getName();
                String base = n.substring(0, n.length() - 4);
                File dir = file.getParentFile();
                File o;
                if (replace) {
                    o = new File(dir, base + "_tmp.trim");
                } else {
                    o = new File(dir, base + "_recorte.mp4");
                    int k = 2;
                    while (o.exists()) o = new File(dir, base + "_recorte" + (k++) + ".mp4");
                }
                final File outF = o;
                boolean ok = Trim.cut(file, outF, su, eu, new Trim.Prog() {
                    public void on(final int pct) {
                        a.runOnUiThread(new Runnable() {
                            public void run() {
                                if (closed) return;
                                pb.setProgress(pct);
                                tvProg.setText("Recortando… " + pct + " %");
                            }
                        });
                    }
                });
                File result = outF;
                boolean replaced = false;
                if (ok && replace) {
                    // se cambia el original solo cuando el recorte ya quedó bien escrito
                    if (outF.length() > 0 && file.delete() && outF.renameTo(file)) { result = file; replaced = true; }
                    else {
                        File alt = new File(file.getParentFile(), file.getName().substring(0, file.getName().length() - 4) + "_recorte.mp4");
                        int k = 2;
                        while (alt.exists()) alt = new File(file.getParentFile(), file.getName().substring(0, file.getName().length() - 4) + "_recorte" + (k++) + ".mp4");
                        if (outF.exists() && outF.renameTo(alt)) result = alt; else ok = false;
                    }
                }
                if (!ok) outF.delete();
                final boolean fok = ok, frep = replaced;
                final File fres = result;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        cutting = false;
                        if (fok) {
                            if (!closed) d.dismiss();
                            if (cb != null) cb.saved(fres, frep);
                        } else if (!closed) {
                            d.setCancelable(true);
                            progBox.setVisibility(View.GONE);
                            saveBox.setVisibility(View.VISIBLE);
                            a.toast("No se pudo recortar este video");
                        }
                    }
                });
            }
        }, "rl-trim-cut").start();
    }

    // ---------------------------------------------------------------- linea de tiempo

    class TrimBar extends View {
        final Bitmap[] th = new Bitmap[THUMBS];
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final Rect src = new Rect(), dst = new Rect();
        final float hw = dp(14);
        long s = 0, e = dur, pos = 0;
        int drag = -1;

        TrimBar() { super(a); }

        final long[] born = new long[THUMBS];
        final Paint tp = new Paint(Paint.FILTER_BITMAP_FLAG);

        /** La miniatura aparece con un fundido corto en vez de saltar de golpe. */
        void setThumb(int i, Bitmap b) { th[i] = b; born[i] = SystemClock.uptimeMillis(); invalidate(); }

        void recycle() {
            for (int i = 0; i < th.length; i++) th[i] = null;
        }

        float xOf(long ms) { return hw + (getWidth() - 2 * hw) * ms / (float) dur; }

        long msOf(float x) {
            float w = getWidth() - 2 * hw;
            if (w <= 0) return 0;
            return Math.max(0, Math.min(dur, Math.round((x - hw) / w * dur)));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float x0 = hw, x1 = w - hw;
            float top = dp(4), bot = h - dp(4);
            // miniaturas
            float cw = (x1 - x0) / THUMBS;
            boolean fading = false;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.SURF3);
            c.save();
            rf.set(x0, top, x1, bot);
            c.clipRect(rf);
            c.drawRect(rf, p);
            for (int i = 0; i < THUMBS; i++) {
                Bitmap b = th[i];
                if (b == null) continue;
                float l = x0 + i * cw;
                float cwr = cw, chh = bot - top;
                float ar = cwr / chh;
                int bw = b.getWidth(), bh = b.getHeight();
                int sw = bw, sh = bh;
                if (bw / (float) bh > ar) sw = Math.round(bh * ar); else sh = Math.round(bw / ar);
                src.set((bw - sw) / 2, (bh - sh) / 2, (bw - sw) / 2 + sw, (bh - sh) / 2 + sh);
                dst.set(Math.round(l), Math.round(top), Math.round(l + cw) + 1, Math.round(bot));
                long age = SystemClock.uptimeMillis() - born[i];
                if (age < 240) { tp.setAlpha((int) (255 * age / 240f)); fading = true; } else tp.setAlpha(255);
                c.drawBitmap(b, src, dst, tp);
            }
            float xs = xOf(s), xe = xOf(e);
            // zonas descartadas (oscurecidas)
            p.setColor(0xB8000000);
            c.drawRect(x0, top, xs, bot, p);
            c.drawRect(xe, top, x1, bot, p);
            c.restore();
            // marco de la seleccion
            p.setColor(Theme.PRI);
            c.drawRect(xs, top, xe, top + dp(3), p);
            c.drawRect(xs, bot - dp(3), xe, bot, p);
            // manijas
            rf.set(xs - hw, 0, xs + dp(2), h);
            c.drawRoundRect(rf, dp(8), dp(8), p);
            rf.set(xe - dp(2), 0, xe + hw, h);
            c.drawRoundRect(rf, dp(8), dp(8), p);
            p.setColor(Theme.ON_PRI);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(2));
            float gy = h / 2f;
            c.drawLine(xs - hw / 2f, gy - dp(8), xs - hw / 2f, gy + dp(8), p);
            c.drawLine(xe + hw / 2f, gy - dp(8), xe + hw / 2f, gy + dp(8), p);
            if (fading) postInvalidateOnAnimation();
            // linea de reproduccion
            if (pos >= s && pos <= e) {
                float px = xOf(pos);
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(dp(3));
                c.drawLine(px, dp(1), px, h - dp(1), p);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent ev) {
            if (cutting) return true;
            float x = ev.getX();
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float ds = Math.abs(x - (xOf(s) - hw / 2f)), de = Math.abs(x - (xOf(e) + hw / 2f));
                    float slop = dp(28);
                    if (ds <= slop && ds <= de) drag = 0;
                    else if (de <= slop) drag = 1;
                    else drag = 2;
                    dragging = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    move(x, false);
                    return true;
                }
                case MotionEvent.ACTION_MOVE:
                    if (drag >= 0) move(x, false);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (drag >= 0) move(x, true);
                    drag = -1;
                    dragging = false;
                    return true;
            }
            return true;
        }

        void move(float x, boolean fin) {
            long ms;
            if (drag == 0) ms = msOf(x + hw / 2f);
            else if (drag == 1) ms = msOf(x - hw / 2f);
            else ms = msOf(x);
            onBar(drag, ms, fin);
        }
    }
}
