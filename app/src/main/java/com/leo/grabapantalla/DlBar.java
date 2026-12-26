/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Barra de progreso animada: relleno con degradado, brillo que la recorre y modo "conectando" (indeterminado). */
public class DlBar extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    final Matrix mx = new Matrix();
    float target, shown;
    boolean indet = true, running = true;
    int cA, cB, track;
    Shader shine, fillSh;
    int shW = -1;

    public DlBar(Context c, int a, int b, int trackColor) {
        super(c);
        cA = a;
        cB = b;
        track = trackColor;
    }

    /** v = 0..1. indeterminate = true mientras se conecta. */
    public void set(float v, boolean indeterminate) {
        target = Math.max(0f, Math.min(1f, v));
        indet = indeterminate;
        invalidate();
    }

    public void setRunning(boolean r) { running = r; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2f;
        if (w <= 0) return;
        if (shW != (int) w) {
            shW = (int) w;
            fillSh = new LinearGradient(0, 0, w, 0, cA, cB, Shader.TileMode.CLAMP);
            shine = new LinearGradient(0, 0, w * 0.32f, 0, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(track);
        rf.set(0, 0, w, h);
        c.drawRoundRect(rf, r, r, p);

        long now = SystemClock.uptimeMillis();
        boolean again = false;
        if (indet) {
            float ph = (now % 1300L) / 1300f;
            float seg = w * 0.38f;
            float x = -seg + (w + seg) * ph;
            float l = Math.max(0, x), rr = Math.min(w, x + seg);
            if (rr > l) {
                p.setShader(fillSh);
                rf.set(l, 0, rr, h);
                c.drawRoundRect(rf, r, r, p);
            }
            again = true;
        } else {
            shown += (target - shown) * 0.16f;
            if (Math.abs(target - shown) < 0.0015f) shown = target;
            float fw = Math.max(h, w * shown);
            if (shown > 0f || target > 0f) {
                p.setShader(fillSh);
                rf.set(0, 0, fw, h);
                c.drawRoundRect(rf, r, r, p);
                if (running && shown < 1f) {
                    float ph = (now % 1500L) / 1500f;
                    float sw = w * 0.32f;
                    mx.setTranslate(-sw + (fw + sw) * ph, 0);
                    shine.setLocalMatrix(mx);
                    p.setShader(shine);
                    c.drawRoundRect(rf, r, r, p);
                }
            }
            again = shown != target || (running && shown < 1f);
        }
        p.setShader(null);
        if (again) postInvalidateOnAnimation();
    }
}
