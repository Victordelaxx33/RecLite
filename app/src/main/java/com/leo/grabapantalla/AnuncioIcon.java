/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Iconos de anuncios en dos tonos (cuadricula 24x24). El panel anuncios.html usa la misma geometria. */
class AnuncioIcon extends View {
    /** nombre, relleno suave, trazo, puntos solidos. Ordenes: M L C Z y "O cx cy radio". */
    private static final String[][] DATA = {
            {"megafono",
             "M4 10 L9 10 L18 5 L18 18 L9 13 L4 13 Z",
             "M4 10 L9 10 L18 5 L18 18 L9 13 L4 13 Z M7 13.5 L8.5 19.5 L11.5 19.5 L10.2 13.6 M21 9.5 L21 13.5",
             ""},
            {"estrella",
             "M11 3 C12 8 14 10 19 11 C14 12 12 14 11 19 C10 14 8 12 3 11 C8 10 10 8 11 3 Z",
             "M11 3 C12 8 14 10 19 11 C14 12 12 14 11 19 C10 14 8 12 3 11 C8 10 10 8 11 3 Z M19 16 L19 21 M16.5 18.5 L21.5 18.5",
             ""},
            {"rayo",
             "M13 2.5 L5 13.5 L11 13.5 L10 21.5 L19 10 L13 10 Z",
             "M13 2.5 L5 13.5 L11 13.5 L10 21.5 L19 10 L13 10 Z",
             ""},
            {"info",
             "O 12 12 9",
             "O 12 12 9 M12 11 L12 16.5",
             "O 12 7.8 1.3"},
            {"campana",
             "M6 17 L6 10 C6 6.5 8.5 4.5 12 4.5 C15.5 4.5 18 6.5 18 10 L18 17 Z",
             "M6 17 L6 10 C6 6.5 8.5 4.5 12 4.5 C15.5 4.5 18 6.5 18 10 L18 17 M4 17 L20 17 M10 20.5 C11 21.5 13 21.5 14 20.5 M12 2.5 L12 4.5",
             ""},
            {"encuesta",
             "M5 12 L9 12 L9 20 L5 20 Z M10 4 L14 4 L14 20 L10 20 Z M15 9 L19 9 L19 20 L15 20 Z",
             "M5 12 L9 12 L9 20 L5 20 Z M10 4 L14 4 L14 20 L10 20 Z M15 9 L19 9 L19 20 L15 20 Z",
             ""},
            {"juego",
             "M7 7 L17 7 C21 7 22.5 18 19.5 18.5 C17.5 19 16.5 15.5 15 15.5 L9 15.5 C7.500 15.5 6.5 19 4.5 18.5 C1.5 18 3 7 7 7 Z",
             "M7 7 L17 7 C21 7 22.5 18 19.5 18.5 C17.5 19 16.5 15.5 15 15.5 L9 15.5 C7.5 15.5 6.5 19 4.5 18.5 C1.5 18 3 7 7 7 Z M8 9.5 L8 13.5 M6 11.5 L10 11.5",
             "O 15.5 10.5 1.2 O 17.5 12.8 1.2"},
            {"hoja",
             "M5 19 C4 9 10 5 20 4 C20 14 15 20 5 19 Z",
             "M5 19 C4 9 10 5 20 4 C20 14 15 20 5 19 Z M5 19 L13.5 10.5",
             ""},
            {"cerrar",
             "O 12 13 8",
             "M8 6.5 C5.5 8 4 10.3 4 13 C4 17.4 7.6 21 12 21 C16.4 21 20 17.4 20 13 C20 10.3 18.5 8 16 6.5 M12 3 L12 12",
             ""},
            {"descarga",
             "M4 15 L20 15 L20 20 L4 20 Z",
             "M12 3.5 L12 14 M7.5 10 L12 14.5 L16.5 10 M4 15 L4 20 L20 20 L20 15",
             ""},
            {"regalo",
             "M5 11 L19 11 L19 20 L5 20 Z",
             "M5 11 L19 11 L19 20 L5 20 Z M3.5 7.5 L20.5 7.5 L20.5 11 L3.5 11 Z M12 7.5 L12 20 M12 7.5 C9 7.5 7 6 7.5 4.5 C8.5 2.5 11.5 4 12 7.5 C12.5 4 15.5 2.5 16.5 4.5 C17 6 15 7.5 12 7.5",
             ""},
            {"cohete",
             "M12 3 C16 5.5 17 10 15.5 16 L8.5 16 C7 10 8 5.5 12 3 Z",
             "M12 3 C16 5.5 17 10 15.5 16 L8.5 16 C7 10 8 5.5 12 3 Z M8.3 12 L5 15 L5 18.5 L8.7 16 M15.7 12 L19 15 L19 18.5 L15.3 16 M12 18.5 L12 21.5",
             "O 12 9.5 1.8"},
            {"corazon",
             "M12 20 C5 15.5 3 12 3 9 C3 6 5.2 4.5 7.5 4.5 C9.5 4.5 11 5.5 12 7.5 C13 5.5 14.5 4.5 16.5 4.5 C18.8 4.5 21 6 21 9 C21 12 19 15.5 12 20 Z",
             "M12 20 C5 15.5 3 12 3 9 C3 6 5.2 4.5 7.5 4.5 C9.5 4.5 11 5.5 12 7.5 C13 5.5 14.5 4.5 16.5 4.5 C18.8 4.5 21 6 21 9 C21 12 19 15.5 12 20 Z",
             ""},
            {"alerta",
             "M12 3.5 L21.5 20 L2.5 20 Z",
             "M12 3.5 L21.5 20 L2.5 20 Z M12 9.5 L12 14",
             "O 12 17 1.2"},
            {"herramienta",
             "O 15.5 8.5 5",
             "M14 3.700 C10.5 4.5 9.5 8 10.7 10.7 L3.8 17.6 C2.8 19 5 21.2 6.4 20.2 L13.3 13.3 C16 14.5 19.5 13.500 20.3 10 L16.8 12 L13 11 L12 7.2 Z",
             ""}
            ,{"trofeo",
             "M7 4 L17 4 L17 9 C17 12.5 14.8 14.5 12 14.5 C9.2 14.5 7 12.5 7 9 Z",
             "M7 4 L17 4 L17 9 C17 12.5 14.8 14.5 12 14.5 C9.2 14.5 7 12.5 7 9 Z M7 6 L3.5 6 C3.5 9.5 5 11 7.5 11 M17 6 L20.5 6 C20.5 9.5 19 11 16.5 11 M12 14.5 L12 18 M8 20.5 L16 20.5 M9.5 18 L14.5 18",
             ""},
            {"camara",
             "M3 8 L15 8 L15 17 L3 17 Z",
             "M3 8 L15 8 L15 17 L3 17 Z M15 11 L21 8 L21 17 L15 14",
             "O 6.5 11.5 1.3"},
            {"ticket",
             "M3 7 L21 7 L21 10 C18.5 10 18.5 14 21 14 L21 17 L3 17 L3 14 C5.5 14 5.5 10 3 10 Z",
             "M3 7 L21 7 L21 10 C18.5 10 18.5 14 21 14 L21 17 L3 17 L3 14 C5.5 14 5.5 10 3 10 Z M14.5 9 L14.5 10.5 M14.5 13.5 L14.5 15",
             ""},
            {"escudo",
             "M12 3 L19.5 6 L19.5 11.5 C19.5 16.5 16 19.5 12 21 C8 19.5 4.5 16.5 4.5 11.5 L4.5 6 Z",
             "M12 3 L19.5 6 L19.5 11.5 C19.5 16.5 16 19.5 12 21 C8 19.5 4.5 16.5 4.5 11.5 L4.5 6 Z M8.5 11.8 L11 14.3 L15.8 9.5",
             ""},
            {"reloj",
             "O 12 12 9",
             "O 12 12 9 M12 7 L12 12 L15.5 14",
             ""},
            {"bombilla",
             "M12 3 C8 3 5.5 6 5.5 9.3 C5.5 12.5 8.5 13.5 9 16.5 L15 16.5 C15.5 13.5 18.5 12.5 18.5 9.3 C18.5 6 16 3 12 3 Z",
             "M12 3 C8 3 5.5 6 5.5 9.3 C5.5 12.5 8.5 13.5 9 16.5 L15 16.5 C15.5 13.5 18.5 12.5 18.5 9.3 C18.5 6 16 3 12 3 Z M9.5 19 L14.5 19 M10.5 21.2 L13.5 21.2",
             ""},
            {"fuego",
             "M12 3 C13 7 18.5 9 18.5 14.5 C18.5 18.5 15.5 21 12 21 C8.5 21 5.5 18.5 5.5 14.5 C5.5 11.5 7.5 10 8.5 8 C9 10 10 11 11 11 C12.5 9 11 6 12 3 Z",
             "M12 3 C13 7 18.5 9 18.5 14.5 C18.5 18.5 15.5 21 12 21 C8.5 21 5.5 18.5 5.5 14.5 C5.5 11.5 7.5 10 8.5 8 C9 10 10 11 11 11 C12.5 9 11 6 12 3 Z M12 21 C10 21 9 19.5 9 18 C9 16 11 15 12 13.5 C13 15 15 16 15 18 C15 19.5 14 21 12 21",
             ""}
    };


    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path soft, line, dot;
    private final int color;

    AnuncioIcon(Context c, String name, int color) {
        super(c);
        this.color = color;
        String[] d = DATA[0];
        for (int i = 0; i < DATA.length; i++) if (DATA[i][0].equals(name)) d = DATA[i];
        soft = path(d[1]);
        line = path(d[2]);
        dot = path(d[3]);
    }

    static boolean has(String name) {
        for (int i = 0; i < DATA.length; i++) if (DATA[i][0].equals(name)) return true;
        return false;
    }

    private static Path path(String s) {
        Path path = new Path();
        if (s.length() == 0) return path;
        String[] t = s.split(" ");
        char op = 'M';
        int i = 0;
        while (i < t.length) {
            char ch = t[i].charAt(0);
            if (ch >= 'A' && ch <= 'Z') {
                op = ch;
                if (ch == 'Z') { path.close(); i++; continue; }
                if (ch == 'O') { path.addCircle(f(t[i + 1]), f(t[i + 2]), f(t[i + 3]), Path.Direction.CW); i += 4; continue; }
                if (t[i].length() > 1) t[i] = t[i].substring(1); else i++;
            }
            if (op == 'C') { path.cubicTo(f(t[i]), f(t[i + 1]), f(t[i + 2]), f(t[i + 3]), f(t[i + 4]), f(t[i + 5])); i += 6; }
            else {
                if (op == 'M') path.moveTo(f(t[i]), f(t[i + 1])); else path.lineTo(f(t[i]), f(t[i + 1]));
                i += 2;
            }
        }
        return path;
    }

    private static float f(String s) { return Float.parseFloat(s); }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        c.save();
        c.translate((getWidth() - 24 * s) / 2f, (getHeight() - 24 * s) / 2f);
        c.scale(s, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor((color & 0x00FFFFFF) | 0x45000000);
        c.drawPath(soft, p);
        p.setColor(color);
        c.drawPath(dot, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.9f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(line, p);
        c.restore();
    }
}
