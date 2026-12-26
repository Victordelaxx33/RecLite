/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/**
 * Pantalla invisible que solo existe para mostrar el aviso del sistema («empezar a grabar / capturar») encima del juego.
 * Así la grabación empieza desde la bola flotante sin abrir RecLite. Se cierra sola al terminar.
 */
public class BallActivity extends Activity {
    static final String MODE = "mode";

    boolean shot;

    /** ¿Se puede empezar a grabar sin pasar por RecLite? (permisos listos y aviso de segundo plano ya visto). */
    static boolean ready(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences("cfg", 0);
            if (Build.VERSION.SDK_INT >= 23) {
                if (!Settings.canDrawOverlays(c)) return false;
                if (c.checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) return false;
                // el aviso de batería solo se pide una vez; si el teléfono ya tiene a RecLite sin restricción, RecLite nunca lo pidió y
                // «batt_asked» quedaba en falso: por eso la bola mandaba a la app aunque estuviera todo listo
                if (!sp.getBoolean("batt_asked", false)
                        && !((android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(c.getPackageName())) return false;
            }
            if (Build.VERSION.SDK_INT >= 33 && !((android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).areNotificationsEnabled()) return false;
            if (!Media.canExport(c)) return false;
            return true;
        } catch (Throwable e) { return false; }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        shot = "shot".equals(getIntent().getStringExtra(MODE));
        overridePendingTransition(0, 0);
        if (b != null) return;
        if (!shot && (RecorderService.recording || RecorderService.starting)) { finish(); return; }
        try {
            MediaProjectionManager pm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(pm.createScreenCaptureIntent(), 1);
        } catch (Throwable e) {
            Diag.err("ball.consent", e);
            if (shot) FloatService.shotResult(false, false);
            finish();
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req == 1) {
            if (res == RESULT_OK && d != null) {
                if (shot) {
                    ShotEngine.code = res;
                    ShotEngine.data = d;
                    try {
                        Intent i = new Intent(this, ShotService.class);
                        i.putExtra("wait", 280L);       // el aviso del sistema se acaba de cerrar
                        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                    } catch (Throwable e) { Diag.err("ball.shotsvc", e); FloatService.shotResult(false, false); }
                } else {
                    Intent i = new Intent(this, RecorderService.class);
                    i.putExtra("code", res);
                    i.putExtra("data", d);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                }
            } else if (shot) {
                FloatService.shotCancel();   // canceló: la bola vuelve a verse sin avisar de error
            }
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
