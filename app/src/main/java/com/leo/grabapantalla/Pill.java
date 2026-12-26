/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

/** Aviso inferior redondeado y negro (reemplaza al Toast normal). */
public class Pill {
    static Toast cur;

    public static void show(Context c, String msg, boolean lng) {
        try {
            Context a = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            float d = a.getResources().getDisplayMetrics().density;
            TextView tv = new L.LT(a);
            tv.setText(msg);
            tv.setTextColor(0xFFFFFFFF);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            Fonts.init(a);
            tv.setTypeface(Fonts.semi);
            tv.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.86f));
            tv.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (12 * d));
            GradientDrawable g = new GradientDrawable();
            g.setColor(0xFF000000);
            g.setCornerRadius(28 * d);
            g.setStroke((int) Math.max(1, d), 0x33FFFFFF);
            tv.setBackground(g);
            if (cur != null) { try { cur.cancel(); } catch (Throwable e) {} }
            Toast t = new Toast(a);
            t.setView(tv);
            t.setDuration(lng ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
            t.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, (int) (96 * d));
            cur = t;
            // entrada suave: sube un poco, crece y aparece (solo propiedades baratas de la GPU)
            tv.setAlpha(0f);
            tv.setTranslationY(22 * d);
            tv.setScaleX(0.94f);
            tv.setScaleY(0.94f);
            tv.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(230)
                    .setInterpolator(Theme.OUT).start();
            t.show();
        } catch (Throwable e) {
            Toast.makeText(c, msg, lng ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
        }
    }
}
