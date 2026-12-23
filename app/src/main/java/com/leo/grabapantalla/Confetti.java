/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia CC BY-NC-ND 4.0 (atribucion, sin uso comercial, sin obras derivadas).
 * Ver el archivo LICENSE o https://creativecommons.org/licenses/by-nc-nd/4.0/
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;

/** Confeti que cae una sola vez sobre la ventana de un anuncio y luego se apaga. */
class Confetti extends View {
    private static final long LIFE = 2200L;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[60], v = new float[60];
    private final int[] colors;
    private long start;

    Confetti(Context c, int a, int b) {
        super(c);
        colors = new int[]{a, b, 0xFFFFD45C, 0xFF86DCA0};
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) Math.random();
            v[i] = 0.5f + (float) Math.random();
        }
    }

    /** Se agranda al tamano de la ventana despues de medirla, sin cambiarle el alto. */
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(new Runnable() {
            public void run() {
                View parent = (View) getParent();
                if (parent == null) return;
                ViewGroup.LayoutParams lp = getLayoutParams();
                lp.width = parent.getWidth();
                lp.height = parent.getHeight();
                setLayoutParams(lp);
            }
        });
    }

    @Override protected void onDraw(Canvas c) {
        if (getWidth() <= 1) return;
        if (start == 0) start = System.currentTimeMillis();
        float t = (System.currentTimeMillis() - start) / (float) LIFE;
        if (t >= 1f) return;
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < x.length; i++) {
            float px = x[i] * getWidth() + (float) Math.sin(t * 9 + i) * 10 * d;
            float py = (t * v[i] * 1.4f - (i % 10) * 0.04f) * getHeight();
            p.setColor(colors[i % colors.length]);
            p.setAlpha((int) (255 * Math.min(1f, (1f - t) * 3f)));
            c.drawRect(px, py, px + 6 * d, py + 9 * d, p);
        }
        postInvalidateOnAnimation();
    }
}
