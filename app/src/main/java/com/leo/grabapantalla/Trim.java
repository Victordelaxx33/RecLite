/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import java.io.File;
import java.nio.ByteBuffer;

/** Recorta un MP4 sin recodificar (copia los cuadros tal cual: rapido y sin perder calidad). */
public class Trim {

    /** Avance del recorte (0-100). Se llama desde el hilo que recorta. */
    public interface Prog { void on(int pct); }

    /** Tiempos (en microsegundos) de los cuadros clave del video: ahi es donde puede empezar un recorte exacto. */
    public static long[] keyframes(File src) {
        MediaExtractor ex = new MediaExtractor();
        try {
            Folder.source(ex, src);
            int vt = -1;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                String m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("video/")) { vt = i; break; }
            }
            if (vt < 0) return new long[0];
            ex.selectTrack(vt);
            long[] a = new long[256];
            int n = 0;
            while (ex.getSampleTime() >= 0) {
                if ((ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    if (n == a.length) a = java.util.Arrays.copyOf(a, n * 2);
                    a[n++] = ex.getSampleTime();
                }
                if (!ex.advance()) break;
            }
            return java.util.Arrays.copyOf(a, n);
        } catch (Throwable e) {
            return new long[0];
        } finally {
            try { ex.release(); } catch (Throwable t) {}
        }
    }

    public static boolean cut(File src, File dst, long startUs, long endUs) { return cut(src, dst, startUs, endUs, null); }

    /**
     * Copia de startUs a endUs. El inicio real cae en el cuadro clave anterior (puede empezar hasta ~1-2 s antes).
     * @return true si el archivo de salida quedo bien
     */
    public static boolean cut(File src, File dst, long startUs, long endUs, Prog prog) {
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mux = null;
        boolean started = false;
        try {
            Folder.source(ex, src);
            int n = ex.getTrackCount();
            int[] map = new int[n];
            int added = 0;
            mux = new MediaMuxer(dst.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            for (int i = 0; i < n; i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String m = f.getString(MediaFormat.KEY_MIME);
                if (m != null && (m.startsWith("video/") || m.startsWith("audio/"))) {
                    ex.selectTrack(i);
                    map[i] = mux.addTrack(f);
                    added++;
                } else {
                    map[i] = -1;
                }
            }
            if (added == 0) return false;
            ex.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            long base = ex.getSampleTime();
            if (base < 0) return false;
            mux.start();
            started = true;
            ByteBuffer buf = ByteBuffer.allocate(4 * 1024 * 1024);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            int wrote = 0;
            int lastPct = -1;
            long span = Math.max(1, endUs - base);
            while (true) {
                buf.clear();
                int size = ex.readSampleData(buf, 0);
                if (size < 0) break;
                long t = ex.getSampleTime();
                if (t > endUs) break;
                int tr = ex.getSampleTrackIndex();
                if (tr >= 0 && map[tr] >= 0 && t - base >= 0) {
                    bi.set(0, size, t - base,
                            (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
                    mux.writeSampleData(map[tr], buf, bi);
                    wrote++;
                    if (prog != null) {
                        int pct = (int) Math.min(99, Math.max(0, (t - base) * 100 / span));
                        if (pct != lastPct) { lastPct = pct; prog.on(pct); }
                    }
                }
                ex.advance();
            }
            mux.stop();
            started = false;
            return wrote > 0;
        } catch (Throwable e) {
            return false;
        } finally {
            try { if (mux != null) { if (started) mux.stop(); mux.release(); } } catch (Throwable t) {}
            try { ex.release(); } catch (Throwable t) {}
        }
    }
}
