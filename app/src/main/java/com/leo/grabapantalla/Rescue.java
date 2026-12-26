/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Salvavidas de las grabaciones:
 *  - Journal: copia "en bruto" (cuadros ya codificados) que se va escribiendo junto al MP4. Si la app muere o el
 *    cierre del MP4 falla, de ahí se reconstruye un MP4 nuevo y reproducible.
 *  - verify: abre el MP4 recién guardado y comprueba que de verdad se puede reproducir.
 *  - sweep: al abrir la app, recupera las grabaciones que quedaron a medias.
 */
public class Rescue {
    static final int MAGIC = 0x524C4A31;   // "RLJ1"

    // ------------------------------------------------------------------ journal (escritura)

    public static class Journal {
        DataOutputStream out;
        public final File file;
        boolean broken, closed;
        long lastFlush;

        public Journal(File f) throws IOException {
            file = f;
            out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f), 262144));
            out.writeInt(MAGIC);
            lastFlush = System.nanoTime();
        }

        static byte[] csd(MediaFormat f, String k) {
            try {
                if (!f.containsKey(k)) return new byte[0];
                ByteBuffer b = f.getByteBuffer(k).duplicate();
                byte[] a = new byte[b.remaining()];
                b.get(a);
                return a;
            } catch (Throwable e) { return new byte[0]; }
        }

        public synchronized void format(boolean video, MediaFormat f) {
            if (broken || closed) return;
            try {
                if (video) {
                    out.writeByte(1);
                    out.writeUTF(f.getString(MediaFormat.KEY_MIME));
                    out.writeInt(f.getInteger(MediaFormat.KEY_WIDTH));
                    out.writeInt(f.getInteger(MediaFormat.KEY_HEIGHT));
                    byte[] a = csd(f, "csd-0"), b = csd(f, "csd-1");
                    out.writeInt(a.length);
                    out.write(a);
                    out.writeInt(b.length);
                    out.write(b);
                } else {
                    out.writeByte(2);
                    out.writeInt(f.getInteger(MediaFormat.KEY_SAMPLE_RATE));
                    out.writeInt(f.getInteger(MediaFormat.KEY_CHANNEL_COUNT));
                    byte[] a = csd(f, "csd-0");
                    out.writeInt(a.length);
                    out.write(a);
                }
                out.flush();
            } catch (Throwable e) { broken = true; Diag.err("journal.format", e); }
        }

        public synchronized void sample(boolean video, long pts, int flags, byte[] d, int n) {
            if (broken || closed) return;
            try {
                out.writeByte(video ? 3 : 4);
                out.writeInt(flags);
                out.writeLong(pts);
                out.writeInt(n);
                out.write(d, 0, n);
                long now = System.nanoTime();
                if (now - lastFlush > 500000000L) { out.flush(); lastFlush = now; }   // el sistema ya lo tiene aunque la app muera
            } catch (Throwable e) { broken = true; Diag.err("journal.sample", e); }
        }

        public synchronized void close() {
            if (closed) return;
            closed = true;
            try { out.flush(); out.close(); } catch (Throwable e) {}
        }
    }

    // ------------------------------------------------------------------ recuperar

    /** Reconstruye un MP4 desde el journal. true si quedó con video. */
    public static boolean recover(File jrn, File dst) {
        MediaFormat vf = null, af = null;
        long vCount = 0;
        DataInputStream in = null;
        try {
            // pasada 1: solo buscar los formatos (se saltan los cuadros)
            in = new DataInputStream(new BufferedInputStream(new FileInputStream(jrn), 262144));
            if (in.readInt() != MAGIC) return false;
            try {
                while (true) {
                    int t = in.readUnsignedByte();
                    if (t == 1) {
                        String mime = in.readUTF();
                        int w = in.readInt(), h = in.readInt();
                        vf = MediaFormat.createVideoFormat(mime, w, h);
                        byte[] a = new byte[in.readInt()];
                        in.readFully(a);
                        byte[] b = new byte[in.readInt()];
                        in.readFully(b);
                        if (a.length > 0) vf.setByteBuffer("csd-0", ByteBuffer.wrap(a));
                        if (b.length > 0) vf.setByteBuffer("csd-1", ByteBuffer.wrap(b));
                    } else if (t == 2) {
                        int sr = in.readInt(), ch = in.readInt();
                        af = MediaFormat.createAudioFormat("audio/mp4a-latm", sr, ch);
                        byte[] a = new byte[in.readInt()];
                        in.readFully(a);
                        if (a.length > 0) af.setByteBuffer("csd-0", ByteBuffer.wrap(a));
                    } else if (t == 3 || t == 4) {
                        in.readInt();
                        in.readLong();
                        int n = in.readInt();
                        if (n < 0 || n > 64 * 1048576) break;
                        int sk = 0;
                        while (sk < n) { int s = in.skipBytes(n - sk); if (s <= 0) throw new EOFException(); sk += s; }
                        if (t == 3) vCount++;
                    } else break;
                }
            } catch (EOFException e) { /* final cortado: normal si la app murió */ }
            in.close();
            in = null;
            if (vf == null || vCount < 2) return false;

            MediaMuxer mux = new MediaMuxer(dst.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            boolean started = false;
            long wroteV = 0;
            try {
                int vt = mux.addTrack(vf);
                int at = af != null ? mux.addTrack(af) : -1;
                mux.start();
                started = true;
                // pasada 2: escribir
                in = new DataInputStream(new BufferedInputStream(new FileInputStream(jrn), 262144));
                in.readInt();
                byte[] buf = new byte[1 << 20];
                MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
                boolean gotKey = false;
                long lastV = -1, lastA = -1;
                try {
                    while (true) {
                        int t = in.readUnsignedByte();
                        if (t == 1) {
                            in.readUTF(); in.readInt(); in.readInt();
                            in.skipBytes(0);
                            int la = in.readInt(); in.readFully(new byte[la]);
                            int lb = in.readInt(); in.readFully(new byte[lb]);
                        } else if (t == 2) {
                            in.readInt(); in.readInt();
                            int la = in.readInt(); in.readFully(new byte[la]);
                        } else if (t == 3 || t == 4) {
                            int flags = in.readInt();
                            long pts = in.readLong();
                            int n = in.readInt();
                            if (n < 0 || n > 64 * 1048576) break;
                            if (buf.length < n) buf = new byte[n + n / 4];
                            in.readFully(buf, 0, n);
                            if (t == 3) {
                                boolean key = (flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0;
                                if (!gotKey) { if (!key) continue; gotKey = true; }
                                if (pts <= lastV) pts = lastV + 1;
                                lastV = pts;
                                bi.set(0, n, pts, flags & MediaCodec.BUFFER_FLAG_KEY_FRAME);
                                mux.writeSampleData(vt, ByteBuffer.wrap(buf, 0, n), bi);
                                wroteV++;
                            } else if (at >= 0 && gotKey) {
                                if (pts <= lastA) pts = lastA + 1;
                                lastA = pts;
                                bi.set(0, n, pts, MediaCodec.BUFFER_FLAG_KEY_FRAME);
                                mux.writeSampleData(at, ByteBuffer.wrap(buf, 0, n), bi);
                            }
                        } else break;
                    }
                } catch (EOFException e) { /* final cortado */ }
                if (wroteV < 1) return false;
                mux.stop();
                started = false;
                return true;
            } finally {
                try { if (started) mux.stop(); } catch (Throwable e) {}
                try { mux.release(); } catch (Throwable e) {}
            }
        } catch (Throwable e) {
            Diag.err("recover", e);
            return false;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable e) {}
        }
    }

    // ------------------------------------------------------------------ verificar

    /** true si el MP4 se puede abrir: tiene video, duración y se puede leer el inicio y cerca del final. */
    public static boolean verify(File f) {
        if (f == null || !f.exists() || f.length() < 2048) return false;
        MediaExtractor ex = new MediaExtractor();
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            ex.setDataSource(f.getPath());
            int vt = -1;
            long dur = 0;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat tf = ex.getTrackFormat(i);
                String m = tf.getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("video/")) {
                    vt = i;
                    if (tf.containsKey(MediaFormat.KEY_DURATION)) dur = tf.getLong(MediaFormat.KEY_DURATION);
                    break;
                }
            }
            if (vt < 0) return false;
            ex.selectTrack(vt);
            ByteBuffer bb = ByteBuffer.allocate(3 * 1048576);
            if (ex.readSampleData(bb, 0) <= 0) return false;
            try {
                r.setDataSource(f.getPath());
                String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                long ms = d == null ? 0 : Long.parseLong(d);
                if (ms <= 0) return false;
                if (dur <= 0) dur = ms * 1000L;
            } catch (Throwable e) { return false; }
            if (dur > 1500000L) {
                ex.seekTo(dur - 700000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                if (ex.getSampleTime() < 0) return false;
            }
            return true;
        } catch (Throwable e) {
            Diag.err("verify", e);
            return false;
        } finally {
            try { ex.release(); } catch (Throwable e) {}
            try { r.release(); } catch (Throwable e) {}
        }
    }

    // ------------------------------------------------------------------ al abrir la app

    /** Recupera grabaciones que quedaron a medias (app cerrada por el sistema, apagón, etc.). Devuelve cuántas salvó. */
    public static int sweep(Context c) {
        if (RecorderService.recording || RecorderService.starting || RecorderService.finishing) return 0;
        int saved = 0;
        try {
            File dir = Cfg.dir(c);
            File[] all = dir.listFiles();
            if (all == null) return 0;
            for (int i = 0; i < all.length; i++) {
                File j = all[i];
                String n = j.getName();
                if (!n.endsWith(".rlj")) continue;
                String base = n.substring(0, n.length() - 4);
                File fin = new File(dir, base + ".mp4");
                File part = new File(dir, base + ".mp4.part");
                if (fin.exists() && verify(fin)) { j.delete(); part.delete(); continue; }
                File tmp = new File(dir, base + "_rec.tmp");
                boolean ok = recover(j, tmp) && verify(tmp);
                if (ok) {
                    File dst = new File(dir, base + "_recuperado.mp4");
                    if (tmp.renameTo(dst)) {
                        saved++;
                        if (fin.exists()) fin.delete();    // el MP4 dañado
                        Diag.log("sweep: recuperado " + dst.getName());
                    }
                } else {
                    Diag.log("sweep: no se pudo recuperar " + n);
                }
                tmp.delete();
                part.delete();
                j.delete();
            }
            // restos de grabaciones sin journal
            all = dir.listFiles();
            if (all != null) for (int i = 0; i < all.length; i++) {
                String n = all[i].getName();
                if (n.endsWith(".mp4.part") || n.endsWith("_rec.tmp")) all[i].delete();
            }
        } catch (Throwable e) { Diag.err("sweep", e); }
        return saved;
    }
}
