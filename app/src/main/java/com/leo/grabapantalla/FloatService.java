/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.Locale;

/**
 * Bola flotante. Una burbuja redonda que se arrastra y se pega al borde; al tocarla, 4 botones redondos salen en
 * arco desde ella: pausar, grabar/detener, captura y quitar la bola. Mientras se graba la burbuja muestra el tiempo.
 *
 * Para que NO salga en el video: con «Ocultar la bola mientras grabo» (por defecto) la burbuja se esconde sola
 * al empezar a grabar y queda solo una franja invisible en el borde; tocarla saca la bola unos segundos.
 * (No se usa FLAG_SECURE: en muchos teléfonos deja un cuadrado negro en la grabación.)
 *
 * No toca el motor de grabación: detiene y pausa con las mismas órdenes de la notificación y empieza a grabar
 * con una pantalla invisible (BallActivity) que solo muestra el aviso del sistema. Solo anima escala,
 * transparencia y desplazamiento; en reposo no hace nada salvo un reloj de 1 s.
 */
public class FloatService extends Service {
    public static final String A_OFF = "gp.ball.off";
    public static final String K_ON = "ball_on", K_HIDE = "ball_hide", K_SIDE = "ball_side", K_Y = "ball_y";
    public static volatile boolean running, appVisible;
    static FloatService inst;

    /** Color de la bola cuando está en reposo. 0 = el color principal del tema (el morado del logo). Para otro color: pon aquí 0xFFRRGGBB. */
    static final int BALL_COLOR = 0xFF36343B;
    static final int NID = 31;

    static final int BLACK = 0xFF111216, RED = 0xFFE5484D, DARK = 0xFF111216, GRAY = 0xFF111216, AMBER = 0xFFF2A20C, WHITE = 0xFFFFFFFF;
    static final String CH = "gp_ball";
    static final int M_HIDDEN = 0, M_BALL = 1, M_OPEN = 2, M_PEEK = 3;
    static final double[] ANG = {-78, -28, 28, 78};     // grados desde la horizontal que mira hacia el centro de la pantalla

    WindowManager wm;
    SharedPreferences sp;
    final Handler h = new Handler(Looper.getMainLooper());
    FrameLayout root, ball, menu;
    View bar;
    WindowManager.LayoutParams lp, mlp;
    ValueAnimator slideA;
    static final int MENU_IDLE = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
    static final int MENU_OPEN = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
    BallGlyph glyph;
    IconView icBall, icRec, icPause, icShot, icClose;
    TextView timer;
    GradientDrawable bgBall;
    FrameLayout[] btns = new FrameLayout[4];
    FrameLayout bRec, bPause, bShot, bClose;
    GradientDrawable bgRec;
    int BALL, BTN, R, W, H, STRIP, sw, sh, side, by, slop, lastState = -1, ballCol, mode, ink;
    /** Zonas del sistema que la bola no debe pisar (px): barra de estado, cámara/notch, controles de gestos o botones. */
    int insL, insT, insR, insB;
    /** Rango vertical útil de la bola (px), calculado UNA vez por pantalla: nada se calcula mientras arrastras. */
    int yLo, yHi, mLo, mHi, padT, padB;
    float byFrac = 0.33f;     // altura relativa de la bola (se conserva al girar el teléfono)
    int lastDpi;
    ValueAnimator slideYA;
    int oy;                   // altura de la bola mientras el menú está abierto (se corre solo lo necesario para que el menú quepa)
    String geoSig = "";       // firma de la pantalla (resolución + DPI): las medidas se guardan y solo se recalculan si cambia
    boolean shotBusy, flashing, touching;
    long lastTouch, fast;
    float timerSz = 9f;
    android.os.PowerManager pwr;

    // ---------- API estatica ----------

    /** Color de la bola en reposo. */
    static int idleCol() { return BALL_COLOR != 0 ? (BALL_COLOR | 0xFF000000) : (Theme.PRI | 0xFF000000); }

    /** Color del dibujo sobre la bola (oscuro sobre colores claros y blanco sobre oscuros). */
    static int inkFor(int bg) {
        double l = (0.299 * ((bg >> 16) & 255) + 0.587 * ((bg >> 8) & 255) + 0.114 * (bg & 255)) / 255.0;
        if (BALL_COLOR == 0) return Theme.ON_PRI | 0xFF000000;
        if (bg == (BALL_COLOR | 0xFF000000)) return 0xFFE6E0E9;      // el dibujo claro de la bola en reposo
        return l > 0.55 ? 0xFF111216 : 0xFFFFFFFF;
    }

    static boolean canOverlay(Context c) { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c); }

    public static void sync(Context c) { sync(c, false); }

    /** Enciende o apaga la bola según el ajuste (y el permiso de «mostrar sobre otras apps»). force = reconstruirla. */
    public static void sync(Context c, boolean force) {
        try {
            boolean want = c.getSharedPreferences("cfg", 0).getBoolean(K_ON, false) && canOverlay(c);
            if (want) {
                if (running && !force) return;
                Intent i = new Intent(c, FloatService.class);
                if (Build.VERSION.SDK_INT >= 26) {
                    try { c.startForegroundService(i); } catch (Throwable e) { c.startService(i); }
                } else c.startService(i);
            } else if (running) {
                c.stopService(new Intent(c, FloatService.class));
            }
        } catch (Throwable e) { Diag.err("ball.sync", e); }
    }

    /** La bola se esconde mientras RecLite está a la vista (ahí no hace falta). */
    public static void visibility() {
        final FloatService s = inst;
        if (s != null) s.h.post(new Runnable() { public void run() { s.applyVis(); } });
    }

    /** Avisa a la bola de que algo cambió (grabar / pausar / parar): revisa ya, sin esperar al siguiente turno del reloj. */
    public static void poke() {
        final FloatService s = inst;
        if (s != null) s.h.post(new Runnable() {
            public void run() {
                if (s.root == null) return;
                s.h.removeCallbacks(s.tick);
                s.h.post(s.tick);
            }
        });
    }

    /** Resultado de una captura hecha por ShotService (reask = el permiso guardado ya no servía y hay que pedirlo otra vez). */
    public static void shotResult(final boolean ok, final boolean reask) {
        final FloatService s = inst;
        if (s == null) return;
        s.h.post(new Runnable() {
            public void run() {
                if (reask) { s.askShot(); return; }
                s.shotDone(ok, !ok);      // si salió bien, el visto bueno ya se mostró al tomar el cuadro
            }
        });
    }

    /** El cuadro ya se tomó (aún falta guardarlo): la bola vuelve y confirma al instante. */
    public static void shotGrabbed() {
        final FloatService s = inst;
        if (s != null) s.h.post(new Runnable() { public void run() { s.shotGrabbedUi(); } });
    }

    public static void shotCancel() {
        final FloatService s = inst;
        if (s != null) s.h.post(new Runnable() { public void run() { s.shotDone(true, false); } });
    }

    // ---------- ciclo de vida ----------

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        Diag.init(this);
        L.init(this);
        sp = getSharedPreferences("cfg", 0);
        Theme.init(this, Cfg.get(sp, Cfg.THM_I), Cfg.get(sp, Cfg.AMO_I) == 1, Cfg.get(sp, Cfg.MOD_I));
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && A_OFF.equals(i.getAction())) { turnOff(); return START_NOT_STICKY; }
        goForeground();      // servicio en primer plano: Android no lo cierra solo mientras juegas (aviso mínimo, sin sonido)
        if (!sp.getBoolean(K_ON, false) || !canOverlay(this)) {
            stopBall();
            try { stopForeground(true); } catch (Throwable e) {}
            running = false;
            stopSelf();
            return START_NOT_STICKY;
        }
        inst = this;
        running = true;
        buildBall();
        return START_STICKY;
    }

    /** Quita la bola solo por ahora: el ajuste de Ajustes NO cambia y la bola vuelve la próxima vez que abras RecLite. */
    void goForeground() {
        try {
            mkChannel();
            startForeground(NID, notif());
        } catch (Throwable e) { Diag.err("ball.fg", e); }
    }

    void turnOff() {
        stopBall();
        try { stopForeground(true); } catch (Throwable e) {}
        running = false;
        if (inst == this) inst = null;
        stopSelf();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (root == null) return;
        okR = false;      // girar la pantalla: se vuelve a enviar todo
        okM = false;
        int dpi0 = lastDpi;
        lastDpi = getResources().getDisplayMetrics().densityDpi;
        if (dpi0 != 0 && dpi0 != lastDpi) { buildBall(); return; }     // cambió el DPI: los tamaños de la bola se calculan de nuevo
        screen();                                  // si es otra resolución u orientación se mide de nuevo; si no, se usan las medidas guardadas
        loadPos(false);                            // cada orientación recuerda su lado y su altura
        if (mode == M_OPEN) finishCollapse(); else place(mode);
    }

    @Override public void onDestroy() {
        stopBall();
        try { stopForeground(true); } catch (Throwable e) {}
        running = false;
        inst = null;
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    void mkChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel c = new NotificationChannel(CH, L.tr("Bola flotante"), NotificationManager.IMPORTANCE_MIN);
        c.setShowBadge(false);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(c);
    }

    Notification notif() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        int ic = getResources().getIdentifier("ic_stat", "drawable", getPackageName());
        b.setSmallIcon(ic != 0 ? ic : android.R.drawable.ic_menu_camera);
        b.setContentTitle("RecLite");
        b.setContentText(L.tr("Bola flotante activa"));
        b.setOngoing(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_MIN);
        Intent off = new Intent(this, FloatService.class).setAction(A_OFF);
        int fl = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE : PendingIntent.FLAG_UPDATE_CURRENT;
        b.addAction(android.R.drawable.ic_menu_close_clear_cancel, L.tr("Quitar"), PendingIntent.getService(this, 31, off, fl));
        return b.build();
    }

    // ---------- construcción ----------

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    void screen() {
        DisplayMetrics m = new DisplayMetrics();
        try { wm.getDefaultDisplay().getRealMetrics(m); } catch (Throwable e) { m = getResources().getDisplayMetrics(); }
        sw = m.widthPixels;
        sh = m.heightPixels;
        sysInsets();
    }

    /**
     * Zonas del sistema que la bola NO debe pisar: arriba (barra de estado / cámara) y abajo (controles de gestos o botones).
     * A los lados la bola llega hasta el borde (se pega ahí); arriba y abajo siempre queda un margen.
     * Se miden UNA vez por pantalla y se guardan con la firma «ancho x alto @ DPI» (RAM casi cero: 2 enteros + 1 texto corto).
     * Girar el teléfono es otra firma, así que cada orientación tiene sus propios márgenes.
     */
    void sysInsets() {
        int dpi = getResources().getDisplayMetrics().densityDpi;
        String sig = sw + "x" + sh + "@" + dpi;
        if (sig.equals(geoSig)) return;                  // misma pantalla: nada que recalcular
        geoSig = sig;
        insL = 0; insR = 0;                              // a los lados la bola llega hasta el borde de la pantalla
        String saved = sp == null ? null : sp.getString("geo2_" + sig, null);
        if (saved != null) {
            try {
                String[] q = saved.split(",");
                insT = Integer.parseInt(q[0]); insB = Integer.parseInt(q[1]);
                calcRange();
                return;
            } catch (Throwable e) {}
        }
        boolean land = sw > sh;
        int t = 0, b = 0;
        boolean ok = false;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                android.view.WindowInsets wi = wm.getMaximumWindowMetrics().getWindowInsets();
                // «IgnoringVisibility»: cuenta la barra de estado y los controles aunque un juego los esconda
                android.graphics.Insets bars = wi.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                android.graphics.Insets gest = wi.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.mandatorySystemGestures());
                t = bars.top;
                b = Math.max(bars.bottom, gest.bottom);   // zona de gestos obligatoria (deslizar para ir al inicio)
                ok = true;
            } catch (Throwable e) {}
        }
        if (!ok) {
            try {
                // Android 5-10: alturas que declara el sistema (barra de estado y de navegación)
                Resources rs = getResources();
                int id = rs.getIdentifier("status_bar_height", "dimen", "android");
                if (id > 0) t = rs.getDimensionPixelSize(id);
                int sid = rs.getIdentifier("config_showNavigationBar", "bool", "android");
                boolean keys = sid > 0 && rs.getBoolean(sid);
                // en horizontal los botones de 3 teclas van al costado (no abajo): abajo solo cuenta la zona de gestos
                int nid = rs.getIdentifier(keys && !land ? "navigation_bar_height" : "navigation_bar_gesture_height", "dimen", "android");
                if (nid > 0) b = rs.getDimensionPixelSize(nid);
            } catch (Throwable e) { t = dp(24); }
        }
        // mínimos: aunque el sistema declare 0, nunca se pega al borde de arriba ni al de abajo
        insT = Math.max(t, dp(land ? 8 : 24));
        insB = Math.max(b, dp(land ? 24 : 16));
        calcRange();
        if (sp != null) sp.edit().putString("geo2_" + sig, insT + "," + insB).apply();
    }

    /** Rango vertical de la bola y del menú abierto. Si la pantalla es tan baja que no cabe, se centra en vez de salirse. */
    void calcRange() {
        padT = dp(6); padB = dp(10);                      // aire extra por encima de los márgenes del sistema
        yLo = insT + padT;
        yHi = sh - insB - BALL - padB;
        if (yHi < yLo) yLo = yHi = (yLo + yHi) / 2;
        int pad = (H - BALL) / 2;                         // el menú abierto mide más que la bola: necesita más sitio arriba y abajo
        mLo = yLo + pad; mHi = yHi - pad;
        if (mHi < mLo) { mLo = mHi = (yLo + yHi) / 2; }   // no cabe: el menú se centra
    }

    /** Altura (px) <-> posición relativa 0..1 dentro del rango útil: al girar o cambiar de pantalla la bola conserva su sitio relativo y nunca sale del rango. */
    float fracOf(int y) { return yHi <= yLo ? 0.5f : Math.max(0f, Math.min(1f, (y - yLo) / (float) (yHi - yLo))); }
    int yOf(float f) { return yLo + Math.round(f * (yHi - yLo)); }

    FrameLayout mkBtn(int icon, int fill, int glyph, IconView[] out) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        f.setBackground(g);
        IconView v = new IconView(this, icon, glyph);
        f.addView(v, new FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER));
        out[0] = v;
        f.setTag(g);
        if (Build.VERSION.SDK_INT >= 21) f.setElevation(dp(3));
        return f;
    }

    void buildBall() {
        stopBall();
        BALL = dp(46);
        BTN = dp(38);
        R = dp(62);
        W = dp(102);
        H = dp(164);
        STRIP = dp(14);
        lastDpi = getResources().getDisplayMetrics().densityDpi;
        geoSig = "";
        slop = ViewConfiguration.get(this).getScaledTouchSlop();
        screen();
        loadPos(true);
        shotBusy = false;
        flashing = false;
        touching = false;
        lastState = -1;
        lastTouch = SystemClock.elapsedRealtime();

        root = new FrameLayout(this);
        ball = new FrameLayout(this);
        bgBall = new GradientDrawable();
        bgBall.setShape(GradientDrawable.OVAL);
        ballCol = idleCol();
        ink = inkFor(ballCol);
        bgBall.setColor(ballCol);
        bgBall.setStroke(Math.max(1, dp(1f)), Theme.mix(ballCol, 0xFFFFFFFF, 0.14f));
        ball.setBackground(bgBall);
        glyph = new BallGlyph(this);
        glyph.setInk(ink);
        ball.addView(glyph, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        icBall = new IconView(this, IconView.CHECK, ink);          // solo para el visto bueno de la captura
        icBall.setVisibility(View.GONE);
        ball.addView(icBall, new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        timer = new TextView(this);
        timer.setTextColor(WHITE);
        timer.setTextSize(9);
        timerSz = 9f;
        timer.setTypeface(Typeface.DEFAULT_BOLD);
        timer.setShadowLayer(dp(1.5f), 0, dp(1), 0x66000000);       // más legible sobre cualquier color
        timer.setGravity(Gravity.CENTER);
        timer.setSingleLine(true);
        timer.setVisibility(View.GONE);
        ball.addView(timer, new FrameLayout.LayoutParams(BALL, BALL, Gravity.CENTER));
        if (Build.VERSION.SDK_INT >= 21) ball.setElevation(dp(5));

        IconView[] o = new IconView[1];
        bPause = mkBtn(IconView.PAUSE, Theme.SURF3 | 0xFF000000, Theme.TXT, o); icPause = o[0];
        bRec = mkBtn(IconView.REC, RED, WHITE, o); icRec = o[0];
        bgRec = (GradientDrawable) bRec.getTag();
        bShot = mkBtn(IconView.CAMERA, Theme.SURF3 | 0xFF000000, Theme.TXT, o); icShot = o[0];
        bClose = mkBtn(IconView.CLOSE, Theme.SURF3 | 0xFF000000, Theme.TXT, o); icClose = o[0];
        btns = new FrameLayout[]{bPause, bRec, bShot, bClose};
        bPause.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onPause(); } });
        bRec.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onRec(); } });
        bShot.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onShot(); } });
        bClose.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClose(); } });
        root.addView(ball, new FrameLayout.LayoutParams(BALL, BALL));
        bar = new View(this);
        GradientDrawable bg2 = new GradientDrawable();
        bg2.setShape(GradientDrawable.RECTANGLE);
        bg2.setCornerRadius(dp(3));
        bg2.setColor(0x99FFFFFF);
        bar.setBackground(bg2);
        bar.setVisibility(View.GONE);
        root.addView(bar, new FrameLayout.LayoutParams(dp(4), dp(40), Gravity.CENTER_VERTICAL | Gravity.RIGHT));
        menu = new FrameLayout(this);
        for (int i = 0; i < 4; i++) {
            btns[i].setVisibility(View.GONE);
            press(btns[i]);
            menu.addView(btns[i], new FrameLayout.LayoutParams(BTN, BTN));
        }
        ball.setOnTouchListener(dragger());
        root.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (mode == M_HIDDEN) {
                    int a = e.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN) return true;
                    if (a == MotionEvent.ACTION_UP) { lastTouch = SystemClock.elapsedRealtime(); showBall(true); return true; }
                }
                return false;
            }
        });
        menu.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE) {
                    // un toque fuera cierra el menú, salvo que sea sobre la propia bola (ella lo gestiona)
                    h.postDelayed(new Runnable() { public void run() {
                        if (mode == M_OPEN && !touching && SystemClock.elapsedRealtime() - lastTouch > 350) collapse(true);
                    } }, 90);
                }
                return false;
            }
        });

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        int fl = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
        lp = new WindowManager.LayoutParams(BALL, BALL, type, fl, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        cutoutOk(lp);
        mlp = new WindowManager.LayoutParams(1, 1, type, MENU_IDLE, PixelFormat.TRANSLUCENT);
        mlp.gravity = Gravity.TOP | Gravity.LEFT;
        cutoutOk(mlp);
        okR = false;      // ventanas nuevas: la primera orden siempre se envía
        okM = false;
        mode = M_BALL;
        place(M_BALL);
        try {
            wm.addView(menu, mlp);           // el menú va debajo de la bola; la bola nunca cambia de tamaño ni de sitio
            wm.addView(root, lp);
        } catch (Throwable e) {
            Diag.err("ball.add", e);
            root = null;
            return;
        }
        ball.setScaleX(0.4f);
        ball.setScaleY(0.4f);
        ball.setAlpha(0f);
        ball.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(380).setInterpolator(Theme.OUT).start();
        applyVis();
        state();
        h.removeCallbacks(tick);
        h.postDelayed(tick, 1000);
    }

    void stopBall() {
        framePending = false;
        try { android.view.Choreographer.getInstance().removeFrameCallback(dragFrame); } catch (Throwable e) {}
        boostUi(false);
        h.removeCallbacks(tick);
        h.removeCallbacks(autoClose);
        if (root != null) {
            try { wm.removeView(root); } catch (Throwable e) {}
            root = null;
        }
        if (menu != null) {
            try { wm.removeView(menu); } catch (Throwable e) {}
            menu = null;
        }
    }

    void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) { lastTouch = SystemClock.elapsedRealtime(); x.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).setInterpolator(Theme.OUT).start(); }
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(Theme.OUT).start();
                return false;
            }
        });
    }

    // ---------- geometría ----------

    int clampY(int y) {
        // arriba llega hasta justo debajo de la barra de estado / cámara y abajo hasta justo encima de los controles de gestos (con aire)
        return Math.max(yLo, Math.min(y, yHi));
    }

    /** Altura de la bola con el menú abierto: la misma, salvo que cerca de los bordes se corre lo justo para que el menú quepa entero. */
    int menuY(int y) {
        return Math.max(mLo, Math.min(y, mHi));
    }

    /** Desliza la bola en vertical (al abrir/cerrar el menú cerca de un borde). */
    void slideY(int from, int to) {
        if (from == to || lp == null) return;
        if (slideYA != null) slideYA.cancel();
        ValueAnimator a = ValueAnimator.ofInt(from, to);
        slideYA = a;
        a.setDuration(180);
        a.setInterpolator(Theme.OUT);
        final int target = to;
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) { if (lp != null && root != null) { lp.y = (Integer) va.getAnimatedValue(); updRoot(); } }
        });
        a.start();
    }

    /** Deja que la ventana llegue hasta los bordes laterales aunque haya cámara/notch (si no, en horizontal la bola no alcanzaba el borde). */
    void cutoutOk(WindowManager.LayoutParams p) {
        try {
            if (Build.VERSION.SDK_INT >= 30) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            else if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        } catch (Throwable e) {}
    }

    int ballLeft() { return side == 0 ? insL + dp(4) : sw - insR - BALL - dp(4); }

    void setM(View v, int x, int y) {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
        p.leftMargin = x;
        p.topMargin = y;
        v.setLayoutParams(p);
    }

    /** La bola queda anclada al borde (derecha o izquierda) y centrada en vertical dentro de la ventana: así, aunque Android tarde un cuadro en aplicar el nuevo tamaño de la ventana, la bola no salta de sitio. */
    void setG(View v) {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
        p.gravity = (side == 1 ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL;
        p.leftMargin = 0;
        p.topMargin = 0;
        v.setLayoutParams(p);
    }

    /** Centro (x, y) de cada botón dentro de la ventana abierta, en arco alrededor de la bola. */
    int[] btnCenter(int k) {
        double a = Math.toRadians(ANG[k]);
        int cx = side == 1 ? W - BALL / 2 : BALL / 2;
        int cy = H / 2;
        int x = cx + (int) Math.round((side == 1 ? -1 : 1) * R * Math.cos(a));
        int y = cy + (int) Math.round(R * Math.sin(a));
        return new int[]{x, y};
    }

    /** Coloca la ventana y los hijos según el modo (escondida / bola / abierta). */
    void place(int m) {
        if (root == null) return;
        if (slideA != null) { slideA.cancel(); slideA = null; }
        if (slideYA != null) { slideYA.cancel(); slideYA = null; }
        mode = m;
        if (m == M_OPEN) oy = menuY(by);
        if (m == M_HIDDEN) {
            lp.width = STRIP;
            lp.height = dp(72);
            lp.x = side == 0 ? insL : sw - insR - STRIP;
            lp.y = by + BALL / 2 - dp(36);
            FrameLayout.LayoutParams bp = (FrameLayout.LayoutParams) bar.getLayoutParams();
            bp.gravity = (side == 0 ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL;
            bar.setLayoutParams(bp);
        } else {
            lp.width = BALL;
            lp.height = BALL;
            lp.y = m == M_OPEN ? oy : by;
            lp.x = m == M_PEEK ? peekX() : ballLeft();
        }
        if (m == M_OPEN) {
            mlp.alpha = 1f;
            mlp.width = W;
            mlp.height = H;
            mlp.flags = MENU_OPEN;
            mlp.x = side == 1 ? ballLeft() - (W - BALL) : ballLeft();
            mlp.y = oy - (H - BALL) / 2;
            for (int k = 0; k < 4; k++) { int[] c = btnCenter(k); setM(btns[k], c[0] - BTN / 2, c[1] - BTN / 2); }
        } else {
            // menú cerrado: ventana con transparencia total. El sistema no la compone (una capa menos sobre el juego = menos trabajo de GPU
            // y menos retraso de entrada). La ventana sigue creada, así que su orden debajo de la bola no cambia y abrir el menú es instantáneo.
            mlp.alpha = 0f;
            mlp.width = 1;
            mlp.height = 1;
            mlp.flags = MENU_IDLE;
            mlp.x = 0;
            mlp.y = 0;
        }
        upd();
    }

    String ori() { return sw > sh ? "land" : "port"; }

    /** Lado y altura guardados para la orientación actual (cada una recuerda la suya). Si aún no hay, conserva lo que tenía. */
    void loadPos(boolean first) {
        String o = ori();
        int sd = sp.getInt(K_SIDE + "_" + o, -1);
        float r = sp.getFloat("ball_r_" + o, -1f);          // posición relativa dentro del rango útil (nuevo)
        if (sd < 0 && first) sd = sp.getInt(K_SIDE, 1);
        if (sd >= 0) side = sd;
        if (r >= 0f) {
            byFrac = r;
            by = clampY(yOf(byFrac));
        } else {
            // versiones anteriores guardaban «y / alto de pantalla»: se convierte una sola vez al rango útil
            float f = sp.getFloat("ball_f_" + o, -1f);
            if (f < 0 && first) f = sp.getInt(K_Y, sh / 3) / (float) sh;
            if (f >= 0) { by = clampY(Math.round(f * sh)); byFrac = fracOf(by); }
            else by = clampY(yOf(byFrac));
        }
        oy = by;
    }

    void savePos() {
        String o = ori();
        sp.edit().putInt(K_SIDE, side).putInt(K_Y, by).putInt(K_SIDE + "_" + o, side).putFloat("ball_r_" + o, byFrac).apply();
    }

    /** Posición con la bola guardada por la mitad en el borde. */
    int peekX() { return side == 0 ? insL - BALL / 2 : sw - insR - BALL / 2; }

    /** Solo la ventana de la bola (al arrastrar, deslizar o pegarse al borde): una llamada menos al sistema por cuadro. */
    void updRoot() {
        if (root == null) return;
        // si la ventana ya está tal cual, no se llama al sistema (cada updateViewLayout es una llamada entre procesos + un cambio de capa)
        if (okR && sR[0] == lp.x && sR[1] == lp.y && sR[2] == lp.width && sR[3] == lp.height && sR[4] == lp.flags) return;
        try {
            wm.updateViewLayout(root, lp);
            sR[0] = lp.x; sR[1] = lp.y; sR[2] = lp.width; sR[3] = lp.height; sR[4] = lp.flags;
            okR = true;
        } catch (Throwable e) {}
    }

    void updMenu() {
        if (menu == null || mlp == null) return;
        int a = mlp.alpha > 0f ? 1 : 0;
        if (okM && sM[0] == mlp.x && sM[1] == mlp.y && sM[2] == mlp.width && sM[3] == mlp.height && sM[4] == mlp.flags && sM[5] == a) return;
        try {
            wm.updateViewLayout(menu, mlp);
            sM[0] = mlp.x; sM[1] = mlp.y; sM[2] = mlp.width; sM[3] = mlp.height; sM[4] = mlp.flags; sM[5] = a;
            okM = true;
        } catch (Throwable e) {}
    }

    void upd() {
        if (root == null) return;
        updRoot();
        updMenu();
    }

    // última posición/tamaño que de verdad se le dijo al sistema, para no repetir llamadas iguales
    final int[] sR = new int[5], sM = new int[6];
    boolean okR, okM;

    // ---------- arrastrar ----------

    // El dedo manda ~120-240 eventos por segundo, pero la pantalla solo dibuja 60-120 cuadros: mandar una orden al sistema por cada
    // evento llenaba la cola (input lag). Ahora se guarda la última posición y se manda UNA sola vez por cuadro, justo antes de dibujarlo.
    boolean framePending;
    int prevPrio = Integer.MIN_VALUE;
    final android.view.Choreographer.FrameCallback dragFrame = new android.view.Choreographer.FrameCallback() {
        public void doFrame(long nanos) { framePending = false; updRoot(); }
    };

    void schedUpd() {
        if (framePending) return;
        framePending = true;
        try { android.view.Choreographer.getInstance().postFrameCallback(dragFrame); }
        catch (Throwable e) { framePending = false; updRoot(); }
    }

    /** Manda ya la posición pendiente (al soltar, al cerrar). */
    void flushUpd() {
        if (!framePending) return;
        framePending = false;
        try { android.view.Choreographer.getInstance().removeFrameCallback(dragFrame); } catch (Throwable e) {}
        updRoot();
    }

    /** Mientras el dedo está sobre la bola, el hilo de la pantalla pasa por delante del codificador de video en el reparto de CPU (se devuelve al soltar). */
    void boostUi(boolean on) {
        try {
            if (on) {
                if (prevPrio == Integer.MIN_VALUE) {
                    prevPrio = android.os.Process.getThreadPriority(android.os.Process.myTid());
                    if (prevPrio > android.os.Process.THREAD_PRIORITY_DISPLAY) android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);
                    else prevPrio = Integer.MIN_VALUE;
                }
            } else if (prevPrio != Integer.MIN_VALUE) {
                android.os.Process.setThreadPriority(prevPrio);
                prevPrio = Integer.MIN_VALUE;
            }
        } catch (Throwable e) { prevPrio = Integer.MIN_VALUE; }
    }

    View.OnTouchListener dragger() {
        return new View.OnTouchListener() {
            float dx, dy;
            int sx, sy;
            boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        touching = true;
                        boostUi(true);
                        lastTouch = SystemClock.elapsedRealtime();
                        dx = e.getRawX(); dy = e.getRawY(); moved = false;
                        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).setInterpolator(Theme.OUT).start();
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float mx = e.getRawX() - dx, my = e.getRawY() - dy;
                        if (!moved && Math.hypot(mx, my) > slop) {
                            moved = true;
                            if (mode == M_OPEN) collapse(false);
                            if (slideA != null) { slideA.cancel(); slideA = null; }
                            if (slideYA != null) { slideYA.cancel(); slideYA = null; }
                            if (mode == M_PEEK) { mode = M_BALL; ball.animate().alpha(1f).setDuration(150).start(); }
                            sx = lp.x; sy = by; dx = e.getRawX(); dy = e.getRawY(); mx = 0; my = 0;
                        }
                        if (moved) {
                            int nx = Math.max(insL - BALL / 2, Math.min(sx + (int) mx, sw - insR - BALL / 2));
                            int ny = clampY(sy + (int) my);
                            // sin cambio de posición no se molesta al sistema (cada updateViewLayout es una llamada entre procesos)
                            // (y las que sí hay se juntan: una sola por cuadro de pantalla, ver dragFrame)
                            if (nx != lp.x || ny != lp.y) { lp.x = nx; by = ny; lp.y = ny; byFrac = fracOf(by); schedUpd(); }
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        touching = false;
                        boostUi(false);
                        flushUpd();
                        lastTouch = SystemClock.elapsedRealtime();
                        v.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(Theme.OUT).start();
                        if (moved) snap();
                        else if (e.getActionMasked() == MotionEvent.ACTION_UP) { if (mode == M_OPEN) collapse(true); else if (mode == M_PEEK || mode == M_HIDDEN) showBall(true); else expand(); }
                        return true;
                }
                return false;
            }
        };
    }

    /** Al soltar, la bola se pega suavemente al borde más cercano. */
    void snap() {
        final int from = lp.x;
        side = (lp.x + BALL / 2) < sw / 2 ? 0 : 1;
        final int to = ballLeft();
        by = clampY(by);
        byFrac = fracOf(by);
        savePos();
        ValueAnimator a = ValueAnimator.ofInt(from, to);
        a.setDuration(240);
        a.setInterpolator(Theme.OUT);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) { if (lp != null && mode == M_BALL) { lp.x = (Integer) va.getAnimatedValue(); updRoot(); } }
        });
        a.start();
    }

    // ---------- abrir / cerrar ----------

    void expand() {
        if (mode != M_BALL || root == null) return;
        place(M_OPEN);
        if (oy != by) { lp.y = by; updRoot(); slideY(by, oy); }      // cerca de un borde la bola sube/baja lo justo para que quepa el menú
        int[] bc = {side == 1 ? W - BALL / 2 : BALL / 2, H / 2};
        for (int k = 0; k < 4; k++) {
            FrameLayout b = btns[k];
            int[] c = btnCenter(k);
            b.animate().cancel();
            b.setVisibility(View.VISIBLE);
            b.setAlpha(0f);
            b.setScaleX(0.5f);
            b.setScaleY(0.5f);
            b.setTranslationX(bc[0] - c[0]);     // salen desde la bola
            b.setTranslationY(bc[1] - c[1]);
            b.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(0f).translationY(0f).setStartDelay(40 + k * 35L).setDuration(300).setInterpolator(Theme.OUT).start();
        }
        h.removeCallbacks(autoClose);
        h.postDelayed(autoClose, 5000);
    }

    final Runnable autoClose = new Runnable() { public void run() { if (mode == M_OPEN) collapse(true); } };

    void collapse(boolean animate) {
        if (mode != M_OPEN || root == null) return;
        h.removeCallbacks(autoClose);
        if (!animate) { finishCollapse(); return; }
        mode = M_BALL;      // evita que otro toque lo cierre dos veces
        int[] bc = {side == 1 ? W - BALL / 2 : BALL / 2, H / 2};
        for (int k = 0; k < 4; k++) {
            int[] c = btnCenter(k);
            btns[k].animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).translationX(bc[0] - c[0]).translationY(bc[1] - c[1])
                    .setStartDelay(0).setDuration(170).setInterpolator(Theme.IN).start();
        }
        h.postDelayed(new Runnable() { public void run() { finishCollapse(true); } }, 190);
    }

    void finishCollapse() { finishCollapse(false); }

    void finishCollapse(boolean slide) {
        if (root == null) return;
        int from = oy;
        for (int k = 0; k < 4; k++) {
            btns[k].animate().cancel();
            btns[k].setVisibility(View.GONE);
            btns[k].setAlpha(1f); btns[k].setScaleX(1f); btns[k].setScaleY(1f); btns[k].setTranslationX(0f); btns[k].setTranslationY(0f);
        }
        place(M_BALL);
        if (slide && from != by) { lp.y = from; updRoot(); slideY(from, by); }      // vuelve a su sitio con un deslizamiento
    }

    // ---------- esconder / mostrar (para que no salga en el video) ----------

    boolean wantHidden() {
        return RecorderService.recording || RecorderService.starting;
    }

    /** Opción «Ocultar la bola mientras grabo»: se desvanece y queda una barrita fina en el borde; tocarla saca la bola. */
    void hideBall(boolean animate) {
        if (root == null || mode == M_HIDDEN) return;
        if (mode == M_OPEN) collapse(false);
        if (slideA != null) { slideA.cancel(); slideA = null; }
        if (!animate) { ball.setVisibility(View.GONE); place(M_HIDDEN); bar.setAlpha(1f); bar.setVisibility(View.VISIBLE); return; }
        mode = M_HIDDEN;      // ya no se puede tocar mientras se desvanece
        ball.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(220).setInterpolator(Theme.IN).withEndAction(new Runnable() {
            public void run() {
                if (root == null || mode != M_HIDDEN) return;
                ball.setVisibility(View.GONE);
                place(M_HIDDEN);
                bar.setAlpha(0f);
                bar.setVisibility(View.VISIBLE);
                bar.animate().alpha(1f).setDuration(260).setInterpolator(Theme.OUT).start();
            }
        }).start();
    }

    /** Sin la opción de ocultar: a los 3 s la bola se guarda por la mitad en el borde y se pone un poco transparente. */
    void peekBall() {
        if (root == null || mode != M_BALL) return;
        slide(peekX(), M_PEEK, true, Theme.IN);
        ball.animate().alpha(0.55f).setDuration(280).setInterpolator(Theme.IN).start();
    }

    /** Vuelve a salir entera con la misma animación a la inversa. */
    void showBall(boolean animate) {
        if (root == null) return;
        if (mode == M_PEEK) {
            slide(ballLeft(), M_BALL, animate, Theme.OUT);
            ball.animate().alpha(1f).setDuration(280).setInterpolator(Theme.OUT).start();
            return;
        }
        if (mode != M_HIDDEN) return;
        ball.animate().cancel();
        bar.animate().cancel();
        bar.setVisibility(View.GONE);
        place(M_BALL);
        ball.setVisibility(View.VISIBLE);
        state();      // mientras estuvo escondida no se actualizaba el reloj: se pone al día ya
        if (!animate) { ball.setAlpha(1f); ball.setScaleX(1f); ball.setScaleY(1f); return; }
        ball.setAlpha(0f);
        ball.setScaleX(0.6f);
        ball.setScaleY(0.6f);
        ball.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(Theme.OUT).start();
    }

    void slide(final int to, final int m, boolean animate, android.view.animation.Interpolator ip) {
        if (slideA != null) { slideA.cancel(); slideA = null; }
        mode = m;
        if (!animate) { lp.x = to; updRoot(); return; }
        ValueAnimator a = ValueAnimator.ofInt(lp.x, to);
        a.setDuration(280);
        a.setInterpolator(ip);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) { if (lp != null && (mode == m)) { lp.x = (Integer) va.getAnimatedValue(); updRoot(); } }
        });
        slideA = a;
        a.start();
    }

    void applyVis() {
        if (root == null) return;
        if (appVisible) { if (mode == M_OPEN) collapse(false); root.animate().cancel(); root.setAlpha(1f); root.setVisibility(View.INVISIBLE); }
        else if (!shotBusy && root.getVisibility() != View.VISIBLE) {
            root.animate().cancel();
            root.setAlpha(1f);
            root.setVisibility(View.VISIBLE);
        }
    }

    // ---------- estado ----------

    final Runnable tick = new Runnable() {
        public void run() {
            if (root == null) return;
            state();
            boolean hide = wantHidden();
            long idle = SystemClock.elapsedRealtime() - lastTouch;
            if (hide && mode == M_BALL && !touching && !shotBusy && idle > 3000) { if (sp.getBoolean(K_HIDE, false)) hideBall(true); else peekBall(); }
            else if (!hide && (mode == M_HIDDEN || mode == M_PEEK)) showBall(true);
            h.postDelayed(this, nextTick());
        }
    };

    long nextTick() {
        if (SystemClock.elapsedRealtime() < fast) return 500;
        // RecorderService.fire() llama a poke(): los cambios de grabación se ven al instante, el reloj solo es red de seguridad
        if (appVisible) return 5000;
        // grabando con la bola escondida: solo hay que enterarse de que paró (poke() avisa al instante); el reloj es red de seguridad
        if (RecorderService.recording && !RecorderService.paused && !RecorderService.starting && mode == M_HIDDEN && !shotBusy && !flashing) return 3000;
        if (RecorderService.recording || RecorderService.starting || shotBusy || mode != M_BALL || flashing) return 1000;
        // pantalla apagada y sin grabar: no hay nada que vigilar, el reloj casi no despierta al teléfono
        try {
            if (pwr == null) pwr = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pwr != null && !pwr.isInteractive()) return 15000;
        } catch (Throwable e) {}
        return 5000;
    }

    /** Revisa el estado más seguido durante unos segundos (justo después de tocar un botón). */
    void boost() {
        fast = SystemClock.elapsedRealtime() + 8000;
        h.removeCallbacks(tick);
        h.postDelayed(tick, 350);
    }

    static String fmt(int s) {
        if (s >= 3600) return String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    /** Colores, iconos y tiempo según listo / grabando / pausado. Solo cambia algo si cambió el estado (el tiempo, cada segundo). */
    void state() {
        if (root == null) return;
        boolean rec = RecorderService.recording, paused = RecorderService.paused, st = RecorderService.starting;
        if ((rec || st) && mode == M_BALL && !flashing) { /* el reloj se actualiza abajo */ }
        int s = (rec ? 1 : 0) | (paused ? 2 : 0) | (st ? 4 : 0);
        // con la bola escondida (lo normal mientras juegas y grabas) nadie ve el reloj: no se toca la vista, así la ventana no se redibuja cada segundo
        if (rec && !flashing && mode != M_HIDDEN) {
            String tx = fmt(RecorderService.secs);
            float tsz = tx.length() > 5 ? 7.5f : 9f;
            if (tsz != timerSz) { timerSz = tsz; timer.setTextSize(tsz); }     // cambiar el tamaño fuerza una medición: solo si de verdad cambió
            if (!touching && !tx.contentEquals(timer.getText())) timer.setText(tx);     // con el dedo encima no se redibuja la ventana: se actualiza al soltar
        }
        if (s == lastState) return;
        lastState = s;
        int col = rec && paused ? AMBER : ((rec || st) ? RED : idleCol());
        if (!flashing) {
            boolean showT = rec || st;
            timer.setVisibility(showT ? View.VISIBLE : View.GONE);
            glyph.setVisibility(showT ? View.GONE : View.VISIBLE);
            if (st && !rec) timer.setText("…");
        }
        if (col != ballCol) {
            ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(), ballCol, col);
            a.setDuration(260);
            a.setInterpolator(Theme.INOUT);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator va) { bgBall.setColor((Integer) va.getAnimatedValue()); }
            });
            a.start();
            ballCol = col;
        }
        icRec.setType((rec || st) ? IconView.STOP : IconView.REC);
        icPause.setType(rec && paused ? IconView.PLAY : IconView.PAUSE);
        bPause.setAlpha(rec ? 1f : 0.45f);
    }

    // ---------- acciones ----------

    void onRec() {
        collapse(true);
        boost();
        try {
            if (RecorderService.recording || RecorderService.starting) {
                startService(new Intent(this, RecorderService.class).setAction(RecorderService.A_STOP));
            } else if (BallActivity.ready(this)) {
                // empieza desde la bola: solo sale el aviso del sistema encima del juego, RecLite no se abre
                Intent i = new Intent(this, BallActivity.class);
                i.putExtra(BallActivity.MODE, "rec");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(i);
                lastTouch = SystemClock.elapsedRealtime();     // y a los 3 s de grabar se guarda por la mitad
            } else {
                // faltan permisos: ahí sí hay que pasar por RecLite
                Intent i = new Intent(this, MainActivity.class);
                i.putExtra("gp.rec", true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        } catch (Throwable e) { Diag.err("ball.rec", e); }
    }

    void onPause() {
        if (!RecorderService.recording) {
            // sin grabación no hay nada que pausar: el botón se sacude un poco
            bPause.animate().translationXBy(dp(5)).setDuration(60).withEndAction(new Runnable() {
                public void run() { bPause.animate().translationX(0f).setDuration(120).setInterpolator(Theme.OUT).start(); }
            }).start();
            return;
        }
        boost();
        try { startService(new Intent(this, RecorderService.class).setAction(RecorderService.A_PAUSE)); } catch (Throwable e) { Diag.err("ball.pause", e); }
        h.removeCallbacks(autoClose);
        h.postDelayed(autoClose, 2500);
    }

    void onClose() {
        if (root == null) return;
        collapse(false);
        h.removeCallbacks(tick);
        Toast.makeText(this, L.tr("Bola quitada. Vuelve cuando abras RecLite"), Toast.LENGTH_SHORT).show();
        // se desvanece y se encoge antes de irse
        root.animate().alpha(0f).scaleX(0.7f).scaleY(0.7f).setDuration(200).setInterpolator(Theme.IN).withEndAction(new Runnable() {
            public void run() { turnOff(); }
        }).start();
    }

    // ---------- captura ----------

    void onShot() {
        if (shotBusy) return;
        shotBusy = true;
        // cierra el menú sin animación y esconde la bola al instante: así no salen en la captura y no hay que esperar
        collapse(false);
        if (root != null) { root.animate().cancel(); root.setVisibility(View.INVISIBLE); }
        h.postDelayed(new Runnable() { public void run() { doShot(); } }, 70);
    }

    void doShot() {
        if (RecorderService.recording) {
            // grabando: se usa la misma proyección de la grabación (una pantalla virtual de un solo cuadro)
            MediaProjection mp = RecorderService.shotProj;
            if (mp == null) { shotDone(false, true); return; }
            ShotEngine.grab(this, mp, new ShotEngine.Cb() {
                public void grabbed() { shotGrabbedUi(); }
                public void done(File f) { shotDone(true, false); }
                public void fail() { shotDone(false, true); }
            });
        } else if (ShotEngine.has()) {
            try {
                Intent i = new Intent(this, ShotService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            } catch (Throwable e) { Diag.err("ball.shotsvc", e); shotDone(false, true); }
        } else {
            askShot();
        }
    }

    /** Primera captura (o permiso caducado): aviso del sistema una sola vez; después se reutiliza. */
    void askShot() {
        try {
            Intent i = new Intent(this, BallActivity.class);
            i.putExtra(BallActivity.MODE, "shot");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(i);
            if (root != null) root.setVisibility(View.VISIBLE);       // la bola vuelve mientras se muestra el aviso
        } catch (Throwable e) { Diag.err("ball.ask", e); shotDone(false, true); }
    }

    void shotGrabbedUi() {
        if (root != null && !appVisible) { root.animate().cancel(); root.setAlpha(1f); root.setVisibility(View.VISIBLE); }
        flash(true);
    }

    void shotDone(boolean ok, boolean feedback) {
        shotBusy = false;
        if (root != null && !appVisible) { root.animate().cancel(); root.setAlpha(1f); root.setVisibility(View.VISIBLE); }
        if (feedback) flash(ok);
    }

    /** Confirmación en la propia bola (visto bueno o aviso) y vuelve a su estado. Si está escondida no hace nada visible. */
    void flash(boolean ok) {
        if (root == null) return;
        if (mode == M_HIDDEN) {
            if (!ok) Toast.makeText(this, L.tr("No se pudo tomar la captura"), Toast.LENGTH_SHORT).show();
            return;
        }
        flashing = true;
        timer.setVisibility(View.GONE);
        glyph.setVisibility(View.GONE);
        icBall.setVisibility(View.VISIBLE);
        icBall.setType(ok ? IconView.CHECK : IconView.INFO);
        icBall.setColor(ink);
        ball.animate().cancel();
        ball.setScaleX(0.8f);
        ball.setScaleY(0.8f);
        ball.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(Theme.OUT).start();
        if (!ok) Toast.makeText(this, L.tr("No se pudo tomar la captura"), Toast.LENGTH_SHORT).show();
        h.postDelayed(new Runnable() {
            public void run() {
                flashing = false;
                icBall.setVisibility(View.GONE);
                lastState = -1;
                state();
            }
        }, 800);
    }
}
