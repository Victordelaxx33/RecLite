/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.util.ArrayList;

/**
 * Lienzo del mini editor. Dos modos: DIBUJAR (pincel y marcador, pellizcar con dos dedos para acercar) y RECORTAR
 * (recuadro con 8 manijas). Los trazos se guardan como líneas (no como píxeles) y se pintan en la imagen solo al
 * guardar o al recortar, así «Deshacer» es instantáneo y gasta poca RAM.
 */
public class EditView extends View {
    public static final int DRAW = 0, CROP = 1;

    static class Stroke {
        Path path = new Path();
        int color;
        float w;
        boolean marker;
    }

    static class CropOp {
        Bitmap prev;
        ArrayList<Stroke> prevStrokes;
    }

    Bitmap base;
    ArrayList<Stroke> strokes = new ArrayList<Stroke>();
    ArrayList<Object> undo = new ArrayList<Object>();
    Stroke cur;
    float lx, ly;

    final Matrix m = new Matrix(), inv = new Matrix();
    final float[] v = new float[9], pt = new float[2];
    final RectF tmp = new RectF(), vr = new RectF(), crop = new RectF();
    final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG), sp = new Paint(Paint.ANTI_ALIAS_FLAG), dim = new Paint(), line = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    float fit = 1f, density;
    int vw, vh, mode = DRAW;
    int topIn, botIn;          // espacio que tapan la barra de arriba y el panel de abajo (la imagen se ajusta al resto)
    boolean filled;            // «llenar ancho» activado
    float aspect;              // 0 = recorte libre; si no, ancho/alto fijo (plantillas)

    // pincel actual
    int color = 0xFFE5484D;
    int widthP = 35;          // 0..100
    boolean marker;

    // recorte
    static final int NONE = 0, MOVE = 1, EL = 2, ET = 4, ER = 8, EB = 16;
    int grab = NONE;
    float gx, gy;

    ScaleGestureDetector sgd;
    float lfx, lfy;
    boolean multi;
    Runnable onChange;

    public EditView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        dim.setColor(0xB3000000);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        txt.setColor(0xFFFFFFFF);
        txt.setTextSize(12 * density);
        txt.setShadowLayer(3 * density, 0, 1, 0xCC000000);
        sgd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector d) {
                lfx = d.getFocusX();
                lfy = d.getFocusY();
                return mode == DRAW;
            }

            @Override public boolean onScale(ScaleGestureDetector d) {
                if (mode != DRAW || base == null) return true;
                float cur = scale();
                float ns = Math.max(fit, Math.min(fit * 8f, cur * d.getScaleFactor()));
                float f = ns / cur;
                m.postScale(f, f, d.getFocusX(), d.getFocusY());
                m.postTranslate(d.getFocusX() - lfx, d.getFocusY() - lfy);
                lfx = d.getFocusX();
                lfy = d.getFocusY();
                clamp();
                invalidate();
                return true;
            }
        });
        if (android.os.Build.VERSION.SDK_INT >= 19) sgd.setQuickScaleEnabled(false);
    }

    // ---------- API ----------

    public void setOnChange(Runnable r) { onChange = r; }

    public void setBitmap(Bitmap b) {
        base = b;
        strokes.clear();
        undo.clear();
        cur = null;
        fitView();
        resetCrop();
        invalidate();
    }

    public void setMode(int md) {
        if (mode == md) return;
        mode = md;
        cur = null;
        if (md == CROP) { fitView(); resetCrop(); }
        invalidate();
    }

    public void setInsets(int t, int b) {
        if (t == topIn && b == botIn) return;
        topIn = t;
        botIn = b;
        fitView();
        invalidate();
    }

    /** Alterna entre «ver toda la captura» y «llenar el ancho» (sin franjas a los lados; se desplaza con dos dedos). Devuelve si cambió algo. */
    public boolean toggleFill() {
        if (base == null || vw == 0) return false;
        if (filled) { fitView(); invalidate(); return true; }
        float pad = 6 * density;
        float s = (vw - pad) / base.getWidth();
        if (s <= fit * 1.03f) return false;           // ya llena el ancho
        filled = true;
        m.reset();
        m.postScale(s, s);
        m.postTranslate((vw - base.getWidth() * s) / 2f, topIn);
        clamp();
        invalidate();
        return true;
    }

    public boolean isFilled() { return filled; }

    /** Plantilla de proporción (ancho/alto). 0 = libre. Pone el recuadro más grande posible con esa proporción, centrado donde estaba. */
    public void setAspect(float r) {
        aspect = r;
        if (base == null || r <= 0) { invalidate(); return; }
        float W = base.getWidth(), H = base.getHeight();
        float w = W, h = W / r;
        if (h > H) { h = H; w = H * r; }
        float cx = (crop.left + crop.right) / 2f, cy = (crop.top + crop.bottom) / 2f;
        float l = Math.max(0, Math.min(W - w, cx - w / 2f)), t = Math.max(0, Math.min(H - h, cy - h / 2f));
        crop.set(l, t, l + w, t + h);
        invalidate();
    }

    /** Plantilla «Sin barras»: quita la barra de estado y la de navegación de la captura. */
    public void cropBars() {
        if (base == null) return;
        aspect = 0;
        try {
            android.content.res.Resources r = getResources();
            int a = r.getIdentifier("status_bar_height", "dimen", "android"), b = r.getIdentifier("navigation_bar_height", "dimen", "android");
            float sx = base.getWidth() / (float) Math.max(1, r.getDisplayMetrics().widthPixels);
            float top = a > 0 ? r.getDimensionPixelSize(a) * sx : 24 * density * sx;
            float bot = b > 0 ? r.getDimensionPixelSize(b) * sx : 0;
            if (bot > base.getHeight() * 0.08f) bot = 0;
            crop.set(0, Math.min(top, base.getHeight() * 0.2f), base.getWidth(), base.getHeight() - bot);
        } catch (Throwable e) { crop.set(0, 0, base.getWidth(), base.getHeight()); }
        invalidate();
    }

    public void setColor(int c) { color = c; }
    public void setWidthP(int p) { widthP = p; }
    public void setMarker(boolean mk) { marker = mk; }
    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean hasChanges() { return !undo.isEmpty(); }
    public int mode() { return mode; }

    void changed() { if (onChange != null) onChange.run(); }

    public void undo() {
        if (undo.isEmpty()) return;
        Object o = undo.remove(undo.size() - 1);
        if (o instanceof Stroke) {
            strokes.remove(o);
        } else {
            CropOp c = (CropOp) o;
            Bitmap old = base;
            base = c.prev;
            strokes = c.prevStrokes;
            if (old != null && old != base) old.recycle();
            fitView();
            resetCrop();
        }
        invalidate();
        changed();
    }

    /** Cada recorte guarda la imagen anterior ENTERA en memoria: se conservan solo los ultimos 3 (lo mas viejo ya no se puede deshacer). */
    void capUndo() {
        int crops = 0;
        for (int i = 0; i < undo.size(); i++) if (undo.get(i) instanceof CropOp) crops++;
        while (crops > 3) {
            int idx = -1;
            for (int i = 0; i < undo.size(); i++) if (undo.get(i) instanceof CropOp) { idx = i; break; }
            if (idx < 0) break;
            for (int i = 0; i <= idx; i++) {
                Object o = undo.remove(0);
                if (o instanceof CropOp) {
                    Bitmap b = ((CropOp) o).prev;
                    ((CropOp) o).prev = null;
                    if (b != null && b != base && !b.isRecycled()) b.recycle();
                }
            }
            crops--;
        }
    }

    /** Imagen final: la base con los trazos pintados. Si no hay trazos devuelve la propia base (no reciclarla). */
    public Bitmap render() {
        if (strokes.isEmpty()) return base;
        Bitmap out = base.copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(out);
        for (int i = 0; i < strokes.size(); i++) drawStroke(c, strokes.get(i));
        return out;
    }

    /** Aplica el recuadro: pinta los trazos, recorta y guarda el estado anterior para poder deshacer. */
    public boolean applyCrop() {
        if (base == null) return false;
        int x = Math.max(0, Math.round(crop.left)), y = Math.max(0, Math.round(crop.top));
        int w = Math.min(base.getWidth() - x, Math.round(crop.width())), h = Math.min(base.getHeight() - y, Math.round(crop.height()));
        if (w < 8 || h < 8) return false;
        if (x == 0 && y == 0 && w == base.getWidth() && h == base.getHeight()) return false;   // no cambió nada
        try {
            Bitmap flat = strokes.isEmpty() ? base : render();
            Bitmap out = Bitmap.createBitmap(flat, x, y, w, h);
            if (flat != base && flat != out) flat.recycle();
            CropOp op = new CropOp();
            op.prev = base;
            op.prevStrokes = strokes;
            undo.add(op);
            capUndo();
            base = out;
            strokes = new ArrayList<Stroke>();
            fitView();
            resetCrop();
            invalidate();
            changed();
            return true;
        } catch (Throwable e) {
            Diag.err("shot.crop", e);
            return false;
        }
    }

    public void resetCrop() {
        aspect = 0;
        if (base != null) crop.set(0, 0, base.getWidth(), base.getHeight());
        invalidate();
    }

    // ---------- geometría ----------

    float scale() {
        m.getValues(v);
        return v[Matrix.MSCALE_X];
    }

    void fitView() {
        filled = false;
        if (base == null || vw == 0 || vh == 0) return;
        float pad = 6 * density;
        float ah = vh - topIn - botIn;
        float s = Math.min((vw - pad) / base.getWidth(), (ah - pad) / base.getHeight());
        fit = s;
        m.reset();
        m.postScale(s, s);
        m.postTranslate((vw - base.getWidth() * s) / 2f, topIn + (ah - base.getHeight() * s) / 2f);
    }

    void clamp() {
        tmp.set(0, 0, base.getWidth(), base.getHeight());
        m.mapRect(tmp);
        float aT = topIn, aB = vh - botIn, ah = aB - aT;
        float dx = 0, dy = 0;
        if (tmp.width() <= vw) dx = (vw - tmp.width()) / 2f - tmp.left;
        else if (tmp.left > 0) dx = -tmp.left;
        else if (tmp.right < vw) dx = vw - tmp.right;
        if (tmp.height() <= ah) dy = aT + (ah - tmp.height()) / 2f - tmp.top;
        else if (tmp.top > aT) dy = aT - tmp.top;
        else if (tmp.bottom < aB) dy = aB - tmp.bottom;
        if (dx != 0 || dy != 0) m.postTranslate(dx, dy);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        vw = w;
        vh = h;
        fitView();
    }

    // ---------- pintar ----------

    void drawStroke(Canvas c, Stroke s) {
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeCap(Paint.Cap.ROUND);
        sp.setStrokeJoin(Paint.Join.ROUND);
        sp.setStrokeWidth(s.w);
        sp.setColor(s.marker ? ((s.color & 0x00FFFFFF) | 0x73000000) : s.color);
        c.drawPath(s.path, sp);
    }

    /** Grosor en píxeles de la imagen: se ve igual de grueso sea cual sea el tamaño de la captura. */
    float imgWidth() {
        float viewPx = (2f + widthP / 100f * 26f) * density * (marker ? 2.2f : 1f);
        return viewPx / Math.max(fit, 0.0001f);
    }

    @Override protected void onDraw(Canvas c) {
        if (base == null) return;
        c.save();
        c.concat(m);
        c.clipRect(0, 0, base.getWidth(), base.getHeight());
        c.drawBitmap(base, 0, 0, bp);
        for (int i = 0; i < strokes.size(); i++) drawStroke(c, strokes.get(i));
        if (cur != null) drawStroke(c, cur);
        c.restore();
        if (mode == CROP) drawCrop(c);
    }

    void drawCrop(Canvas c) {
        tmp.set(0, 0, base.getWidth(), base.getHeight());
        m.mapRect(tmp);
        m.mapRect(vr, crop);
        c.drawRect(tmp.left, tmp.top, tmp.right, vr.top, dim);
        c.drawRect(tmp.left, vr.bottom, tmp.right, tmp.bottom, dim);
        c.drawRect(tmp.left, vr.top, vr.left, vr.bottom, dim);
        c.drawRect(vr.right, vr.top, tmp.right, vr.bottom, dim);
        // cuadrícula de tercios + borde
        line.setStrokeWidth(1f * density);
        line.setColor(0x66FFFFFF);
        for (int i = 1; i < 3; i++) {
            float x = vr.left + vr.width() * i / 3f, y = vr.top + vr.height() * i / 3f;
            c.drawLine(x, vr.top, x, vr.bottom, line);
            c.drawLine(vr.left, y, vr.right, y, line);
        }
        line.setStrokeWidth(1.5f * density);
        line.setColor(0xFFFFFFFF);
        c.drawRect(vr, line);
        // esquinas gruesas
        line.setStrokeWidth(4f * density);
        line.setColor(Theme.PRI | 0xFF000000);
        float k = Math.min(22 * density, Math.min(vr.width(), vr.height()) / 3f);
        corner(c, vr.left, vr.top, k, k);
        corner(c, vr.right, vr.top, -k, k);
        corner(c, vr.left, vr.bottom, k, -k);
        corner(c, vr.right, vr.bottom, -k, -k);
        // tamaño del recorte
        String s = Math.round(crop.width()) + " × " + Math.round(crop.height());
        float tw = txt.measureText(s);
        c.drawText(s, Math.max(tmp.left + 6 * density, Math.min(vr.left + 8 * density, tmp.right - tw - 6 * density)), Math.max(tmp.top + 16 * density, vr.top + 20 * density), txt);
    }

    void corner(Canvas c, float x, float y, float dx, float dy) {
        c.drawLine(x, y, x + dx, y, line);
        c.drawLine(x, y, x, y + dy, line);
    }

    // ---------- toques ----------

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (base == null) return true;
        if (mode == CROP) return cropTouch(e);
        sgd.onTouchEvent(e);
        int a = e.getActionMasked();
        if (e.getPointerCount() > 1 || sgd.isInProgress()) {
            if (cur != null) { cur = null; invalidate(); }
            multi = true;
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) multi = false;
            return true;
        }
        if (multi) {                 // quedó un dedo después de pellizcar: no pinta hasta levantarlo
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) multi = false;
            return true;
        }
        switch (a) {
            case MotionEvent.ACTION_DOWN: {
                map(e.getX(), e.getY());
                cur = new Stroke();
                cur.color = color;
                cur.marker = marker;
                cur.w = imgWidth();
                lx = pt[0];
                ly = pt[1];
                cur.path.moveTo(lx, ly);
                cur.path.lineTo(lx + 0.01f, ly);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (cur == null) return true;
                for (int i = 0; i < e.getHistorySize(); i++) seg(e.getHistoricalX(i), e.getHistoricalY(i));
                seg(e.getX(), e.getY());
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (cur != null) {
                    cur.path.lineTo(lx, ly);
                    strokes.add(cur);
                    undo.add(cur);
                    cur = null;
                    invalidate();
                    changed();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                cur = null;
                invalidate();
                return true;
        }
        return true;
    }

    void map(float x, float y) {
        m.invert(inv);
        pt[0] = x;
        pt[1] = y;
        inv.mapPoints(pt);
    }

    /** Línea suave: curva hasta el punto medio entre el último punto y el nuevo. */
    void seg(float x, float y) {
        map(x, y);
        float nx = pt[0], ny = pt[1];
        cur.path.quadTo(lx, ly, (lx + nx) / 2f, (ly + ny) / 2f);
        lx = nx;
        ly = ny;
    }

    /** Arrastrar un borde o una esquina manteniendo la proporción de la plantilla. */
    void dragLocked(float dx, float dy, float minS, float W, float H) {
        float r = aspect;
        boolean hx = (grab & (EL | ER)) != 0, hy = (grab & (ET | EB)) != 0;
        float w, h, l, t;
        if (hx && hy) {
            // esquina: la contraria se queda quieta
            boolean left = (grab & EL) != 0, up = (grab & ET) != 0;
            float ax = left ? crop.right : crop.left, ay = up ? crop.bottom : crop.top;
            float mx = (left ? crop.left : crop.right) + dx, my = (up ? crop.top : crop.bottom) + dy;
            w = Math.abs(mx - ax);
            h = Math.abs(my - ay);
            if (w / r > h) h = w / r; else w = h * r;
            float k = Math.min(1f, Math.min((left ? ax : W - ax) / w, (up ? ay : H - ay) / h));
            w *= k;
            h *= k;
            if (w < minS || h < minS) { if (r >= 1) { h = minS; w = h * r; } else { w = minS; h = w / r; } }
            l = left ? ax - w : ax;
            t = up ? ay - h : ay;
        } else if (hx) {
            // borde lateral: crece o se achica y el alto sigue, centrado en vertical
            w = (grab & EL) != 0 ? crop.right - (crop.left + dx) : (crop.right + dx) - crop.left;
            h = w / r;
            float cy = (crop.top + crop.bottom) / 2f;
            float maxW = Math.min((grab & EL) != 0 ? crop.right : W - crop.left, Math.min(cy, H - cy) * 2f * r);
            w = Math.max(Math.min(w, maxW), r >= 1 ? minS * r : minS);
            h = w / r;
            l = (grab & EL) != 0 ? crop.right - w : crop.left;
            t = cy - h / 2f;
        } else {
            h = (grab & ET) != 0 ? crop.bottom - (crop.top + dy) : (crop.bottom + dy) - crop.top;
            w = h * r;
            float cx = (crop.left + crop.right) / 2f;
            float maxH = Math.min((grab & ET) != 0 ? crop.bottom : H - crop.top, Math.min(cx, W - cx) * 2f / r);
            h = Math.max(Math.min(h, maxH), r >= 1 ? minS : minS / r);
            w = h * r;
            t = (grab & ET) != 0 ? crop.bottom - h : crop.top;
            l = cx - w / 2f;
        }
        l = Math.max(0, Math.min(W - w, l));
        t = Math.max(0, Math.min(H - h, t));
        crop.set(l, t, l + w, t + h);
    }

    boolean cropTouch(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                m.mapRect(vr, crop);
                float t = 26 * density;
                int g = NONE;
                boolean inX = x > vr.left - t && x < vr.right + t, inY = y > vr.top - t && y < vr.bottom + t;
                if (inX && inY) {
                    if (Math.abs(x - vr.left) < t) g |= EL;
                    else if (Math.abs(x - vr.right) < t) g |= ER;
                    if (Math.abs(y - vr.top) < t) g |= ET;
                    else if (Math.abs(y - vr.bottom) < t) g |= EB;
                    if (g == NONE && vr.contains(x, y)) g = MOVE;
                }
                grab = g;
                gx = x;
                gy = y;
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (grab == NONE) return true;
                float s = scale();
                float dx = (x - gx) / s, dy = (y - gy) / s;
                gx = x;
                gy = y;
                float minS = Math.max(24f, 56f * density / s);
                float W = base.getWidth(), H = base.getHeight();
                if (grab == MOVE) {
                    float w = crop.width(), h = crop.height();
                    float nl = Math.max(0, Math.min(W - w, crop.left + dx)), nt = Math.max(0, Math.min(H - h, crop.top + dy));
                    crop.set(nl, nt, nl + w, nt + h);
                } else if (aspect > 0) {
                    dragLocked(dx, dy, minS, W, H);
                } else {
                    if ((grab & EL) != 0) crop.left = Math.max(0, Math.min(crop.right - minS, crop.left + dx));
                    if ((grab & ER) != 0) crop.right = Math.min(W, Math.max(crop.left + minS, crop.right + dx));
                    if ((grab & ET) != 0) crop.top = Math.max(0, Math.min(crop.bottom - minS, crop.top + dy));
                    if ((grab & EB) != 0) crop.bottom = Math.min(H, Math.max(crop.top + minS, crop.bottom + dy));
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                grab = NONE;
                return true;
        }
        return true;
    }
}
