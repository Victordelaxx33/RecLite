/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/**
 * Imagen con zoom: pellizcar, arrastrar y doble toque (acerca / vuelve a ajustar). Un toque simple avisa a quien lo escuche.
 * Dibuja con una sola Matrix: sin vistas extra ni copias de la imagen, así gasta lo mínimo.
 */
public class ZoomView extends View {
    Bitmap bm;
    final Matrix m = new Matrix();
    final float[] v = new float[9];
    final RectF r = new RectF();
    final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    float minS = 1f, maxS = 4f;
    int vw, vh;
    ScaleGestureDetector sgd;
    GestureDetector gd;
    ValueAnimator anim;
    Runnable onTap;

    public ZoomView(Context c) {
        super(c);
        sgd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                if (bm == null) return true;
                float cur = scale();
                float ns = Math.max(minS * 0.85f, Math.min(maxS * 1.15f, cur * d.getScaleFactor()));
                float f = ns / cur;
                m.postScale(f, f, d.getFocusX(), d.getFocusY());
                clamp();
                invalidate();
                return true;
            }

            @Override public void onScaleEnd(ScaleGestureDetector d) {
                float cur = scale();
                if (cur < minS) animTo(minS, vw / 2f, vh / 2f);
                else if (cur > maxS) animTo(maxS, d.getFocusX(), d.getFocusY());
            }
        });
        if (android.os.Build.VERSION.SDK_INT >= 19) sgd.setQuickScaleEnabled(false);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }

            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (bm == null || sgd.isInProgress()) return false;
                m.postTranslate(-dx, -dy);
                clamp();
                invalidate();
                return true;
            }

            @Override public boolean onDoubleTap(MotionEvent e) {
                if (bm == null) return true;
                if (scale() > minS * 1.25f) animTo(minS, vw / 2f, vh / 2f);
                else animTo(Math.min(maxS, Math.max(minS * 2.6f, 1f)), e.getX(), e.getY());
                return true;
            }

            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                if (onTap != null) onTap.run();
                return true;
            }
        });
    }

    public void setOnTapListener(Runnable r) { onTap = r; }

    public void setBitmap(Bitmap b) {
        bm = b;
        fit();
        invalidate();
    }

    float scale() {
        m.getValues(v);
        return v[Matrix.MSCALE_X];
    }

    void fit() {
        if (bm == null || vw == 0 || vh == 0) return;
        float s = Math.min(vw / (float) bm.getWidth(), vh / (float) bm.getHeight());
        minS = s;
        maxS = Math.max(s * 6f, 3f);
        m.reset();
        m.postScale(s, s);
        m.postTranslate((vw - bm.getWidth() * s) / 2f, (vh - bm.getHeight() * s) / 2f);
    }

    /** Mantiene la imagen dentro de la vista (centrada si es más pequeña que ella). */
    void clamp() {
        if (bm == null) return;
        r.set(0, 0, bm.getWidth(), bm.getHeight());
        m.mapRect(r);
        float dx = 0, dy = 0;
        if (r.width() <= vw) dx = (vw - r.width()) / 2f - r.left;
        else if (r.left > 0) dx = -r.left;
        else if (r.right < vw) dx = vw - r.right;
        if (r.height() <= vh) dy = (vh - r.height()) / 2f - r.top;
        else if (r.top > 0) dy = -r.top;
        else if (r.bottom < vh) dy = vh - r.bottom;
        if (dx != 0 || dy != 0) m.postTranslate(dx, dy);
    }

    void animTo(float target, final float fx, final float fy) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(scale(), target);
        anim.setDuration(260);
        anim.setInterpolator(Theme.OUT);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float f = (Float) a.getAnimatedValue() / scale();
                m.postScale(f, f, fx, fy);
                clamp();
                invalidate();
            }
        });
        anim.start();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        vw = w;
        vh = h;
        fit();
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (anim != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) anim.cancel();
        sgd.onTouchEvent(e);
        gd.onTouchEvent(e);
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        if (bm != null) c.drawBitmap(bm, m, paint);
    }
}
