/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Iconos dibujados con Canvas (sin recursos). Cuadricula de 24x24. */
public class IconView extends View {
    public static final int REC = 0, STOP = 1, PAUSE = 2, PLAY = 3, SETTINGS = 4, LIBRARY = 5, SHARE = 6, TRASH = 7,
            EDIT = 8, IMAGE = 9, MIC = 10, MICOFF = 11, SPEED = 12, STORAGE = 13, CHIP = 14, SHAKE = 15, CHECK = 16,
            TIMER = 17, PALETTE = 18, BOLT = 19, INFO = 20, RES = 21, LOGO = 22, VIDEO = 23, STACK = 24, RESET = 25, SPEAKER = 26,
            STAR = 27, GAME = 28, LEAF = 29, HELP = 30, CHEVRON = 31, SCALE = 32, BELL = 33, OVERLAY = 34, CUT = 35, TIKTOK = 36, DISCORD = 37, NEWS = 38, DOWNLOAD = 39, TELEGRAM = 40, MAIL = 41, CAMERA = 42, CLOSE = 43, UNDO = 44, MARKER = 45, EYE = 46, COPY = 47, OPEN = 48, ANNOUNCE = 49, WELCOME = 50;

    int type, color;
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    RectF rf = new RectF();
    Path path = new Path();

    public IconView(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
    }

    public void setColor(int c) { color = c; invalidate(); }
    public void setType(int t) { type = t; invalidate(); }

    void stroke(float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
    void fill() { p.setStyle(Paint.Style.FILL); }
    void fillRound() { p.setStyle(Paint.Style.FILL_AND_STROKE); p.setStrokeWidth(1.6f); p.setStrokeJoin(Paint.Join.ROUND); }
    void rr(Canvas c, float l, float t, float r, float b, float rad) { rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p); }
    void ln(Canvas c, float a, float b, float x, float y) { c.drawLine(a, b, x, y, p); }
    void poly(Canvas c, boolean close, float... v) {
        path.reset();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        if (close) path.close();
        c.drawPath(path, p);
    }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        c.save();
        c.translate((getWidth() - 24 * s) / 2f, (getHeight() - 24 * s) / 2f);
        c.scale(s, s);
        p.setShader(null);
        p.setColor(color);
        switch (type) {
            case REC: stroke(2); c.drawCircle(12, 12, 9, p); fill(); c.drawCircle(12, 12, 5, p); break;
            case STOP: fill(); rr(c, 6, 6, 18, 18, 2.5f); break;
            case PAUSE: fill(); rr(c, 6, 5, 10.5f, 19, 1.2f); rr(c, 13.5f, 5, 18, 19, 1.2f); break;
            case PLAY: fillRound(); poly(c, true, 8, 5.5f, 18.5f, 12, 8, 18.5f); break;
            case SETTINGS:
                stroke(2); c.drawCircle(12, 12, 6.4f, p); c.drawCircle(12, 12, 2.4f, p);
                stroke(3.2f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float cx = (float) Math.cos(a), cy = (float) Math.sin(a);
                    ln(c, 12 + cx * 8f, 12 + cy * 8f, 12 + cx * 9.6f, 12 + cy * 9.6f);
                }
                break;
            case LIBRARY: stroke(2); rr(c, 3, 5, 21, 19, 3.5f); fillRound(); poly(c, true, 10, 9.4f, 15, 12, 10, 14.6f); break;
            case SHARE:
                stroke(1.8f); ln(c, 8.3f, 10.8f, 15.7f, 6.7f); ln(c, 8.3f, 13.2f, 15.7f, 17.3f);
                fill(); c.drawCircle(18, 5.5f, 2.8f, p); c.drawCircle(6, 12, 2.8f, p); c.drawCircle(18, 18.5f, 2.8f, p);
                break;
            case TRASH:
                stroke(2); ln(c, 4.5f, 7, 19.5f, 7); poly(c, false, 9, 7, 9, 4.5f, 15, 4.5f, 15, 7);
                rr(c, 6.5f, 7, 17.5f, 20, 2.2f); ln(c, 10, 11, 10, 16); ln(c, 14, 11, 14, 16);
                break;
            case EDIT:
                stroke(1.9f); poly(c, true, 4, 20, 5, 15.5f, 16, 4.5f, 19.5f, 8, 8.5f, 19); ln(c, 14, 6.5f, 17.5f, 10);
                break;
            case IMAGE:
                stroke(2); rr(c, 3, 4, 21, 20, 3); poly(c, false, 4, 18, 9.5f, 12.5f, 13, 16, 15.5f, 13.5f, 20, 18);
                fill(); c.drawCircle(8.5f, 9.5f, 1.8f, p);
                break;
            case MIC: case MICOFF:
                stroke(2); rr(c, 9, 3, 15, 14, 3); rf.set(6, 6, 18, 18); c.drawArc(rf, 0, 180, false, p);
                ln(c, 12, 18, 12, 21); ln(c, 9, 21, 15, 21);
                if (type == MICOFF) { p.setColor(Theme.REC_SOFT); stroke(2.2f); ln(c, 4.5f, 4.5f, 19.5f, 19.5f); }
                break;
            case SPEED:
                stroke(2); rf.set(3, 5, 21, 23); c.drawArc(rf, 180, 180, false, p); ln(c, 12, 14, 17, 8.5f);
                fill(); c.drawCircle(12, 14, 1.7f, p);
                break;
            case STORAGE: stroke(2); rr(c, 3, 6, 21, 18, 3.5f); ln(c, 7, 12, 8, 12); ln(c, 11.5f, 12, 17, 12); break;
            case CHIP:
                stroke(2); rr(c, 7, 7, 17, 17, 2);
                stroke(1.8f);
                ln(c, 10, 3.5f, 10, 7); ln(c, 14, 3.5f, 14, 7); ln(c, 10, 17, 10, 20.5f); ln(c, 14, 17, 14, 20.5f);
                ln(c, 3.5f, 10, 7, 10); ln(c, 3.5f, 14, 7, 14); ln(c, 17, 10, 20.5f, 10); ln(c, 17, 14, 20.5f, 14);
                break;
            case SHAKE:
                stroke(2); rr(c, 8, 3.5f, 16, 20.5f, 2.5f);
                ln(c, 4.5f, 9, 4.5f, 15); ln(c, 19.5f, 9, 19.5f, 15); ln(c, 1.8f, 10.5f, 1.8f, 13.5f); ln(c, 22.2f, 10.5f, 22.2f, 13.5f);
                break;
            case CUT:
                stroke(2); c.drawCircle(6.5f, 17.5f, 2.6f, p); c.drawCircle(17.5f, 17.5f, 2.6f, p);
                ln(c, 8.3f, 15.6f, 18.5f, 4f); ln(c, 15.7f, 15.6f, 5.5f, 4f);
                break;
            case CHECK: stroke(2.4f); poly(c, false, 5, 12.5f, 10, 17.5f, 19, 7); break;
            case TIMER:
                stroke(2); c.drawCircle(12, 13.5f, 8, p); ln(c, 12, 13.5f, 12, 9); ln(c, 9.5f, 2.8f, 14.5f, 2.8f);
                break;
            case PALETTE:
                stroke(2); c.drawCircle(12, 12, 9, p); fill();
                c.drawCircle(8, 10, 1.5f, p); c.drawCircle(12, 7.5f, 1.5f, p); c.drawCircle(16, 10, 1.5f, p); c.drawCircle(9.5f, 15, 1.5f, p);
                break;
            case BOLT: fillRound(); poly(c, true, 13, 2.5f, 5.5f, 13, 11.5f, 13, 10.5f, 21.5f, 18.5f, 10.5f, 12.5f, 10.5f); break;
            case INFO: stroke(2); c.drawCircle(12, 12, 9, p); ln(c, 12, 11, 12, 16.5f); fill(); c.drawCircle(12, 7.9f, 1.25f, p); break;
            case RES:
                stroke(2.2f);
                poly(c, false, 4, 9, 4, 4, 9, 4); poly(c, false, 15, 4, 20, 4, 20, 9);
                poly(c, false, 20, 15, 20, 20, 15, 20); poly(c, false, 9, 20, 4, 20, 4, 15);
                break;
            case VIDEO: stroke(2); rr(c, 3, 6, 16, 18, 3); fillRound(); poly(c, true, 16, 10.5f, 21, 7.5f, 21, 16.5f, 16, 13.5f); break;
            case STACK: stroke(2.2f); ln(c, 4, 7, 20, 7); ln(c, 4, 12, 20, 12); ln(c, 4, 17, 14, 17); break;
            case RESET: stroke(2); rf.set(4.5f, 4.5f, 19.5f, 19.5f); c.drawArc(rf, 30, 280, false, p); poly(c, false, 17.5f, 2.5f, 17.5f, 7, 13, 7); break;
            case SPEAKER:
                fillRound(); poly(c, true, 4, 9.5f, 8, 9.5f, 12.5f, 5.5f, 12.5f, 18.5f, 8, 14.5f, 4, 14.5f);
                stroke(2); rf.set(7, 7, 17, 17); c.drawArc(rf, -45, 90, false, p); rf.set(4, 4, 20, 20); c.drawArc(rf, -45, 90, false, p);
                break;
            case STAR:
                fillRound(); path.reset();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    float r = (i % 2 == 0) ? 9.3f : 4.1f;
                    float x = 12 + (float) Math.cos(a) * r, y = 12.8f + (float) Math.sin(a) * r;
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close(); c.drawPath(path, p);
                break;
            case WELCOME: {   // tres destellos, para dar la bienvenida
                fillRound();
                float[][] star = {{10f, 13.5f, 8.5f}, {18.5f, 6f, 4.5f}, {19f, 18.5f, 3f}};   // x, y, radio
                for (float[] st : star) {
                    float x = st[0], y = st[1], r = st[2], k = r * 0.18f;
                    path.reset();
                    path.moveTo(x, y - r);
                    path.quadTo(x + k, y - k, x + r, y);
                    path.quadTo(x + k, y + k, x, y + r);
                    path.quadTo(x - k, y + k, x - r, y);
                    path.quadTo(x - k, y - k, x, y - r);
                    path.close();
                    c.drawPath(path, p);
                }
                break;
            }
            case GAME:
                stroke(2); rr(c, 2.5f, 7, 21.5f, 18, 5);
                ln(c, 7.5f, 10, 7.5f, 15); ln(c, 5, 12.5f, 10, 12.5f);
                fill(); c.drawCircle(16, 11.2f, 1.3f, p); c.drawCircle(18.5f, 14, 1.3f, p);
                break;
            case LEAF:
                stroke(2); path.reset(); path.moveTo(5, 19); path.quadTo(3.5f, 7.5f, 19.5f, 4.5f); path.quadTo(20.5f, 17.5f, 5, 19); path.close();
                c.drawPath(path, p); ln(c, 5, 19, 13, 11);
                break;
            case HELP:
                stroke(2); c.drawCircle(12, 12, 9, p);
                rf.set(8.8f, 6.5f, 15.2f, 12.5f); c.drawArc(rf, 180, 270, false, p);
                ln(c, 12, 12.5f, 12, 14.3f);
                fill(); c.drawCircle(12, 17.3f, 1.2f, p);
                break;
            case NEWS:
                stroke(2); rr(c, 3.5f, 4.5f, 20.5f, 19.5f, 3f);
                fill(); rr(c, 6.5f, 8f, 11.5f, 12.5f, 1f);
                stroke(2); ln(c, 14, 9, 17.5f, 9); ln(c, 14, 12.5f, 17.5f, 12.5f); ln(c, 6.5f, 16, 17.5f, 16);
                break;
            case DOWNLOAD: stroke(2.4f); ln(c, 12, 4, 12, 15); poly(c, false, 6.5f, 10.5f, 12, 16, 17.5f, 10.5f); ln(c, 5, 20, 19, 20); break;
            case CHEVRON: stroke(2.4f); poly(c, false, 9, 5, 16, 12, 9, 19); break;
            case SCALE:
                stroke(2); ln(c, 12, 4, 12, 19); ln(c, 7, 20, 17, 20); ln(c, 5, 7.5f, 19, 7.5f);
                ln(c, 6, 7.5f, 6, 12); ln(c, 18, 7.5f, 18, 12);
                rf.set(3, 9, 9, 15); c.drawArc(rf, 0, 180, false, p);
                rf.set(15, 9, 21, 15); c.drawArc(rf, 0, 180, false, p);
                break;
            case BELL:
                stroke(2); rf.set(6, 4.5f, 18, 16.5f); c.drawArc(rf, 180, 180, false, p);
                ln(c, 6, 10.5f, 6, 16); ln(c, 18, 10.5f, 18, 16); ln(c, 4.5f, 17.5f, 19.5f, 17.5f);
                fill(); c.drawCircle(12, 20.3f, 1.4f, p);
                break;
            case EYE:
                stroke(2); path.reset(); path.moveTo(2.5f, 12); path.cubicTo(5.5f, 6.6f, 8.6f, 5.5f, 12, 5.5f); path.cubicTo(15.4f, 5.5f, 18.5f, 6.6f, 21.5f, 12);
                path.cubicTo(18.5f, 17.4f, 15.4f, 18.5f, 12, 18.5f); path.cubicTo(8.6f, 18.5f, 5.5f, 17.4f, 2.5f, 12); path.close(); c.drawPath(path, p);
                c.drawCircle(12, 12, 3.2f, p);
                break;
            case CLOSE:
                stroke(2.6f); ln(c, 6, 6, 18, 18); ln(c, 18, 6, 6, 18);
                break;
            case CAMERA:
                stroke(2); rr(c, 3, 7, 21, 20, 3.5f); poly(c, false, 8, 7, 9.6f, 4.5f, 14.4f, 4.5f, 16, 7); c.drawCircle(12, 13.5f, 3.6f, p);
                break;
            case OVERLAY:
                stroke(2); rr(c, 3, 4, 15, 15, 2.5f); rr(c, 9, 9, 21, 20, 2.5f);
                break;
            case TIKTOK:
                // nota musical de TikTok, gruesa y con el efecto de «doble imagen» (dos copias suaves desplazadas detrás)
                int base = color;
                p.setColor((base & 0x00FFFFFF) | (0x44 << 24)); note(c, -1.0f, 0.7f);
                p.setColor((base & 0x00FFFFFF) | (0x44 << 24)); note(c, 1.0f, -0.7f);
                p.setColor(base); note(c, 0f, 0f);
                break;
            case COPY:
                stroke(2); rr(c, 8.5f, 8.5f, 19.5f, 20.5f, 3f);
                path.reset(); path.moveTo(15.5f, 5.5f); path.lineTo(7.5f, 5.5f); path.quadTo(4.5f, 5.5f, 4.5f, 8.5f); path.lineTo(4.5f, 15.5f);
                c.drawPath(path, p);
                ln(c, 11.5f, 13f, 16.5f, 13f); ln(c, 11.5f, 16.5f, 16.5f, 16.5f);
                break;
            case OPEN:
                stroke(2.2f);
                path.reset(); path.moveTo(11, 5); path.lineTo(7.5f, 5); path.quadTo(5, 5, 5, 7.5f); path.lineTo(5, 16.5f); path.quadTo(5, 19, 7.5f, 19);
                path.lineTo(16.5f, 19); path.quadTo(19, 19, 19, 16.5f); path.lineTo(19, 13);
                c.drawPath(path, p);
                ln(c, 12.5f, 11.5f, 19.5f, 4.5f); poly(c, false, 14.5f, 4.5f, 19.5f, 4.5f, 19.5f, 9.5f);
                break;
            case DISCORD:
                stroke(2); rr(c, 3.5f, 6, 20.5f, 17, 5.5f); ln(c, 8, 17, 6.5f, 19.5f); ln(c, 16, 17, 17.5f, 19.5f);
                fill(); c.drawCircle(9, 11.6f, 1.6f, p); c.drawCircle(15, 11.6f, 1.6f, p);
                break;
            case TELEGRAM:
                stroke(1.9f); poly(c, true, 21, 3, 3, 10.5f, 10, 13.5f, 12.5f, 21); ln(c, 10, 13.5f, 21, 3);
                break;
            case MAIL:
                stroke(2); rr(c, 3, 5, 21, 19, 3f); poly(c, false, 3.8f, 7.6f, 12, 13.6f, 20.2f, 7.6f);
                break;
            case UNDO:
                stroke(2.2f); poly(c, false, 9, 5, 4.5f, 9.5f, 9, 14);
                path.reset(); path.moveTo(4.5f, 9.5f); path.lineTo(13.5f, 9.5f);
                path.cubicTo(18.5f, 9.5f, 20.5f, 12.2f, 20.5f, 14.2f);
                path.cubicTo(20.5f, 17f, 18f, 19.2f, 14.5f, 19.2f); path.lineTo(9, 19.2f);
                c.drawPath(path, p);
                break;
            case MARKER:
                stroke(2); poly(c, true, 14.5f, 3.8f, 20.2f, 9.5f, 11.5f, 18.2f, 5.8f, 12.5f);
                ln(c, 5.8f, 12.5f, 4.2f, 17.5f); ln(c, 4.2f, 17.5f, 8.5f, 18.5f);
                stroke(2.6f); ln(c, 13, 21, 20.5f, 21);
                break;
            case ANNOUNCE:   // megafono
                stroke(2); poly(c, true, 3.5f, 9.5f, 9, 9.5f, 18, 4.5f, 18, 18.5f, 9, 13.5f, 3.5f, 13.5f);
                poly(c, false, 6.5f, 13.8f, 8, 20, 11, 20, 9.8f, 14);
                ln(c, 21, 9.5f, 21, 13.5f);
                break;
            case LOGO:
                c.restore();
                drawLogo(c);
                return;
        }
        c.restore();
    }

    /** Nota de TikTok: cabeza redonda, palito y bandera curva, con el color y trazo que ya tenga `p`. */
    void note(Canvas c, float dx, float dy) {
        stroke(3f);
        c.drawCircle(9.6f + dx, 16.4f + dy, 3.3f, p);
        ln(c, 12.9f + dx, 3.6f + dy, 12.9f + dx, 16.4f + dy);
        path.reset(); path.moveTo(12.9f + dx, 3.6f + dy); path.cubicTo(13.4f + dx, 6.9f + dy, 15.7f + dx, 8.7f + dy, 19.4f + dx, 8.9f + dy);
        c.drawPath(path, p);
    }

    /** Logo interno sin fondo: contorno de teléfono, muesca y punto de grabar con halo. color 0 = el principal del tema. */
    void drawLogo(Canvas c) {
        float w = Math.min(getWidth(), getHeight()), u = w / 768f;
        int col = color != 0 ? color : Theme.PRI;
        c.save();
        c.translate((getWidth() - w) / 2f, (getHeight() - w) / 2f);
        p.setColor(col);
        stroke(58 * u);
        rf.set(204 * u, 93 * u, 564 * u, 675 * u);
        c.drawRoundRect(rf, 112 * u, 112 * u, p);
        stroke(36 * u);
        c.drawLine(350 * u, 184 * u, 418 * u, 184 * u, p);
        fill();
        p.setColor((Theme.REC & 0x00FFFFFF) | 0x40000000);
        c.drawCircle(384 * u, 392 * u, 122 * u, p);
        p.setColor(Theme.REC);
        c.drawCircle(384 * u, 392 * u, 80 * u, p);
        c.restore();
    }
}
