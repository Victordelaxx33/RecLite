/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

/**
 * Visor de capturas a pantalla completa: zoom con los dedos, un toque esconde / muestra los botones,
 * y abajo Editar, Compartir y Borrar. Carga la imagen reducida si es enorme (poca RAM) y la suelta al salir.
 */
public class ShotViewer extends Activity {
    static final String PATH = "path";
    static final int REQ_EDIT = 91, BG = 0xFF0B0B0D;

    File f;
    FrameLayout root;
    ZoomView zv;
    LinearLayout top, bot;
    TextView tvName, tvInfo;
    Bitmap bmp;
    boolean bars = true, dead;
    int loadId;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ShotUi.theme(this);
        String p = getIntent().getStringExtra(PATH);
        if (p == null) { finish(); return; }
        f = Folder.file(this, p);
        if (!f.exists()) { finish(); return; }
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(BG));      // fondo oscuro desde el primer cuadro: sin destello gris mientras carga la imagen
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(BG);
            w.setNavigationBarColor(BG);
        }
        build();
        load();
    }

    int dp(float v) { return ShotUi.dp(this, v); }

    void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        zv = new ZoomView(this);
        zv.setOnTapListener(new Runnable() { public void run() { toggleBars(); } });
        root.addView(zv, new FrameLayout.LayoutParams(-1, -1));

        // ----- barra de arriba
        top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(12), dp(10), dp(16), dp(22));
        GradientDrawable sc = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xCC000000, 0x00000000});
        top.setBackground(sc);
        FrameLayout back = ShotUi.iconBtn(this, IconView.CLOSE, 0xFFFFFFFF, 0x33FFFFFF, 44, 20);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        top.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tvName = ShotUi.tv(this, f.getName(), 15, 0xFFFFFFFF, 1);
        tvName.setSingleLine(true);
        tvName.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tvInfo = ShotUi.tv(this, " ", 12, 0xB3FFFFFF, 0);
        tt.addView(tvName);
        tt.addView(tvInfo);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = dp(12);
        top.addView(tt, tp);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        root.addView(top, tlp);

        // ----- barra de abajo: Editar · Compartir · Borrar
        bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setGravity(Gravity.CENTER);
        bot.setPadding(dp(8), dp(4), dp(8), dp(4));
        bot.setBackground(ShotUi.shape(this, Theme.SURF3, 30));
        if (android.os.Build.VERSION.SDK_INT >= 21) bot.setElevation(dp(6));
        LinearLayout ed = ShotUi.tile(this, IconView.EDIT, "Editar", Theme.PRI, Theme.TXT);
        LinearLayout ga = ShotUi.tile(this, IconView.IMAGE, "Galería", Theme.TXT, Theme.TXT);
        LinearLayout sh = ShotUi.tile(this, IconView.SHARE, "Compartir", Theme.TXT, Theme.TXT);
        LinearLayout de = ShotUi.tile(this, IconView.TRASH, "Borrar", Theme.REC_SOFT, Theme.TXT);
        ed.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { edit(); } });
        ga.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toGallery(); } });
        sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { share(); } });
        de.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askDelete(); } });
        bot.addView(ed, new LinearLayout.LayoutParams(0, -2, 1));
        bot.addView(ga, new LinearLayout.LayoutParams(0, -2, 1));
        bot.addView(sh, new LinearLayout.LayoutParams(0, -2, 1));
        bot.addView(de, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        blp.leftMargin = dp(16);
        blp.rightMargin = dp(16);
        blp.bottomMargin = dp(14);
        root.addView(bot, blp);
        setContentView(root);
        // los botones entran deslizándose un poco, una sola vez
        top.setAlpha(0f);
        top.setTranslationY(-dp(12));
        top.animate().alpha(1f).translationY(0).setStartDelay(60).setDuration(300).setInterpolator(Theme.OUT).start();
        bot.setAlpha(0f);
        bot.setTranslationY(dp(20));
        bot.animate().alpha(1f).translationY(0).setStartDelay(100).setDuration(320).setInterpolator(Theme.OUT).start();
    }

    // ---------- carga ----------

    /** Decodifica reduciendo si hace falta (máx. ~12 millones de píxeles) y fuera del hilo de la interfaz. */
    void load() {
        final int id = ++loadId;
        final File file = f;
        Media.EX.execute(new Runnable() {
            public void run() {
                Bitmap out = null;
                int ow = 0, oh = 0;
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    Folder.decode(file, o);
                    ow = o.outWidth;
                    oh = o.outHeight;
                    int sm = 1;
                    while ((long) (ow / sm) * (oh / sm) > 6000000L) sm *= 2;
                    BitmapFactory.Options d = new BitmapFactory.Options();
                    d.inSampleSize = sm;
                    out = Folder.decode(file, d);
                } catch (Throwable e) { Diag.err("shot.view", e); }
                final Bitmap res = out;
                final int fw = ow, fh = oh;
                Media.UI.post(new Runnable() {
                    public void run() {
                        if (dead || id != loadId) { if (res != null) res.recycle(); return; }
                        if (res == null) { Pill.show(ShotViewer.this, "No se pudo abrir la captura", false); finish(); return; }
                        Bitmap old = bmp;
                        bmp = res;
                        zv.setBitmap(res);
                        if (old != null) old.recycle();
                        tvName.setText(file.getName());
                        tvInfo.setText(fw + " × " + fh + "  ·  " + Media.bytes(file.length()));
                        // la imagen aparece con un acercamiento corto (solo alpha + escala: va por la GPU, sin trabajo extra)
                        zv.setAlpha(0f);
                        zv.setScaleX(0.88f);
                        zv.setScaleY(0.88f);
                        // crece desde un poco más chica y se asienta con un rebote suave; withLayer() la pasa a la GPU como una textura durante la animación
                        zv.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(420)
                                .setInterpolator(new android.view.animation.OvershootInterpolator(0.8f)).withLayer().start();
                    }
                });
            }
        });
    }

    // ---------- barras ----------

    void toggleBars() {
        bars = !bars;
        float a = bars ? 1f : 0f;
        top.animate().alpha(a).translationY(bars ? 0 : -dp(16)).setDuration(200).setInterpolator(Theme.OUT).start();
        bot.animate().alpha(a).translationY(bars ? 0 : dp(24)).setDuration(200).setInterpolator(Theme.OUT).start();
        top.setClickable(bars);
        bot.setClickable(bars);
        for (int i = 0; i < bot.getChildCount(); i++) bot.getChildAt(i).setEnabled(bars);
        for (int i = 0; i < top.getChildCount(); i++) top.getChildAt(i).setEnabled(bars);
    }

    // ---------- acciones ----------

    void edit() {
        try {
            Intent i = new Intent(this, ShotEditor.class);
            i.putExtra(PATH, f.getAbsolutePath());
            startActivityForResult(i, REQ_EDIT);
        } catch (Throwable e) { Diag.err("shot.edit", e); }
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req == REQ_EDIT && res == RESULT_OK && d != null) {
            String p = d.getStringExtra(PATH);
            if (p != null) {
                f = Folder.file(this, p);
                Shots.CACHE.evictAll();
                setResult(RESULT_OK);
                load();
                Pill.show(this, "Captura guardada", false);
            }
        }
    }

    /** Guarda una copia en la galería del teléfono (Pictures/GrabaPantalla), sin duplicar si ya está. */
    void toGallery() {
        if (!Media.canExport(this)) {
            if (android.os.Build.VERSION.SDK_INT >= 23) requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 3);
            Pill.show(this, "Concede el permiso y vuelve a intentarlo", false);
            return;
        }
        final File file = f;
        final android.content.Context app = getApplicationContext();
        Media.EX.execute(new Runnable() {
            public void run() {
                final int r = Shots.toGalleryOnce(app, file);
                Media.UI.post(new Runnable() {
                    public void run() {
                        if (dead) return;
                        Pill.show(ShotViewer.this, r == 1 ? "Guardada en la galería" : r == 0 ? "Ya estaba en la galería" : "No se pudo guardar", false);
                    }
                });
            }
        });
    }

    void share() {
        try {
            Uri u = Shots.uri(f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(f.getName().endsWith(".jpg") ? "image/jpeg" : "image/png");
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.setClipData(ClipData.newRawUri("captura", u));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, L.tr("Compartir captura")));
        } catch (Throwable e) { Pill.show(this, "No se pudo compartir", false); }
    }

    void askDelete() {
        ShotUi.dialog(this, "¿Borrar captura?", Folder.external(f) ? "Este archivo está en tu carpeta del teléfono: se borrará del almacenamiento."
                        : "Se borra solo desde RecLite. Si la tienes en la galería, esa copia NO se borra.",
                new String[]{"Borrar", "Cancelar"}, new int[]{3, 2},
                new Runnable[]{new Runnable() { public void run() { doDelete(); } }, null});
    }

    void doDelete() {
        if (f.delete()) Folder.hide(f);
        Shots.CACHE.evictAll();
        setResult(RESULT_OK);
        Pill.show(this, "Captura borrada", false);
        finish();
    }

    // ---------- ciclo de vida ----------

    @Override protected void onResume() {
        super.onResume();
        FloatService.appVisible = true;      // la bola no se pone encima del visor
        FloatService.visibility();
    }

    @Override protected void onPause() {
        FloatService.appVisible = false;
        FloatService.visibility();
        super.onPause();
    }

    @Override public void finish() {
        super.finish();
        int out = 0;
        try { out = getResources().getIdentifier("shot_out", "anim", getPackageName()); } catch (Throwable e) {}
        overridePendingTransition(0, out != 0 ? out : android.R.anim.fade_out);
    }

    @Override protected void onDestroy() {
        dead = true;
        if (zv != null) zv.setBitmap(null);
        if (bmp != null) { bmp.recycle(); bmp = null; }
        super.onDestroy();
    }
}
