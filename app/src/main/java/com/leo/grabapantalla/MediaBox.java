/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.widget.FrameLayout;

/** Marco con la misma forma que la imagen o el GIF: asi no quedan franjas ni fondo gris alrededor. */
class MediaBox extends FrameLayout {
    private final float ratio;   // ancho / alto
    private final int maxH;

    MediaBox(Context c, int width, int height, int maxHeightPx) {
        super(c);
        ratio = width > 0 && height > 0 ? width / (float) height : 16f / 9f;
        maxH = maxHeightPx;
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        int height = Math.round(width / ratio);
        if (height > maxH) {
            height = maxH;
            width = Math.round(height * ratio);
        }
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(1, height), MeasureSpec.EXACTLY));
    }
}
