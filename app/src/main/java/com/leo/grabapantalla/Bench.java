/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.os.Build;
import android.view.Surface;
import java.util.Random;

/**
 * Prueba de rendimiento: sin pedir permisos ni grabar tu pantalla, codifica unos segundos de imagen
 * animada con el MISMO codificador que usa el grabador y mide si aguanta cada escalón de calidad
 * (cuadros que salen y retraso). Con eso arma un PERFIL PERSONALIZADO para este teléfono:
 * en gama baja arranca más abajo y deja margen extra (menos bitrate y búfer) para que el equipo
 * aguante la grabación mientras corre el juego.
 */
public class Bench {
    public interface Cb {
        void progress(String s);
        /** @param vals {res, fps, buf, cod, bitrate} del perfil armado (null si no se pudo probar); tier 0/1/2 = gama baja/media/alta. */
        void done(int[] vals, int tier, String detail);
    }

    public static void run(final Context c, final Cb cb) {
        final Context app = c.getApplicationContext();
        Thread th = new Thread(new Runnable() {
            public void run() {
                int[] best = null;
                int tier = 1;
                StringBuilder det = new StringBuilder();
                try {
                    tier = Cfg.tier(app);
                    det.append(L.tr("Tu equipo es de ")).append(L.tr(Cfg.tierName(tier))).append("\n");
                    int tested = 0;
                    int lastFit = -1;
                    for (int i = Cfg.ladderStart(tier); i < Cfg.LADDER.length; i++) {
                        int[] v = Cfg.LADDER[i].clone();
                        if (tier == 0) v[3] = 1;                         // gama baja: H.264, que es lo que se prueba y lo más ligero
                        if (!Cfg.valsFit(app, v)) continue;
                        lastFit = i;
                        int[] sz = Cfg.size(app, v[0], 0, false);
                        cb.progress(Cfg.valsNums(v));
                        double[] r = test(app, sz[0], sz[1], Cfg.FPS_V[v[1]], bitrate(v[4]));
                        tested++;
                        boolean ok = r != null && r[0] >= 0.88 && r[1] < 140 && r[2] < 450;
                        det.append(Cfg.valsNums(v)).append(": ").append(ok ? "✓" : "✗");
                        if (r != null) det.append(String.format(java.util.Locale.US, " (%d%% · %d ms)", Math.round(r[0] * 100), Math.round(r[1])));
                        det.append("\n");
                        if (ok) { best = v; break; }
                    }
                    // ninguno pasó: se usa el escalón más liviano que el equipo declara poder grabar
                    if (best == null && tested > 0 && lastFit >= 0) {
                        best = Cfg.LADDER[lastFit].clone();
                        if (tier == 0) best[3] = 1;
                    }
                    // gama baja: margen de seguridad (el juego también gasta CPU/GPU): menos bitrate y búfer más bajo
                    if (best != null && tier == 0) {
                        best[4] = Math.max(1, best[4] - 1);
                        best[2] = Math.max(best[2], 2);
                    }
                } catch (Throwable e) {
                    Diag.err("bench", e);
                    best = null;
                }
                Diag.log("bench tier=" + tier + " perfil=" + (best == null ? "-" : java.util.Arrays.toString(best)) + " " + det.toString().replace('\n', '|'));
                cb.done(best, tier, det.toString().trim());
            }
        }, "rl-bench");
        th.start();
    }

    static int bitrate(int brmIdx) {
        long b = Cfg.BRM_V[brmIdx] * 1000000L;
        try {
            Cfg.Enc e = Cfg.enc(false);
            if (e.vc != null) {
                int up = e.vc.getBitrateRange().getUpper().intValue();
                if (b > up) b = up;
            }
        } catch (Throwable x) {}
        return (int) b;
    }

    /** @return {fracción de cuadros que salieron, retraso medio (ms), retraso máximo (ms)} o null si no se pudo probar. */
    static double[] test(Context ctx, int w, int h, int fps, int bitrate) {
        MediaCodec enc = null;
        Surface surf = null;
        try {
            String name = Cfg.encName(false);
            try { enc = name != null ? MediaCodec.createByCodecName(name) : null; } catch (Throwable e) { enc = null; }
            if (enc == null) enc = MediaCodec.createEncoderByType("video/avc");
            MediaFormat f = MediaFormat.createVideoFormat("video/avc", w, h);
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            f.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
            f.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
            f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            try { f.setInteger("priority", 0); f.setInteger("operating-rate", fps); } catch (Throwable e) {}
            try {
                enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            } catch (Throwable e) {
                // sin las opciones extra
                try { enc.release(); } catch (Throwable x) {}
                enc = MediaCodec.createEncoderByType("video/avc");
                MediaFormat g = MediaFormat.createVideoFormat("video/avc", w, h);
                g.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
                g.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
                g.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
                g.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
                enc.configure(g, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            }
            surf = enc.createInputSurface();
            enc.start();

            final MediaCodec e2 = enc;
            final int[] out = {0};
            final long[] latSum = {0, 0};      // suma, máximo (µs)
            final boolean[] eos = {false};
            Thread dr = new Thread(new Runnable() {
                public void run() {
                    MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
                    long t0 = System.nanoTime();
                    while (!eos[0] && System.nanoTime() - t0 < 8000000000L) {
                        int o;
                        try { o = e2.dequeueOutputBuffer(bi, 10000); } catch (Throwable x) { break; }
                        if (o < 0) continue;
                        if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bi.size > 0) {
                            long lat = System.nanoTime() / 1000L - bi.presentationTimeUs;
                            if (lat < 0) lat = 0;
                            if (lat > 5000000L) lat = 0;       // reloj distinto: no se mide
                            out[0]++;
                            latSum[0] += lat;
                            if (lat > latSum[1]) latSum[1] = lat;
                        }
                        if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eos[0] = true;
                        try { e2.releaseOutputBuffer(o, false); } catch (Throwable x) {}
                    }
                }
            }, "rl-bench-drain");
            dr.start();

            // imagen animada con mucho movimiento (parecida a un juego)
            Paint pt = new Paint();
            Random rnd = new Random(7);
            long period = 1000000000L / fps;
            long start = System.nanoTime();
            int drawn = 0;
            long dur = 2200000000L;
            while (System.nanoTime() - start < dur) {
                long due = start + (long) drawn * period;
                long now = System.nanoTime();
                if (now < due) {
                    try { Thread.sleep((due - now) / 1000000L, (int) ((due - now) % 1000000L)); } catch (InterruptedException x) { break; }
                }
                Canvas cv = Build.VERSION.SDK_INT >= 23 ? surf.lockHardwareCanvas() : surf.lockCanvas(null);
                try {
                    cv.drawColor(0xFF000000 | rnd.nextInt(0x333333));
                    for (int k = 0; k < 40; k++) {
                        pt.setColor(0xFF000000 | rnd.nextInt(0xFFFFFF));
                        float x = rnd.nextInt(w), y = rnd.nextInt(h);
                        cv.drawRect(x, y, x + rnd.nextInt(w / 3 + 1), y + rnd.nextInt(h / 6 + 1), pt);
                    }
                } finally {
                    surf.unlockCanvasAndPost(cv);
                }
                drawn++;
            }
            try { enc.signalEndOfInputStream(); } catch (Throwable x) {}
            try { dr.join(3000); } catch (InterruptedException x) {}
            eos[0] = true;
            if (drawn < 5 || out[0] == 0) return null;
            return new double[]{Math.min(1.0, out[0] / (double) drawn), latSum[0] / 1000.0 / out[0], latSum[1] / 1000.0};
        } catch (Throwable e) {
            Diag.err("bench.test " + w + "x" + h, e);
            return null;
        } finally {
            try { if (enc != null) enc.stop(); } catch (Throwable x) {}
            try { if (enc != null) enc.release(); } catch (Throwable x) {}
            try { if (surf != null) surf.release(); } catch (Throwable x) {}
        }
    }
}
