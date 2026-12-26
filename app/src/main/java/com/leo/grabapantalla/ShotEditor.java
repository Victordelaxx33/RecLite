/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;

/**
 * Mini editor de fotos para las capturas: DIBUJAR (pincel, marcador, 6 colores, grosor) y RECORTAR (recuadro libre),
 * con Deshacer. Al guardar: «Guardar copia» (el original no se toca) o «Reemplazar original».
 */
public class ShotEditor extends Activity {
    static final int[] COLORS = {0xFFE5484D, 0xFFFFD60A, 0xFF30D158, 0xFF0A84FF, 0xFFFFFFFF, 0xFF111216};
    static final int BG_CANVAS = 0xFF0B0B0D;

    File src;
    EditView ev;
    FrameLayout root, undoBtn, saveBtn, fillBtn, penBtn, markBtn, saving;
    TextView tabDraw, tabCrop;
    LinearLayout drawPanel, cropPanel, dock;
    View topBar;
    GradientDrawable[] dots = new GradientDrawable[COLORS.length];
    View[] dotViews = new View[COLORS.length];
    TextView[] chips;
    int sel = 0;
    boolean dead, busy;

    /** Plantillas de recorte: nombre, proporción ancho/alto (0 = libre, -1 = sin barras del sistema). */
    static final String[] CH_N = {"Libre", "Sin barras", "1:1", "4:5", "3:4", "9:16", "16:9", "4:3", "3:2"};
    static final float[] CH_R = {0f, -1f, 1f, 4f / 5f, 3f / 4f, 9f / 16f, 16f / 9f, 4f / 3f, 3f / 2f};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShotUi.theme(this);
        String p = getIntent().getStringExtra(ShotViewer.PATH);
        if (p == null || !Folder.file(this, p).exists()) { finish(); return; }
        src = Folder.file(this, p);
        Window w = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(Theme.BG);
            w.setNavigationBarColor(Theme.BG);
        }
        build();
        load();
    }

    int dp(float v) { return ShotUi.dp(this, v); }

    FrameLayout.LayoutParams fl(int w, int h, int gravity) { return new FrameLayout.LayoutParams(w, h, gravity); }

    void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Theme.BG);

        // ----- lienzo a todo el tamaño: la imagen se ajusta al espacio libre entre la barra de arriba y el panel de abajo
        ev = new EditView(this);
        ev.setBackgroundColor(Theme.BG);
        ev.setOnChange(new Runnable() { public void run() { refresh(); } });
        root.addView(ev, new FrameLayout.LayoutParams(-1, -1));

        // ----- arriba: ✕ · [Dibujar | Recortar] · deshacer · guardar (botones sueltos, sin franja)
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(10), dp(8), dp(10), dp(6));
        FrameLayout x = ShotUi.iconBtn(this, IconView.CLOSE, Theme.TXT, Theme.SURF3, 44, 20);
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
        top.addView(x, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(ShotUi.shape(this, Theme.SURF2, 24));
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        tabDraw = tab("Dibujar", true);
        tabCrop = tab("Recortar", false);
        tabDraw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setMode(EditView.DRAW); } });
        tabCrop.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setMode(EditView.CROP); } });
        seg.addView(tabDraw, new LinearLayout.LayoutParams(0, -1, 1));
        seg.addView(tabCrop, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams sgp = new LinearLayout.LayoutParams(0, dp(44), 1);
        sgp.leftMargin = dp(8);
        top.addView(seg, sgp);
        undoBtn = ShotUi.iconBtn(this, IconView.UNDO, Theme.TXT, Theme.SURF3, 44, 20);
        undoBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!busy) ev.undo(); } });
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(dp(44), dp(44));
        up.leftMargin = dp(8);
        top.addView(undoBtn, up);
        saveBtn = ShotUi.iconBtn(this, IconView.CHECK, Theme.ON_PRI, Theme.PRI, 44, 22);
        saveBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askSave(); } });
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(dp(44), dp(44));
        svp.leftMargin = dp(8);
        top.addView(saveBtn, svp);
        topBar = top;
        root.addView(top, fl(-1, -2, Gravity.TOP));

        // ----- abajo: panel compacto flotante
        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackground(ShotUi.shape(this, Theme.SURF2, 28));
        dock.setPadding(dp(12), dp(10), dp(12), dp(10));

        // dibujar: pincel · marcador · llenar ancho · 6 colores / grosor
        drawPanel = new LinearLayout(this);
        drawPanel.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        penBtn = ShotUi.iconBtn(this, IconView.EDIT, Theme.ON_PRI, Theme.PRI, 40, 20);
        markBtn = ShotUi.iconBtn(this, IconView.MARKER, Theme.TXT, Theme.SURF3, 40, 20);
        fillBtn = ShotUi.iconBtn(this, IconView.SCALE, Theme.TXT, Theme.SURF3, 40, 20);
        penBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setMarker(false); } });
        markBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setMarker(true); } });
        fillBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggleFill(); } });
        r1.addView(penBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout.LayoutParams mbp = new LinearLayout.LayoutParams(dp(40), dp(40));
        mbp.leftMargin = dp(6);
        r1.addView(markBtn, mbp);
        LinearLayout.LayoutParams fbp = new LinearLayout.LayoutParams(dp(40), dp(40));
        fbp.leftMargin = dp(6);
        r1.addView(fillBtn, fbp);
        for (int i = 0; i < COLORS.length; i++) {
            final int k = i;
            FrameLayout cell = new FrameLayout(this);
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(COLORS[i]);
            dot.setBackground(g);
            dots[i] = g;
            dotViews[i] = dot;
            cell.addView(dot, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pick(k); } });
            ShotUi.press(cell);
            r1.addView(cell, new LinearLayout.LayoutParams(0, dp(40), 1));
        }
        drawPanel.addView(r1, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        TextView gl = ShotUi.tv(this, "Grosor", 13, Theme.TXT2, 1);
        r2.addView(gl, new LinearLayout.LayoutParams(-2, -2));
        SeekBar sb = new SeekBar(this);
        sb.setMax(100);
        sb.setProgress(35);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.PRI | 0xFF000000));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Theme.PRI | 0xFF000000));
        }
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { ev.setWidthP(p); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        r2.addView(sb, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
        r2p.topMargin = dp(2);
        drawPanel.addView(r2, r2p);
        dock.addView(drawPanel, new LinearLayout.LayoutParams(-1, -2));

        // recortar: plantillas (se deslizan) · restablecer / aplicar
        cropPanel = new LinearLayout(this);
        cropPanel.setOrientation(LinearLayout.VERTICAL);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout cr0 = new LinearLayout(this);
        cr0.setOrientation(LinearLayout.HORIZONTAL);
        chips = new TextView[CH_N.length];
        for (int i = 0; i < CH_N.length; i++) {
            final int k = i;
            TextView c = ShotUi.tv(this, CH_N[i], 13, Theme.TXT2, 1);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(16), 0, dp(16), 0);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { template(k); } });
            ShotUi.press(c);
            chips[i] = c;
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, dp(38));
            if (i > 0) cp.leftMargin = dp(8);
            cr0.addView(c, cp);
        }
        hs.addView(cr0, new FrameLayout.LayoutParams(-2, -2));
        cropPanel.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout cr = new LinearLayout(this);
        cr.setOrientation(LinearLayout.HORIZONTAL);
        TextView rs = ShotUi.tv(this, "Restablecer", 15, Theme.PRI, 1);
        rs.setGravity(Gravity.CENTER);
        rs.setBackground(ShotUi.rip(this, Theme.SURF3, 24));
        rs.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ev.resetCrop(); selChip(0); } });
        ShotUi.press(rs);
        TextView ap = ShotUi.tv(this, "Aplicar recorte", 15, Theme.ON_PRI, 1);
        ap.setGravity(Gravity.CENTER);
        ap.setBackground(ShotUi.rip(this, Theme.PRI, 24));
        ap.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { applyCrop(); } });
        ShotUi.press(ap);
        cr.addView(rs, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams app = new LinearLayout.LayoutParams(0, dp(46), 1.3f);
        app.leftMargin = dp(10);
        cr.addView(ap, app);
        LinearLayout.LayoutParams crp = new LinearLayout.LayoutParams(-1, -2);
        crp.topMargin = dp(10);
        cropPanel.addView(cr, crp);
        cropPanel.setVisibility(View.GONE);
        dock.addView(cropPanel, new LinearLayout.LayoutParams(-1, -2));
        if (android.os.Build.VERSION.SDK_INT >= 21) dock.setElevation(dp(4));
        FrameLayout.LayoutParams dlp = fl(-1, -2, Gravity.BOTTOM);
        dlp.setMargins(dp(10), 0, dp(10), dp(10));
        root.addView(dock, dlp);

        // la imagen se ajusta al espacio que dejan la barra y el panel
        View.OnLayoutChangeListener ll = new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (root.getHeight() > 0) ev.setInsets(topBar.getBottom(), root.getHeight() - dock.getTop() + dp(2));
            }
        };
        dock.addOnLayoutChangeListener(ll);
        topBar.addOnLayoutChangeListener(ll);

        // ----- cubierta mientras guarda
        saving = new FrameLayout(this);
        saving.setBackgroundColor(0x99000000);
        saving.setClickable(true);
        saving.setVisibility(View.GONE);
        TextView sv = ShotUi.tv(this, "Guardando…", 15, Theme.TXT, 1);
        sv.setPadding(dp(24), dp(14), dp(24), dp(14));
        sv.setBackground(ShotUi.shape(this, Theme.SURF3, 28));
        saving.addView(sv, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        root.addView(saving, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        pick(0);
        selChip(0);
        refresh();
    }

    TextView tab(String s, boolean on) {
        TextView t = ShotUi.tv(this, s, 14, on ? Theme.ON_PRI : Theme.TXT2, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), 0, dp(8), 0);
        if (on) t.setBackground(ShotUi.shape(this, Theme.PRI, 20));
        ShotUi.press(t);
        return t;
    }

    void setMode(int md) {
        if (ev.mode() == md) return;
        ev.setMode(md);
        boolean d = md == EditView.DRAW;
        tabDraw.setTextColor(d ? Theme.ON_PRI : Theme.TXT2);
        tabCrop.setTextColor(d ? Theme.TXT2 : Theme.ON_PRI);
        tabDraw.setBackground(d ? ShotUi.shape(this, Theme.PRI, 20) : null);
        tabCrop.setBackground(d ? null : ShotUi.shape(this, Theme.PRI, 20));
        drawPanel.setVisibility(d ? View.VISIBLE : View.GONE);
        cropPanel.setVisibility(d ? View.GONE : View.VISIBLE);
        if (!d) selChip(0);
        paintFill();
    }

    void setMarker(boolean mk) {
        ev.setMarker(mk);
        penBtn.setBackground(ShotUi.rip(this, mk ? Theme.SURF3 : Theme.PRI, 20));
        ((IconView) penBtn.getChildAt(0)).setColor(mk ? Theme.TXT : Theme.ON_PRI);
        markBtn.setBackground(ShotUi.rip(this, mk ? Theme.PRI : Theme.SURF3, 20));
        ((IconView) markBtn.getChildAt(0)).setColor(mk ? Theme.ON_PRI : Theme.TXT);
    }

    void toggleFill() {
        if (!ev.toggleFill()) { Pill.show(this, "La captura ya llena el ancho", false); return; }
        paintFill();
    }

    void paintFill() {
        boolean on = ev.isFilled();
        fillBtn.setBackground(ShotUi.rip(this, on ? Theme.PRI : Theme.SURF3, 20));
        ((IconView) fillBtn.getChildAt(0)).setColor(on ? Theme.ON_PRI : Theme.TXT);
    }

    void pick(int k) {
        sel = k;
        ev.setColor(COLORS[k]);
        for (int i = 0; i < COLORS.length; i++) {
            boolean on = i == k;
            dots[i].setStroke(on ? dp(3) : dp(1), on ? (Theme.PRI | 0xFF000000) : (Theme.OUTLINE | 0xFF000000));
            dotViews[i].animate().scaleX(on ? 1.18f : 1f).scaleY(on ? 1.18f : 1f).setDuration(160).setInterpolator(Theme.OUT).start();
        }
    }

    /** Plantilla de recorte elegida. */
    void template(int k) {
        float r = CH_R[k];
        if (r < 0) ev.cropBars();
        else if (r == 0) ev.setAspect(0);
        else ev.setAspect(r);
        selChip(k);
    }

    void selChip(int k) {
        if (chips == null) return;
        for (int i = 0; i < chips.length; i++) {
            boolean on = i == k;
            chips[i].setTextColor(on ? Theme.ON_PRI : Theme.TXT2);
            chips[i].setBackground(ShotUi.shape(this, on ? Theme.PRI : Theme.SURF3, 19));
        }
    }

    void refresh() {
        boolean u = ev != null && ev.canUndo();
        undoBtn.setAlpha(u ? 1f : 0.4f);
        saveBtn.setAlpha(u ? 1f : 0.5f);
    }

    void applyCrop() {
        if (ev.applyCrop()) { Pill.show(this, "Recortado", false); selChip(0); paintFill(); }
        else Pill.show(this, "Mueve el recuadro para recortar", false);
    }

    // ---------- carga ----------

    void load() {
        final File file = src;
        Media.EX.execute(new Runnable() {
            public void run() {
                Bitmap out = null;
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    Folder.decode(file, o);
                    int sm = 1;
                    while ((long) (o.outWidth / sm) * (o.outHeight / sm) > 6000000L) sm *= 2;
                    BitmapFactory.Options d = new BitmapFactory.Options();
                    d.inSampleSize = sm;
                    d.inMutable = false;
                    out = Folder.decode(file, d);
                } catch (Throwable e) { Diag.err("shot.editload", e); }
                final Bitmap res = out;
                Media.UI.post(new Runnable() {
                    public void run() {
                        if (dead) { if (res != null) res.recycle(); return; }
                        if (res == null) { Pill.show(ShotEditor.this, "No se pudo abrir la captura", false); finish(); return; }
                        ev.setBitmap(res);
                        ev.setAlpha(0f);
                        ev.animate().alpha(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();
                    }
                });
            }
        });
    }

    // ---------- guardar / salir ----------

    void askSave() {
        if (busy) return;
        if (!ev.hasChanges()) { Pill.show(this, "No hiciste cambios", false); return; }
        ShotUi.dialog(this, "Guardar captura", "«Guardar copia» deja la captura original como está. «Reemplazar original» la sustituye (la copia de la galería no cambia).",
                new String[]{"Guardar copia", "Reemplazar original", "Cancelar"}, new int[]{0, 1, 2},
                new Runnable[]{new Runnable() { public void run() { save(false); } }, new Runnable() { public void run() { save(true); } }, null});
    }

    void save(final boolean replace) {
        busy = true;
        saving.setVisibility(View.VISIBLE);
        saving.setAlpha(0f);
        saving.animate().alpha(1f).setStartDelay(0).setDuration(160).start();
        final Bitmap out;
        try { out = ev.render(); } catch (Throwable e) { Diag.err("shot.render", e); fail(); return; }
        final boolean same = out == ev.base;
        final Context app = getApplicationContext();
        Media.EX.execute(new Runnable() {
            public void run() {
                File res = null;
                try {
                    if (replace && !Folder.external(src)) res = overwrite(src, out);
                    else res = Shots.save(app, out);
                } catch (Throwable e) { Diag.err("shot.save2", e); }
                if (!same) out.recycle();
                final File r = res;
                Media.UI.post(new Runnable() {
                    public void run() {
                        if (dead) return;
                        if (r == null) { fail(); return; }
                        Shots.CACHE.evictAll();
                        Intent i = new Intent();
                        i.putExtra(ShotViewer.PATH, r.getAbsolutePath());
                        setResult(RESULT_OK, i);
                        finish();
                    }
                });
            }
        });
    }

    /** Escribe a un archivo temporal y lo cambia por el original: si algo falla, el original no se pierde. */
    static File overwrite(File f, Bitmap b) throws Exception {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        FileOutputStream o = new FileOutputStream(tmp);
        boolean jpg = f.getName().endsWith(".jpg");
        try { b.compress(jpg ? Bitmap.CompressFormat.JPEG : Bitmap.CompressFormat.PNG, jpg ? 95 : 100, o); } finally { o.close(); }
        if (tmp.length() == 0 || (f.exists() && !f.delete()) || !tmp.renameTo(f)) { tmp.delete(); return null; }
        return f;
    }

    void fail() {
        busy = false;
        saving.setVisibility(View.GONE);
        Pill.show(this, "No se pudo guardar", false);
    }

    void close() {
        if (busy) return;
        if (!ev.hasChanges()) { finish(); return; }
        ShotUi.dialog(this, "¿Descartar cambios?", "Lo que dibujaste o recortaste no se va a guardar.",
                new String[]{"Descartar", "Seguir editando"}, new int[]{3, 1},
                new Runnable[]{new Runnable() { public void run() { finish(); } }, null});
    }

    @Override public void onBackPressed() { close(); }

    @Override protected void onResume() {
        super.onResume();
        FloatService.appVisible = true;
        FloatService.visibility();
    }

    @Override protected void onPause() {
        FloatService.appVisible = false;
        FloatService.visibility();
        super.onPause();
    }

    @Override public void finish() {
        super.finish();
        overridePendingTransition(0, android.R.anim.fade_out);
    }

    @Override protected void onDestroy() {
        dead = true;
        super.onDestroy();
    }
}
