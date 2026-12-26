/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Piezas de interfaz compartidas por el visor y el editor de capturas (mismo tema y mismas fuentes que el resto de la app). */
final class ShotUi {
    static final int WRAP = -2, MATCH = -1;

    private ShotUi() {}

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable shape(Context c, int fill, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, rDp));
        return g;
    }

    static Drawable rip(Context c, int fill, float rDp) {
        return new RippleDrawable(ColorStateList.valueOf(Theme.RIPPLE), shape(c, fill, rDp), shape(c, 0xFF000000, rDp));
    }

    /** style: 0 normal, 1 medio, 2 fino */
    static TextView tv(Context c, String s, int size, int color, int style) {
        TextView v = new L.LT(c);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        Fonts.init(c);
        v.setTypeface(style == 1 ? (size >= 22 ? Fonts.bold : Fonts.semi) : (style == 2 ? Fonts.light : Fonts.reg));
        return v;
    }

    /** Efecto de hundirse al tocar (no consume el toque). */
    static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.94f).scaleY(0.94f).setStartDelay(0).setDuration(100).setInterpolator(Theme.OUT).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(300).setInterpolator(Theme.OUT).start();
                return false;
            }
        });
    }

    /** Botón redondo con un icono dentro. El IconView es el hijo 0. */
    static FrameLayout iconBtn(Context c, int icon, int iconColor, int bg, int sizeDp, int iconDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(rip(c, bg, sizeDp / 2f));
        f.addView(new IconView(c, icon, iconColor), new FrameLayout.LayoutParams(dp(c, iconDp), dp(c, iconDp), Gravity.CENTER));
        press(f);
        return f;
    }

    /** Botón con icono arriba y texto abajo. El IconView es el hijo 0 y el TextView el hijo 1. */
    static LinearLayout tile(Context c, int icon, String label, int iconColor, int textColor) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(c, 6), dp(c, 10), dp(c, 6), dp(c, 8));
        l.setBackground(rip(c, 0, 22));
        l.addView(new IconView(c, icon, iconColor), new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        TextView t = tv(c, label, 12, textColor, 1);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tp.topMargin = dp(c, 4);
        l.addView(t, tp);
        press(l);
        return l;
    }

    /** Diálogo con botones apilados. styles: 0 principal, 1 tonal, 2 texto, 3 peligro. */
    static void dialog(Activity a, String title, String msg, String[] labels, int[] styles, final Runnable[] acts) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 24), dp(a, 24), dp(a, 24), dp(a, 16));
        box.setBackground(shape(a, Theme.SURF3, 28));
        box.addView(tv(a, title, 20, Theme.TXT, 0));
        if (msg != null) {
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(MATCH, WRAP);
            mp.topMargin = dp(a, 10);
            box.addView(tv(a, msg, 14, Theme.TXT2, 0), mp);
        }
        for (int i = 0; i < labels.length; i++) {
            final int k = i;
            int st = styles[i];
            int fg = st == 0 ? Theme.ON_PRI : st == 1 ? Theme.ON_SEC_C : st == 3 ? Theme.ON_REC_C : Theme.PRI;
            int bg = st == 0 ? Theme.PRI : st == 1 ? Theme.SEC_C : st == 3 ? Theme.REC_C : 0;
            TextView b = tv(a, labels[i], 15, fg, 1);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(a, 16), dp(a, 13), dp(a, 16), dp(a, 13));
            b.setBackground(rip(a, bg, 24));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    if (acts != null && k < acts.length && acts[k] != null) acts[k].run();
                }
            });
            press(b);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(MATCH, WRAP);
            bp.topMargin = dp(a, i == 0 ? 20 : 8);
            box.addView(b, bp);
        }
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.9f);
        box.setScaleY(0.9f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();
    }

    static void theme(Activity a) {
        try {
            android.content.SharedPreferences sp = a.getSharedPreferences("cfg", 0);
            Theme.init(a, Cfg.get(sp, Cfg.THM_I), Cfg.get(sp, Cfg.AMO_I) == 1, Cfg.get(sp, Cfg.MOD_I));
        } catch (Throwable e) { Diag.err("shot.theme", e); }
        L.init(a);
        Fonts.init(a);
    }
}
