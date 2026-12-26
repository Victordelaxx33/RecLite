/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.Collection;
import java.util.HashSet;

/**
 * Imagenes, GIF y stickers de los anuncios guardados en el telefono: se descargan una sola vez
 * y se borran cuando ningun anuncio publicado los usa.
 */
class ImgCache {
    private static File dir(Context c) { return new File(c.getFilesDir(), "anun_img"); }

    /** Nombre de archivo propio de cada enlace. */
    private static String name(String url) throws Exception {
        byte[] h = MessageDigest.getInstance("SHA-1").digest(url.getBytes("UTF-8"));
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < h.length; i++) s.append(String.format(java.util.Locale.US, "%02x", h[i] & 0xff));
        return s.toString();
    }

    /** Lo guardado de ese enlace, o null si todavia no esta. */
    static synchronized byte[] get(Context c, String url) {
        try {
            File f = new File(dir(c), name(url));
            if (!f.isFile() || f.length() == 0) return null;
            byte[] data = new byte[(int) f.length()];
            RandomAccessFile in = new RandomAccessFile(f, "r");
            try { in.readFully(data); } finally { in.close(); }
            return data;
        } catch (Throwable e) { return null; }
    }

    /** Guarda primero en un archivo temporal para no dejar imagenes a medias. */
    static synchronized void put(Context c, String url, byte[] data) {
        try {
            File d = dir(c);
            if (!d.isDirectory() && !d.mkdirs()) return;
            File f = new File(d, name(url)), tmp = new File(d, f.getName() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try { out.write(data); } finally { out.close(); }
            if (!tmp.renameTo(f)) tmp.delete();
        } catch (Throwable e) {}
    }

    static synchronized void remove(Context c, String url) {
        try { new File(dir(c), name(url)).delete(); } catch (Throwable e) {}
    }

    /** Borra todo lo que no sea de estos enlaces. */
    static synchronized void keep(Context c, Collection<String> urls) {
        try {
            HashSet<String> names = new HashSet<String>();
            for (String u : urls) names.add(name(u));
            File[] all = dir(c).listFiles();
            if (all != null) for (int i = 0; i < all.length; i++) if (!names.contains(all[i].getName())) all[i].delete();
        } catch (Throwable e) {}
    }
}
