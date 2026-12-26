/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.io.File;

/** Servicio breve (tipo mediaProjection) que toma UNA captura cuando no se está grabando y se apaga solo. */
public class ShotService extends Service {
    static final String CH = "gp_shot";
    final Handler h = new Handler(Looper.getMainLooper());

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        Diag.init(this);
        L.init(this);
        mkChannel();
        Notification n = notif();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(3, n, 32);   // FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            else startForeground(3, n);
        } catch (Throwable e) {
            try { startForeground(3, n); } catch (Throwable x) {}
        }
        final Intent data = ShotEngine.data;
        if (data == null) { finish(false, false); return START_NOT_STICKY; }
        // solo si acaba de salir el aviso del sistema (primera vez) se espera a que se cierre; con el permiso guardado va directo
        long wait = i != null ? i.getLongExtra("wait", 0L) : 0L;
        if (wait <= 0) take(data);
        else h.postDelayed(new Runnable() { public void run() { take(data); } }, wait);
        return START_NOT_STICKY;
    }

    void take(Intent data) {
        final MediaProjection mp;
        try {
            MediaProjectionManager pm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            mp = pm.getMediaProjection(ShotEngine.code, data);
            if (mp == null) throw new IllegalStateException("sin proyeccion");
            mp.registerCallback(new MediaProjection.Callback() { @Override public void onStop() {} }, h);
        } catch (Throwable e) {
            // el permiso guardado ya no sirve: se vuelve a pedir una vez
            Diag.err("shot.proj", e);
            ShotEngine.clear();
            finish(false, true);
            return;
        }
        ShotEngine.grab(this, mp, new ShotEngine.Cb() {
            public void grabbed() { try { mp.stop(); } catch (Throwable e) {} FloatService.shotGrabbed(); }
            public void done(File f) { try { mp.stop(); } catch (Throwable e) {} finish(true, false); }
            public void fail() { try { mp.stop(); } catch (Throwable e) {} finish(false, false); }
        });
    }

    void finish(boolean ok, boolean reask) {
        FloatService.shotResult(ok, reask);
        stopForeground(true);
        stopSelf();
    }

    void mkChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel c = new NotificationChannel(CH, L.tr("Captura"), NotificationManager.IMPORTANCE_LOW);
        c.setShowBadge(false);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(c);
    }

    Notification notif() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        int ic = getResources().getIdentifier("ic_stat", "drawable", getPackageName());
        b.setSmallIcon(ic != 0 ? ic : android.R.drawable.ic_menu_camera);
        b.setContentTitle("RecLite");
        b.setContentText(L.tr("Tomando captura…"));
        return b.build();
    }
}
