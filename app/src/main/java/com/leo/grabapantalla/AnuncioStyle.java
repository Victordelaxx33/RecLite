/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * Colores y fondos de los anuncios. Cada tipo tiene su propia pareja de colores.
 * El fondo de la cabecera se dibuja una sola vez (nada se anima), asi casi no gasta.
 * El panel anuncios.html usa los mismos colores: si cambias unos, cambia los otros.
 */
class AnuncioStyle {

    /** {principal, segundo} segun el tipo, o los que se eligieron en el panel. */
    static int[] colors(Anuncios.A a) {
        int c1, c2;
        if (a.tipo.equals("importante")) { c1 = 0xFFFFB547; c2 = 0xFFFF8066; }
        else if (a.tipo.equals("encuesta")) { c1 = 0xFF2FD3B4; c2 = 0xFF4AAEF5; }
        else if (a.tipo.equals("cierre")) { c1 = 0xFFFF6B7D; c2 = 0xFFFF5CA8; }
        else { c1 = 0xFF7C74FF; c2 = 0xFFD373F2; }
        int own = AnuncioUi.hex(a.color, 0);
        if (own != 0) { c1 = own; c2 = Theme.mix(own, 0xFFFFFFFF, 0.22f); }
        c2 = AnuncioUi.hex(a.color2, c2);
        return new int[]{c1, c2};
    }

    /** El color del anuncio ajustado para que se lea como texto en claro y en oscuro. */
    static int ink(int c) {
        return Theme.LIGHT ? Theme.mix(c, 0xFF000000, 0.45f) : Theme.mix(c, 0xFFFFFFFF, 0.30f);
    }

    static int tint(int base, int c, float dark) { return Theme.mix(base, c, Theme.LIGHT ? dark * 0.6f : dark); }

    static int alpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }

    static GradientDrawable gradient(int c1, int c2, float radiusPx) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(radiusPx);
        return g;
    }

    /**
     * Cabecera: un color suave que se funde con la ventana (sin borde marcado) y un adorno discreto.
     * diseno: "" (aura), "ondas", "puntos", "rayas" o "liso". Solo degradados y trazos: no crea imagenes en memoria.
     */
    static class Header extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String design;
        private final int surface, top, c1, c2;
        private final boolean solid;
        private final float d;
        private Shader base, glow1, glow2;

        Header(String design, int surface, int c1, int c2, boolean solid, float density) {
            this.design = design;
            this.surface = surface;
            this.c1 = c1;
            this.c2 = c2;
            this.solid = solid;
            this.d = density;
            top = tint(surface, c1, solid ? 0.34f : 0.26f);
        }

        @Override protected void onBoundsChange(Rect b) {
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            base = new LinearGradient(0, 0, 0, h, top, solid ? top : surface, Shader.TileMode.CLAMP);
            int a = Theme.LIGHT ? 0x30 : 0x4A;
            glow1 = new RadialGradient(w * 0.92f, 0, Math.max(1f, w * 0.62f), alpha(c2, a), alpha(c2, 0), Shader.TileMode.CLAMP);
            glow2 = new RadialGradient(0, 0, Math.max(1f, w * 0.55f), alpha(c1, a * 2 / 3), alpha(c1, 0), Shader.TileMode.CLAMP);
        }

        private void fill(Canvas c, Rect b, Shader s) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setShader(s);
            c.drawRect(b, p);
            p.setShader(null);
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (base == null) onBoundsChange(b);
            if (base == null) return;
            float w = b.width(), h = b.height();
            c.save();
            c.clipRect(b);
            fill(c, b, base);
            if (!design.equals("liso")) {
                fill(c, b, glow1);
                if (design.length() == 0) fill(c, b, glow2);
            }
            if (design.equals("ondas")) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                for (int i = 0; i < 3; i++) {
                    float y = h * 0.16f + i * 10 * d;
                    path.reset();
                    path.moveTo(w * 0.40f, y);
                    path.cubicTo(w * 0.56f, y - 22 * d, w * 0.76f, y + 30 * d, w, y);
                    p.setColor(alpha(c2, 70 - i * 18));
                    c.drawPath(path, p);
                }
            } else if (design.equals("puntos")) {
                p.setStyle(Paint.Style.FILL);
                for (int col = 0; col < 7; col++)
                    for (int row = 0; row < 4; row++) {
                        p.setColor(alpha(c2, Math.max(0, 100 - (6 - col) * 11 - row * 20)));
                        c.drawCircle(w - (16 + (6 - col) * 14) * d, (16 + row * 14) * d, 1.8f * d, p);
                    }
            } else if (design.equals("rayas")) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(6 * d);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 3; i++) {
                    float x = w - (38 + i * 22) * d;
                    p.setColor(alpha(c2, 60 - i * 15));
                    c.drawLine(x, 12 * d, x - 40 * d, 52 * d, p);
                }
            }
            c.restore();
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
