/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Icono de la bola: el teléfono del logo de RecLite pero solo el trazo negro (sin el fondo morado), con una muesca arriba y el punto rojo de grabación con un halo suave. Colores fijos. */
public class BallGlyph extends View {
    final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();

    public BallGlyph(Context c) {
        super(c);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setColor(Theme.ON_PRI | 0xFF000000);
        fill.setStyle(Paint.Style.FILL);
    }

    public void setInk(int c) { st.setColor(c); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        if (s <= 0) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float sw = s * 0.085f;
        st.setStrokeWidth(sw);
        // cuerpo del teléfono
        float hw = s * 0.30f, hh = s * 0.46f;
        rf.set(cx - hw, cy - hh, cx + hw, cy + hh);
        c.drawRoundRect(rf, s * 0.14f, s * 0.14f, st);
        // muesca superior
        c.drawLine(cx - s * 0.08f, cy - hh + s * 0.13f, cx + s * 0.08f, cy - hh + s * 0.13f, st);
        // punto rojo con halo
        fill.setColor(0x33E5484D);
        c.drawCircle(cx, cy + s * 0.04f, s * 0.19f, fill);
        fill.setColor(0xFFE5484D);
        c.drawCircle(cx, cy + s * 0.04f, s * 0.11f, fill);
    }
}
