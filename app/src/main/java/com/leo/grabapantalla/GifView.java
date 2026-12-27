/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.os.SystemClock;
import android.view.View;

/** Muestra un GIF animado (funciona desde Android 5). Solo se redibuja mientras esta a la vista. */
@SuppressWarnings("deprecation")
class GifView extends View {
    private final Movie movie;
    private long start;

    GifView(Context c, Movie movie) {
        super(c);
        this.movie = movie;
        setLayerType(LAYER_TYPE_SOFTWARE, null);   // Movie no dibuja con aceleracion por hardware
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) {   // MediaBox ya calculo la forma exacta
            setMeasuredDimension(width, MeasureSpec.getSize(h));
            return;
        }
        int max = (int) (200 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(width, Math.min(max, width * movie.height() / Math.max(1, movie.width())));
    }

    @Override protected void onDraw(Canvas c) {
        float k = Math.min(getWidth() / (float) movie.width(), getHeight() / (float) movie.height());
        long now = SystemClock.uptimeMillis();
        if (start == 0) start = now;
        int length = movie.duration();
        movie.setTime(length > 0 ? (int) ((now - start) % length) : 0);
        c.save();
        c.translate((getWidth() - movie.width() * k) / 2f, (getHeight() - movie.height() * k) / 2f);
        c.scale(k, k);
        movie.draw(c, 0, 0);
        c.restore();
        if (length > 0) postInvalidateDelayed(40);
    }
}
