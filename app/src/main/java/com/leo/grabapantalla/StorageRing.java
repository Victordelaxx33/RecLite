/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Anillo del almacenamiento: el arco muestra lo LIBRE (como en los ajustes del telefono) y el centro dice
 * cuanto te QUEDA libre ("12.4 GB / libres"). El arco es una linea lisa, como siempre, y cambia de color cuando queda poco
 * (menos de 25 % libre ambar, menos de 10 % rojo). Se anima al aparecer y cada vez que cambia.
 */
public class StorageRing extends View {
    final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    static final String[] WORD = {"quedan", "left", "restam"};
    float shown = 0f;          // 0..1 de lo USADO que se dibuja ahora
    float target = 0f;         // 0..1 de lo usado real
    long total = 0;            // bytes totales (0 = desconocido)
    long freeB = 0;            // bytes libres reales
    ValueAnimator anim;

    public StorageRing(Context c) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        Fonts.init(c);
        num.setTypeface(Fonts.bold);
        num.setTextAlign(Paint.Align.CENTER);
        sub.setTypeface(Fonts.reg);
        sub.setTextAlign(Paint.Align.CENTER);
    }

    /** Espacio libre y total en bytes. */
    public void setSpace(long free, long totalBytes, boolean animate) {
        total = totalBytes;
        freeB = free;
        float fr = totalBytes > 0 ? (float) free / totalBytes : 0f;
        target = Math.max(0f, Math.min(1f, fr));
        if (anim != null) anim.cancel();
        if (!animate) { shown = target; invalidate(); return; }
        shown = 0f;
        anim = ValueAnimator.ofFloat(0f, target);
        anim.setDuration(1000);
        anim.setInterpolator(Theme.OUT);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { shown = (Float) a.getAnimatedValue(); invalidate(); }
        });
        anim.start();
    }

    /** Color segun lo que queda libre (0..1): verde = de sobra, amarillo = medio, naranja = poco, rojo = casi nada. */
    static int colorFor(float f) {
        if (f < 0.10f) return Theme.REC;
        if (f < 0.25f) return 0xFFF28C28;
        if (f < 0.45f) return 0xFFF2C230;
        return 0xFF3DBE6A;
    }

    /** "11 GB" (sin decimales desde 10 GB), "2.4 GB" o "800 MB". */
    static String shortBytes(long b) {
        if (b >= 10737418240L) return Math.round(b / 1073741824.0) + " GB";
        if (b >= 1073741824L) return String.format(java.util.Locale.US, "%.1f GB", b / 1073741824.0);
        return Math.round(b / 1048576.0) + " MB";
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (anim != null) anim.cancel();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        if (s <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float sw = s * 0.11f;
        track.setStrokeWidth(sw);
        arc.setStrokeWidth(sw);
        track.setColor(Theme.SURF3);
        int col = colorFor(target);
        float m = sw / 2f + 1f;
        rf.set(cx - s / 2f + m, cy - s / 2f + m, cx + s / 2f - m, cy + s / 2f - m);
        c.drawArc(rf, 0, 360, false, track);

        // un minimo visible (2 %) para que un 0 % no desaparezca el arco
        arc.setColor(col);
        float sweep = 360f * Math.max(shown, 0.02f);
        c.drawArc(rf, -90, sweep, false, arc);

        // centro: lo que queda libre, en GB (cuenta mientras se llena el anillo)
        String big = total > 0 ? shortBytes(target > 0 ? Math.round(freeB * (double) (shown / target)) : 0) : Math.round(shown * 100f) + "%";
        num.setColor(Theme.TXT);
        float ts = s * 0.25f;
        num.setTextSize(ts);
        float maxW = s - sw * 2.8f;
        float tw = num.measureText(big);
        if (tw > maxW) num.setTextSize(ts * maxW / tw);
        c.drawText(big, cx, cy + s * 0.05f, num);
        sub.setColor(Theme.TXT2);
        sub.setTextSize(s * 0.14f);
        c.drawText(WORD[Math.max(0, Math.min(L.lang, 2))], cx, cy + s * 0.23f, sub);
    }
}
