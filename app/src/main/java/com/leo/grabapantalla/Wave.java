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
import android.view.View;
import android.view.animation.LinearInterpolator;

/** La misma onda expansiva del boton de grabar (RecButton), para ponerla detras de otros iconos. */
class Wave extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float start;   // donde nace la onda, como fraccion del radio total
    private final int color;
    private float ring;
    private ValueAnimator anim;

    Wave(Context c, int color, float start) {
        super(c);
        this.color = color;
        this.start = start;
    }

    private void start() {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(2400);
        anim.setInterpolator(new LinearInterpolator());
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float nr = ((int) ((Float) a.getAnimatedValue() * 72)) / 72f;   // ~30 fps: menos CPU y bateria
                if (nr != ring) { ring = nr; invalidate(); }
            }
        });
        anim.start();
    }

    private void stop() {
        if (anim != null) anim.cancel();
        anim = null;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int vis) {
        super.onWindowVisibilityChanged(vis);
        if (vis != VISIBLE) stop();
        else if (anim == null && isAttachedToWindow()) start();
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float maxR = Math.min(getWidth(), getHeight()) / 2f, r0 = maxR * start;
        p.setColor(color);
        for (int k = 0; k < 2; k++) {
            float t = (ring + k * 0.5f) % 1f;
            p.setAlpha((int) (255 * 0.22f * (1f - t)));
            c.drawCircle(cx, cy, r0 + (maxR - r0) * t, p);
        }
    }
}
