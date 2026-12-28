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
     * Fondo de la cabecera. Solo degradados y trazos (no crea imagenes en memoria).
     * fondo: "" (fundido con la ventana), "normal" (el clasico de RecLite), "suave" (tenue) o "completo" (baja por todo el anuncio).
     * diseno: "" (burbujas), "aura", "ondas", "puntos", "rayas", "destellos" o "liso".
     */
    static class Header extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String design;
        private final int top, bottom, c1, c2;
        private final boolean classic;
        private final boolean original;          // el dibujo del archivo original
        private final float d, k;
        private Shader base, waves;
        private final Shader[] glow = new Shader[4];
        /** burbujas: {distancia a la derecha, alto, radio, color 1 o 2, fuerza} en dp */
        private static final int[][] BUBBLES = {{24, 14, 64, 2, 90}, {100, 8, 26, 1, 105}, {88, 64, 11, 2, 120}, {128, 44, 5, 1, 140}};
        /** destellos: {distancia a la derecha, alto, tamano, color 1 o 2, fuerza} en dp */
        private static final int[][] SPARKS = {{70, 24, 13, 2, 160}, {108, 12, 7, 1, 150}, {132, 50, 10, 2, 115}, {20, 72, 8, 1, 130}, {170, 28, 5, 2, 95}};

        Header(String design, String fondo, int surface, int c1, int c2, boolean solid, float density) {
            this.design = design;
            this.c1 = c1;
            this.c2 = c2;
            this.d = density;
            classic = fondo.equals("normal");
            boolean soft = fondo.equals("suave");
            original = fondo.length() == 0 || classic || soft;
            k = soft ? 0.55f : 1f;
            top = tint(surface, c1, soft ? (solid ? 0.20f : 0.22f) : original ? 0.42f : solid ? 0.36f : 0.30f);
            bottom = solid ? top : soft ? tint(surface, c2, 0.06f) : original ? tint(surface, c2, 0.10f) : surface;
        }

        private int ink(int color, int a) { return alpha(color, Math.round(a * k)); }

        private Shader radial(float x, float y, float r, int color, int a, int edge) {
            return new RadialGradient(x, y, Math.max(1f, r), ink(color, a), ink(color, edge), Shader.TileMode.CLAMP);
        }

        @Override protected void onBoundsChange(Rect b) {
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            base = new LinearGradient(0, 0, original ? w * 0.6f : 0, h, top, bottom, Shader.TileMode.CLAMP);
            if (original) {
                // el dibujo original no necesita brillos
                if (design.equals("aura")) {
                    glow[0] = radial(w * 0.92f, 0, w * 0.62f, c2, 90, 0);
                    glow[1] = radial(0, 0, w * 0.55f, c1, 60, 0);
                }
            } else if (design.length() == 0) {
                for (int i = 0; i < BUBBLES.length; i++) {   // luz arriba a la izquierda: da volumen
                    int[] q = BUBBLES[i];
                    float r = q[2] * d;
                    glow[i] = radial(w - q[0] * d - r * 0.35f, q[1] * d - r * 0.35f, r * 1.6f, q[3] == 1 ? c1 : c2, q[4], q[4] / 5);
                }
            } else if (design.equals("aura")) {
                glow[0] = radial(w * 0.92f, 0, w * 0.62f, c2, 90, 0);
                glow[1] = radial(0, 0, w * 0.55f, c1, 60, 0);
            } else if (design.equals("ondas")) {
                waves = new LinearGradient(w * 0.2f, 0, w * 0.75f, 0, alpha(c2, 0), alpha(c2, 255), Shader.TileMode.CLAMP);
            }
        }

        private void shaded(Canvas c, Shader s, float x, float y, float r) {
            p.setColor(0xFF000000);
            p.setShader(s);
            c.drawCircle(x, y, r, p);
            p.setShader(null);
        }

        /** Los cuatro dibujos tal como estaban en el archivo original. */
        private void drawOriginal(Canvas c, float w, float h) {
            if (design.equals("ondas")) {
                for (int i = 0; i < 3; i++) {
                    float y = h * (0.52f + i * 0.17f);
                    path.reset();
                    path.moveTo(0, y);
                    path.cubicTo(w * 0.28f, y - 34 * d, w * 0.62f, y + 34 * d, w, y - 12 * d);
                    path.lineTo(w, h);
                    path.lineTo(0, h);
                    path.close();
                    p.setColor(ink(i == 1 ? c2 : c1, 22));
                    c.drawPath(path, p);
                }
            } else if (design.equals("puntos")) {
                float step = 16 * d;
                for (float x = w * 0.42f; x < w; x += step) {
                    p.setColor(ink(c2, (int) (90 * (x - w * 0.42f) / (w * 0.58f))));
                    for (float y = step / 2; y < h; y += step) c.drawCircle(x, y, 2.2f * d, p);
                }
            } else if (design.equals("rayas")) {
                p.setStrokeWidth(14 * d);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(ink(c2, 26));
                for (float x = w * 0.45f; x < w + h; x += 34 * d) c.drawLine(x, -10 * d, x - h, h + 10 * d, p);
            } else {
                p.setColor(ink(c2, 38));
                c.drawCircle(w * 0.93f, h * 0.10f, 74 * d, p);
                p.setColor(ink(c1, 30));
                c.drawCircle(w * 0.70f, h * 0.02f, 40 * d, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2 * d);
                p.setColor(ink(c2, 60));
                c.drawCircle(w * 0.93f, h * 0.10f, 96 * d, p);
            }
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (base == null) onBoundsChange(b);
            if (base == null) return;
            float w = b.width(), h = b.height();
            c.save();
            c.clipRect(b);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setShader(base);
            c.drawRect(b, p);
            p.setShader(null);
            if (original && (design.length() == 0 || design.equals("ondas") || design.equals("puntos") || design.equals("rayas"))) {
                drawOriginal(c, w, h);
            } else if (design.length() == 0) {
                for (int i = 0; i < BUBBLES.length; i++) {
                    int[] q = BUBBLES[i];
                    shaded(c, glow[i], w - q[0] * d, q[1] * d, q[2] * d);
                }
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                p.setColor(ink(c2, 60));
                c.drawCircle(w - 24 * d, 14 * d, 84 * d, p);
            } else if (design.equals("aura")) {
                shaded(c, glow[0], w * 0.92f, 0, w * 0.62f);
                shaded(c, glow[1], 0, 0, w * 0.55f);
            } else if (design.equals("ondas")) {      // lineas que aparecen de izquierda a derecha
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(2 * d);
                p.setShader(waves);
                for (int i = 0; i < 4; i++) {
                    float y = (18 + i * 12) * d;
                    path.reset();
                    path.moveTo(w * 0.25f, y + 6 * d);
                    path.cubicTo(w * 0.48f, y - 22 * d, w * 0.70f, y + 30 * d, w + 4 * d, y - 4 * d);
                    p.setColor(ink(0xFF000000, 160 - i * 32));
                    c.drawPath(path, p);
                }
                p.setShader(null);
            } else if (design.equals("puntos")) {     // trama que se apaga y se achica
                for (int col = 0; col < 10; col++)
                    for (int row = 0; row < 6; row++) {
                        int a = 160 - col * 13 - row * 17;
                        if (a <= 0) continue;
                        p.setColor(ink(c2, a));
                        c.drawCircle(w - (14 + col * 14) * d, (14 + row * 14) * d, (2.8f - col * 0.17f - row * 0.12f) * d, p);
                    }
            } else if (design.equals("rayas")) {      // capsulas diagonales
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(7 * d);
                int[] len = {58, 38, 72, 28, 48};
                for (int i = 0; i < len.length; i++) {
                    float x = w - (12 + i * 22) * d;
                    p.setColor(ink(i % 2 == 0 ? c2 : c1, 105 - i * 15));
                    c.drawLine(x, 8 * d, x - len[i] * d, (8 + len[i]) * d, p);
                }
            } else if (design.equals("destellos")) {  // estrellas de cuatro puntas
                for (int i = 0; i < SPARKS.length; i++) {
                    int[] q = SPARKS[i];
                    float x = w - q[0] * d, y = q[1] * d, r = q[2] * d;
                    path.reset();
                    path.moveTo(x, y - r);
                    path.quadTo(x, y, x + r, y);
                    path.quadTo(x, y, x, y + r);
                    path.quadTo(x, y, x - r, y);
                    path.quadTo(x, y, x, y - r);
                    path.close();
                    p.setColor(ink(q[3] == 1 ? c1 : c2, q[4]));
                    c.drawPath(path, p);
                }
            }
            c.restore();
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
