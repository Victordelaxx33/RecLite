/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.widget.FrameLayout;

/**
 * Envuelve la ventana de un anuncio y dibuja el efecto ENCIMA de ella, una sola vez.
 * Al dibujar sobre su propio tamano no depende de medir otra vista aparte.
 * Efectos: "confeti", "nieve", "corazones", "estrellas".
 */
class EffectLayout extends FrameLayout {
    private static final long LIFE = 3200L;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String kind;
    private final float[] x, v, wait;
    private final int[] colors;
    private long start;

    EffectLayout(Context c, String kind, int a, int b, boolean modest) {
        super(c);
        this.kind = kind;
        colors = new int[]{a, b, 0xFFFFD45C, 0xFF86DCA0};
        int n = modest ? 28 : 60;   // menos particulas en telefonos modestos
        x = new float[n];
        v = new float[n];
        wait = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = (float) Math.random();
            v[i] = 0.7f + (float) Math.random() * 0.8f;
            wait[i] = (float) Math.random() * 0.3f;
        }
        p.setTextAlign(Paint.Align.CENTER);
    }

    @Override protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        if (start == 0) start = SystemClock.uptimeMillis();
        float t = (SystemClock.uptimeMillis() - start) / (float) LIFE;
        if (t >= 1f) return;
        float d = getResources().getDisplayMetrics().density;
        int alpha = (int) (255 * Math.min(1f, (1f - t) * 4f));
        for (int i = 0; i < x.length; i++) {
            float k = t - wait[i];
            if (k < 0) continue;
            float px = x[i] * w + (float) Math.sin(k * 9 + i) * 12 * d;
            float py = k * v[i] * 1.5f * h - 12 * d;
            if (kind.equals("nieve")) {
                p.setColor(0xFFFFFFFF);
                p.setAlpha(alpha * 3 / 4);
                c.drawCircle(px, py * 0.75f, (2 + i % 3) * d, p);
            } else if (kind.equals("corazones") || kind.equals("estrellas")) {
                boolean heart = kind.equals("corazones");
                p.setColor(heart ? 0xFFFF6B8A : 0xFFFFD45C);
                p.setAlpha(alpha);
                p.setTextSize((13 + i % 4 * 3) * d);
                c.drawText(heart ? "\u2665" : "\u2605", px, py, p);
            } else {
                p.setColor(colors[i % colors.length]);
                p.setAlpha(alpha);
                c.save();
                c.rotate(k * 500 + i * 30, px, py);
                c.drawRect(px - 3 * d, py - 5 * d, px + 3 * d, py + 5 * d, p);
                c.restore();
            }
        }
        postInvalidateOnAnimation();
    }
}
