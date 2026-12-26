/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.File;
import java.nio.ByteBuffer;

/**
 * Motor propio de capturas: toma UN cuadro de la pantalla con MediaProjection (sin accesibilidad).
 * Crea una pantalla virtual con un ImageReader, espera el primer cuadro, lo guarda y lo suelta todo:
 * no queda nada vivo entre una captura y otra (cero RAM y cero CPU en reposo).
 */
public class ShotEngine {
    /** grabbed = el cuadro ya está en memoria (la pantalla virtual ya se soltó; falta guardarlo): sirve para confirmar al instante. */
    public interface Cb { void grabbed(); void done(File f); void fail(); }

    /** Espera tras el primer cuadro para que termine de componerse. Si alguna captura saliera negra, súbelo (p. ej. 120). */
    static final int SETTLE_MS = 100;

    /** Permiso de pantalla ya concedido (se reutiliza para no preguntar en cada captura). */
    static volatile int code;
    static volatile Intent data;

    static boolean has() { return data != null; }
    static void clear() { data = null; }

    public static void grab(final Context c, final MediaProjection mp, final Cb cb) {
        final Context app = c.getApplicationContext();
        final HandlerThread ht = new HandlerThread("rl-shotimg");
        ht.start();
        final Handler hh = new Handler(ht.getLooper());
        DisplayMetrics m = new DisplayMetrics();
        try { ((WindowManager) app.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(m); }
        catch (Throwable e) { m = app.getResources().getDisplayMetrics(); }
        final int w = m.widthPixels, h = m.heightPixels;
        final ImageReader ir;
        final VirtualDisplay vd;
        try {
            ir = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            vd = mp.createVirtualDisplay("RecLiteShot", w, h, m.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, ir.getSurface(), null, hh);
        } catch (Throwable e) {
            Diag.err("shot.vd", e);
            ht.quitSafely();
            post(cb, null);
            return;
        }
        final boolean[] state = {false, false};     // armado, terminado
        final Runnable[] grab = new Runnable[1];
        final Runnable end = new Runnable() {
            public void run() {
                try { vd.release(); } catch (Throwable e) {}
                try { ir.close(); } catch (Throwable e) {}
                ht.quitSafely();
            }
        };
        grab[0] = new Runnable() {
            public void run() {
                if (state[1]) return;
                Image img = null;
                try { img = ir.acquireLatestImage(); } catch (Throwable e) {}
                if (img == null) { hh.postDelayed(grab[0], 20); return; }
                state[1] = true;
                File out = null;
                Bitmap bm = null;
                try {
                    Image.Plane p = img.getPlanes()[0];
                    ByteBuffer buf = p.getBuffer();
                    int ps = p.getPixelStride(), rs = p.getRowStride();
                    bm = Bitmap.createBitmap(w + (rs - ps * w) / ps, h, Bitmap.Config.ARGB_8888);
                    bm.copyPixelsFromBuffer(buf);
                    img.close();
                    img = null;
                    if (bm.getWidth() != w) {
                        Bitmap cr = Bitmap.createBitmap(bm, 0, 0, w, h);
                        bm.recycle();
                        bm = cr;
                    }
                } catch (Throwable e) {
                    Diag.err("shot.grab", e);
                    if (bm != null) { bm.recycle(); bm = null; }
                } finally {
                    if (img != null) { try { img.close(); } catch (Throwable x) {} }
                }
                end.run();                       // suelta la pantalla virtual ya: el sistema deja de mostrar «grabando»
                if (bm != null) {
                    postGrabbed(cb);             // confirmación inmediata; guardar el PNG tarda más
                    try { out = Shots.save(app, bm); } catch (Throwable e) { Diag.err("shot.grab2", e); }
                    bm.recycle();
                }
                post(cb, out);
            }
        };
        ir.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
            public void onImageAvailable(ImageReader r) {
                if (state[0]) return;
                state[0] = true;
                hh.postDelayed(grab[0], SETTLE_MS);   // deja que el primer cuadro termine de componerse
            }
        }, hh);
        // si en 2 s no llega ningun cuadro, se rinde
        hh.postDelayed(new Runnable() {
            public void run() {
                if (state[1]) return;
                state[1] = true;
                end.run();
                post(cb, null);
            }
        }, 2000);
    }

    static void postGrabbed(final Cb cb) {
        Media.UI.post(new Runnable() { public void run() { cb.grabbed(); } });
    }

    static void post(final Cb cb, final File f) {
        Media.UI.post(new Runnable() { public void run() { if (f != null) cb.done(f); else cb.fail(); } });
    }
}
