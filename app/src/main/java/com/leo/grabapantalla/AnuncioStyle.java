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
        if (a.tipo.equals("importante")) { c1 = 0xFFFFB020; c2 = 0xFFFF7A45; }
        else if (a.tipo.equals("encuesta")) { c1 = 0xFF22C9A8; c2 = 0xFF3BA7FF; }
        else if (a.tipo.equals("cierre")) { c1 = 0xFFFF5D6C; c2 = 0xFFFF3D8B; }
        else { c1 = 0xFF8B7CFF; c2 = 0xFFC76BFF; }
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

    /** Cabecera: degradado suave con un dibujo. diseno: "" (burbujas), "ondas", "puntos", "rayas" o "liso". */
    static class Header extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String design;
        private final int top, bottom, c1, c2;
        private final float d;

        Header(String design, int surface, int c1, int c2, boolean solid, float density) {
            this.design = design;
            this.c1 = c1;
            this.c2 = c2;
            this.d = density;
            top = tint(surface, c1, 0.42f);
            bottom = solid ? top : tint(surface, c2, 0.10f);
        }

        @Override protected void onBoundsChange(Rect b) {
            p.setShader(new LinearGradient(0, 0, b.width() * 0.6f, b.height(), top, bottom, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            if (p.getShader() == null) onBoundsChange(b);
            c.drawRect(b, p);
            Shader s = p.getShader();
            p.setShader(null);
            c.save();
            c.clipRect(b);
            if (design.equals("ondas")) {          // lineas onduladas finas en la parte alta
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(2 * d);
                for (int i = 0; i < 4; i++) {
                    float y = (20 + i * 13) * d;
                    path.reset();
                    path.moveTo(w * 0.38f, y + 8 * d);
                    path.cubicTo(w * 0.56f, y - 24 * d, w * 0.74f, y + 34 * d, w + 4 * d, y - 6 * d);
                    p.setColor(alpha(c2, 95 - i * 20));
                    c.drawPath(path, p);
                }
            } else if (design.equals("puntos")) {   // rejilla que se apaga hacia la izquierda y hacia abajo
                for (int col = 0; col < 9; col++)
                    for (int row = 0; row < 6; row++) {
                        int al = 120 - col * 12 - row * 17;
                        if (al <= 0) continue;
                        p.setColor(alpha(c2, al));
                        c.drawCircle(w - (16 + col * 15) * d, (15 + row * 15) * d, 2 * d, p);
                    }
            } else if (design.equals("rayas")) {    // trazos diagonales redondeados de distinto largo
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(7 * d);
                float[] len = {62, 40, 74, 30, 50};
                for (int i = 0; i < len.length; i++) {
                    float x = w - (10 + i * 22) * d;
                    p.setColor(alpha(i % 2 == 0 ? c2 : c1, 72 - i * 11));
                    c.drawLine(x, 6 * d, x - len[i] * d, (6 + len[i]) * d, p);
                }
            } else if (!design.equals("liso")) {    // burbujas
                p.setColor(alpha(c2, 34));
                c.drawCircle(w - 18 * d, 10 * d, 68 * d, p);
                p.setColor(alpha(c1, 40));
                c.drawCircle(w - 108 * d, 4 * d, 30 * d, p);
                p.setColor(alpha(c2, 46));
                c.drawCircle(w - 92 * d, 66 * d, 9 * d, p);
                p.setColor(alpha(c1, 60));
                c.drawCircle(w - 130 * d, 48 * d, 4 * d, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                p.setColor(alpha(c2, 60));
                c.drawCircle(w - 18 * d, 10 * d, 90 * d, p);
            }
            c.restore();
            p.setShader(s);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
