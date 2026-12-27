/*
 * RecLite - Copyright (c) 2026 Victordelaxx33
 * Licencia PolyForm Strict 1.0.0: codigo visible; copiar, compartir o modificar requiere permiso escrito.
 * Ver LICENSE y PERMISOS.md o https://polyformproject.org/licenses/strict/1.0.0
 */
package com.leo.grabapantalla;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.PorterDuff;
import android.media.MediaPlayer;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;

public class MainActivity extends Activity {

    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    /** Solo se piden los permisos una vez cada vez que se abre la app (no al girar ni al cambiar de tema). */
    static boolean permsAsked;

    interface BoolCb { void on(boolean v); }

    SharedPreferences sp;
    FrameLayout rootF, host;
    FrameLayout[] navPill = new FrameLayout[3];
    IconView[] navIcon = new IconView[3];
    TextView[] navLabel = new TextView[3];
    int page = 0;
    Bg bgFx;
    boolean wasRec, pulsing, anim, skipResume;
    int lastMode = -1, lastPause = -1, lastHero = -1, permSig;
    String lastTs, lastKey, lastSub;   // lo ultimo que se pinto: no se vuelve a pintar lo que no cambio
    boolean libDropped;                // se soltó la pantalla (vistas y miniaturas) al ocultarse la app
    int dropScroll;                    // posición de la lista al soltarla, para volver al mismo punto

    // pagina Grabar
    View newsDot;
    boolean updChecked, leftForLink;
    Dialog updDlg;
    View anunDotView;
    AnuncioUi anunUi;
    long pausedAt;
    TextView tvTimer, tvStatus, tvSub, tvHint, tvStore, tvProfTag;
    StorageRing ringRec;
    LinearLayout statusChip;
    RecButton recBtn;
    FrameLayout btnPause;
    IconView btnPauseIcon;
    View recDot;
    GradientDrawable heroBg;
    // perfiles
    int profSel = -2;
    ProfView[] pv = new ProfView[5];
    ProfView[] tpv = new ProfView[5];
    ArrayList<ProfView> mv = new ArrayList<ProfView>();
    ArrayList<Cfg.Mine> mineData = new ArrayList<Cfg.Mine>();
    LinearLayout mineBox;
    int mineSel = -1;   // perfil propio elegido por el usuario (aunque sus numeros coincidan con uno base)
    View navView;
    // seleccion multiple (biblioteca)
    boolean selMode;
    HashSet<String> sel = new HashSet<String>();
    TextView tvDel;
    // pagina Ajustes
    TextView tvSetEst, tvSetHint;
    FlowLayout flSet;                  // píldoras del resumen de Ajustes
    // tutorial
    FrameLayout tutRoot, tutBody;
    View[] tutDots;
    TextView tutBtn, tutBack, tutLater;
    LinearLayout tutPermList, tutProfList, tutAudList;
    AudView[] tav = new AudView[4];
    int tutIdx;
    float tutDownX;
    Runnable tutAfter;
    TextView tutStep;

    // creador (mini menú)
    static final String CREATOR = "Victordelaxx33";
    static final String TIKTOK_URL = "https://www.tiktok.com/@victor.delaxx33";

    static final int TUT_N = 6;
    /** Paso del tutorial al que volver tras recrear la pantalla (cambio de tema en vivo). */
    static int tutResume = -1;

    // ---------- helpers de UI ----------

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    GradientDrawable shape(int fill, int r) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(r));
        return gd;
    }

    /** Fondo de tarjeta: en AMOLED lleva un borde fino para que se distinga del negro. */
    GradientDrawable cardBg(int fill, int r) {
        GradientDrawable gd = shape(fill, r);
        if (Theme.AMO) gd.setStroke(dp(1), Theme.OUTLINE);
        return gd;
    }

    GradientDrawable outline(int stroke, int r) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0);
        gd.setStroke(dp(1), stroke);
        gd.setCornerRadius(dp(r));
        return gd;
    }

    Drawable rip(Drawable content, int r, int rippleColor) {
        GradientDrawable m = new GradientDrawable();
        m.setColor(0xFF000000);
        m.setCornerRadius(dp(r));
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, m);
    }

    Drawable rip(int fill, int r) { return rip(shape(fill, r), r, Theme.RIPPLE); }

    /** style: 0 normal, 1 medio, 2 fino */
    TextView t(String s, int size, int color, int style) {
        TextView v = new L.LT(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        Fonts.init(this);
        v.setTypeface(style == 1 ? (size >= 22 ? Fonts.bold : Fonts.semi) : (style == 2 ? Fonts.light : Fonts.reg));
        return v;
    }

    LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    LinearLayout vbox(int padDp) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    IconView icon(int type, int size, int color) {
        IconView v = new IconView(this, type, color);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return v;
    }

    FrameLayout circle(int type, int sizeDp, int iconDp, int fill, int iconColor) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(rip(fill, sizeDp / 2));
        IconView v = new IconView(this, type, iconColor);
        f.addView(v, new FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return f;
    }

    int g(int k) { return Cfg.get(sp, k); }

    void toast(String s) { Pill.show(this, s, false); }

    ScrollView scroll(LinearLayout inner) {
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setPadding(dp(16), 0, dp(16), dp(112));
        sv.addView(inner, new ViewGroup.LayoutParams(MATCH, WRAP));
        return sv;
    }

    View.OnClickListener go(final int p) {
        return new View.OnClickListener() { public void onClick(View v) { showPage(p, true); } };
    }

    // ---------- animaciones ----------

    /** Efecto de "hundirse" al tocar. No consume el toque, asi el clic y el ripple siguen funcionando. */
    void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    x.animate().scaleX(0.97f).scaleY(0.97f).setStartDelay(0).setDuration(110).setInterpolator(Theme.OUT).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    x.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(330).setInterpolator(Theme.OUT).start();
                }
                return false;
            }
        });
    }

    void pop(View v) {
        v.setScaleX(0.78f);
        v.setScaleY(0.78f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(410).setInterpolator(Theme.OUT).start();
    }

    void animColor(final GradientDrawable gd, int from, int to) {
        ValueAnimator a = ValueAnimator.ofObject(new ArgbEvaluator(), from, to);
        a.setDuration(320);
        a.setInterpolator(Theme.INOUT);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) { gd.setColor((Integer) va.getAnimatedValue()); }
        });
        a.start();
    }

    void animW(final View v, int to) {
        final ViewGroup.LayoutParams p = v.getLayoutParams();
        ValueAnimator a = ValueAnimator.ofInt(p.width, to);
        a.setDuration(300);
        a.setInterpolator(Theme.INOUT);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator va) {
                p.width = (Integer) va.getAnimatedValue();
                v.setLayoutParams(p);
            }
        });
        a.start();
    }

    /** Latido suave (cambios de estado: chip, contador). Solo escala, sin rebote, casi no cuesta. */
    void bump(View v) {
        if (Cfg.lowEnd(this)) return;
        v.animate().cancel();
        v.setScaleX(0.92f);
        v.setScaleY(0.92f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(390).setInterpolator(Theme.OUT).start();
    }

    /** Tarjeta de la biblioteca por ruta: para animarla al borrarla. */
    final java.util.HashMap<String, View> cardMap = new java.util.HashMap<String, View>();

    /** Etiqueta «Guardado en la galería» de cada captura por ruta (para mostrarla al guardar). */
    final java.util.HashMap<String, View> shotGal = new java.util.HashMap<String, View>();

    /** La tarjeta sale deslizando, se desvanece y los demas suben a su lugar; luego se ejecuta done. */
    void removeAnim(final File f, final Runnable done) {
        final View v = cardMap.get(f.getAbsolutePath());
        if (v == null || v.getHeight() <= 0) { done.run(); return; }
        final ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        final int h0 = v.getHeight(), m0 = lp.topMargin;
        v.animate().alpha(0f).translationX(dp(72)).setStartDelay(0).setDuration(190).setInterpolator(Theme.IN)
                .withEndAction(new Runnable() {
                    public void run() {
                        ValueAnimator a = ValueAnimator.ofFloat(1f, 0f);
                        a.setDuration(170);
                        a.setInterpolator(Theme.OUT);
                        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                            public void onAnimationUpdate(ValueAnimator va) {
                                float k = (Float) va.getAnimatedValue();
                                lp.height = Math.max(1, (int) (h0 * k));
                                lp.topMargin = (int) (m0 * k);
                                v.setLayoutParams(lp);
                            }
                        });
                        a.addListener(new android.animation.AnimatorListenerAdapter() {
                            public void onAnimationEnd(android.animation.Animator an) { done.run(); }
                        });
                        a.start();
                    }
                }).start();
    }

    /** pop con un pequeño giro (iconos de la barra inferior) */
    void popRot(View v, float rot) {
        v.setScaleX(0.78f);
        v.setScaleY(0.78f);
        v.setRotation(rot);
        v.animate().scaleX(1f).scaleY(1f).rotation(0f).setStartDelay(0).setDuration(470).setInterpolator(Theme.OUT).start();
    }

    /** Los bloques de la pagina entran (suave, sin rebote) uno tras otro: suben, crecen un poco y aparecen (solo los primeros, es barato). */
    void stagger(LinearLayout c) {
        if (!anim) return;
        int n = Math.min(c.getChildCount(), 8);
        for (int i = 0; i < n; i++) {
            final View v = c.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(26));
            v.setScaleX(0.96f);
            v.setScaleY(0.96f);
            v.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setStartDelay(i * 50L).setDuration(480)
                    .setInterpolator(Theme.OUT)
                    .withEndAction(new Runnable() { public void run() { v.animate().setStartDelay(0); } }).start();
        }
    }

    /** Interruptor Material 3 con animacion. */
    View sw(boolean initial, final BoolCb cb) {
        final FrameLayout f = new FrameLayout(this);
        final GradientDrawable tr = shape(initial ? Theme.PRI : Theme.SURF3, 16);
        tr.setStroke(dp(2), initial ? Theme.PRI : Theme.OUTLINE);
        f.setBackground(tr);
        final View th = new View(this);
        final GradientDrawable thb = shape(initial ? Theme.ON_PRI : Theme.TXT2, 12);
        th.setBackground(thb);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER_VERTICAL | Gravity.START);
        tp.leftMargin = dp(5);
        f.addView(th, tp);
        th.setTranslationX(initial ? dp(20) : 0);
        final boolean[] st = {initial};
        f.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                st[0] = !st[0];
                boolean on = st[0];
                th.animate().translationX(on ? dp(20) : 0).setStartDelay(0).setDuration(220).setInterpolator(Theme.OUT).start();
                animColor(tr, on ? Theme.SURF3 : Theme.PRI, on ? Theme.PRI : Theme.SURF3);
                tr.setStroke(dp(2), on ? Theme.PRI : Theme.OUTLINE);
                animColor(thb, on ? Theme.TXT2 : Theme.ON_PRI, on ? Theme.ON_PRI : Theme.TXT2);
                cb.on(on);
            }
        });
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(32)));
        return f;
    }

    // ---------- ciclo de vida ----------

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Diag.init(this);
        L.init(this);
        sp = getSharedPreferences("cfg", 0);
        // instalación nueva: empieza con el perfil que de verdad aguanta este equipo (no con 1080p a 60 fps a ciegas)
        if (!sp.getBoolean("tut_done", false) && !sp.contains(Cfg.KEYS[Cfg.RES_I]) && !sp.contains(Cfg.KEYS[Cfg.FPS_I])) {
            try { Cfg.applyPreset(sp, Cfg.recommended(this)); } catch (Throwable e) {}
        }
        Theme.init(this, g(Cfg.THM_I), g(Cfg.AMO_I) == 1, g(Cfg.MOD_I));
        sysBars();
        if (b != null) page = b.getInt("page", 0);
        skipResume = true;

        rootF = new FrameLayout(this);
        bgFx = new Bg(this);
        rootF.setBackground(bgFx.drawable());
        bgFx.show(this, true);

        LinearLayout col = column();
        col.addView(buildHeader(), new LinearLayout.LayoutParams(MATCH, WRAP));
        host = new FrameLayout(this);
        col.addView(host, new LinearLayout.LayoutParams(MATCH, 0, 1));
        rootF.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));

        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM);
        np.setMargins(dp(14), 0, dp(14), dp(14));
        navView = buildNav();
        rootF.addView(navView, np);
        if (b == null && !Cfg.lowEnd(this)) {
            navView.setTranslationY(dp(90));
            navView.setAlpha(0f);
            navView.animate().translationY(0f).alpha(1f).setStartDelay(160).setDuration(460).setInterpolator(Theme.OUT).start();
        }
        setContentView(rootF);
        showPage(page, b == null);
        handleTile(getIntent());

        if (tutResume >= 0) {
            int st = tutResume;
            tutResume = -1;
            permsAsked = true;
            showTutorial(null, st, false);
        } else if (b == null && !permsAsked) {
            permsAsked = true;
            if (!sp.getBoolean("tut_done", false)) {
                showTutorial(null);   // los permisos se piden dentro del tutorial
            } else {
                rootF.postDelayed(new Runnable() { public void run() { startPermFlow(false); } }, 600);
            }
        }
        if (b == null) scheduleUpdCheck(1800); else updChecked = true;
        if (b == null) sweepRescue();
    }

    /** Al abrir: repara en segundo plano las grabaciones que quedaron a medias (app cerrada por el sistema, etc.). */
    void sweepRescue() {
        Thread th = new Thread(new Runnable() {
            public void run() {
                final int n = Rescue.sweep(MainActivity.this);
                if (n > 0) runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        toast("Se reparó una grabación que había quedado a medias");
                        if (tutRoot == null && page == 1) showPage(1, false);
                    }
                });
            }
        }, "rl-sweep");
        th.setPriority(Thread.MIN_PRIORITY);
        th.start();
    }

    // ---------- novedades y avisos de version nueva (ver Updater) ----------

    /** Al abrir la app: busca un release nuevo en GitHub y avisa EN CADA APERTURA mientras no actualices. */
    void checkUpdate() {
        if (RecorderService.recording) return;   // sin red ni trabajo extra mientras se graba
        Updater.load(this, false, new Updater.Cb() {
            public void done(ArrayList<Updater.Rel> list, boolean online) {
                Updater.Rel r = Updater.latest(list);
                if (r == null) return;
                boolean nuevo = Updater.isNewer(MainActivity.this, r);
                if (newsDot != null && (nuevo || !r.tag.equals(sp.getString("news_seen", "")))) newsDot.setVisibility(View.VISIBLE);
                if (!nuevo) Downloader.cleanup(MainActivity.this);
                if (nuevo && tutRoot == null && !RecorderService.recording && updDlg == null && dlDlg == null) showUpdate(r);
            }
        });
    }

    void scheduleUpdCheck(int delay) {
        if (updChecked) return;
        updChecked = true;
        rootF.postDelayed(new Runnable() { public void run() { checkUpdate(); } }, delay);
        rootF.postDelayed(new Runnable() { public void run() { checkAnuncios(); } }, delay + 700);
    }

    // ---------- anuncios del creador (ver Anuncios y AnuncioUi) ----------

    AnuncioUi anun() {
        if (anunUi == null) anunUi = new AnuncioUi(this);
        return anunUi;
    }

    void anunDot() {
        if (anunDotView != null) anunDotView.setVisibility(Anuncios.unread(this, Anuncios.cached(this)) > 0 ? View.VISIBLE : View.GONE);
    }

    void checkAnuncios() {
        if (RecorderService.recording) return;
        Anuncios.load(this, false, new Anuncios.Cb() {
            public void done(ArrayList<Anuncios.A> list, boolean online) {
                anunDot();
                showAnuncio(Anuncios.pending(MainActivity.this, list), 0);
            }
        });
    }

    /** Espera a que no haya tutorial ni otra ventana encima para no amontonar avisos. */
    void showAnuncio(final Anuncios.A a, final int tries) {
        if (a == null || isFinishing() || RecorderService.recording || pausedAt > 0) return;
        if (tutRoot != null || updDlg != null || dlDlg != null || newsDlg != null || historyDlg != null || reportDlg != null || anun().showing()) {
            if (tries < 60) rootF.postDelayed(new Runnable() { public void run() { showAnuncio(a, tries + 1); } }, 1500);
            return;
        }
        anun().show(a);
    }

    GradientDrawable grad(int a, int b, int r) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{a, b});
        g.setCornerRadius(dp(r));
        return g;
    }

    boolean has(String s, String[] k) {
        for (int i = 0; i < k.length; i++) if (s.indexOf(k[i]) >= 0) return true;
        return false;
    }

    /** Icono segun el tipo de cambio: nuevo = estrella, mejora = rayo, arreglo = check. */
    int kindIcon(String s) {
        String l = s.toLowerCase();
        if (has(l, new String[]{"nuev", "agreg", "añad", "incluy", "ahora puedes", "estren"})) return IconView.STAR;
        if (has(l, new String[]{"mejor", "optimiz", "rápid", "rapid", "fluid", "ligero", "consumo", "menos ", "velocidad"})) return IconView.BOLT;
        return IconView.CHECK;
    }

    TextView chipTxt(String s, int tc, int bg) {
        TextView c = t(s, 11, tc, 1);
        c.setPadding(dp(10), dp(4), dp(10), dp(4));
        c.setBackground(shape(bg, 12));
        return c;
    }

    /** Pinta la lista de cambios (secciones, cambios con icono y parrafos). */
    void addChanges(LinearLayout list, ArrayList<String[]> its, boolean anim, boolean small) {
        int k = 0;
        for (int i = 0; i < its.size(); i++) {
            String ty = its.get(i)[0], tx = its.get(i)[1];
            View row;
            if (ty.equals("h")) {
                TextView h = t(tx.toUpperCase(), 11, Theme.PRI, 1);
                if (Build.VERSION.SDK_INT >= 21) h.setLetterSpacing(0.08f);
                list.addView(h, lp(WRAP, WRAP, i == 0 ? 2 : 16));
                row = h;
            } else if (ty.equals("p")) {
                row = t(tx, 13, Theme.TXT2, 0);
                list.addView(row, lp(MATCH, WRAP, 8));
            } else {
                LinearLayout r = hbox();
                r.setGravity(Gravity.TOP);
                r.addView(circle(kindIcon(tx), 26, 14, Theme.PRI_C, Theme.ON_PRI_C));
                TextView tv = t(tx, small ? 13 : 14, Theme.TXT, 0);
                tv.setLineSpacing(0, 1.1f);
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
                tp.leftMargin = dp(12);
                tp.topMargin = dp(3);
                r.addView(tv, tp);
                list.addView(r, lp(MATCH, WRAP, 10));
                row = r;
            }
            if (anim && k < 12) {
                row.setAlpha(0f);
                row.setTranslationY(dp(10));
                row.animate().alpha(1f).translationY(0).setStartDelay(240 + k * 50).setDuration(280).setInterpolator(Theme.OUT).start();
            }
            k++;
        }
    }

    /** Aviso grande de "nuevo parche": se puede omitir (Más tarde) y vuelve a salir cada vez que abres la app. */
    void showUpdate(final Updater.Rel r) {
        if (updDlg != null) return;
        final boolean fx = !Cfg.lowEnd(this);
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        updDlg = d;
        final ObjectAnimator[] pulse = new ObjectAnimator[2];
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) {
                updDlg = null;
                for (int i = 0; i < pulse.length; i++) if (pulse[i] != null) pulse[i].cancel();
            }
        });

        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        if (Build.VERSION.SDK_INT >= 21) {
            box.setClipToOutline(true);
            box.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(32)); }
            });
        }

        // ---- cabecera con degradado ----
        LinearLayout head = column();
        head.setPadding(dp(22), dp(20), dp(22), dp(20));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));

        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.ON_PRI_C, 14));
        tag.addView(icon(IconView.STAR, 13, Theme.PRI_C));
        TextView tg = t("NUEVO PARCHE", 11, Theme.PRI_C, 1);
        if (Build.VERSION.SDK_INT >= 21) tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(6);
        tag.addView(tg, tgp);
        head.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));

        LinearLayout top = hbox();
        final FrameLayout lb = new FrameLayout(this);
        if (fx) lb.addView(new Rings(this, Theme.ON_PRI_C, 0.6f, 2), new FrameLayout.LayoutParams(dp(92), dp(92), Gravity.CENTER));
        FrameLayout plate = new FrameLayout(this);
        plate.setBackground(shape(Theme.ON_PRI_C, 20));
        plate.addView(new IconView(this, IconView.LOGO, Theme.PRI_C), new FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER));
        lb.addView(plate, new FrameLayout.LayoutParams(dp(62), dp(62), Gravity.CENTER));
        top.addView(lb, new LinearLayout.LayoutParams(dp(92), dp(92)));
        LinearLayout tt = column();
        tt.addView(t("RecLite " + Updater.ver(r), 26, Theme.ON_PRI_C, 1));
        TextView sub = t("¡Ya está disponible!", 14, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        tt.addView(sub, lp(WRAP, WRAP, 2));
        LinearLayout.LayoutParams ttp = new LinearLayout.LayoutParams(0, WRAP, 1);
        ttp.leftMargin = dp(8);
        top.addView(tt, ttp);
        head.addView(top, lp(MATCH, WRAP, 6));

        LinearLayout vr = hbox();
        vr.addView(chipTxt("v" + Updater.current(this), Theme.ON_PRI_C, Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.2f)));
        LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(dp(16), dp(16));
        arp.leftMargin = dp(8);
        arp.rightMargin = dp(8);
        vr.addView(icon(IconView.CHEVRON, 16, Theme.ON_PRI_C), arp);
        vr.addView(chipTxt("v" + Updater.ver(r), Theme.PRI_C, Theme.ON_PRI_C));
        head.addView(vr, lp(WRAP, WRAP, 4));
        String meta = r.date + (r.date.length() > 0 && r.size > 0 ? "  ·  " : "") + Updater.mb(r.size);
        if (meta.trim().length() > 0) {
            TextView mt = t(meta, 12, Theme.ON_PRI_C, 0);
            mt.setAlpha(0.8f);
            head.addView(mt, lp(WRAP, WRAP, 10));
        }
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---- lista de cambios ----
        ArrayList<String[]> its = Updater.items(r.body);
        boolean generic = its.isEmpty();
        if (generic) {
            its.add(new String[]{"i", "Mejoras generales de rendimiento y estabilidad"});
            its.add(new String[]{"i", "Correcciones de errores"});
            its.add(new String[]{"i", "Pequeños ajustes en la interfaz"});
        }
        int n = 0;
        for (int i = 0; i < its.size(); i++) if (its.get(i)[0].equals("i")) n++;
        LinearLayout body = column();
        body.setPadding(dp(22), dp(18), dp(22), dp(0));
        LinearLayout tl = hbox();
        tl.addView(t("Lo que trae este parche", 16, Theme.TXT, 1), new LinearLayout.LayoutParams(0, WRAP, 1));
        if (n > 0) tl.addView(chipTxt(n + (n == 1 ? " cambio" : " cambios"), Theme.ON_PRI_C, Theme.PRI_C));
        body.addView(tl);
        LinearLayout list = column();
        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int max = (int) (getResources().getDisplayMetrics().heightPixels * 0.30f);
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(max, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH, WRAP));
        addChanges(list, its, fx, false);
        if (generic) list.addView(t("Los detalles completos están en la página de la versión.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 12));
        body.addView(sv, lp(MATCH, WRAP, 6));
        box.addView(body, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---- botones ----
        LinearLayout foot = column();
        foot.setPadding(dp(22), dp(14), dp(22), dp(18));
        final Runnable go = new Runnable() {
            public void run() {
                d.dismiss();
                if (r.apk.length() > 0) showDownload(r);
                else openLink(r.url.length() > 0 ? r.url : Updater.releasesPage());
            }
        };
        final LinearLayout dl = hbox();
        dl.setGravity(Gravity.CENTER);
        dl.setBackground(rip(grad(Theme.PRI, Theme.mix(Theme.PRI, Theme.PRI_C, 0.25f), 26), 26, Theme.RIPPLE));
        dl.addView(icon(IconView.DOWNLOAD, 20, Theme.ON_PRI));
        String sz = Updater.mb(r.size);
        boolean ready = Downloader.readyFor(Updater.ver(r));
        TextView dt = t((ready ? "Instalar ahora" : "Descargar ahora") + (sz.length() > 0 && !ready ? "  ·  " + sz : ""), 16, Theme.ON_PRI, 1);
        LinearLayout.LayoutParams dtp = new LinearLayout.LayoutParams(WRAP, WRAP);
        dtp.leftMargin = dp(8);
        dl.addView(dt, dtp);
        dl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { go.run(); } });
        foot.addView(dl, new LinearLayout.LayoutParams(MATCH, dp(52)));

        LinearLayout sec = hbox();
        sec.addView(newsBtn("Más tarde", false, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        }), new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams nvp = new LinearLayout.LayoutParams(0, dp(44), 1);
        nvp.leftMargin = dp(8);
        sec.addView(newsBtn("Ver novedades", false, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); showNews(); }
        }), nvp);
        foot.addView(sec, lp(MATCH, WRAP, 10));
        TextView note = t("Este aviso volverá cada vez que abras RecLite hasta que actualices.", 11, Theme.TXT2, 0);
        note.setGravity(Gravity.CENTER);
        foot.addView(note, lp(MATCH, WRAP, 12));
        box.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.9f);
        box.setScaleY(0.9f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(260).setInterpolator(Theme.OUT).start();
        lb.setAlpha(0f);
        lb.animate().alpha(1f).setStartDelay(120).setDuration(200).start();
        pop(lb);
        if (fx) {
            ObjectAnimator px = ObjectAnimator.ofFloat(dl, "scaleX", 1f, 1.03f);
            ObjectAnimator py = ObjectAnimator.ofFloat(dl, "scaleY", 1f, 1.03f);
            ObjectAnimator[] both = {px, py};
            for (int i = 0; i < 2; i++) {
                both[i].setDuration(900);
                both[i].setRepeatCount(ValueAnimator.INFINITE);
                both[i].setRepeatMode(ValueAnimator.REVERSE);
                both[i].setInterpolator(Theme.OUT);
                both[i].start();
                pulse[i] = both[i];
            }
        }
    }

    // ---------- descarga e instalacion dentro de la app ----------

    Dialog dlDlg;
    Updater.Rel dlRel;
    TextView dlPct, dlStatus, dlNote, dlGot, dlSpd, dlEta;
    DlBar dlBar;
    LinearLayout dlBtns;
    FrameLayout dlPlate;
    IconView dlIcon;
    FrameLayout[] dlDot = new FrameLayout[3];
    TextView[] dlDotTx = new TextView[3];
    IconView[] dlDotIc = new IconView[3];
    int[] dlStepMode = {-1, -1, -1};
    int dlLastState = -2;
    boolean dlLaunched, dlAwaitPerm;
    ObjectAnimator[] dlPulse = new ObjectAnimator[2];

    /** Versiones nuevas: se bajan e instalan aqui. Versiones iguales o viejas (Android no deja bajar de version): el navegador. */
    void downloadOrOpen(Updater.Rel r) {
        if (r.apk.length() > 0 && Updater.cmp(Updater.num(r), Updater.current(this)) > 0) showDownload(r);
        else openLink(r.apk.length() > 0 ? r.apk : (r.url.length() > 0 ? r.url : Updater.releasesPage()));
    }

    void showDownload(final Updater.Rel r) {
        if (dlDlg != null) return;
        final boolean fx = !Cfg.lowEnd(this);
        dlRel = r;
        dlLaunched = false;
        dlAwaitPerm = false;
        dlLastState = -2;
        dlStepMode = new int[]{-1, -1, -1};
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlDlg = d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) {
                dlDlg = null;
                Downloader.lis = null;
                for (int i = 0; i < dlPulse.length; i++) if (dlPulse[i] != null) dlPulse[i].cancel();
            }
        });

        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        roundClip(box, 32);

        // ---- cabecera ----
        LinearLayout head = column();
        head.setPadding(dp(22), dp(20), dp(22), dp(20));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));
        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.ON_PRI_C, 14));
        tag.addView(icon(IconView.DOWNLOAD, 13, Theme.PRI_C));
        TextView tg = t("ACTUALIZANDO", 11, Theme.PRI_C, 1);
        if (Build.VERSION.SDK_INT >= 21) tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(6);
        tag.addView(tg, tgp);
        head.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));

        LinearLayout top = hbox();
        final FrameLayout lb = new FrameLayout(this);
        if (fx) lb.addView(new Rings(this, Theme.ON_PRI_C, 0.6f, 2), new FrameLayout.LayoutParams(dp(92), dp(92), Gravity.CENTER));
        dlPlate = new FrameLayout(this);
        dlPlate.setBackground(shape(Theme.ON_PRI_C, 20));
        dlIcon = new IconView(this, IconView.LOGO, Theme.PRI_C);
        dlPlate.addView(dlIcon, new FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER));
        lb.addView(dlPlate, new FrameLayout.LayoutParams(dp(62), dp(62), Gravity.CENTER));
        top.addView(lb, new LinearLayout.LayoutParams(dp(92), dp(92)));
        LinearLayout tt = column();
        tt.addView(t("RecLite " + Updater.ver(r), 26, Theme.ON_PRI_C, 1));
        TextView sub = t("Se descarga y se instala aquí mismo", 13, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        tt.addView(sub, lp(WRAP, WRAP, 2));
        LinearLayout.LayoutParams ttp = new LinearLayout.LayoutParams(0, WRAP, 1);
        ttp.leftMargin = dp(8);
        top.addView(tt, ttp);
        head.addView(top, lp(MATCH, WRAP, 6));
        LinearLayout vr = hbox();
        vr.addView(chipTxt("v" + Updater.current(this), Theme.ON_PRI_C, Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.2f)));
        LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(dp(16), dp(16));
        arp.leftMargin = dp(8);
        arp.rightMargin = dp(8);
        vr.addView(icon(IconView.CHEVRON, 16, Theme.ON_PRI_C), arp);
        vr.addView(chipTxt("v" + Updater.ver(r), Theme.PRI_C, Theme.ON_PRI_C));
        head.addView(vr, lp(WRAP, WRAP, 4));
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---- progreso ----
        LinearLayout body = column();
        body.setPadding(dp(22), dp(20), dp(22), dp(4));
        dlPct = t("0%", 48, Theme.TXT, 1);
        dlPct.setGravity(Gravity.CENTER);
        body.addView(dlPct, new LinearLayout.LayoutParams(MATCH, WRAP));
        dlStatus = t("Conectando…", 14, Theme.TXT2, 0);
        dlStatus.setGravity(Gravity.CENTER);
        body.addView(dlStatus, new LinearLayout.LayoutParams(MATCH, WRAP));
        dlBar = new DlBar(this, Theme.mix(Theme.PRI, Theme.PRI_C, 0.4f), Theme.PRI, Theme.SURF2);
        body.addView(dlBar, lp(MATCH, dp(14), 16));
        LinearLayout stats = hbox();
        dlGot = t("", 12, Theme.TXT2, 1);
        dlSpd = t("", 12, Theme.TXT2, 1);
        dlSpd.setGravity(Gravity.CENTER);
        dlEta = t("", 12, Theme.TXT2, 1);
        dlEta.setGravity(Gravity.END);
        stats.addView(dlGot, new LinearLayout.LayoutParams(0, WRAP, 1));
        stats.addView(dlSpd, new LinearLayout.LayoutParams(0, WRAP, 1));
        stats.addView(dlEta, new LinearLayout.LayoutParams(0, WRAP, 1));
        body.addView(stats, lp(MATCH, WRAP, 10));

        // ---- pasos: descargar / verificar / instalar ----
        LinearLayout steps = hbox();
        String[] sn = {"Descargar", "Verificar", "Instalar"};
        for (int i = 0; i < 3; i++) {
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            dlDot[i] = new FrameLayout(this);
            dlDotTx[i] = t(String.valueOf(i + 1), 12, Theme.TXT2, 1);
            dlDotTx[i].setGravity(Gravity.CENTER);
            dlDot[i].addView(dlDotTx[i], new FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER));
            dlDotIc[i] = new IconView(this, IconView.CHECK, Theme.ON_PRI);
            dlDotIc[i].setVisibility(View.GONE);
            dlDot[i].addView(dlDotIc[i], new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
            col.addView(dlDot[i], new LinearLayout.LayoutParams(dp(28), dp(28)));
            col.addView(t(sn[i], 11, Theme.TXT2, 1), lp(WRAP, WRAP, 4));
            steps.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1));
        }
        body.addView(steps, lp(MATCH, WRAP, 18));
        dlNote = t("", 12, Theme.TXT2, 0);
        dlNote.setGravity(Gravity.CENTER);
        body.addView(dlNote, lp(MATCH, WRAP, 14));
        box.addView(body, new LinearLayout.LayoutParams(MATCH, WRAP));

        dlBtns = column();
        dlBtns.setPadding(dp(22), dp(12), dp(22), dp(20));
        box.addView(dlBtns, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.9f);
        box.setScaleY(0.9f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(260).setInterpolator(new DecelerateInterpolator(1.6f)).start();
        lb.setAlpha(0f);
        lb.animate().alpha(1f).setStartDelay(120).setDuration(200).start();
        pop(lb);

        Downloader.lis = new Downloader.Listener() { public void changed() { dlRender(); } };
        if (!Downloader.busy() && !Downloader.readyFor(Updater.ver(r))) Downloader.start(this, r);
        dlRender();
    }

    /** 0 pendiente, 1 en curso, 2 hecho, 3 error */
    void setStep(int i, int mode) {
        if (dlStepMode[i] == mode) return;
        dlStepMode[i] = mode;
        int bg = Theme.mix(Theme.SURF3, Theme.OUTLINE, 0.5f), tc = Theme.TXT2;
        if (mode == 1) { bg = Theme.PRI_C; tc = Theme.ON_PRI_C; }
        else if (mode == 2) { bg = Theme.PRI; tc = Theme.ON_PRI; }
        else if (mode == 3) { bg = Theme.REC_C; tc = Theme.ON_REC_C; }
        dlDot[i].setBackground(shape(bg, 14));
        dlDotTx[i].setTextColor(tc);
        dlDotTx[i].setVisibility(mode == 2 ? View.GONE : View.VISIBLE);
        dlDotIc[i].setColor(tc);
        dlDotIc[i].setVisibility(mode == 2 ? View.VISIBLE : View.GONE);
        if (mode == 1 || mode == 2) {
            dlDot[i].setScaleX(0.6f);
            dlDot[i].setScaleY(0.6f);
            dlDot[i].animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(340).setInterpolator(new OvershootInterpolator(3f)).start();
        }
    }

    /** 0 logo, 1 check (listo), 2 aviso (error) */
    void dlPlateMode(int m) {
        ViewGroup.LayoutParams lp = dlIcon.getLayoutParams();
        if (m == 0) {
            dlPlate.setBackground(shape(Theme.ON_PRI_C, 20));
            dlIcon.setColor(Theme.PRI_C);
            dlIcon.setType(IconView.LOGO);
            lp.width = dp(52);
            lp.height = dp(52);
        } else {
            dlPlate.setBackground(shape(m == 1 ? Theme.PRI : Theme.REC_C, 20));
            dlIcon.setColor(m == 1 ? Theme.ON_PRI : Theme.ON_REC_C);
            dlIcon.setType(m == 1 ? IconView.CHECK : IconView.INFO);
            lp.width = dp(34);
            lp.height = dp(34);
        }
        dlIcon.setLayoutParams(lp);
        if (m != 0) pop(dlPlate);
    }

    void dlRender() {
        if (dlDlg == null || dlPct == null) return;
        int st = Downloader.state;
        if (st == Downloader.IDLE) { dlDlg.dismiss(); return; }
        long got = Downloader.got, tot = Downloader.total;
        boolean known = tot > 0;
        boolean done = st == Downloader.DONE;
        float frac = done ? 1f : (known ? Math.min(1f, got / (float) tot) : 0f);
        dlPct.setText(known || done ? Math.round(frac * 100f) + "%" : "…");
        dlBar.set(frac, st == Downloader.CONNECTING || (st == Downloader.DOWNLOADING && !known));
        dlBar.setRunning(st == Downloader.DOWNLOADING);
        String g = Updater.mb(got), t2 = Updater.mb(tot);
        if (done) dlGot.setText(t2.length() > 0 ? t2 : g);
        else dlGot.setText(st == Downloader.ERROR ? "" : (g.length() > 0 ? g : "0 MB") + (t2.length() > 0 ? " / " + t2 : ""));
        float sp2 = Downloader.speed;
        dlSpd.setText(st == Downloader.DOWNLOADING && sp2 > 0 ? Updater.mb((long) sp2) + "/s" : "");
        if (st == Downloader.DOWNLOADING && sp2 > 0 && known) {
            long left = (long) ((tot - got) / sp2);
            dlEta.setText(left < 1 ? "casi listo" : (left >= 60 ? (left / 60) + " min " + (left % 60) + " s" : left + " s"));
        } else dlEta.setText("");
        if (st != dlLastState) {
            int prev = dlLastState;
            dlLastState = st;
            dlStateChanged(st, prev);
        }
    }

    void dlStateChanged(int st, int prev) {
        if (st == Downloader.DOWNLOADING && prev == Downloader.CONNECTING) {   // solo cambia el texto, sin rehacer botones
            dlStatus.setText("Descargando la actualización");
            fadeIn(dlStatus);
            return;
        }
        for (int i = 0; i < dlPulse.length; i++) if (dlPulse[i] != null) { dlPulse[i].cancel(); dlPulse[i] = null; }
        final boolean fx = !Cfg.lowEnd(this);
        boolean busy = st == Downloader.CONNECTING || st == Downloader.DOWNLOADING;
        dlDlg.setCancelable(!busy);
        dlDlg.setCanceledOnTouchOutside(!busy);
        dlBtns.removeAllViews();
        String status, note;
        if (busy) {
            if (prev == Downloader.DONE || prev == Downloader.ERROR) dlPlateMode(0);
            status = st == Downloader.CONNECTING ? "Conectando con GitHub…" : "Descargando la actualización";
            note = "Mantén RecLite abierta mientras se descarga.";
            setStep(0, 1);
            setStep(1, 0);
            setStep(2, 0);
            if (fx) {
                ObjectAnimator px = ObjectAnimator.ofFloat(dlPlate, "scaleX", 1f, 1.07f);
                ObjectAnimator py = ObjectAnimator.ofFloat(dlPlate, "scaleY", 1f, 1.07f);
                ObjectAnimator[] both = {px, py};
                for (int i = 0; i < 2; i++) {
                    both[i].setDuration(800);
                    both[i].setRepeatCount(ValueAnimator.INFINITE);
                    both[i].setRepeatMode(ValueAnimator.REVERSE);
                    both[i].setInterpolator(new DecelerateInterpolator());
                    both[i].start();
                    dlPulse[i] = both[i];
                }
            }
            dlBtns.addView(newsBtn("Cancelar descarga", false, new View.OnClickListener() {
                public void onClick(View v) { Downloader.cancel(); toast("Descarga cancelada"); }
            }), new LinearLayout.LayoutParams(MATCH, dp(46)));
        } else if (st == Downloader.DONE) {
            dlPlate.setScaleX(1f);
            dlPlate.setScaleY(1f);
            dlPlateMode(1);
            setStep(0, 2);
            setStep(1, 2);
            setStep(2, 1);
            dlLaunched = false;
            if (Downloader.canInstall(this)) {
                dlAwaitPerm = false;
                status = "Descarga lista y verificada";
                note = "Android te va a pedir confirmar: toca Instalar y listo.";
                dlBtns.addView(primaryBtn("Instalar ahora", IconView.DOWNLOAD, new View.OnClickListener() {
                    public void onClick(View v) { dlLaunchInstall(); }
                }), new LinearLayout.LayoutParams(MATCH, dp(52)));
                dlPct.postDelayed(new Runnable() {
                    public void run() { if (dlDlg != null && Downloader.state == Downloader.DONE && !dlLaunched) dlLaunchInstall(); }
                }, 1300);
            } else {
                dlAwaitPerm = true;
                status = "Falta un permiso para poder instalar";
                note = "Activa «Permitir desde esta fuente» para RecLite. Al volver aquí, la instalación sigue sola.";
                dlBtns.addView(primaryBtn("Dar permiso", -1, new View.OnClickListener() {
                    public void onClick(View v) { dlGrantPerm(); }
                }), new LinearLayout.LayoutParams(MATCH, dp(52)));
            }
            dlBtns.addView(newsBtn("Cerrar", false, new View.OnClickListener() {
                public void onClick(View v) { if (dlDlg != null) dlDlg.dismiss(); }
            }), lp(MATCH, dp(44), 10));
        } else {
            dlPlateMode(2);
            setStep(0, 3);
            setStep(1, 0);
            setStep(2, 0);
            status = "No se pudo completar";
            note = Downloader.error;
            dlBtns.addView(primaryBtn("Reintentar", -1, new View.OnClickListener() {
                public void onClick(View v) { dlLastState = -2; Downloader.start(MainActivity.this, dlRel); }
            }), new LinearLayout.LayoutParams(MATCH, dp(52)));
            dlBtns.addView(newsBtn("Abrir en el navegador", false, new View.OnClickListener() {
                public void onClick(View v) {
                    if (dlDlg != null) dlDlg.dismiss();
                    openLink(dlRel.apk.length() > 0 ? dlRel.apk : Updater.releasesPage());
                }
            }), lp(MATCH, dp(44), 10));
            dlBtns.addView(newsBtn("Cerrar", false, new View.OnClickListener() {
                public void onClick(View v) { if (dlDlg != null) dlDlg.dismiss(); }
            }), lp(MATCH, dp(44), 8));
        }
        dlStatus.setText(status);
        dlNote.setText(note);
        fadeIn(dlStatus);
        fadeIn(dlNote);
        fadeIn(dlBtns);
    }

    /** Abre el instalador de Android con el APK ya descargado. */
    void dlLaunchInstall() {
        if (Downloader.state != Downloader.DONE || Downloader.apk() == null) return;
        if (!Downloader.canInstall(this)) { dlAwaitPerm = true; dlLastState = -2; dlRender(); return; }
        dlLaunched = true;
        leftForLink = true;
        try {
            startActivity(Downloader.installIntent());
        } catch (Throwable e) {
            dlLaunched = false;
            leftForLink = false;
            toast("No pude abrir el instalador de Android");
        }
    }

    void dlGrantPerm() {
        leftForLink = true;
        try {
            startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName())));
        } catch (Throwable e) {
            try { startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)); } catch (Throwable e2) { leftForLink = false; }
        }
    }

    /** Al volver a la app (por ejemplo tras dar el permiso de instalar): sigue donde se quedo. */
    void dlResume() {
        if (dlDlg == null) return;
        if (Downloader.state == Downloader.DONE && dlAwaitPerm && Downloader.canInstall(this)) {
            dlAwaitPerm = false;
            dlLastState = -2;
        }
        dlRender();
    }

    View newsBtn(String label, boolean primary, View.OnClickListener l) {
        TextView b = t(label, 14, primary ? Theme.ON_PRI : Theme.PRI, 1);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setBackground(primary ? rip(Theme.PRI, 20) : rip(outline(Theme.OUTLINE, 20), 20, Theme.RIPPLE));
        b.setOnClickListener(l);
        press(b);
        return b;
    }

    Dialog newsDlg;

    /** Pantalla de novedades: cabecera con estado, resumen, historial de versiones con sus cambios y botones. */
    void showNews() {
        if (newsDlg != null) return;
        final boolean fx = !Cfg.lowEnd(this);
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        newsDlg = d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { newsDlg = null; }
        });

        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        if (Build.VERSION.SDK_INT >= 21) {
            box.setClipToOutline(true);
            box.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(32)); }
            });
        }

        // ---- cabecera ----
        LinearLayout head = column();
        head.setPadding(dp(22), dp(20), dp(22), dp(18));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));
        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.ON_PRI_C, 14));
        tag.addView(icon(IconView.NEWS, 13, Theme.PRI_C));
        TextView tg = t("NOVEDADES", 11, Theme.PRI_C, 1);
        if (Build.VERSION.SDK_INT >= 21) tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(6);
        tag.addView(tg, tgp);
        head.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));

        LinearLayout top = hbox();
        FrameLayout plate = new FrameLayout(this);
        plate.setBackground(shape(Theme.ON_PRI_C, 18));
        plate.addView(new IconView(this, IconView.LOGO, Theme.PRI_C), new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER));
        top.addView(plate, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout tt = column();
        tt.addView(t("Novedades", 26, Theme.ON_PRI_C, 1));
        TextView sub = t("Todo lo que ha cambiado en RecLite", 13, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        tt.addView(sub, lp(WRAP, WRAP, 2));
        LinearLayout.LayoutParams ttp = new LinearLayout.LayoutParams(0, WRAP, 1);
        ttp.leftMargin = dp(14);
        top.addView(tt, ttp);
        head.addView(top, lp(MATCH, WRAP, 12));

        LinearLayout chips = hbox();
        chips.addView(chipTxt("Instalada v" + Updater.current(this), Theme.ON_PRI_C, Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.2f)));
        final LinearLayout st = hbox();
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(WRAP, WRAP);
        stp.leftMargin = dp(8);
        chips.addView(st, stp);
        head.addView(chips, lp(WRAP, WRAP, 12));
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        // ---- contenido ----
        final LinearLayout list = column();
        list.setPadding(dp(18), dp(14), dp(18), dp(6));
        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int max = (int) (getResources().getDisplayMetrics().heightPixels * 0.48f);
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(max, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH, WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MATCH, WRAP));

        final Runnable load = new Runnable() {
            public void run() {
                list.removeAllViews();
                st.removeAllViews();
                list.addView(t("Buscando novedades…", 14, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
                Updater.load(MainActivity.this, true, new Updater.Cb() {
                    public void done(ArrayList<Updater.Rel> rels, boolean online) {
                        if (d.isShowing()) fillNews(d, list, st, rels, online, fx);
                    }
                });
            }
        };

        // ---- botones fijos ----
        LinearLayout foot = hbox();
        foot.setPadding(dp(18), dp(10), dp(18), dp(16));
        foot.addView(newsBtn("Todas las versiones", false, new View.OnClickListener() {
            public void onClick(View v) { showHistory(); }
        }), new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(44), 1);
        cp.leftMargin = dp(8);
        foot.addView(newsBtn("Cerrar", true, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        }), cp);
        box.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.92f);
        box.setScaleY(0.92f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();
        load.run();
    }

    int countChanges(ArrayList<String[]> its) {
        int n = 0;
        for (int i = 0; i < its.size(); i++) if (its.get(i)[0].equals("i")) n++;
        if (n == 0) for (int i = 0; i < its.size(); i++) if (!its.get(i)[0].equals("h")) n++;
        return n;
    }

    LinearLayout statTile(String num, String label) {
        LinearLayout c = column();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(dp(8), dp(12), dp(8), dp(12));
        c.setBackground(cardBg(Theme.SURF2, 18));
        c.addView(t(num, 24, Theme.PRI, 1));
        TextView l = t(label, 11, Theme.TXT2, 0);
        l.setGravity(Gravity.CENTER);
        c.addView(l, lp(WRAP, WRAP, 2));
        return c;
    }

    void fillNews(final Dialog d, LinearLayout list, LinearLayout st, ArrayList<Updater.Rel> rels, boolean online, boolean fx) {
        list.removeAllViews();
        st.removeAllViews();
        Updater.Rel top = Updater.latest(rels);
        boolean nuevo = top != null && Updater.isNewer(this, top);
        if (top != null) {
            sp.edit().putString("news_seen", top.tag).apply();
            if (newsDot != null) newsDot.setVisibility(View.GONE);
        }

        // estado en la cabecera
        LinearLayout sc = hbox();
        sc.setPadding(dp(10), dp(4), dp(12), dp(4));
        if (nuevo) {
            sc.setBackground(shape(Theme.ON_PRI_C, 12));
            sc.addView(icon(IconView.STAR, 12, Theme.PRI_C));
            TextView x = t("Nuevo parche v" + Updater.ver(top), 11, Theme.PRI_C, 1);
            LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(WRAP, WRAP);
            xp.leftMargin = dp(5);
            sc.addView(x, xp);
        } else if (online) {
            sc.setBackground(shape(Theme.ON_PRI_C, 12));
            sc.addView(icon(IconView.CHECK, 12, Theme.PRI_C));
            TextView x = t("Estás al día", 11, Theme.PRI_C, 1);
            LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(WRAP, WRAP);
            xp.leftMargin = dp(5);
            sc.addView(x, xp);
        } else {
            sc.setBackground(shape(Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.2f), 12));
            sc.addView(t("Sin conexión", 11, Theme.ON_PRI_C, 1));
        }
        st.addView(sc);

        if (top == null) {
            list.addView(t(online ? "Todavía no hay novedades publicadas." : "No se pudo conectar. Revisa tu internet e inténtalo de nuevo.",
                    14, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
            return;
        }
        if (!online) list.addView(t("Sin conexión: se muestran las últimas novedades guardadas.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 4));

        // solo lo nuevo: todos los cambios del ultimo release
        ArrayList<String[]> its = Updater.items(top.body);
        if (its.isEmpty()) its.add(new String[]{"i", top.name.length() > 0 && !top.name.equals(top.tag) ? top.name : "Mejoras y correcciones."});
        int n = countChanges(its);
        LinearLayout hd = hbox();
        hd.addView(t("Lo nuevo en v" + Updater.ver(top), 17, Theme.TXT, 1), new LinearLayout.LayoutParams(0, WRAP, 1));
        hd.addView(chipTxt(n + (n == 1 ? " cambio" : " cambios"), Theme.ON_PRI_C, Theme.PRI_C));
        list.addView(hd, lp(MATCH, WRAP, 4));
        if (top.date.length() > 0) list.addView(t(top.date, 12, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        if (top.name.length() > 0 && !top.name.equals(top.tag) && !top.name.equals("v" + Updater.ver(top)) && !top.name.equals(Updater.ver(top))) {
            list.addView(t(top.name, 14, Theme.TXT, 1), lp(MATCH, WRAP, 8));
        }
        LinearLayout chg = column();
        addChanges(chg, its, fx, false);
        list.addView(chg, lp(MATCH, WRAP, 6));
    }

    Dialog historyDlg;

    /** Historial de versiones: todas las versiones publicadas, cada una con sus cambios y su boton de descarga. */
    void showHistory() {
        if (historyDlg != null) return;
        final boolean fx = !Cfg.lowEnd(this);
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        historyDlg = d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { historyDlg = null; }
        });
        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        if (Build.VERSION.SDK_INT >= 21) {
            box.setClipToOutline(true);
            box.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(32)); }
            });
        }
        LinearLayout head = column();
        head.setPadding(dp(22), dp(20), dp(22), dp(18));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));
        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.ON_PRI_C, 14));
        tag.addView(icon(IconView.LIBRARY, 13, Theme.PRI_C));
        TextView tg = t("HISTORIAL", 11, Theme.PRI_C, 1);
        if (Build.VERSION.SDK_INT >= 21) tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(6);
        tag.addView(tg, tgp);
        head.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));
        head.addView(t("Todas las versiones", 26, Theme.ON_PRI_C, 1), lp(WRAP, WRAP, 12));
        TextView sub = t("Descarga la actual o cualquier versión anterior. Instalada: v" + Updater.current(this), 13, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        head.addView(sub, lp(MATCH, WRAP, 4));
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        final LinearLayout list = column();
        list.setPadding(dp(18), dp(8), dp(18), dp(6));
        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int max = (int) (getResources().getDisplayMetrics().heightPixels * 0.52f);
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(max, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH, WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout foot = hbox();
        foot.setPadding(dp(18), dp(10), dp(18), dp(16));
        foot.addView(newsBtn("Ver en GitHub", false, new View.OnClickListener() {
            public void onClick(View v) { openLink(Updater.releasesPage()); }
        }), new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(44), 1);
        cp.leftMargin = dp(8);
        foot.addView(newsBtn("Cerrar", true, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        }), cp);
        box.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.92f);
        box.setScaleY(0.92f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();

        list.addView(t("Buscando versiones…", 14, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
        Updater.load(this, true, new Updater.Cb() {
            public void done(ArrayList<Updater.Rel> rels, boolean online) {
                if (d.isShowing()) fillHistory(list, rels, online, fx);
            }
        });
    }

    void fillHistory(LinearLayout list, ArrayList<Updater.Rel> rels, boolean online, boolean fx) {
        list.removeAllViews();
        if (rels.isEmpty()) {
            list.addView(t(online ? "Todavía no hay versiones publicadas." : "No se pudo conectar. Revisa tu internet e inténtalo de nuevo.",
                    14, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
            return;
        }
        if (!online) list.addView(t("Sin conexión: se muestran las versiones guardadas.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 6));
        String cur = Updater.current(this);
        for (int i = 0; i < rels.size(); i++) {
            final Updater.Rel r = rels.get(i);
            int c = Updater.cmp(Updater.num(r), cur);
            LinearLayout card = column();
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(cardBg(Theme.SURF2, 22));

            LinearLayout hd = hbox();
            hd.addView(chipTxt("v" + Updater.ver(r), Theme.ON_PRI_C, Theme.PRI_C));
            if (c > 0) {
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(WRAP, WRAP);
                cl.leftMargin = dp(8);
                hd.addView(chipTxt("Nuevo parche", Theme.ON_PRI, Theme.PRI), cl);
            } else if (c == 0) {
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(WRAP, WRAP);
                cl.leftMargin = dp(8);
                hd.addView(chipTxt("Instalada", Theme.ON_SEC_C, Theme.SEC_C), cl);
            }
            View sp1 = new View(this);
            hd.addView(sp1, new LinearLayout.LayoutParams(0, 1, 1));
            ArrayList<String[]> its = Updater.items(r.body);
            if (its.isEmpty()) its.add(new String[]{"i", r.name.length() > 0 && !r.name.equals(r.tag) ? r.name : "Mejoras y correcciones."});
            int n = countChanges(its);
            hd.addView(t(n + (n == 1 ? " cambio" : " cambios"), 11, Theme.TXT2, 0));
            card.addView(hd);

            if (r.name.length() > 0 && !r.name.equals(r.tag) && !r.name.equals("v" + Updater.ver(r)) && !r.name.equals(Updater.ver(r))) {
                card.addView(t(r.name, 15, Theme.TXT, 1), lp(MATCH, WRAP, 10));
            }
            String meta = r.date + (r.date.length() > 0 && r.size > 0 ? "  ·  " : "") + Updater.mb(r.size);
            if (meta.length() > 0) card.addView(t(meta, 12, Theme.TXT2, 0), lp(MATCH, WRAP, 4));

            // los primeros cambios siempre; el resto se despliega
            boolean open = i == 0 || c == 0;
            int cut = open ? its.size() : Math.min(4, its.size());
            LinearLayout prev = column();
            addChanges(prev, new ArrayList<String[]>(its.subList(0, cut)), fx && i < 2, true);
            card.addView(prev, lp(MATCH, WRAP, 4));
            if (cut < its.size()) {
                final LinearLayout rest = column();
                addChanges(rest, new ArrayList<String[]>(its.subList(cut, its.size())), false, true);
                rest.setVisibility(View.GONE);
                card.addView(rest);
                final String more = L.f("Ver %d más", its.size() - cut);
                final TextView tog = t(more, 13, Theme.PRI, 1);
                tog.setPadding(0, dp(10), dp(12), dp(2));
                tog.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        boolean o = rest.getVisibility() == View.VISIBLE;
                        rest.setVisibility(o ? View.GONE : View.VISIBLE);
                        tog.setText(o ? more : "Ver menos");
                    }
                });
                card.addView(tog, new LinearLayout.LayoutParams(WRAP, WRAP));
            }
            String sz2 = Updater.mb(r.size);
            String lbl = r.apk.length() > 0 ? "Descargar v" + Updater.ver(r) + (sz2.length() > 0 ? "  ·  " + sz2 : "") : "Ver v" + Updater.ver(r) + " en GitHub";
            card.addView(newsBtn(lbl, c > 0, new View.OnClickListener() {
                public void onClick(View v) { downloadOrOpen(r); }
            }), lp(MATCH, dp(42), 12));
            list.addView(card, lp(MATCH, WRAP, 10));
        }

    }

    /** El tile de ajustes rapidos abre la app con este extra para empezar a grabar. */
    void handleTile(Intent i) {
        if (i == null || !i.getBooleanExtra("gp.rec", false)) return;
        i.removeExtra("gp.rec");
        rootF.postDelayed(new Runnable() {
            public void run() {
                if (!RecorderService.recording && !RecorderService.starting) onRecClick();
            }
        }, 350);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        handleTile(i);
    }

    void sysBars() {
        int[] bc = Bg.target();
        getWindow().setStatusBarColor(bc[0] | 0xFF000000);
        getWindow().setNavigationBarColor(bc[2] | 0xFF000000);
        getWindow().setBackgroundDrawable(new ColorDrawable(bc[1] | 0xFF000000));
        if (Build.VERSION.SDK_INT >= 23) {
            View d = getWindow().getDecorView();
            int f = d.getSystemUiVisibility();
            if (Theme.LIGHT) f |= 0x2000; else f &= ~0x2000;
            if (Build.VERSION.SDK_INT >= 26) { if (Theme.LIGHT) f |= 0x10; else f &= ~0x10; }
            d.setSystemUiVisibility(f);
        }
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putInt("page", page);
    }

    @Override protected void onResume() {
        super.onResume();
        // Material You automatico: si cambio el fondo de pantalla o el modo claro/oscuro, se recoloca solo
        int before = Theme.PRI ^ Theme.BG ^ (Theme.LIGHT ? 1 : 0);
        Theme.init(this, g(Cfg.THM_I), g(Cfg.AMO_I) == 1, g(Cfg.MOD_I));
        if ((Theme.PRI ^ Theme.BG ^ (Theme.LIGHT ? 1 : 0)) != before) { recreate(); return; }
        if (pausedAt > 0 && !leftForLink && android.os.SystemClock.elapsedRealtime() - pausedAt > 60000L) {
            updChecked = false;
            scheduleUpdCheck(900);
        }
        leftForLink = false;
        pausedAt = 0;
        if (dlDlg != null) dlResume();
        RecorderService.onChange = new Runnable() { public void run() { refresh(); } };
        FloatService.appVisible = true;
        FloatService.visibility();
        FloatService.sync(this);
        if (ballBox != null) fillBall(ballBox);
        wasRec = RecorderService.recording;
        Folder.invalidate();      // por si se agregaron o borraron archivos en la carpeta mientras no se veía la app
        if (libDropped) {
            libDropped = false;
            if (tutRoot == null) {
                // la pantalla se soltó al irte a jugar (menos RAM): se arma otra vez y se vuelve al mismo punto de la lista
                skipResume = false;
                final int back = dropScroll;
                dropScroll = 0;
                showPage(page, false);
                if (back > 0 && host.getChildCount() > 0) {
                    final View sv0 = host.getChildAt(0);
                    sv0.post(new Runnable() { public void run() { sv0.scrollTo(0, back); } });
                }
                return;
            }
        }
        if (tutRoot != null && tutIdx == 0) fillTutPerms();
        if (skipResume) { skipResume = false; return; }
        if (tutRoot == null && (page == 0 || page == 1 || (page == 2 && permSig != sigPerms()))) {
            if (page == 2 || calcSig() != uiSig) showPage(page, false);
            else if (page == 0) refresh();
        }
    }

    /** Cuando la app deja de verse (te fuiste a jugar) se sueltan las miniaturas: menos RAM para el juego. */
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // el sistema va justo de memoria aunque la app se vea: se recorta la caché de miniaturas a la mitad
        if (level >= TRIM_MEMORY_RUNNING_LOW && level < TRIM_MEMORY_UI_HIDDEN) Media.CACHE.trimToSize(Math.max(8, Media.CACHE.size() / 2));
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            Media.CACHE.evictAll();
            Shots.CACHE.evictAll();
            synchronized (L.CACHE) { L.CACHE.clear(); }     // traducciones ya resueltas: se vuelven a calcular solas al volver
            // se suelta TODA la pantalla (cualquier página): sus vistas, animadores y miniaturas ya no ocupan RAM mientras juegas.
            // Antes solo se soltaba la biblioteca y las tarjetas seguían vivas dentro de cardMap.
            if (tutRoot == null && host != null && host.getChildCount() > 0 && !libDropped
                    && updDlg == null && dlDlg == null && newsDlg == null && (anunUi == null || !anunUi.showing()) && historyDlg == null) {
                View first = host.getChildAt(0);
                dropScroll = first != null ? first.getScrollY() : 0;
                host.removeAllViews();
                cardMap.clear();
                mv.clear();
                for (int i = 0; i < pv.length; i++) pv[i] = null;
                tvTimer = null; tvStatus = null; tvSub = null; tvHint = null; tvStore = null; tvProfTag = null; mineBox = null;
                tvSetEst = null; flSet = null; tvSetHint = null; tvDel = null; ringRec = null; recBtn = null; ballBox = null;
                lastTs = null; lastKey = null; lastSub = null; lastMode = -1; lastPause = -1; lastHero = -1; pulsing = false;
                libDropped = true;
            }
        }
    }

    @Override protected void onDestroy() {
        if (anunUi != null) anunUi.close();
        if (updDlg != null) { try { updDlg.dismiss(); } catch (Throwable e) {} }
        if (dlDlg != null) { try { dlDlg.dismiss(); } catch (Throwable e) {} }
        if (newsDlg != null) { try { newsDlg.dismiss(); } catch (Throwable e) {} }
        if (historyDlg != null) { try { historyDlg.dismiss(); } catch (Throwable e) {} }
        if (bgFx != null) bgFx.stop();
        super.onDestroy();
    }

    @Override protected void onPause() {
        pausedAt = android.os.SystemClock.elapsedRealtime();
        RecorderService.onChange = null;
        FloatService.appVisible = false;
        FloatService.visibility();
        FloatService.sync(this);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (tutRoot != null) {
            if (tutIdx > 0) goTut(tutIdx - 1); else endTutorial();
            return;
        }
        super.onBackPressed();
    }

    void fadeRecreate() {
        recreate();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ---------- cabecera y navegacion ----------

    View buildHeader() {
        LinearLayout h = hbox();
        h.setPadding(dp(20), dp(14), dp(16), dp(10));
        IconView logo = new IconView(this, IconView.LOGO, 0);
        h.addView(logo, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout names = column();
        names.addView(t("RecLite", 22, Theme.TXT, 1));
        names.addView(t("Graba tu pantalla fácil", 12, Theme.TXT2, 0));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
        tp.leftMargin = dp(12);
        h.addView(names, tp);

        // novedades (periodico): con punto rojo si hay algo sin leer
        FrameLayout news = circle(IconView.NEWS, 42, 22, Theme.SURF2, Theme.TXT2);
        newsDot = new View(this);
        newsDot.setBackground(shape(Theme.REC, 5));
        FrameLayout.LayoutParams dp5 = new FrameLayout.LayoutParams(dp(10), dp(10), Gravity.TOP | Gravity.END);
        dp5.setMargins(0, dp(9), dp(9), 0);
        news.addView(newsDot, dp5);
        Updater.Rel cached = Updater.cachedLatest(this);
        newsDot.setVisibility(cached != null && !cached.tag.equals(sp.getString("news_seen", "")) ? View.VISIBLE : View.GONE);
        news.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showNews(); } });
        press(news);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(dp(42), dp(42));
        nlp.rightMargin = dp(6);
        news.setLayoutParams(nlp);
        h.addView(news);

        // anuncios (megafono): con punto rojo si hay alguno sin leer
        FrameLayout ads = circle(IconView.ANNOUNCE, 42, 22, Theme.SURF2, Theme.TXT2);
        anunDotView = new View(this);
        anunDotView.setBackground(shape(Theme.REC, 5));
        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(dp(10), dp(10), Gravity.TOP | Gravity.END);
        ap.setMargins(0, dp(8), dp(8), 0);
        ads.addView(anunDotView, ap);
        anunDot();
        ads.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { anun().inbox(); } });
        press(ads);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(42), dp(42));
        alp.rightMargin = dp(6);
        ads.setLayoutParams(alp);
        h.addView(ads, h.indexOfChild(news));

        FrameLayout help = circle(IconView.TIKTOK, 42, 24, Theme.SURF2, Theme.TXT);
        help.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showMenu(v); } });
        press(help);
        h.addView(help);
        return h;
    }

    /** Mini menú del botón de TikTok de arriba: el creador y un botón para abrir su perfil. */
    void showMenu(final View anchor) {
        final int w = dp(210);
        LinearLayout box = vbox(6);
        final PopupWindow pw = new PopupWindow(box, w, WRAP, true);
        pw.setBackgroundDrawable(cardBg(Theme.SURF3, 22));
        if (Build.VERSION.SDK_INT >= 21) pw.setElevation(dp(12));
        LinearLayout row = hbox();
        row.setPadding(dp(12), dp(2), dp(2), dp(2));
        row.addView(t(CREATOR, 15, Theme.TXT, 1), new LinearLayout.LayoutParams(0, WRAP, 1));
        row.addView(miniLink(IconView.OPEN, new View.OnClickListener() {
            public void onClick(View v) { pw.dismiss(); openLink(TIKTOK_URL); }
        }));
        box.addView(row);
        pw.showAsDropDown(anchor, anchor.getWidth() - w, dp(2));
        try {
            View rv = box.getRootView();
            rv.setPivotX(w);
            rv.setPivotY(0);
            rv.setAlpha(0f);
            rv.setScaleX(0.85f);
            rv.setScaleY(0.85f);
            rv.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(190).setInterpolator(Theme.OUT).start();
        } catch (Throwable e) {}
    }

    View miniLink(int ic, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(rip(Theme.SURF2, 18));
        f.addView(new IconView(this, ic, Theme.PRI), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        f.setOnClickListener(l);
        press(f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(36), dp(36));
        p.leftMargin = dp(8);
        f.setLayoutParams(p);
        return f;
    }

    // ---------- soporte: informe por correo ----------

    Dialog reportDlg;

    void roundClip(View v, final int r) {
        if (Build.VERSION.SDK_INT >= 21) {
            v.setClipToOutline(true);
            v.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), dp(r)); }
            });
        }
    }

    void shake(View v) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationX", 0f, dp(-10), dp(10), dp(-7), dp(7), dp(-3), 0f);
        a.setDuration(380);
        a.start();
    }

    void fadeIn(View v) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setStartDelay(0).setDuration(260).start();
    }

    TextView label(String s) { return t(s, 13, Theme.PRI, 1); }

    void styleChip(TextView c, boolean sel) {
        c.setTextColor(sel ? Theme.ON_PRI : Theme.TXT);
        c.setBackground(sel ? rip(Theme.PRI, 18) : rip(outline(Theme.OUTLINE, 18), 18, Theme.RIPPLE));
    }

    /** Fila de chips de eleccion unica; sel[0] guarda el elegido (-1 = ninguno). Tocar el elegido otra vez lo quita. */
    FlowLayout chipRow(String[] opts, final int[] sel) {
        final FlowLayout fl = new FlowLayout(this, dp(8), dp(8));
        final TextView[] cs = new TextView[opts.length];
        for (int i = 0; i < opts.length; i++) {
            final int k = i;
            cs[i] = t(opts[i], 13, Theme.TXT, 1);
            cs[i].setPadding(dp(14), dp(8), dp(14), dp(8));
            styleChip(cs[i], sel[0] == i);
            cs[i].setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sel[0] = sel[0] == k ? -1 : k;
                    for (int j = 0; j < cs.length; j++) styleChip(cs[j], sel[0] == j);
                    if (sel[0] == k) {
                        v.setScaleX(0.88f);
                        v.setScaleY(0.88f);
                        v.animate().scaleX(1f).scaleY(1f).setDuration(390).setInterpolator(Theme.OUT).start();
                    }
                }
            });
            press(cs[i]);
            fl.addView(cs[i]);
        }
        return fl;
    }

    EditText field(String hint, int lines, boolean cap) {
        Fonts.init(this);
        final EditText e = new EditText(this);
        e.setHint(L.tr(hint));
        e.setHintTextColor(Theme.TXT2);
        e.setTextColor(Theme.TXT);
        e.setTextSize(15);
        e.setTypeface(Fonts.reg);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        final GradientDrawable idle = shape(Theme.SURF, 16);
        final GradientDrawable focus = shape(Theme.SURF, 16);
        focus.setStroke(dp(2), Theme.PRI);
        e.setBackground(idle);
        e.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            public void onFocusChange(View v, boolean has) { e.setBackground(has ? focus : idle); }
        });
        int ty = InputType.TYPE_CLASS_TEXT | (cap ? InputType.TYPE_TEXT_FLAG_CAP_SENTENCES : 0);
        if (lines > 1) {
            e.setInputType(ty | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(lines);
            e.setMaxLines(lines + 4);
            e.setGravity(Gravity.TOP | Gravity.START);
        } else {
            e.setInputType(ty);
            e.setSingleLine(true);
        }
        return e;
    }

    View primaryBtn(String label, int iconType, View.OnClickListener l) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER);
        b.setBackground(rip(grad(Theme.PRI, Theme.mix(Theme.PRI, Theme.PRI_C, 0.25f), 26), 26, Theme.RIPPLE));
        if (iconType >= 0) b.addView(icon(iconType, 20, Theme.ON_PRI));
        TextView tx = t(label, 16, Theme.ON_PRI, 1);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(WRAP, WRAP);
        if (iconType >= 0) p.leftMargin = dp(8);
        b.addView(tx, p);
        b.setOnClickListener(l);
        press(b);
        return b;
    }

    // fotos y videos adjuntos al informe
    ArrayList<Uri> repUris = new ArrayList<Uri>();
    LinearLayout repList;
    static final int MAX_FILES = 4;

    void pickMedia() {
        if (repUris.size() >= MAX_FILES) { toast("Máximo " + MAX_FILES + " archivos"); return; }
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        i.addCategory(Intent.CATEGORY_OPENABLE);
        if (Build.VERSION.SDK_INT >= 18) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        leftForLink = true;
        try { startActivityForResult(i, 77); }
        catch (Throwable e) { leftForLink = false; toast("No encontré una galería para elegir archivos"); }
    }

    void addPicked(Uri u) {
        if (u == null || repUris.size() >= MAX_FILES || repUris.contains(u)) return;
        repUris.add(u);
    }

    void refreshAttach() {
        if (repList == null) return;
        repList.removeAllViews();
        long total = 0;
        for (int i = 0; i < repUris.size(); i++) {
            final Uri u = repUris.get(i);
            String nm = "archivo";
            long sz = 0;
            try {
                android.database.Cursor c = getContentResolver().query(u, null, null, null, null);
                if (c != null) {
                    if (c.moveToFirst()) {
                        int a = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME), b = c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                        if (a >= 0 && c.getString(a) != null) nm = c.getString(a);
                        if (b >= 0 && !c.isNull(b)) sz = c.getLong(b);
                    }
                    c.close();
                }
            } catch (Throwable e) {}
            total += sz;
            String ty = null;
            try { ty = getContentResolver().getType(u); } catch (Throwable e) {}
            boolean vid = ty != null && ty.startsWith("video");
            LinearLayout row = hbox();
            row.setPadding(dp(12), dp(6), dp(6), dp(6));
            row.setBackground(cardBg(Theme.SURF2, 16));
            row.addView(icon(vid ? IconView.VIDEO : IconView.IMAGE, 20, Theme.PRI));
            TextView tx = t(nm + (sz > 0 ? "  ·  " + Updater.mb(sz) : ""), 13, Theme.TXT, 0);
            tx.setSingleLine(true);
            tx.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
            tp.leftMargin = dp(10);
            row.addView(tx, tp);
            FrameLayout del = circle(IconView.TRASH, 34, 18, Theme.SURF3, Theme.TXT2);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { repUris.remove(u); refreshAttach(); }
            });
            row.addView(del);
            repList.addView(row, lp(MATCH, WRAP, i == 0 ? 0 : 6));
        }
        if (total > 25L * 1048576L) {
            repList.addView(t("Pesan más de 25 MB: Gmail te ofrecerá subirlos a Drive y mandar el enlace.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
        } else if (repUris.size() > 0) {
            repList.addView(t("Se mandan junto con el informe.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
        }
    }

    /** Informe con fotos / videos: se manda con el selector de correo (ACTION_SEND) y los archivos como adjuntos. */
    void sendWithFiles(String subject, String body) {
        body = body + "\nADJUNTOS: " + repUris.size() + (repUris.size() == 1 ? " archivo (foto/video)" : " archivos (fotos/videos)") + "\n";
        try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("RecLite", body)); } catch (Throwable x) {}
        Intent i = new Intent(repUris.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE);
        i.setType("message/rfc822");
        i.putExtra(Intent.EXTRA_EMAIL, new String[]{Report.MAIL});
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, body);
        if (repUris.size() == 1) i.putExtra(Intent.EXTRA_STREAM, repUris.get(0));
        else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<Uri>(repUris));
        ClipData cd = ClipData.newRawUri("adjuntos", repUris.get(0));
        for (int k = 1; k < repUris.size(); k++) cd.addItem(new ClipData.Item(repUris.get(k)));
        i.setClipData(cd);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        leftForLink = true;
        try {
            startActivity(Intent.createChooser(i, L.tr("Enviar informe con")));
            if (reportDlg != null) reportDlg.dismiss();
            toast("Elige tu app de correo y toca Enviar");
        } catch (Throwable e) {
            leftForLink = false;
            toast("No pude abrir el correo con los archivos");
        }
    }

    /** Soporte: mini informe (tipo, problema, como pasa, frecuencia) + datos del telefono, que se manda por correo. */
    void showReport() {
        if (reportDlg != null) return;
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        reportDlg = d;
        repUris.clear();
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { reportDlg = null; repList = null; }
        });
        final int[] type = {-1}, freq = {-1};
        final boolean[] building = {false};
        // no se cierra al tocar fuera: asi no pierdes lo que escribiste por accidente (hay boton Cancelar)

        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        roundClip(box, 32);

        LinearLayout head = hbox();
        head.setPadding(dp(20), dp(18), dp(20), dp(18));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));
        final FrameLayout badge = circle(IconView.MAIL, 52, 28, Theme.ON_PRI_C, Theme.PRI_C);
        head.addView(badge);
        LinearLayout tt = column();
        tt.addView(t("Enviar un informe", 22, Theme.ON_PRI_C, 1));
        TextView sub = t("Cuéntame qué pasó y te respondo por correo", 13, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        tt.addView(sub, lp(WRAP, WRAP, 2));
        LinearLayout.LayoutParams ttp = new LinearLayout.LayoutParams(0, WRAP, 1);
        ttp.leftMargin = dp(14);
        head.addView(tt, ttp);
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        final LinearLayout form = column();
        form.setPadding(dp(20), dp(16), dp(20), dp(16));
        form.addView(label("¿Qué tipo de problema es?"));
        final FlowLayout typeRow = chipRow(Report.TYPES, type);
        form.addView(typeRow, lp(MATCH, WRAP, 8));
        form.addView(label("Cuéntame el problema"), lp(WRAP, WRAP, 16));
        final EditText prob = field("Qué pasó y qué esperabas que pasara…", 4, true);
        form.addView(prob, lp(MATCH, WRAP, 8));
        form.addView(label("¿Qué hacías cuando pasó? (opcional)"), lp(WRAP, WRAP, 16));
        final EditText steps = field("Ej: grababa a 60 fps con sonido interno…", 2, true);
        form.addView(steps, lp(MATCH, WRAP, 8));
        form.addView(label("¿Cada cuánto pasa? (opcional)"), lp(WRAP, WRAP, 16));
        form.addView(chipRow(Report.FREQ, freq), lp(MATCH, WRAP, 8));
        form.addView(label("Foto o video (opcional)"), lp(WRAP, WRAP, 16));
        LinearLayout add = hbox();
        add.setGravity(Gravity.CENTER);
        add.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        add.addView(icon(IconView.IMAGE, 18, Theme.PRI));
        TextView addt = t("Adjuntar foto o video", 14, Theme.PRI, 1);
        LinearLayout.LayoutParams addp = new LinearLayout.LayoutParams(WRAP, WRAP);
        addp.leftMargin = dp(8);
        add.addView(addt, addp);
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pickMedia(); } });
        press(add);
        form.addView(add, lp(MATCH, dp(46), 8));
        repList = column();
        form.addView(repList, lp(MATCH, WRAP, 8));
        form.addView(label("Tu nombre o contacto (opcional)"), lp(WRAP, WRAP, 16));
        final EditText who = field("Por si necesito escribirte de vuelta", 1, false);
        form.addView(who, lp(MATCH, WRAP, 8));

        // lo que se adjunta solo
        LinearLayout info = column();
        info.setPadding(dp(16), dp(14), dp(16), dp(14));
        info.setBackground(cardBg(Theme.SURF2, 20));
        LinearLayout ih = hbox();
        ih.addView(icon(IconView.INFO, 18, Theme.PRI));
        TextView ittl = t("Se adjunta solo", 14, Theme.TXT, 1);
        LinearLayout.LayoutParams itp = new LinearLayout.LayoutParams(WRAP, WRAP);
        itp.leftMargin = dp(8);
        ih.addView(ittl, itp);
        info.addView(ih);
        info.addView(t(Report.cap(Build.MANUFACTURER) + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + " · RecLite v" + Updater.current(this), 13, Theme.TXT2, 0), lp(MATCH, WRAP, 6));
        // vista previa: se arma solo si la abres (y fuera del hilo de la pantalla), con el mismo texto que se envía
        final TextView all = new TextView(this);
        all.setTextSize(11);
        all.setTextColor(Theme.TXT2);
        all.setTypeface(Typeface.MONOSPACE);
        all.setTextIsSelectable(true);
        all.setText("Cargando…");
        all.setVisibility(View.GONE);
        final boolean[] loaded = {false};
        info.addView(all, lp(MATCH, WRAP, 8));
        final TextView tog = t("Ver todo lo que se envía", 13, Theme.PRI, 1);
        tog.setPadding(0, dp(8), 0, dp(4));
        tog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean open = all.getVisibility() == View.VISIBLE;
                all.setVisibility(open ? View.GONE : View.VISIBLE);
                tog.setText(open ? "Ver todo lo que se envía" : "Ocultar");
                if (!open) fadeIn(all);
                if (!open && !loaded[0]) {
                    loaded[0] = true;
                    new Thread(new Runnable() {
                        public void run() {
                            final String txt = Report.attachment(MainActivity.this, sp);
                            runOnUiThread(new Runnable() { public void run() { all.setText(txt); } });
                        }
                    }).start();
                }
            }
        });
        info.addView(tog);
        // copiar todo el informe (telemetría) al portapapeles, sin mandarlo
        LinearLayout copy = hbox();
        copy.setGravity(Gravity.CENTER);
        copy.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        copy.addView(icon(IconView.COPY, 18, Theme.PRI));
        TextView copyt = t("Copiar informe", 14, Theme.PRI, 1);
        LinearLayout.LayoutParams copyp = new LinearLayout.LayoutParams(WRAP, WRAP);
        copyp.leftMargin = dp(8);
        copy.addView(copyt, copyp);
        final boolean[] copying = {false};
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (copying[0]) return;
                copying[0] = true;
                new Thread(new Runnable() {
                    public void run() {
                        final String txt = "INFORME DE SOPORTE · RecLite v" + Updater.current(MainActivity.this) + "\n\n" + Report.attachment(MainActivity.this, sp);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                copying[0] = false;
                                try {
                                    ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("RecLite", txt));
                                    toast("Informe copiado");
                                } catch (Throwable x) { toast("No pude copiar el informe"); }
                            }
                        });
                    }
                }).start();
            }
        });
        press(copy);
        info.addView(copy, lp(MATCH, dp(44), 10));
        info.addView(t("Incluye: revisión automática, teléfono, batería y memoria, ajustes, permisos, datos técnicos de tus últimos videos (sin nombres) y errores recientes. No incluye datos personales ni tus videos. Se abre tu app de correo y ves todo antes de enviar.", 11, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        form.addView(info, lp(MATCH, WRAP, 18));

        View send = primaryBtn("Enviar por correo", IconView.MAIL, new View.OnClickListener() {
            public void onClick(View v) {
                String p = prob.getText().toString().trim();
                if (type[0] < 0) { toast("Elige el tipo de problema"); shake(typeRow); return; }
                if (p.length() < 10) { toast("Cuéntame un poco más del problema"); shake(prob); prob.requestFocus(); return; }
                if (building[0]) return;
                building[0] = true;
                toast("Preparando informe…");
                final int ty = type[0], fr = freq[0];
                final String st = steps.getText().toString(), wh = who.getText().toString(), pr = p;
                // armar el informe lee codificadores, archivos y registro: se hace fuera del hilo de la pantalla
                new Thread(new Runnable() {
                    public void run() {
                        final String sub = Report.subject(MainActivity.this, ty);
                        final String body = Report.body(MainActivity.this, sp, ty, fr, pr, st, wh);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                building[0] = false;
                                if (!isFinishing()) sendReport(sub, body);
                            }
                        });
                    }
                }).start();
            }
        });
        form.addView(send, lp(MATCH, dp(52), 18));
        TextView cancel = t("Cancelar", 14, Theme.PRI, 1);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(dp(16), dp(12), dp(16), dp(4));
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        form.addView(cancel, lp(MATCH, WRAP, 4));

        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int cap = (int) (getResources().getDisplayMetrics().heightPixels * 0.72f);
                int avail = MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED ? cap : Math.min(cap, MeasureSpec.getSize(h));
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(avail, MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(form, new ViewGroup.LayoutParams(MATCH, WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(true);
        d.setCanceledOnTouchOutside(false);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.9f);
        box.setScaleY(0.9f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(260).setInterpolator(Theme.OUT).start();
        pop(badge);
    }

    /** Abre la app de correo con el informe ya escrito. Si no hay ninguna, lo copia y avisa. */
    void sendReport(String subject, final String body) {
        if (!repUris.isEmpty()) { sendWithFiles(subject, body); return; }
        // copia de seguridad: el informe completo queda en el portapapeles por si la app de correo no lo trae
        try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("RecLite", body)); } catch (Throwable x) {}
        // asunto y cuerpo van DENTRO del enlace mailto (lo leen todas las apps de correo) y tambien como extras
        Intent i = new Intent(Intent.ACTION_SENDTO);
        i.setData(Uri.parse("mailto:" + Report.MAIL + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body)));
        i.putExtra(Intent.EXTRA_EMAIL, new String[]{Report.MAIL});
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, body);
        leftForLink = true;
        try {
            startActivity(i);
            if (reportDlg != null) reportDlg.dismiss();
            toast("Si el correo sale vacío, pega: el informe ya está copiado");
        } catch (Throwable e) {
            leftForLink = false;
            dlg("No encontré una app de correo", "Copié tu informe. Pégalo en un correo y mándalo a " + Report.MAIL + ".", null, "Copiar correo", false, new Runnable() {
                public void run() {
                    try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("RecLite", Report.MAIL)); } catch (Throwable x) {}
                    toast("Correo copiado");
                }
            });
        }
    }


    /** Soporte: abre el mini informe que se manda por correo. */
    void openSupport() { showReport(); }

    void openLink(String url) {
        leftForLink = true;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) { toast("No se pudo abrir el enlace"); }
    }

    View buildNav() {
        LinearLayout bar = hbox();
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        bar.setBackground(cardBg(Theme.SURF2, 30));
        if (Build.VERSION.SDK_INT >= 21) bar.setElevation(dp(8));
        String[] names = {"Grabar", "Biblioteca", "Ajustes"};
        int[] ic = {IconView.REC, IconView.LIBRARY, IconView.SETTINGS};
        for (int i = 0; i < 3; i++) {
            LinearLayout it = new LinearLayout(this);
            it.setOrientation(LinearLayout.VERTICAL);
            it.setGravity(Gravity.CENTER_HORIZONTAL);
            it.setPadding(0, dp(4), 0, dp(4));
            navPill[i] = new FrameLayout(this);
            navIcon[i] = new IconView(this, ic[i], Theme.TXT2);
            navPill[i].addView(navIcon[i], new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            it.addView(navPill[i], new LinearLayout.LayoutParams(dp(64), dp(32)));
            navLabel[i] = t(names[i], 12, Theme.TXT2, 1);
            it.addView(navLabel[i], lp(WRAP, WRAP, 3));
            it.setOnClickListener(go(i));
            press(it);
            bar.addView(it, new LinearLayout.LayoutParams(0, WRAP, 1));
        }
        return bar;
    }

    void updNav(boolean animate, int prev) {
        for (int i = 0; i < 3; i++) {
            boolean sel = i == page;
            navPill[i].setBackground(sel ? shape(Theme.SEC_C, 16) : null);
            navIcon[i].setColor(sel ? Theme.ON_SEC_C : Theme.TXT2);
            navLabel[i].setTextColor(sel ? Theme.TXT : Theme.TXT2);
            if (sel && animate && prev != page) {
                navPill[i].setScaleX(0.35f);
                navPill[i].animate().scaleX(1f).setStartDelay(0).setDuration(430).setInterpolator(Theme.OUT).start();
                popRot(navIcon[i], -16f);
            }
        }
    }

    int libLimit = 20;
    int libTab;                        // 0 = videos, 1 = capturas
    int shotLimit = 30;
    LinearLayout ballBox;              // tarjeta de la bola flotante (ajustes / tutorial)
    long uiSig;

    /** Firma de lo que hay en pantalla: si no cambió, al volver a la app no hace falta reconstruir nada. */
    long calcSig() {
        long s = sigPerms();
        s = s * 31 + (RecorderService.recording ? 1 : 0) + (RecorderService.starting ? 2 : 0) + (RecorderService.finishing ? 4 : 0);
        if (page == 1) {
            File[] fs = Media.list(this);
            s = s * 31 + fs.length;
            for (int i = 0; i < fs.length && i < 40; i++) s = s * 31 + fs[i].lastModified() + fs[i].length();   // las 40 más nuevas bastan (cada consulta es una llamada al disco en el hilo de la interfaz)
            if (libTab == 1) {
                File[] ss = Shots.list(this);
                s = s * 31 + ss.length;
                for (int i = 0; i < ss.length && i < 30; i++) s = s * 31 + ss[i].lastModified();
            }
        }
        return s;
    }

    void showPage(int p, boolean animate) {
        int prev = page;
        if (p != 1 || prev != 1) libLimit = 20;
        if (p != 1) { selMode = false; sel.clear(); }
        page = p;
        anim = animate;
        tvSetHint = null; tvDel = null;
        tvTimer = null; tvSetEst = null; flSet = null; tvStore = null; ringRec = null; tvSub = null; tvHint = null; tvProfTag = null; mineBox = null;
        pulsing = false; lastMode = -1; lastPause = -1; lastHero = -1; profSel = -2; lastTs = null; lastKey = null; lastSub = null;
        host.removeAllViews();
        cardMap.clear();
        ballBox = null;
        View v = p == 0 ? buildRecord() : (p == 1 ? buildLibrary() : buildSettings());
        host.addView(v, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (animate) {
            boolean moved = p != prev;
            v.setAlpha(0f);
            if (moved) v.setTranslationX(p > prev ? dp(26) : -dp(26));
            v.animate().alpha(1f).translationX(0f).setStartDelay(0).setDuration(moved ? 280 : 200).setInterpolator(Theme.OUT).start();
        }
        updNav(animate, prev);
        uiSig = calcSig();
        if (p == 0) refresh();
    }

    // ---------- permisos ----------

    boolean hasAudio() { return Build.VERSION.SDK_INT < 23 || checkSelfPermission("android.permission.RECORD_AUDIO") == PackageManager.PERMISSION_GRANTED; }
    /** Android 13+: las notificaciones están permitidas de verdad (permiso dado Y no apagadas en Ajustes). */
    boolean hasNotif() {
        if (Build.VERSION.SDK_INT < 33) return true;
        try { return ((android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled(); }
        catch (Throwable e) { return checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED; }
    }

    static final String POST_N = "android.permission.POST_NOTIFICATIONS";
    long notifReqAt;

    /** El aviso del sistema ya no se puede mostrar: hay que usar el interruptor de notificaciones de la app. */
    boolean notifNeedsSwitch() {
        return Build.VERSION.SDK_INT >= 33 && !hasNotif()
                && (checkSelfPermission(POST_N) == PackageManager.PERMISSION_GRANTED || blocked(POST_N));
    }

    /** Crea el canal de la grabación ya (Android lo usa para decidir si muestra su aviso de notificaciones en apps con targetSdk bajo). */
    void ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new android.app.NotificationChannel("gp_rec", L.tr("Grabación"), android.app.NotificationManager.IMPORTANCE_LOW));
        } catch (Throwable e) {}
    }

    /**
     * Botón rápido de notificaciones: muestra directamente el aviso del sistema «¿Permitir notificaciones?».
     * Solo si Android ya no puede mostrarlo (se negó dos veces, o el equipo no lo muestra) se abre el interruptor de
     * notificaciones de RecLite, directo a esa pantalla y no a Ajustes en general.
     */
    void grantNotif() {
        if (hasNotif()) { toast("Las notificaciones ya están activadas"); return; }
        if (Build.VERSION.SDK_INT < 33 || notifNeedsSwitch()) { openNotifSettings(); return; }
        ensureChannel();
        sp.edit().putBoolean("asked_" + POST_N, true).apply();
        notifReqAt = android.os.SystemClock.elapsedRealtime();
        requestPermissions(new String[]{POST_N}, 13);
    }

    /** Pantalla de notificaciones de RecLite (un solo interruptor), no la lista general de Ajustes. */
    void openNotifSettings() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                Intent i = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
                i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
                startActivity(i);
                toast("Activa «Permitir notificaciones»");
            } else {
                openAppSettings();
            }
        } catch (Throwable e) { openAppSettings(); }
    }
    boolean hasOverlay() { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this); }
    boolean hasStorage() { return Media.canExport(this); }

    int sigPerms() { return (hasAudio() ? 1 : 0) | (hasNotif() ? 2 : 0) | (hasOverlay() ? 4 : 0) | (hasStorage() ? 8 : 0); }

    int missingPerms() {
        int n = 0;
        if (!hasAudio()) n++;
        if (!hasNotif()) n++;
        if (!hasOverlay()) n++;
        if (!hasStorage()) n++;
        return n;
    }

    /** Pedido ya hecho antes y el sistema ya no vuelve a preguntar: hay que ir a Ajustes del telefono. */
    boolean blocked(String perm) {
        return Build.VERSION.SDK_INT >= 23 && checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED
                && sp.getBoolean("asked_" + perm, false) && !shouldShowRequestPermissionRationale(perm);
    }

    /** Pide todos los permisos que falten: primero los normales, luego "Mostrar sobre otras apps". */
    void startPermFlow(boolean manual) {
        ArrayList<String> need = new ArrayList<String>();
        boolean stuck = false;
        if (Build.VERSION.SDK_INT >= 23) {
            ArrayList<String> all = new ArrayList<String>();
            if (!hasAudio()) all.add("android.permission.RECORD_AUDIO");
            if (Build.VERSION.SDK_INT >= 33 && !hasNotif() && !notifNeedsSwitch()) all.add(POST_N);
            if (Build.VERSION.SDK_INT < 29 && !hasStorage()) all.add("android.permission.WRITE_EXTERNAL_STORAGE");
            for (int i = 0; i < all.size(); i++) {
                if (blocked(all.get(i))) stuck = true; else need.add(all.get(i));
            }
        }
        if (!need.isEmpty()) {
            SharedPreferences.Editor e = sp.edit();
            for (int i = 0; i < need.size(); i++) e.putBoolean("asked_" + need.get(i), true);
            e.apply();
            if (need.contains(POST_N)) ensureChannel();
            requestPermissions(need.toArray(new String[0]), 10);
            return;
        }
        if (manual && Build.VERSION.SDK_INT >= 33 && notifNeedsSwitch()) {
            openNotifSettings();
            return;
        }
        if (stuck && manual) {
            openAppSettings();
            return;
        }
        askOverlay();
    }

    void askOverlay() {
        if (!hasOverlay()) {
            sp.edit().putBoolean("ovl_asked", true).apply();
            dlg("Mostrar sobre otras apps", "Con este permiso la cuenta atrás animada aparece sobre cualquier app. Es obligatorio para grabar: en la pantalla que se abre, activa RecLite y vuelve.",
                    null, "Permitir", false, new Runnable() { public void run() { openOverlaySettings(); } });
        }
    }

    void openOverlaySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) { toast("No se pudo abrir el permiso"); }
    }

    void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            toast("Entra en Permisos y actívalos");
        } catch (Exception e) { toast("No se pudo abrir los ajustes"); }
    }

    /** which: 0 micrófono, 1 notificaciones, 2 sobre otras apps, 3 almacenamiento */
    void grantPerm(int which) {
        if (which == 2) { openOverlaySettings(); return; }
        if (which == 1) { grantNotif(); return; }
        if (Build.VERSION.SDK_INT < 23) return;
        String perm = which == 0 ? "android.permission.RECORD_AUDIO"
                : (which == 1 ? "android.permission.POST_NOTIFICATIONS" : "android.permission.WRITE_EXTERNAL_STORAGE");
        if (blocked(perm)) { openAppSettings(); return; }
        sp.edit().putBoolean("asked_" + perm, true).apply();
        requestPermissions(new String[]{perm}, 11);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code == 13) {
            if (hasNotif()) {
                toast("Notificaciones activadas");
            } else if (android.os.SystemClock.elapsedRealtime() - notifReqAt < 600) {
                // respondió al instante = Android no mostró ningún aviso: te llevo directo al interruptor
                toast("Android no muestra el aviso aquí: activa el interruptor");
                openNotifSettings();
            } else {
                toast("Las notificaciones siguen apagadas");
            }
            if (tutRoot != null) fillTutPerms();
            else if (page == 0 || page == 2) showPage(page, false);
            return;
        }
        if (code == 2) { askProjection(); return; }
        if (code == 12) {
            fillTutPerms();
            if (tutRoot != null && Build.VERSION.SDK_INT >= 23 && !hasOverlay()) tutOverlay();
            return;
        }
        if (code == 10) askOverlay();
        if (code == 11 && tutRoot != null) {
            if (tutIdx == 0) fillTutPerms();
            return;
        }
        if (tutRoot == null && (page == 0 || page == 2)) showPage(page, false);
    }

    View permBanner(int miss) {
        LinearLayout b = hbox();
        b.setPadding(dp(14), dp(14), dp(14), dp(14));
        b.setBackground(cardBg(Theme.PRI_C, 24));
        b.addView(circle(IconView.INFO, 40, 22, Theme.PRI, Theme.ON_PRI));
        LinearLayout tx = column();
        tx.addView(t("Faltan permisos", 16, Theme.ON_PRI_C, 1));
        tx.addView(t(miss == 1 ? "Falta 1 para poder grabar" : "Faltan " + miss + " para poder grabar", 13, Theme.ON_PRI_C, 0), lp(MATCH, WRAP, 1));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
        tp.leftMargin = dp(12);
        b.addView(tx, tp);
        TextView bt = t("Conceder", 14, Theme.ON_PRI, 1);
        bt.setGravity(Gravity.CENTER);
        bt.setPadding(dp(16), 0, dp(16), 0);
        bt.setBackground(rip(Theme.PRI, 20));
        bt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startPermFlow(true); } });
        press(bt);
        b.addView(bt, new LinearLayout.LayoutParams(WRAP, dp(40)));
        return b;
    }

    // ---------- pagina GRABAR ----------

    View buildRecord() {
        LinearLayout c = column();
        int miss = missingPerms();
        if (miss > 0) c.addView(permBanner(miss), lp(MATCH, WRAP, 4));

        // tarjeta principal: estado, tiempo y boton grande
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        heroBg = cardBg(Theme.SURF2, 32);
        if (!Theme.AMO) heroBg.setStroke(dp(1), (Theme.PRI & 0x00FFFFFF) | 0x40000000);   // borde fino del color del tema
        hero.setBackground(heroBg);

        statusChip = hbox();
        statusChip.setPadding(dp(10), dp(5), dp(12), dp(5));
        recDot = new View(this);
        statusChip.addView(recDot, new LinearLayout.LayoutParams(dp(8), dp(8)));
        tvStatus = t("LISTO", 12, Theme.ON_SEC_C, 1);
        tvStatus.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams sp1 = new LinearLayout.LayoutParams(WRAP, WRAP);
        sp1.leftMargin = dp(7);
        statusChip.addView(tvStatus, sp1);
        hero.addView(statusChip, new LinearLayout.LayoutParams(WRAP, WRAP));

        tvTimer = t("00:00", 68, Theme.TXT, 2);
        tvTimer.setFontFeatureSettings("tnum");
        hero.addView(tvTimer, lp(WRAP, WRAP, 8));
        tvSub = t("", 13, Theme.TXT2, 0);
        tvSub.setGravity(Gravity.CENTER);
        tvSub.setPadding(dp(14), dp(5), dp(14), dp(5));
        tvSub.setBackground(shape(Theme.SURF3, 16));
        hero.addView(tvSub, lp(WRAP, WRAP, 0));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        View spacer = new View(this);
        row.addView(spacer, new LinearLayout.LayoutParams(dp(56), dp(56)));
        recBtn = new RecButton(this);
        recBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onRecClick(); } });
        press(recBtn);
        LinearLayout.LayoutParams rb = new LinearLayout.LayoutParams(dp(160), dp(160));
        row.addView(recBtn, rb);
        btnPause = circle(IconView.PAUSE, 56, 24, Theme.SURF3, Theme.TXT);
        btnPauseIcon = (IconView) btnPause.getChildAt(0);
        btnPause.setVisibility(View.INVISIBLE);
        btnPause.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startService(svc(RecorderService.A_PAUSE)); }
        });
        press(btnPause);
        row.addView(btnPause);
        hero.addView(row, lp(MATCH, WRAP, 10));
        tvHint = t("Toca el botón para empezar", 14, Theme.ON_SEC_C, 1);
        tvHint.setGravity(Gravity.CENTER);
        tvHint.setPadding(dp(18), dp(9), dp(18), dp(9));
        tvHint.setBackground(shape(Theme.SEC_C, 20));
        hero.addView(tvHint, lp(WRAP, WRAP, 8));
        c.addView(hero, lp(MATCH, WRAP, miss > 0 ? 12 : 4));

        // perfiles
        LinearLayout head = hbox();
        head.addView(t("Perfil de grabación", 16, Theme.TXT, 1), new LinearLayout.LayoutParams(0, WRAP, 1));
        tvProfTag = t("Personalizado", 12, Theme.ON_SEC_C, 1);
        tvProfTag.setPadding(dp(10), dp(3), dp(10), dp(3));
        tvProfTag.setBackground(shape(Theme.SEC_C, 10));
        tvProfTag.setVisibility(View.GONE);
        head.addView(tvProfTag);
        c.addView(head, lp(MATCH, WRAP, 24));
        c.addView(t("Toca uno: ajusta resolución, fluidez y bitrate por ti.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        LinearLayout list = column();
        for (int i = 0; i < Cfg.PRESET_NAMES.length; i++) list.addView(profileRow(i), lp(MATCH, WRAP, i == 0 ? 0 : 10));
        c.addView(list, lp(MATCH, WRAP, 12));

        // mis perfiles
        LinearLayout mh = hbox();
        mh.addView(t("Mis perfiles", 16, Theme.TXT, 1), new LinearLayout.LayoutParams(0, WRAP, 1));
        TextView saveBtn = t("Guardar actual", 13, Theme.PRI, 1);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setPadding(dp(14), 0, dp(14), 0);
        saveBtn.setBackground(rip(outline(Theme.OUTLINE, 18), 18, Theme.RIPPLE));
        saveBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { saveMineDialog(); } });
        press(saveBtn);
        mh.addView(saveBtn, new LinearLayout.LayoutParams(WRAP, dp(36)));
        c.addView(mh, lp(MATCH, WRAP, 22));
        c.addView(t("Guarda tu resolución, fps y bitrate de ahora para usarlos con un toque.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        mineBox = column();
        c.addView(mineBox, lp(MATCH, WRAP, 12));
        fillMine();
        selectProfile(Cfg.matchPreset(sp), false);

        // audio y galeria
        LinearLayout opt = vbox(16);
        opt.setBackground(cardBg(Theme.SURF2, 24));
        LinearLayout ah = hbox();
        ah.addView(icon(IconView.MIC, 20, Theme.PRI));
        LinearLayout.LayoutParams ahp = new LinearLayout.LayoutParams(WRAP, WRAP);
        ahp.leftMargin = dp(10);
        ah.addView(t("Audio", 16, Theme.TXT, 1), ahp);
        opt.addView(ah);
        FlowLayout fl = new FlowLayout(this, dp(8), dp(8));
        fillChips(fl, Cfg.AUD_I, false);
        opt.addView(fl, lp(MATCH, WRAP, 12));
        View div = new View(this);
        div.setBackgroundColor(Theme.OUTLINE);
        div.setAlpha(0.5f);
        opt.addView(div, lp(MATCH, 1, 14));
        LinearLayout gr = hbox();
        gr.addView(icon(IconView.IMAGE, 20, Theme.PRI));
        LinearLayout gt = column();
        gt.addView(t("Copiar a la galería", 16, Theme.TXT, 1));
        gt.addView(t("Duplica cada video: se queda en la app y también en la galería", 12, Theme.TXT2, 0));
        LinearLayout.LayoutParams gtp = new LinearLayout.LayoutParams(0, WRAP, 1);
        gtp.leftMargin = dp(10);
        gr.addView(gt, gtp);
        gr.addView(sw(g(Cfg.GAL_I) == 1, new BoolCb() {
            public void on(boolean v) { sp.edit().putInt(Cfg.KEYS[Cfg.GAL_I], v ? 1 : 0).apply(); }
        }));
        opt.addView(gr, lp(MATCH, WRAP, 14));
        c.addView(opt, lp(MATCH, WRAP, 18));

        // espacio
        LinearLayout inf = hbox();
        inf.setPadding(dp(14), dp(12), dp(16), dp(12));
        inf.setBackground(cardBg(Theme.SURF2, 24));
        ringRec = ring(84);
        inf.addView(ringRec);
        LinearLayout it = column();
        it.addView(t("Espacio en tu teléfono", 15, Theme.TXT, 1));
        tvStore = t(storeText(), 13, Theme.TXT2, 0);
        it.addView(tvStore, lp(MATCH, WRAP, 2));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, WRAP, 1);
        ip.leftMargin = dp(14);
        inf.addView(it, ip);
        c.addView(inf, lp(MATCH, WRAP, 14));

        // ultima grabacion
        File[] fs = Media.list(this);
        if (fs.length > 0) {
            c.addView(t("Última grabación", 16, Theme.TXT, 1), lp(WRAP, WRAP, 24));
            c.addView(recCard(fs[0]), lp(MATCH, WRAP, 10));
        }
        stagger(c);
        return scroll(c);
    }

    /** {libre, total} en bytes del almacenamiento donde se guardan las grabaciones. */
    long[] storage() {
        try {
            StatFs st = new StatFs(Cfg.dir(this).getPath());
            return new long[]{st.getAvailableBytes(), st.getTotalBytes()};
        } catch (Exception e) { return new long[]{0, 0}; }
    }

    /** Anillo animado con el % de espacio libre. */
    StorageRing ring(int sizeDp) {
        StorageRing r = new StorageRing(this);
        long[] st = storage();
        r.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        r.setSpace(st[0], st[1], true);
        return r;
    }

    /** Cuadro informativo (icono + texto) para los avisos de los dialogos. */
    View noteBox(String msg, boolean warn) {
        LinearLayout b = hbox();
        b.setPadding(dp(12), dp(10), dp(14), dp(10));
        b.setBackground(shape(warn ? Theme.REC_C : Theme.SEC_C, 16));
        int col = warn ? Theme.ON_REC_C : Theme.ON_SEC_C;
        b.addView(icon(IconView.INFO, 20, col));
        TextView tv = t(msg, 13, col, 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
        tp.leftMargin = dp(10);
        b.addView(tv, tp);
        return b;
    }

    String storeText() {
        long[] st = storage();
        long free = st[0];
        return Media.bytes(free) + (st[1] > 0 ? " libres de " + Media.bytes(st[1]) : " libres") + " · " + Cfg.BRM[Cfg.get(sp, Cfg.BRM_I)] + (Cfg.get(sp, Cfg.BRM_I) == 0 ? " (bitrate)" : "");
    }

    /** Tarjeta de perfil (la usan la pantalla principal y el tutorial): icono, nombre, descripción y datos en píldoras. */
    class ProfView {
        final int[] vals;
        LinearLayout row;
        GradientDrawable bg, icBg, ckBg;
        IconView icon, ck;
        TextView name, desc, badge;
        GradientDrawable[] pb = new GradientDrawable[3];
        TextView[] pt = new TextView[3];
        boolean on;

        ProfView(int preset, String nm, String ds, int icType, View.OnClickListener l) {
            this(Cfg.PRESETS[preset], nm, ds, icType, l);
        }

        ProfView(int[] v, String nm, String ds, int icType, View.OnClickListener l) {
            vals = v;
            Context cx = MainActivity.this;
            row = hbox();
            row.setPadding(dp(14), dp(14), dp(14), dp(14));
            bg = cardBg(Theme.SURF2, 24);
            row.setBackground(rip(bg, 24, Theme.RIPPLE));

            FrameLayout ic = new FrameLayout(cx);
            icBg = shape(Theme.SURF3, 24);
            ic.setBackground(icBg);
            icon = new IconView(cx, icType, Theme.PRI);
            ic.addView(icon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            row.addView(ic, new LinearLayout.LayoutParams(dp(48), dp(48)));

            LinearLayout mid = column();
            name = t(nm, 16, Theme.TXT, 1);
            desc = t(ds, 12, Theme.TXT2, 0);
            LinearLayout nr = hbox();
            nr.addView(name);
            badge = t("", 11, Theme.ON_PRI, 1);
            badge.setPadding(dp(8), dp(2), dp(8), dp(2));
            badge.setBackground(shape(Theme.PRI, 9));
            badge.setVisibility(View.GONE);
            LinearLayout.LayoutParams bgp = new LinearLayout.LayoutParams(WRAP, WRAP);
            bgp.leftMargin = dp(8);
            nr.addView(badge, bgp);
            mid.addView(nr);
            mid.addView(desc, lp(MATCH, WRAP, 1));
            FlowLayout fl = new FlowLayout(cx, dp(6), dp(6));
            String[] tx = {Cfg.RES[vals[0]], Cfg.FPS_V[vals[1]] + " fps", Cfg.mbpsText(vals)};
            for (int k = 0; k < 3; k++) {
                TextView pill = t(tx[k], 12, Theme.TXT2, 1);
                pill.setPadding(dp(10), dp(3), dp(10), dp(3));
                pb[k] = shape(Theme.SURF3, 10);
                pill.setBackground(pb[k]);
                pt[k] = pill;
                fl.addView(pill);
            }
            mid.addView(fl, lp(MATCH, WRAP, 9));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, WRAP, 1);
            mp.leftMargin = dp(14);
            row.addView(mid, mp);

            FrameLayout ckf = new FrameLayout(cx);
            ckBg = new GradientDrawable();
            ckBg.setShape(GradientDrawable.OVAL);
            ckf.setBackground(ckBg);
            ck = new IconView(cx, IconView.CHECK, Theme.ON_PRI);
            ckf.addView(ck, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(26), dp(26));
            cp.leftMargin = dp(10);
            row.addView(ckf, cp);

            row.setOnClickListener(l);
            press(row);
            style(false, false);
        }

        void badge(String s) { badge.setText(s); badge.setVisibility(View.VISIBLE); }

        void style(boolean now, boolean animate) {
            int to = now ? Theme.PRI_C : Theme.SURF2, from = now ? Theme.SURF2 : Theme.PRI_C;
            if (animate && now != on) animColor(bg, from, to); else bg.setColor(to);
            int pill = Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.16f);
            name.setTextColor(now ? Theme.ON_PRI_C : Theme.TXT);
            desc.setTextColor(now ? Theme.ON_PRI_C : Theme.TXT2);
            icBg.setColor(now ? Theme.PRI : Theme.SURF3);
            icon.setColor(now ? Theme.ON_PRI : Theme.PRI);
            for (int k = 0; k < 3; k++) {
                pb[k].setColor(now ? pill : Theme.SURF3);
                pt[k].setTextColor(now ? Theme.ON_PRI_C : Theme.TXT2);
            }
            ckBg.setColor(now ? Theme.PRI : 0);
            ckBg.setStroke(now ? 0 : dp(2), Theme.OUTLINE);
            ck.setAlpha(now ? 1f : 0f);
            if (now && animate && !on) { pop(ck); pop(icon); }
            on = now;
        }
    }

    View profileRow(final int i) {
        pv[i] = new ProfView(i, Cfg.PRESET_NAMES[i], Cfg.PRESET_DESC[i], Cfg.PRESET_ICON[i], new View.OnClickListener() {
            public void onClick(View v) {
                if (RecorderService.recording || RecorderService.starting) { toast("Detén la grabación para cambiar el perfil"); return; }
                Cfg.applyPreset(sp, i);
                mineSel = -1;
                selectProfile(i, true);
                updInfo();
            }
        });
        return pv[i].row;
    }

    /** Indice del perfil propio elegido, si sigue coincidiendo con los ajustes actuales (si no, -1). */
    int effMine() {
        if (mineSel >= 0 && mineSel < mineData.size() && Cfg.matchMine(sp, mineData.get(mineSel))) return mineSel;
        mineSel = -1;
        return -1;
    }

    void selectProfile(int sel, boolean animate) {
        int ms = effMine();
        for (int i = 0; i < pv.length; i++) if (pv[i] != null) pv[i].style(ms < 0 && i == sel, animate && profSel != -2);
        profSel = sel;
        syncMine(animate);
    }

    /** Pinta de morado el perfil propio elegido. Si ninguno esta elegido, marca el que coincida solo cuando no hay perfil base. */
    void syncMine(boolean animate) {
        int ms = effMine();
        boolean any = false;
        for (int i = 0; i < mv.size() && i < mineData.size(); i++) {
            boolean on = ms >= 0 ? i == ms : (profSel < 0 && Cfg.matchMine(sp, mineData.get(i)));
            any |= on;
            mv.get(i).style(on, animate && profSel != -2);
        }
        if (tvProfTag != null) tvProfTag.setVisibility(profSel < 0 && !any ? View.VISIBLE : View.GONE);
    }

    void fillMine() {
        if (mineBox == null) return;
        mineBox.removeAllViews();
        mv.clear();
        mineData = Cfg.mine(sp);
        if (mineData.isEmpty()) {
            mineBox.addView(t("Aún no tienes perfiles propios. Ajusta resolución, fps y bitrate en Ajustes y toca «Guardar actual».", 13, Theme.TXT2, 0));
            return;
        }
        for (int i = 0; i < mineData.size(); i++) {
            final int k = i;
            final Cfg.Mine m = mineData.get(i);
            ProfView pw = new ProfView(m.v, m.name, "Calidad " + Cfg.BUF[m.v[2]].toLowerCase(), IconView.STACK, new View.OnClickListener() {
                public void onClick(View v) {
                    if (RecorderService.recording || RecorderService.starting) { toast("Detén la grabación para cambiar el perfil"); return; }
                    Cfg.applyMine(sp, m);
                    mineSel = k;
                    selectProfile(Cfg.matchPreset(sp), true);
                    updInfo();
                }
            });
            FrameLayout del = circle(IconView.TRASH, 36, 18, 0, Theme.TXT2);
            LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(dp(36), dp(36));
            dp2.leftMargin = dp(4);
            del.setLayoutParams(dp2);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    dlg("¿Borrar perfil?", m.name, null, "Borrar", true, new Runnable() {
                        public void run() {
                            if (mineSel == k) mineSel = -1; else if (mineSel > k) mineSel--;
                            Cfg.deleteMine(sp, k);
                            fillMine();
                            selectProfile(Cfg.matchPreset(sp), false);
                        }
                    });
                }
            });
            press(del);
            pw.row.addView(del);
            mv.add(pw);
            mineBox.addView(pw.row, lp(MATCH, WRAP, i == 0 ? 0 : 10));
        }
        syncMine(false);
    }

    void saveMineDialog() {
        if (Cfg.mine(sp).size() >= Cfg.MINE_MAX) { toast("Máximo " + Cfg.MINE_MAX + " perfiles: borra uno para guardar otro"); return; }
        final EditText et = new EditText(this);
        et.setText("Mi perfil " + (Cfg.mine(sp).size() + 1));
        et.setSingleLine(true);
        et.setTypeface(Fonts.reg);
        et.setTextColor(Theme.TXT);
        et.setTextSize(16);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setPadding(dp(16), dp(12), dp(16), dp(12));
        et.setBackground(shape(Theme.SURF, 14));
        et.setSelectAllOnFocus(true);
        String nums = Cfg.RES[Cfg.get(sp, Cfg.RES_I)] + " · " + Cfg.FPS_V[Cfg.get(sp, Cfg.FPS_I)] + " fps · "
                + Cfg.mbpsText(Cfg.currentVals(sp));
        dlg("Guardar mi perfil", nums, et, "Guardar", false, new Runnable() {
            public void run() {
                int r = Cfg.addMine(sp, et.getText().toString());
                if (r == 0) { toast("Escribe un nombre"); return; }
                if (r < 0) { toast("Máximo " + Cfg.MINE_MAX + " perfiles: borra uno para guardar otro"); return; }
                toast("Perfil guardado");
                String nm = et.getText().toString().trim();
                mineSel = -1;
                ArrayList<Cfg.Mine> nl = Cfg.mine(sp);
                for (int i = 0; i < nl.size(); i++) if (nl.get(i).name.equalsIgnoreCase(nm)) mineSel = i;
                fillMine();
                selectProfile(Cfg.matchPreset(sp), false);
            }
        });
    }

    /** Refresca los textos que dependen de los ajustes (sin reconstruir la pagina). */
    void updInfo() {
        if (page != 0) return;
        if (tvSub != null && !RecorderService.recording && !RecorderService.starting) tvSub.setText(Cfg.summary(this, sp));
        if (tvStore != null) tvStore.setText(storeText());
        if (ringRec != null) { long[] st = storage(); ringRec.setSpace(st[0], st[1], true); }
        if (profSel != -2) {
            int m = Cfg.matchPreset(sp);
            selectProfile(m, true);
        }
    }

    View chip(String label, boolean sel, View.OnClickListener l) {
        LinearLayout ch = hbox();
        ch.setPadding(dp(sel ? 10 : 16), 0, dp(16), 0);
        ch.setBackground(sel ? rip(Theme.SEC_C, 20) : rip(outline(Theme.OUTLINE, 20), 20, Theme.RIPPLE));
        if (sel) {
            IconView ck = new IconView(this, IconView.CHECK, Theme.ON_SEC_C);
            ch.addView(ck, new LinearLayout.LayoutParams(dp(18), dp(18)));
        }
        TextView tx = t(label, 14, sel ? Theme.ON_SEC_C : Theme.TXT2, 1);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(WRAP, WRAP);
        if (sel) tp.leftMargin = dp(6);
        ch.addView(tx, tp);
        ch.setMinimumHeight(dp(40));
        ch.setOnClickListener(l);
        press(ch);
        ch.setLayoutParams(new LinearLayout.LayoutParams(WRAP, dp(40)));
        return ch;
    }

    // ---------- estado en vivo ----------

    void refresh() {
        boolean rec = RecorderService.recording, st = RecorderService.starting;
        if (wasRec && !rec) {
            wasRec = false;
            if (page == 0 || page == 1) { showPage(page, false); return; }
        }
        wasRec = rec;
        if (page != 0 || tvTimer == null) return;
        boolean paused = RecorderService.paused;
        boolean counting = st && !rec && RecorderService.left > 0;
        boolean busy = rec || st;
        boolean live = rec && !paused;
        String ts = counting ? String.valueOf(RecorderService.left) : Media.time(RecorderService.secs);
        if (live && !ts.equals(tvTimer.getText().toString())) {
            tvTimer.setScaleX(1.07f);
            tvTimer.setScaleY(1.07f);
            tvTimer.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(260).setInterpolator(Theme.OUT).start();
        }
        if (!ts.equals(lastTs)) { lastTs = ts; tvTimer.setText(ts); }
        // estado, colores y textos fijos: solo se repintan cuando cambia el estado (no cada segundo)
        String key = (rec ? (paused ? "p" : "r") : (st ? (counting ? "c" : "s") : "l"));
        if (!key.equals(lastKey)) {
            boolean firstKey = lastKey == null;
            lastKey = key;
            if (!firstKey) bump(statusChip);
            tvTimer.setTextColor(live ? Theme.REC_SOFT : Theme.TXT);
            tvStatus.setText(rec ? (paused ? "EN PAUSA" : "GRABANDO") : (st ? (counting ? "CUENTA ATRÁS" : "PREPARANDO") : "LISTO"));
            statusChip.setBackground(shape(live ? Theme.REC_C : Theme.SEC_C, 14));
            tvStatus.setTextColor(live ? Theme.ON_REC_C : Theme.ON_SEC_C);
            recDot.setBackground(shape(live ? Theme.REC : Theme.PRI, 4));
            tvHint.setText(!busy ? "Toca el botón para empezar" : (counting ? "Toca para cancelar" : (paused ? "En pausa · toca para detener" : "Toca para detener")));
        }
        if (live && !pulsing) {
            AlphaAnimation a = new AlphaAnimation(1f, 0.25f);
            a.setDuration(700);
            a.setRepeatMode(Animation.REVERSE);
            a.setRepeatCount(Animation.INFINITE);
            recDot.startAnimation(a);
            pulsing = true;
        } else if (!live && pulsing) {
            recDot.clearAnimation();
            pulsing = false;
        }
        String sub = rec ? RecorderService.info + (RecorderService.live.length() > 0 ? "\n" + RecorderService.live : "") : Cfg.summary(this, sp);
        if (!sub.equals(lastSub)) { lastSub = sub; tvSub.setText(sub); }

        // boton grande
        int mode = busy ? (paused ? 2 : 1) : 0;
        if (mode != lastMode) {
            recBtn.setMode(mode, lastMode != -1);
            if (lastMode != -1) pop(recBtn);
            lastMode = mode;
        }
        // el fondo de la tarjeta se tiñe de rojo mientras graba
        int hl = live ? 1 : 0;
        if (hl != lastHero) {
            int target = live ? Theme.mix(Theme.SURF2, Theme.REC_C, 0.45f) : Theme.SURF2;
            int from = live ? Theme.SURF2 : Theme.mix(Theme.SURF2, Theme.REC_C, 0.45f);
            if (lastHero == -1) heroBg.setColor(target); else animColor(heroBg, from, target);
            lastHero = hl;
        }
        // boton de pausa
        int pv = rec ? 1 : 0;
        if (pv != lastPause) {
            boolean first = lastPause == -1;
            lastPause = pv;
            if (pv == 1) {
                btnPause.setVisibility(View.VISIBLE);
                if (!first) {
                    btnPause.setAlpha(0f);
                    btnPause.setScaleX(0.5f);
                    btnPause.setScaleY(0.5f);
                    btnPause.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(410).setInterpolator(Theme.OUT).start();
                }
            } else if (first) {
                btnPause.setVisibility(View.INVISIBLE);
            } else {
                btnPause.animate().alpha(0f).scaleX(0.5f).scaleY(0.5f).setStartDelay(0).setDuration(180).setInterpolator(Theme.IN)
                        .withEndAction(new Runnable() { public void run() { if (lastPause == 0) btnPause.setVisibility(View.INVISIBLE); } }).start();
            }
        }
        btnPauseIcon.setType(paused ? IconView.PLAY : IconView.PAUSE);
    }

    // ---------- grabar ----------

    Intent svc(String action) {
        Intent i = new Intent(this, RecorderService.class);
        i.setAction(action);
        return i;
    }

    void onRecClick() {
        if (RecorderService.recording || RecorderService.starting) {
            startService(svc(RecorderService.A_STOP));
            return;
        }
        // sin TODOS los permisos no se puede grabar
        if (missingPerms() > 0) { permGate(); return; }
        // una sola vez: pedir que Android no cierre la app en segundo plano (si no, la grabación se pierde)
        if (Build.VERSION.SDK_INT >= 23 && !sp.getBoolean("batt_asked", false) && !ignoringBatt()) { askBattery(); return; }
        askProjection();
    }

    /** Aviso cuando faltan permisos: no deja grabar hasta concederlos todos. */
    void permGate() {
        int n = missingPerms();
        dlg("Faltan permisos", "Para grabar necesitas conceder todos los permisos (" + n + (n == 1 ? " pendiente" : " pendientes")
                + "). Sin ellos RecLite no puede grabar.", null, "Conceder", false, new Runnable() {
            public void run() { startPermFlow(true); }
        });
    }

    void askProjection() {
        MediaProjectionManager pm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(pm.createScreenCaptureIntent(), 1);
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (req == 90) {
            // volvió del visor de capturas: si se editó o se borró algo, la cuadrícula se refresca
            if (res == RESULT_OK) { Shots.CACHE.evictAll(); if (page == 1) showPage(1, false); }
            return;
        }
        if (req == 91 || req == 92) {
            if (res == RESULT_OK && d != null) {
                if (Folder.picked(this, d, req == 92)) {
                    int n = req == 92 ? Folder.images(this).size() : Folder.videos(this).size();
                    toast(n == 0 ? "No se encontraron archivos en esa carpeta" : "Archivos encontrados: " + n);
                } else toast("No se pudo abrir la carpeta");
                if (page == 1) showPage(1, false);
            }
            return;
        }
        if (req == 77) {
            if (res == RESULT_OK && d != null) {
                ClipData cd = d.getClipData();
                if (cd != null) { for (int i = 0; i < cd.getItemCount(); i++) addPicked(cd.getItemAt(i).getUri()); }
                else addPicked(d.getData());
                refreshAttach();
            }
            return;
        }
        if (req == 78) {
            // respuesta del aviso del sistema "segundo plano": refresca la tarjeta y, si venía de tocar Grabar, sigue sola
            final boolean again = battThenRec;
            battThenRec = false;
            final boolean on = ignoringBatt();
            toast(on ? "Listo: RecLite se ejecutará en segundo plano" : "No se activó el segundo plano");
            if (page == 2 && tutRoot == null) showPage(page, false);
            if (again && rootF != null) rootF.post(new Runnable() { public void run() { if (!isFinishing()) onRecClick(); } });
            return;
        }
        if (req == 1 && res == RESULT_OK && d != null) {
            if (missingPerms() > 0) { permGate(); return; }
            Intent i = new Intent(this, RecorderService.class);
            i.putExtra("code", res);
            i.putExtra("data", d);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            moveTaskToBack(true);
        }
    }

    // ---------- pagina BIBLIOTECA ----------

    View buildLibrary() { return libTab == 1 ? buildShots() : buildVideos(); }

    /** Selector Videos | Capturas de la parte de arriba de la biblioteca. */
    void libTabs(LinearLayout c) {
        LinearLayout r = hbox();
        r.setBackground(shape(Theme.SURF2, 24));
        r.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int k = 0; k < 2; k++) {
            final int kk = k;
            TextView tv = t(k == 0 ? "Videos" : "Capturas", 14, libTab == k ? Theme.ON_PRI : Theme.TXT2, 1);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(8), dp(10), dp(8), dp(10));
            if (libTab == k) tv.setBackground(shape(Theme.PRI, 20));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (libTab != kk) { libTab = kk; shotLimit = 30; selMode = false; sel.clear(); showPage(1, false); } }
            });
            press(tv);
            r.addView(tv, new LinearLayout.LayoutParams(0, WRAP, 1));
        }
        c.addView(r, lp(MATCH, WRAP, 12));
    }

    /** Botón (mismo estilo que «Seleccionar varios») para elegir la carpeta con grabaciones o capturas anteriores. */
    void findBtn(LinearLayout c, final boolean images) {
        if (!Folder.canPick(this, images)) return;
        TextView a = t(images ? "Buscar mis capturas" : "Buscar mis grabaciones", 14, Theme.TXT2, 1);
        a.setGravity(Gravity.CENTER);
        a.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        a.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { leftForLink = true; Folder.pick(MainActivity.this, images ? 92 : 91, images); }
                catch (Throwable e) { leftForLink = false; toast("No se pudo abrir la carpeta"); }
            }
        });
        press(a);
        c.addView(a, lp(MATCH, dp(44), 12));
    }

    TextView tvShotCnt;                // contador de la tarjeta de capturas (cambia al seleccionar)

    String shotsTxt(int n) { return n + (n == 1 ? " captura" : " capturas"); }

    /** Pestaña Capturas: tarjeta limpia arriba (sin cifras técnicas), acciones en cuadrados y cuadrícula de tarjetas en 2 columnas (miniatura + botones en la misma tarjeta). */
    View buildShots() {
        LinearLayout c = column();
        libTabs(c);
        final File[] ss = Shots.list(this);
        // lo seleccionado que ya no existe (borrado fuera de la app) se descarta
        if (selMode) {
            HashSet<String> alive = new HashSet<String>();
            for (int i = 0; i < ss.length; i++) alive.add(ss[i].getAbsolutePath());
            sel.retainAll(alive);
        }
        if (ss.length == 0) {
            selMode = false;
            LinearLayout em = column();
            em.setGravity(Gravity.CENTER);
            em.setPadding(dp(24), dp(40), dp(24), dp(24));
            FrameLayout ic = circle(IconView.CAMERA, 130, 60, Theme.SURF2, Theme.PRI);
            em.addView(ic);
            if (anim) popRot(ic, -14f);
            TextView a = t("Aún no hay capturas", 20, Theme.TXT, 1);
            a.setGravity(Gravity.CENTER);
            em.addView(a, lp(MATCH, WRAP, 18));
            TextView b = t("Toca la bola flotante y elige la cámara para tomar una", 14, Theme.TXT2, 0);
            b.setGravity(Gravity.CENTER);
            em.addView(b, lp(MATCH, WRAP, 6));
            c.addView(em, lp(MATCH, WRAP, 0));
            findBtn(c, true);
            return scroll(c);
        }

        // ----- tarjeta superior
        LinearLayout hero = vbox(18);
        hero.setBackground(cardBg(Theme.SURF2, 28));
        LinearLayout top = hbox();
        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.PRI_C, 14));
        tag.addView(icon(IconView.CAMERA, 14, Theme.ON_PRI_C));
        TextView tg = t(selMode ? "SELECCIONANDO" : "CAPTURAS", 12, Theme.ON_PRI_C, 1);
        tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(7);
        tag.addView(tg, tgp);
        top.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));
        View sp0 = new View(this);
        top.addView(sp0, new LinearLayout.LayoutParams(0, 1, 1));
        if (selMode) {
            TextView no = t("Cancelar", 13, Theme.TXT2, 1);
            no.setGravity(Gravity.CENTER);
            no.setPadding(dp(14), dp(7), dp(14), dp(7));
            no.setBackground(rip(outline(Theme.OUTLINE, 18), 18, Theme.RIPPLE));
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { selMode = false; sel.clear(); showPage(1, false); }
            });
            press(no);
            top.addView(no, new LinearLayout.LayoutParams(WRAP, WRAP));
        }
        hero.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));
        tvShotCnt = t(selMode ? (sel.size() == 1 ? "1 elegida" : sel.size() + " elegidas") : shotsTxt(ss.length), 34, Theme.TXT, 2);
        hero.addView(tvShotCnt, lp(WRAP, WRAP, 12));

        // ----- cuadrados de acciones
        LinearLayout tiles = hbox();
        if (!selMode) {
            tiles.addView(shotTile(IconView.IMAGE, "Copiar todo", Theme.PRI, Theme.ON_PRI, new View.OnClickListener() {
                public void onClick(View v) { saveShots(ss); }
            }), tileLp(false, 1.25f));
            tiles.addView(shotTile(IconView.CHECK, "Seleccionar", Theme.SURF3, Theme.TXT, new View.OnClickListener() {
                public void onClick(View v) { selMode = true; sel.clear(); showPage(1, false); }
            }), tileLp(true, 1f));
        } else {
            tiles.addView(shotTile(IconView.STACK, sel.size() == ss.length ? "Ninguna" : "Todo", Theme.SURF3, Theme.TXT, new View.OnClickListener() {
                public void onClick(View v) {
                    boolean all = sel.size() == ss.length;
                    sel.clear();
                    if (!all) for (int i = 0; i < ss.length; i++) sel.add(ss[i].getAbsolutePath());
                    showPage(1, false);
                }
            }), tileLp(false, 1f));
            tiles.addView(shotTile(IconView.IMAGE, "Guardar", Theme.PRI, Theme.ON_PRI, new View.OnClickListener() {
                public void onClick(View v) { File[] p = picked(ss); if (p.length == 0) { toast("Toca las capturas que quieras"); return; } saveShots(p); }
            }), tileLp(true, 1f));
            tiles.addView(shotTile(IconView.SHARE, "Compartir", Theme.SEC_C, Theme.ON_SEC_C, new View.OnClickListener() {
                public void onClick(View v) { File[] p = picked(ss); if (p.length == 0) { toast("Toca las capturas que quieras"); return; } shareShots(p); }
            }), tileLp(true, 1f));
            tiles.addView(shotTile(IconView.TRASH, "Borrar", Theme.REC_C, Theme.ON_REC_C, new View.OnClickListener() {
                public void onClick(View v) { File[] p = picked(ss); if (p.length == 0) { toast("Toca las capturas que quieras"); return; } delShots(p); }
            }), tileLp(true, 1f));
        }
        hero.addView(tiles, lp(MATCH, dp(76), 16));
        c.addView(hero, lp(MATCH, WRAP, 4));

        // ----- lista de tarjetas (igual que la de videos)
        Media.galResetImg();      // se vuelve a leer qué capturas están en la galería (una consulta para todas las tarjetas)
        shotGal.clear();
        int n = Math.min(ss.length, shotLimit);
        for (int i = 0; i < n; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(shotCell(ss[i]), new LinearLayout.LayoutParams(0, WRAP, 1));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, WRAP, 1);
            rp.leftMargin = dp(10);
            row.addView(i + 1 < n ? shotCell(ss[i + 1]) : new View(this), rp);
            c.addView(row, lp(MATCH, WRAP, i == 0 ? 14 : 10));
        }
        if (ss.length > n) {
            TextView more = t("Mostrar más (" + (ss.length - n) + ")", 14, Theme.ON_SEC_C, 1);
            more.setGravity(Gravity.CENTER);
            more.setBackground(rip(Theme.SEC_C, 22));
            more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { shotLimit += 20; showPage(1, false); } });
            press(more);
            c.addView(more, lp(MATCH, dp(48), 14));
        }
        TextView hint = t(selMode ? "Toca las capturas para elegirlas" : "Toca para abrir · Mantén pulsado para seleccionar", 12, Theme.TXT2, 0);
        hint.setGravity(Gravity.CENTER);
        c.addView(hint, lp(MATCH, WRAP, 14));
        stagger(c);
        return scroll(c);
    }

    LinearLayout.LayoutParams tileLp(boolean margin, float w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, MATCH, w);
        if (margin) p.leftMargin = dp(8);
        return p;
    }

    /** Cuadrado con icono arriba y texto abajo. */
    View shotTile(int ic, String label, int fill, int fg, View.OnClickListener l) {
        LinearLayout b = column();
        b.setGravity(Gravity.CENTER);
        b.setBackground(rip(fill, 22));
        b.addView(icon(ic, 22, fg));
        TextView tx = t(label, 12, fg, 1);
        tx.setGravity(Gravity.CENTER);
        tx.setSingleLine(true);
        b.addView(tx, lp(WRAP, WRAP, 5));
        b.setOnClickListener(l);
        press(b);
        return b;
    }

    File[] picked(File[] all) {
        ArrayList<File> r = new ArrayList<File>();
        for (int i = 0; i < all.length; i++) if (sel.contains(all[i].getAbsolutePath())) r.add(all[i]);
        return r.toArray(new File[r.size()]);
    }

    /**
     * Tarjeta de una captura: miniatura arriba (toca para abrir el visor con el editor) y debajo, en la misma tarjeta,
     * peso · fecha y los botones Guardar, Compartir y Borrar. Sin ojo: la propia imagen abre la captura.
     * Ligera: sin sombras, sin capas extra, una sola miniatura pequeña por tarjeta (caché acotada por bytes).
     */
    View shotCell(final File f) {
        final boolean pick = selMode && page == 1;
        final boolean on0 = pick && sel.contains(f.getAbsolutePath());
        final LinearLayout card = column();
        final GradientDrawable cardGd = cardBg(on0 ? Theme.PRI_C : Theme.SURF2, 20);
        card.setBackground(cardGd);
        if (Build.VERSION.SDK_INT >= 21) {
            card.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(20)); }
            });
            card.setClipToOutline(true);          // la miniatura toma las esquinas redondas de la tarjeta
        }

        // alto de la miniatura = ancho x proporción fija (se calcula al medir, sin conocer el ancho antes)
        final FrameLayout th = new FrameLayout(this) {
            @Override protected void onMeasure(int w, int h) {
                int ww = MeasureSpec.getSize(w);
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(Math.round(ww * Shots.TALL), MeasureSpec.EXACTLY));
            }
        };
        th.setBackgroundColor(Theme.SURF3);
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        final IconView ph = new IconView(this, IconView.IMAGE, Theme.TXT2);      // se ve si la miniatura no carga
        ph.setAlpha(0.45f);
        th.addView(ph, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        th.addView(iv, new FrameLayout.LayoutParams(MATCH, MATCH));
        card.addView(th, new LinearLayout.LayoutParams(MATCH, WRAP));

        // degradado suave abajo de la miniatura con peso · fecha (sin pie de texto: la tarjeta queda más baja)
        TextView info = t(Media.bytes(f.length()) + " · " + Media.when(f.lastModified()), 11, 0xE6FFFFFF, 0);
        info.setSingleLine(true);
        info.setEllipsize(TextUtils.TruncateAt.END);
        info.setPadding(dp(10), dp(26), dp(10), dp(8));
        info.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xB3000000}));
        th.addView(info, new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM));

        // «En la galería»: chip de cristal oscuro con un visto en círculo del color principal (solo si la captura ya tiene copia)
        final LinearLayout m3 = hbox();
        m3.setPadding(dp(4), dp(4), dp(10), dp(4));
        m3.setBackground(shape(0x99000000, 14));
        m3.addView(circle(IconView.CHECK, 16, 10, Theme.PRI, Theme.ON_PRI));
        TextView mt = t("En la galería", 11, 0xFFFFFFFF, 1);
        mt.setSingleLine(true);
        LinearLayout.LayoutParams mtp = new LinearLayout.LayoutParams(WRAP, WRAP);
        mtp.leftMargin = dp(5);
        m3.addView(mt, mtp);
        m3.setVisibility(View.GONE);
        FrameLayout.LayoutParams ml = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.START);
        ml.setMargins(dp(8), dp(8), 0, 0);
        th.addView(m3, ml);
        shotGal.put(f.getAbsolutePath(), m3);
        Media.inGalleryImg(this, f, new Media.GalCb() {
            public void done(boolean in) { if (in) m3.setVisibility(View.VISIBLE); }
        });

        // pie: solo los botones (más compactos)
        LinearLayout foot = column();
        foot.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        final boolean[] sync = {true};
        Shots.thumb(f, new Shots.Cb() {
            public void done(Bitmap b) {
                if (b == null) return;
                iv.setImageBitmap(b);
                ph.setVisibility(View.GONE);
                if (!sync[0] && !Cfg.lowEnd(MainActivity.this)) { iv.setAlpha(0f); iv.animate().alpha(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start(); }
            }
        });
        sync[0] = false;

        if (pick) {
            // marca de seleccionado: aparece con rebote sobre la miniatura
            final FrameLayout badge = circle(IconView.CHECK, 26, 16, Theme.PRI, Theme.ON_PRI);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP | Gravity.END);
            bl.setMargins(0, dp(8), dp(8), 0);
            badge.setAlpha(on0 ? 1f : 0f);
            badge.setScaleX(on0 ? 1f : 0.3f);
            badge.setScaleY(on0 ? 1f : 0.3f);
            th.addView(badge, bl);
            View.OnClickListener tg = new View.OnClickListener() {
                public void onClick(View v) {
                    String k = f.getAbsolutePath();
                    boolean now;
                    if (sel.contains(k)) { sel.remove(k); now = false; } else { sel.add(k); now = true; }
                    animColor(cardGd, now ? Theme.SURF2 : Theme.PRI_C, now ? Theme.PRI_C : Theme.SURF2);
                    badge.animate().cancel();
                    if (now) badge.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(370).setInterpolator(Theme.OUT).start();
                    else badge.animate().alpha(0f).scaleX(0.3f).scaleY(0.3f).setStartDelay(0).setDuration(140).start();
                    if (tvShotCnt != null) tvShotCnt.setText(sel.size() + (sel.size() == 1 ? " elegida" : " elegidas"));
                }
            };
            card.setOnClickListener(tg);
            th.setOnClickListener(tg);
            return card;
        }

        th.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openShot(f, th); } });
        th.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                selMode = true;
                sel.clear();
                sel.add(f.getAbsolutePath());
                showPage(1, false);
                return true;
            }
        });
        press(th);

        LinearLayout acts = hbox();
        acts.addView(cellBtn(IconView.IMAGE, Theme.TXT, new View.OnClickListener() { public void onClick(View v) { saveShots(new File[]{f}); } }, false));
        acts.addView(cellBtn(IconView.SHARE, Theme.TXT, new View.OnClickListener() { public void onClick(View v) { shareShots(new File[]{f}); } }, true));
        acts.addView(cellBtn(IconView.TRASH, Theme.REC_SOFT, new View.OnClickListener() { public void onClick(View v) { delShots(new File[]{f}); } }, true));
        foot.addView(acts, new LinearLayout.LayoutParams(MATCH, WRAP));
        return card;
    }

    /** Botón pequeño del pie de una tarjeta de captura. */
    View cellBtn(int ic, int color, View.OnClickListener l, boolean margin) {
        FrameLayout b = new FrameLayout(this);
        b.setBackground(rip(Theme.SURF3, 18));
        b.addView(new IconView(this, ic, color), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        b.setOnClickListener(l);
        press(b);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(36), 1);
        if (margin) p.leftMargin = dp(6);
        b.setLayoutParams(p);
        return b;
    }

    /** Abre la captura a pantalla completa (con Editar, Galería, Compartir y Borrar). La ventana crece desde la propia miniatura. */
    void openShot(File f, View from) {
        try {
            Intent i = new Intent(this, ShotViewer.class);
            i.putExtra(ShotViewer.PATH, f.getAbsolutePath());
            leftForLink = true;
            android.os.Bundle opt = null;
            if (from != null && Build.VERSION.SDK_INT >= 16 && from.getWidth() > 0) {
                try { opt = android.app.ActivityOptions.makeScaleUpAnimation(from, 0, 0, from.getWidth(), from.getHeight()).toBundle(); } catch (Throwable e) {}
            }
            if (opt != null) startActivityForResult(i, 90, opt);
            else { startActivityForResult(i, 90); overridePendingTransition(android.R.anim.fade_in, 0); }
        } catch (Throwable e) { leftForLink = false; toast("No se pudo abrir la captura"); }
    }

    /** Copia las capturas a la galería (Pictures/GrabaPantalla) sin duplicar las que ya están. */
    void saveShots(final File[] fs) {
        if (fs.length == 0) return;
        if (!ensureStorage()) return;
        toast(fs.length == 1 ? "Guardando…" : "Guardando " + fs.length + " capturas…");
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                int add = 0, had = 0, bad = 0;
                final ArrayList<File> okF = new ArrayList<File>();
                for (int i = 0; i < fs.length; i++) {
                    int r = Shots.toGalleryOnce(app, fs[i]);
                    if (r == 1) add++; else if (r == 0) had++; else bad++;
                    if (r >= 0) { okF.add(fs[i]); Media.galAddImg(fs[i].getName()); }
                }
                final String msg = bad > 0 && add == 0 ? "No se pudo guardar en la galería"
                        : add == 0 ? (had == 1 ? "Ya estaba en la galería" : "Todas ya estaban en la galería")
                        : (add == 1 ? "1 captura guardada en la galería" : add + " capturas guardadas en la galería") + (had > 0 ? " · " + had + " ya estaban" : "");
                runOnUiThread(new Runnable() {
                    public void run() {
                        toast(msg);
                        for (int i = 0; i < okF.size(); i++) {
                            View g = shotGal.get(okF.get(i).getAbsolutePath());
                            if (g != null) g.setVisibility(View.VISIBLE);
                        }
                        if (selMode && !isFinishing()) { selMode = false; sel.clear(); if (page == 1) showPage(1, false); }
                    }
                });
            }
        }).start();
    }

    void shareShots(File[] fs) {
        try {
            ArrayList<Uri> us = new ArrayList<Uri>();
            ClipData cd = null;
            for (int i = 0; i < fs.length; i++) {
                Uri u = Shots.uri(fs[i]);
                us.add(u);
                if (cd == null) cd = ClipData.newRawUri("capturas", u); else cd.addItem(new ClipData.Item(u));
            }
            Intent it = new Intent(us.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE);
            it.setType("image/*");
            if (us.size() == 1) it.putExtra(Intent.EXTRA_STREAM, us.get(0)); else it.putParcelableArrayListExtra(Intent.EXTRA_STREAM, us);
            it.setClipData(cd);
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            leftForLink = true;
            startActivity(Intent.createChooser(it, L.tr("Compartir capturas")));
        } catch (Throwable e) { leftForLink = false; toast("No se pudo compartir"); }
    }

    void delShots(final File[] fs) {
        final int n = fs.length;
        dlg(n == 1 ? "¿Borrar captura?" : "¿Borrar " + n + " capturas?", "No se pueden recuperar desde la app.",
                noteBox(anyExternal(fs) ? "Lo que está en tu carpeta del teléfono se borrará del almacenamiento."
                        : "Se borra solo desde RecLite. Si la tienes en la galería, esa copia NO se borra.", true), "Borrar", true, new Runnable() {
            public void run() {
                for (int i = 0; i < fs.length; i++) if (fs[i].delete()) Folder.hide(fs[i]);
                Shots.CACHE.evictAll();
                sel.clear();
                selMode = false;
                toast(n == 1 ? "Captura borrada" : "Capturas borradas");
                if (page == 1) showPage(1, false);
            }
        });
    }

    View buildVideos() {
        LinearLayout c = column();
        libTabs(c);
        final File[] fs = Media.list(this);
        long total = 0;
        for (int i = 0; i < fs.length; i++) total += fs[i].length();
        long free = 0;
        try { free = new StatFs(Cfg.dir(this).getPath()).getAvailableBytes(); } catch (Exception e) {}

        LinearLayout hero = vbox(18);
        hero.setBackground(cardBg(Theme.SURF2, 28));
        LinearLayout hr = hbox();
        LinearLayout hl = column();
        final TextView cnt = t(fs.length + (fs.length == 1 ? " video" : " videos"), 34, Theme.TXT, 2);
        hl.addView(cnt, lp(WRAP, WRAP, 0));
        if (anim && fs.length > 1 && !Cfg.lowEnd(this)) {
            final int total0 = fs.length;
            cnt.setText("0 videos");
            ValueAnimator ca = ValueAnimator.ofInt(0, total0);
            ca.setStartDelay(180);
            ca.setDuration(Math.min(900, 380 + total0 * 12));
            ca.setInterpolator(Theme.OUT);
            ca.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator va) {
                    int n = (Integer) va.getAnimatedValue();
                    cnt.setText(n + (n == 1 ? " video" : " videos"));
                }
            });
            ca.start();
        }
        hl.addView(t(Media.bytes(total) + " usados · " + Media.bytes(free) + " libres", 14, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        hr.addView(hl, new LinearLayout.LayoutParams(0, WRAP, 1));
        StorageRing rl = ring(78);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(78), dp(78));
        rlp.leftMargin = dp(12);
        hr.addView(rl, rlp);
        hero.addView(hr, lp(MATCH, WRAP, 0));
        if (fs.length > 0) {
            LinearLayout b = hbox();
            b.setGravity(Gravity.CENTER);
            b.setBackground(rip(Theme.PRI, 26));
            b.addView(icon(IconView.IMAGE, 20, Theme.ON_PRI));
            TextView bt = t("Copiar todo a la galería", 15, Theme.ON_PRI, 1);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(WRAP, WRAP);
            bp.leftMargin = dp(8);
            b.addView(bt, bp);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { exportAll(fs); } });
            press(b);
            hero.addView(b, lp(MATCH, dp(52), 18));
            hero.addView(selRow(fs), lp(MATCH, dp(44), 10));
        }
        c.addView(hero, lp(MATCH, WRAP, 4));

        if (fs.length == 0) {
            LinearLayout e = new LinearLayout(this);
            e.setOrientation(LinearLayout.VERTICAL);
            e.setGravity(Gravity.CENTER_HORIZONTAL);
            e.setPadding(0, dp(40), 0, 0);
            FrameLayout emptyIc = circle(IconView.VIDEO, 84, 38, Theme.SURF2, Theme.PRI);
            e.addView(emptyIc);
            if (anim) popRot(emptyIc, -14f);
            e.addView(t("Aún no hay grabaciones", 18, Theme.TXT, 1), lp(WRAP, WRAP, 16));
            e.addView(t("Ve a Grabar y toca el botón para empezar", 14, Theme.TXT2, 0), lp(WRAP, WRAP, 4));
            c.addView(e, lp(MATCH, WRAP, 0));
            findBtn(c, false);
        } else {
            // solo se arman unas cuantas tarjetas (cada una decodifica una miniatura): menos memoria y menos CPU
            Media.galReset();      // se vuelve a leer qué videos están en la galería (una consulta para todas las tarjetas)
            for (int i = 0; i < fs.length && i < libLimit; i++) c.addView(recCard(fs[i]), lp(MATCH, WRAP, 12));
            if (fs.length > libLimit) {
                TextView more = t("Mostrar más (" + (fs.length - libLimit) + ")", 14, Theme.ON_SEC_C, 1);
                more.setGravity(Gravity.CENTER);
                more.setBackground(rip(Theme.SEC_C, 22));
                more.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { libLimit += 20; showPage(1, false); }
                });
                press(more);
                c.addView(more, lp(MATCH, dp(48), 12));
            }
            findBtn(c, false);
        }
        stagger(c);
        return scroll(c);
    }

    void exportAll(File[] all) {
        ArrayList<File> own = new ArrayList<File>();
        for (int i = 0; i < all.length; i++) if (!Folder.external(all[i])) own.add(all[i]);
        if (own.isEmpty()) { toast("Ya están guardados en tu teléfono"); return; }
        final File[] fs = own.toArray(new File[0]);
        if (!ensureStorage()) return;
        long need = 0;
        for (int i = 0; i < fs.length; i++) need += fs[i].length();
        long free = storage()[0];
        if (free < need + 64L * 1048576L) {
            toast("No hay espacio para duplicar todo: faltan " + Media.bytes(need + 64L * 1048576L - free));
            return;
        }
        dlg("¿Duplicar " + fs.length + (fs.length == 1 ? " video?" : " videos?"),
                "Se va a hacer una copia de cada video en tu galería (Movies/GrabaPantalla). Los originales se quedan en RecLite, así que se usará más almacenamiento.",
                noteBox("Se duplicarán " + Media.bytes(need) + " · te quedarán " + Media.bytes(free - need) + " libres", false),
                "Duplicar", false, new Runnable() { public void run() { doExportAll(fs); } });
    }

    void doExportAll(final File[] fs) {
        toast("Copiando " + fs.length + " videos…");
        new Thread(new Runnable() {
            public void run() {
                int ok = 0;
                final boolean[] good = new boolean[fs.length];
                for (int i = 0; i < fs.length; i++) {
                    try { Media.exportSync(MainActivity.this, fs[i]); ok++; good[i] = true; } catch (Exception e) {}
                }
                final int n = ok;
                runOnUiThread(new Runnable() { public void run() {
                    for (int i = 0; i < fs.length; i++) if (good[i]) markGallery(fs[i]);
                    toast("Duplicados " + n + " de " + fs.length + " en Movies/GrabaPantalla");
                } });
            }
        }).start();
    }

    boolean ensureStorage() {
        if (Media.canExport(this)) return true;
        sp.edit().putBoolean("asked_android.permission.WRITE_EXTERNAL_STORAGE", true).apply();
        requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 3);
        toast("Concede el permiso y vuelve a intentarlo");
        return false;
    }

    View recCard(final File f) {
        final LinearLayout card = vbox(12);
        final boolean pick = selMode && page == 1;
        final GradientDrawable cardGd = cardBg(pick && sel.contains(f.getAbsolutePath()) ? Theme.PRI_C : Theme.SURF2, 24);
        card.setBackground(cardGd);
        cardMap.put(f.getAbsolutePath(), card);
        LinearLayout row = hbox();

        FrameLayout th = new FrameLayout(this);
        th.setBackgroundColor(Theme.SURF3);
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        th.addView(iv, new FrameLayout.LayoutParams(MATCH, MATCH));
        th.addView(circle(IconView.PLAY, 34, 18, 0x99000000, 0xFFFFFFFF), new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
        if (Build.VERSION.SDK_INT >= 21) {
            th.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(16)); }
            });
            th.setClipToOutline(true);
        }
        if (!pick) {
            th.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { play(f); } });
            press(th);
        }
        final TextView dur = t("", 11, 0xFFFFFFFF, 1);
        dur.setPadding(dp(6), dp(1), dp(6), dp(2));
        dur.setBackground(shape(0xB0000000, 8));
        dur.setVisibility(View.GONE);
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.END);
        dl.setMargins(0, 0, dp(5), dp(5));
        th.addView(dur, dl);
        row.addView(th, new LinearLayout.LayoutParams(dp(112), dp(88)));

        LinearLayout info = column();
        TextView name = t(f.getName(), 15, Theme.TXT, 1);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        info.addView(name);
        final TextView m1 = t("…", 13, Theme.TXT2, 0);
        info.addView(m1, lp(MATCH, WRAP, 4));
        TextView m2 = t(Media.bytes(f.length()) + " · " + Media.when(f.lastModified()), 13, Theme.TXT2, 0);
        info.addView(m2, lp(MATCH, WRAP, 1));
        // «Guardado en la galería»: solo se ve si el video ya tiene copia en Movies/GrabaPantalla (se consulta aparte, sin frenar la lista)
        final TextView m3 = t("Guardado en la galería", 12, Theme.PRI, 1);
        m3.setVisibility(View.GONE);
        info.addView(m3, lp(MATCH, WRAP, 3));
        card.setTag(m3);
        Media.inGallery(this, f, new Media.GalCb() {
            public void done(boolean in) { if (in) m3.setVisibility(View.VISIBLE); }
        });
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, WRAP, 1);
        ip.leftMargin = dp(14);
        row.addView(info, ip);
        card.addView(row);

        final boolean[] sync = {true};
        Media.load(f, new Media.Cb() {
            public void done(Media.Info i) {
                if (i.deferred) { m1.setText("Vista previa al terminar de grabar"); return; }
                if (i.thumb != null) {
                    iv.setImageBitmap(i.thumb);
                    // la miniatura que llega tarde aparece con un fundido (las que ya estaban en cache, de golpe)
                    if (!sync[0] && !Cfg.lowEnd(MainActivity.this)) { iv.setAlpha(0f); iv.animate().alpha(1f).setStartDelay(0).setDuration(240).start(); }
                }
                String sc = Media.spec(i);
                dur.setText(Media.time(i.dur / 1000));
                dur.setVisibility(View.VISIBLE);
                m1.setText(sc);
            }
        });

        sync[0] = false;
        if (pick) {
            // marca de seleccionado: aparece con rebote sobre la miniatura
            final FrameLayout badge = circle(IconView.CHECK, 26, 16, Theme.PRI, Theme.ON_PRI);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP | Gravity.END);
            bl.setMargins(0, dp(5), dp(5), 0);
            boolean on0 = sel.contains(f.getAbsolutePath());
            badge.setAlpha(on0 ? 1f : 0f);
            badge.setScaleX(on0 ? 1f : 0.3f);
            badge.setScaleY(on0 ? 1f : 0.3f);
            th.addView(badge, bl);
            View.OnClickListener tg = new View.OnClickListener() {
                public void onClick(View v) {
                    String k = f.getAbsolutePath();
                    boolean now;
                    if (sel.contains(k)) { sel.remove(k); now = false; } else { sel.add(k); now = true; }
                    animColor(cardGd, now ? Theme.SURF2 : Theme.PRI_C, now ? Theme.PRI_C : Theme.SURF2);
                    badge.animate().cancel();
                    if (now) badge.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(370).setInterpolator(Theme.OUT).start();
                    else badge.animate().alpha(0f).scaleX(0.3f).scaleY(0.3f).setStartDelay(0).setDuration(140).start();
                    updSelBar();
                }
            };
            card.setOnClickListener(tg);
            th.setOnClickListener(tg);
            return card;
        }
        // tocar la tarjeta o la miniatura reproduce; abajo, cada acción con su nombre
        card.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { play(f); } });
        LinearLayout acts = hbox();
        actLbl(acts, IconView.IMAGE, "Galería", Theme.TXT, new View.OnClickListener() { public void onClick(View v) { export(f); } });
        actLbl(acts, IconView.SHARE, "Compartir", Theme.TXT, new View.OnClickListener() { public void onClick(View v) { share(f); } });
        actLbl(acts, IconView.CUT, "Recortar", Theme.TXT, new View.OnClickListener() { public void onClick(View v) { trim(f); } });
        actLbl(acts, IconView.EDIT, "Renombrar", Theme.TXT, new View.OnClickListener() { public void onClick(View v) { rename(f); } });
        actLbl(acts, IconView.TRASH, "Borrar", Theme.REC_SOFT, new View.OnClickListener() { public void onClick(View v) { confirmDelete(f); } });
        card.addView(acts, lp(MATCH, WRAP, 12));
        return card;
    }

    void actLbl(LinearLayout row, int ic, String label, int color, View.OnClickListener l) {
        LinearLayout b = column();
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, dp(8), 0, dp(6));
        b.setBackground(rip(Theme.SURF3, 16));
        b.addView(icon(ic, 20, color));
        TextView tv = t(label, 10, color, 1);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        b.addView(tv, lp(MATCH, WRAP, 3));
        b.setOnClickListener(l);
        press(b);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1);
        if (row.getChildCount() > 0) p.leftMargin = dp(6);
        row.addView(b, p);
    }

    LinearLayout.LayoutParams actLp(boolean margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
        if (margin) p.leftMargin = dp(8);
        return p;
    }

    View actBtn(int ic, int fill, int color, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(rip(fill, 22));
        f.addView(new IconView(this, ic, color), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        f.setOnClickListener(l);
        press(f);
        return f;
    }

    /** Reproductor integrado a pantalla completa (si falla, abre el reproductor del sistema). */
    void play(final File f) {
        try {
            new VideoPlayer(this, f, new Runnable() { public void run() { playExternal(f); } }).show();
        } catch (Throwable e) {
            playExternal(f);
        }
    }

    // ---------- seleccion multiple ----------

    void updSelBar() {
        if (tvDel != null) { tvDel.setText("Borrar (" + sel.size() + ")"); bump(tvDel); }
    }

    View selRow(final File[] fs) {
        LinearLayout r = hbox();
        r.setGravity(Gravity.CENTER);
        if (!selMode) {
            TextView a = t("Seleccionar varios", 14, Theme.TXT2, 1);
            a.setGravity(Gravity.CENTER);
            a.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
            a.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { selMode = true; sel.clear(); showPage(1, false); }
            });
            press(a);
            r.addView(a, new LinearLayout.LayoutParams(0, MATCH, 1));
            return r;
        }
        TextView all = t("Todo", 14, Theme.TXT2, 1);
        all.setGravity(Gravity.CENTER);
        all.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sel.clear();
                for (int i = 0; i < fs.length; i++) sel.add(fs[i].getAbsolutePath());
                showPage(1, false);
            }
        });
        press(all);
        r.addView(all, new LinearLayout.LayoutParams(0, MATCH, 1));
        tvDel = t("Borrar (" + sel.size() + ")", 14, Theme.ON_REC_C, 1);
        tvDel.setGravity(Gravity.CENTER);
        tvDel.setBackground(rip(Theme.REC_C, 22));
        tvDel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmDeleteMany(); }
        });
        press(tvDel);
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(0, MATCH, 1.4f);
        dp1.leftMargin = dp(8);
        r.addView(tvDel, dp1);
        TextView no = t("Cancelar", 14, Theme.TXT2, 1);
        no.setGravity(Gravity.CENTER);
        no.setBackground(rip(outline(Theme.OUTLINE, 22), 22, Theme.RIPPLE));
        no.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selMode = false; sel.clear(); showPage(1, false); }
        });
        press(no);
        LinearLayout.LayoutParams np1 = new LinearLayout.LayoutParams(0, MATCH, 1);
        np1.leftMargin = dp(8);
        r.addView(no, np1);
        return r;
    }

    boolean anyExternal(File[] fs) {
        for (int i = 0; i < fs.length; i++) if (Folder.external(fs[i])) return true;
        return false;
    }

    boolean anySelExternal() {
        for (String p : sel) if (Folder.external(Folder.file(this, p))) return true;
        return false;
    }

    void confirmDeleteMany() {
        final int n = sel.size();
        if (n == 0) { toast("Toca los videos que quieras borrar"); return; }
        dlg("¿Borrar " + n + (n == 1 ? " grabación?" : " grabaciones?"), "No se pueden recuperar desde la app.",
                noteBox(anySelExternal() ? "Lo que está en tu carpeta del teléfono se borrará del almacenamiento."
                        : "Se borra solo desde RecLite. Si lo guardaste en la galería, esa copia NO se borra de tu almacenamiento.", true), "Borrar", true, new Runnable() {
            public void run() {
                long delay = 0;
                for (String p : sel) {
                    View cv = cardMap.get(p);
                    if (cv != null && !Cfg.lowEnd(MainActivity.this)) {
                        cv.animate().alpha(0f).scaleX(0.9f).scaleY(0.9f).setStartDelay(delay).setDuration(180).start();
                        delay = Math.min(delay + 35, 280);
                    }
                    File df = Folder.file(MainActivity.this, p);
                    if (df.delete()) Folder.hide(df);
                }
                sel.clear();
                selMode = false;
                toast("Borrado desde RecLite. Las copias de la galería siguen guardadas");
                rootF.postDelayed(new Runnable() { public void run() { if (!isFinishing() && page == 1) showPage(1, false); } }, delay > 0 ? delay + 200 : 0);
            }
        });
    }

    // ---------- recortar (sin recodificar) ----------

    void trim(final File f) {
        Media.load(f, new Media.Cb() {
            public void done(Media.Info i) {
                final long dur = i.dur;
                if (i.deferred) { toast("Espera a que termine la grabación"); return; }
                if (dur < 2000) { toast("El video es muy corto para recortar"); return; }
                new TrimEditor(MainActivity.this, f, dur, new TrimEditor.Done() {
                    public void saved(File out, boolean replaced) {
                        toast(replaced ? "Listo: el original quedó recortado" : "Recorte guardado: " + out.getName());
                        if (page == 0 || page == 1) showPage(page, false);
                    }
                }).show();
            }
        });
    }

    void playExternal(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(VideoProvider.uri(f), "video/mp4");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) { toast("No hay reproductor de video"); }
    }

    void share(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("video/mp4");
            attachUri(i, f);
            startActivity(Intent.createChooser(i, L.tr("Enviar grabación")));
        } catch (Exception e) { toast("No se pudo compartir"); }
    }

    void attachUri(Intent i, File f) {
        android.net.Uri u = VideoProvider.uri(f);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.setClipData(ClipData.newRawUri("video", u));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    void export(final File f) {
        if (Folder.external(f)) { toast("Ya está guardado en tu teléfono"); return; }
        if (!ensureStorage()) return;
        long need = f.length();
        long free = storage()[0];
        if (free < need + 64L * 1048576L) {
            toast("No hay espacio para duplicar: faltan " + Media.bytes(need + 64L * 1048576L - free));
            return;
        }
        dlg("¿Duplicar el video?",
                "Se va a duplicar «" + f.getName() + "»: se hace una copia en tu galería (Movies/GrabaPantalla) y el original se queda en RecLite.",
                noteBox("Ocupará " + Media.bytes(need) + " más · te quedarán " + Media.bytes(free - need) + " libres", false),
                "Confirmar", false, new Runnable() { public void run() { doExport(f); } });
    }

    void doExport(final File f) {
        toast("Duplicando en la galería…");
        Media.export(this, f, new Media.Done() {
            public void done(boolean ok) {
                if (ok) markGallery(f);
                toast(ok ? "Listo: duplicado en Movies/GrabaPantalla" : "Error al copiar a la galería");
            }
        });
    }

    /** Muestra «Guardado en la galería» en la tarjeta de ese video (si está en pantalla). */
    void markGallery(File f) {
        try {
            View c = cardMap.get(f.getAbsolutePath());
            if (c != null && c.getTag() instanceof TextView) ((TextView) c.getTag()).setVisibility(View.VISIBLE);
        } catch (Throwable e) {}
    }

    void confirmDelete(final File f) {
        dlg("¿Borrar grabación?", f.getName(), noteBox(Folder.external(f) ? "Este archivo está en tu carpeta del teléfono: se borrará del almacenamiento."
                        : "Se borra solo desde RecLite. Si lo guardaste en la galería, esa copia NO se borra de tu almacenamiento.", true), "Borrar", true, new Runnable() {
            public void run() {
                if (f.delete()) Folder.hide(f);
                toast("Borrado desde RecLite. Si lo guardaste en la galería, esa copia sigue ahí");
                removeAnim(f, new Runnable() { public void run() { if (!isFinishing()) showPage(page, false); } });
            }
        });
    }

    void rename(final File f) {
        final EditText et = new EditText(this);
        String n = f.getName();
        et.setText(n.substring(0, n.length() - 4));
        et.setSingleLine(true);
        et.setTypeface(Fonts.reg);
        et.setTextColor(Theme.TXT);
        et.setTextSize(16);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setPadding(dp(16), dp(12), dp(16), dp(12));
        et.setBackground(shape(Theme.SURF, 14));
        et.setSelectAllOnFocus(true);
        dlg("Renombrar", null, et, "Guardar", false, new Runnable() {
            public void run() {
                String s = et.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]", "_");
                if (s.length() == 0) return;
                File nf = new File(f.getParentFile(), s + ".mp4");
                if (nf.exists()) { toast("Ya existe ese nombre"); return; }
                if (!f.renameTo(nf)) toast("No se pudo renombrar");
                showPage(page, false);
            }
        });
    }

    /** Dialogo propio con estilo Material 3 y animacion de entrada */
    void dlg(String title, String msg, View extra, String ok, boolean danger, final Runnable onOk) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final LinearLayout box = vbox(24);
        box.setBackground(shape(Theme.SURF3, 28));
        box.addView(t(title, 22, Theme.TXT, 0));
        if (msg != null) box.addView(t(msg, 14, Theme.TXT2, 0), lp(MATCH, WRAP, 12));
        if (extra != null) box.addView(extra, lp(MATCH, WRAP, 16));
        LinearLayout bs = hbox();
        bs.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView no = t(ok == null ? "Cerrar" : "Cancelar", 14, Theme.PRI, 1);
        no.setPadding(dp(16), dp(10), dp(16), dp(10));
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bs.addView(no);
        if (ok != null) {
            TextView yes = t(ok, 14, danger ? Theme.ON_REC_C : Theme.ON_PRI, 1);
            yes.setPadding(dp(20), dp(10), dp(20), dp(10));
            yes.setBackground(rip(danger ? Theme.REC_C : Theme.PRI, 20));
            yes.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { d.dismiss(); onOk.run(); }
            });
            LinearLayout.LayoutParams yp = new LinearLayout.LayoutParams(WRAP, WRAP);
            yp.leftMargin = dp(8);
            bs.addView(yes, yp);
        }
        box.addView(bs, lp(MATCH, WRAP, 20));
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.9f);
        box.setScaleY(0.9f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();
    }

    // ---------- pagina AJUSTES ----------

    // ---------- licencia ----------
    static final String LICENSE_FULL = "https://polyformproject.org/licenses/strict/1.0.0";
    Dialog licDlg;

    static final int LIC_OK = 0xFF43A866, LIC_NO = 0xFFE5534B, LIC_WARN = 0xFFE0A030;

    /** Tarjeta con titulo de color; devuelve la tarjeta para llenarla con filas. */
    LinearLayout licCard(LinearLayout list, String title, int accent) {
        LinearLayout card = vbox(16);
        card.setBackground(cardBg(Theme.SURF2, 22));
        card.addView(t(title, 15, accent, 1));
        list.addView(card, lp(MATCH, WRAP, 12));
        return card;
    }

    /** Fila con marca de color (visto / cruz / punto) y texto con sangria. Un solo TextView, sin pesos. */
    void licRow(LinearLayout card, String mark, int color, String text) {
        android.text.SpannableString sp = new android.text.SpannableString(mark + "  " + L.tr(text));
        sp.setSpan(new android.text.style.ForegroundColorSpan(color), 0, mark.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sp.setSpan(new android.text.style.LeadingMarginSpan.Standard(0, dp(18)), 0, sp.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView tv = t("", 13, Theme.TXT, 0);
        tv.setText(sp);
        card.addView(tv, lp(MATCH, WRAP, 9));
    }

    /** Pregunta frecuente: pregunta en negrita y respuesta debajo. */
    void licQA(LinearLayout card, String q, String a) {
        card.addView(t(q, 13, Theme.TXT, 1), lp(MATCH, WRAP, 12));
        card.addView(t(a, 12, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
    }

    void showLicense() {
        if (licDlg != null) return;
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        licDlg = d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) { licDlg = null; }
        });
        final LinearLayout box = column();
        box.setBackground(cardBg(Theme.SURF3, 32));
        if (Build.VERSION.SDK_INT >= 21) {
            box.setClipToOutline(true);
            box.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(32)); }
            });
        }
        LinearLayout head = column();
        head.setPadding(dp(22), dp(20), dp(22), dp(18));
        head.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Theme.mix(Theme.PRI_C, Theme.PRI, 0.45f), Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.5f)}));
        LinearLayout tag = hbox();
        tag.setPadding(dp(10), dp(5), dp(12), dp(5));
        tag.setBackground(shape(Theme.ON_PRI_C, 14));
        tag.addView(icon(IconView.INFO, 13, Theme.PRI_C));
        TextView tg = t("LICENCIA", 11, Theme.PRI_C, 1);
        if (Build.VERSION.SDK_INT >= 21) tg.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tgp.leftMargin = dp(6);
        tag.addView(tg, tgp);
        head.addView(tag, new LinearLayout.LayoutParams(WRAP, WRAP));
        head.addView(t("Licencia de RecLite", 26, Theme.ON_PRI_C, 1), lp(WRAP, WRAP, 12));
        TextView sub = t("PolyForm Strict 1.0.0 + permisos extra · Comparte el APK original; modificar requiere permiso", 13, Theme.ON_PRI_C, 0);
        sub.setAlpha(0.85f);
        head.addView(sub, lp(MATCH, WRAP, 4));
        box.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout list = column();
        list.setPadding(dp(16), dp(4), dp(16), dp(12));

        // resumen
        LinearLayout res = licCard(list, "Resumen", Theme.PRI);
        res.addView(t("RecLite © 2026 Victordelaxx33", 14, Theme.TXT, 1), lp(MATCH, WRAP, 8));
        res.addView(t("RecLite usa la licencia PolyForm Strict 1.0.0 con permisos extra del autor. Puedes usarla, recomendarla y compartir el APK oficial gratis. El código está a la vista para aprender, pero no es código abierto: para modificarlo, copiarlo o usarlo comercialmente necesitas permiso escrito.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 6));
        FlowLayout chips = new FlowLayout(this, dp(8), dp(8));
        chips.addView(chipTxt("No comercial", Theme.ON_PRI_C, Theme.PRI_C));
        chips.addView(chipTxt("APK original: sí", Theme.ON_PRI_C, Theme.PRI_C));
        chips.addView(chipTxt("Sin cambios", Theme.ON_PRI_C, Theme.PRI_C));
        res.addView(chips, lp(MATCH, WRAP, 12));

        LinearLayout yes = licCard(list, "Lo que SÍ puedes hacer", LIC_OK);
        licRow(yes, "\u2713", LIC_OK, "Usar RecLite gratis para fines no comerciales, en todos tus teléfonos.");
        licRow(yes, "\u2713", LIC_OK, "Pasarle a tus amigos o grupos el APK oficial, sin modificar y gratis.");
        licRow(yes, "\u2713", LIC_OK, "Compartir el enlace oficial de GitHub y recomendar la app.");
        licRow(yes, "\u2713", LIC_OK, "Hacerle publicidad gratis en TikTok, YouTube, WhatsApp u otras redes.");
        licRow(yes, "\u2713", LIC_OK, "Hacer reseñas y tutoriales sobre RecLite, aunque tu canal esté monetizado.");
        licRow(yes, "\u2713", LIC_OK, "Grabar y publicar tus videos y capturas, y ganar dinero con ellos. Lo que grabas es tuyo.");
        licRow(yes, "\u2713", LIC_OK, "Usarla en clases, proyectos escolares y organizaciones sin fines de lucro.");
        licRow(yes, "\u2713", LIC_OK, "Leer y estudiar el código fuente para aprender.");

        LinearLayout no = licCard(list, "Necesitas permiso escrito para", LIC_NO);
        licRow(no, "\u2715", LIC_NO, "Subir el APK a tiendas, webs de descargas u otros repositorios.");
        licRow(no, "\u2715", LIC_NO, "Compartir un APK modificado, mods o versiones vueltas a firmar.");
        licRow(no, "\u2715", LIC_NO, "Copiar o publicar el código, completo o en partes.");
        licRow(no, "\u2715", LIC_NO, "Usar su código, diseño o textos en otra app o proyecto.");
        licRow(no, "\u2715", LIC_NO, "Traducirla o adaptarla.");
        licRow(no, "\u2715", LIC_NO, "Venderla o cobrar por instalarla, descargarla o dar soporte.");
        licRow(no, "\u2715", LIC_NO, "Ponerle anuncios, suscripciones o acortadores de enlaces a la app o su descarga.");
        licRow(no, "\u2715", LIC_NO, "Usar el nombre «RecLite» o su icono para otra cosa, o decir que la app es tuya.");

        LinearLayout faq = licCard(list, "Preguntas frecuentes", Theme.PRI);
        licQA(faq, "¿Cómo pido permiso?", "Ve al TikTok del creador, @victor.delaxx33, y escríbele por privado. Solo vale si responde que sí por escrito.");
        licQA(faq, "¿Puedo pasarle el APK a un amigo?", "Sí, el APK oficial, sin modificar y sin cobrar. Un APK modificado no.");
        licQA(faq, "¿Qué pasa si no cumplo la licencia?", "La primera vez que te avisen por escrito tienes 32 días para corregirlo. Si no, pierdes todos los permisos.");
        licQA(faq, "¿Es código abierto?", "No. Es código visible: se puede leer y estudiar, pero para copiarlo o modificarlo hace falta permiso.");
        licQA(faq, "¿Qué hago si veo una copia de RecLite?", "No la instales: puede estar modificada. Avísale al creador por privado en TikTok y descarga solo desde su GitHub.");

        // terceros
        LinearLayout third = licCard(list, "Componentes de terceros", LIC_WARN);
        licRow(third, "\u2022", LIC_WARN, "Fuente Nunito (carpeta assets/fonts): © The Nunito Project Authors, bajo la licencia SIL Open Font License 1.1. Esta fuente conserva su propia licencia (openfontlicense.org).");
        licRow(third, "\u2022", LIC_WARN, "RecLite no usa otras librerías externas: solo las funciones propias de Android.");
        third.addView(t("Cada componente de terceros se rige por su propia licencia. La de RecLite solo cubre el código, diseño y textos creados por su autor.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 12));

        // legal
        LinearLayout legal = licCard(list, "Aviso legal", Theme.PRI);
        legal.addView(t("La app se ofrece «tal cual», sin garantías de ningún tipo. El autor no se hace responsable de pérdidas de datos, fallos ni daños derivados de su uso. La licencia no concede derechos de marca ni de patente sobre el nombre «RecLite» ni su icono.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 8));
        legal.addView(t("Este texto es un resumen sencillo y no sustituye al texto legal: si hay diferencias, manda el texto completo de la licencia (botón «Texto completo»).", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 8));

        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int max = (int) (getResources().getDisplayMetrics().heightPixels * 0.62f);
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(max, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH, WRAP));
        box.addView(sv, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout foot = hbox();
        foot.setPadding(dp(18), dp(10), dp(18), dp(16));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(44), 1);
        foot.addView(newsBtn("Texto completo", false, new View.OnClickListener() {
            public void onClick(View v) { openLink(LICENSE_FULL); }
        }), fp);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(44), 1);
        cp.leftMargin = dp(8);
        foot.addView(newsBtn("Cerrar", true, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        }), cp);
        box.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        d.show();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f), WRAP);
        box.setAlpha(0f);
        box.setScaleX(0.92f);
        box.setScaleY(0.92f);
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(240).setInterpolator(Theme.OUT).start();
    }

    View buildSettings() {
        LinearLayout c = column();

        LinearLayout sum = vbox(20);
        sum.setBackground(cardBg(Theme.PRI_C, 28));
        LinearLayout sh = hbox();
        sh.addView(icon(IconView.SETTINGS, 18, Theme.ON_PRI_C));
        TextView shT = t("Tu configuración", 13, Theme.ON_PRI_C, 1);
        shT.setPadding(dp(8), 0, 0, 0);
        sh.addView(shT);
        sum.addView(sh);
        tvSetEst = t("", 30, Theme.ON_PRI_C, 1);
        sum.addView(tvSetEst, lp(MATCH, WRAP, 6));
        flSet = new FlowLayout(this, dp(6), dp(6));
        sum.addView(flSet, lp(MATCH, WRAP, 10));
        c.addView(sum, lp(MATCH, WRAP, 4));
        tvSetHint = t("", 13, Theme.ON_SEC_C, 0);
        tvSetHint.setPadding(dp(16), dp(12), dp(16), dp(12));
        tvSetHint.setBackground(shape(Theme.SEC_C, 20));
        c.addView(tvSetHint, lp(MATCH, WRAP, 8));
        updSummary();
        c.addView(deviceCard(), lp(MATCH, WRAP, 8));

        addGroup(c, "Video", new int[]{Cfg.RES_I, Cfg.ORI_I, Cfg.FPS_I, Cfg.BRM_I, Cfg.BUF_I, Cfg.COD_I});
        addGroup(c, "Audio", new int[]{Cfg.AUD_I});
        addGroup(c, "Grabación", new int[]{Cfg.CNT_I, Cfg.LIM_I, Cfg.SIZ_I, Cfg.GAL_I, Cfg.PRO_I});
        addGroup(c, "Apariencia", new int[]{Cfg.THM_I, Cfg.MOD_I, Cfg.AMO_I});
        section(c, "Bola flotante", IconView.OVERLAY);
        ballBox = vbox(18);
        ballBox.setBackground(cardBg(Theme.SURF2, 24));
        fillBall(ballBox);
        c.addView(ballBox, lp(MATCH, WRAP, 8));
        permSig = sigPerms();
        addPermCard(c);

        addExtra(c);

        // ayuda
        section(c, "Ayuda", IconView.HELP);
        LinearLayout help = column();
        help.setBackground(cardBg(Theme.SURF2, 24));
        help.addView(actionRow("Ver el tutorial otra vez", "Un repaso rápido de cómo se usa la app", IconView.HELP, new Runnable() {
            public void run() { showTutorial(null); }
        }));
        divider(help);
        help.addView(actionRow("Soporte", "Envíame un informe con tu problema o idea por correo", IconView.MAIL, new Runnable() {
            public void run() { openSupport(); }
        }));
        divider(help);
        help.addView(actionRow("Licencia", "PolyForm Strict 1.0.0 · Qué puedes hacer y para qué pedir permiso", IconView.INFO, new Runnable() {
            public void run() { showLicense(); }
        }));
        c.addView(help, lp(MATCH, WRAP, 8));

        LinearLayout rs = hbox();
        rs.setGravity(Gravity.CENTER);
        rs.setBackground(rip(outline(Theme.OUTLINE, 26), 26, Theme.RIPPLE));
        rs.addView(icon(IconView.RESET, 20, Theme.TXT2));
        TextView rt = t("Restablecer ajustes", 15, Theme.TXT2, 1);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(WRAP, WRAP);
        rp.leftMargin = dp(8);
        rs.addView(rt, rp);
        rs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dlg("¿Restablecer ajustes?", "Se restauran los valores recomendados. Tus videos y tus perfiles guardados no se tocan.", null, "Restablecer", false, new Runnable() {
                    public void run() {
                        String keep = sp.getString(Cfg.MINE_KEY, "");
                        sp.edit().clear().putString(Cfg.MINE_KEY, keep).apply();
                        fadeRecreate();
                    }
                });
            }
        });
        press(rs);
        c.addView(rs, lp(MATCH, dp(52), 26));
        c.addView(t("RecLite " + Updater.current(this), 12, Theme.TXT2, 0), lp(WRAP, WRAP, 14));
        stagger(c);
        return scroll(c);
    }

    // ---------- idioma, rescate, diagnóstico, prueba de rendimiento, batería ----------

    View actionCard(String title, String desc, int ic, final Runnable r) {
        View v = actionRow(title, desc, ic, r);
        v.setBackground(rip(cardBg(Theme.SURF2, 24), 24, Theme.RIPPLE));
        return v;
    }

    /** Fila tocable sin tarjeta propia (va dentro de una tarjeta compartida). */
    View actionRow(String title, String desc, int ic, final Runnable r) {
        LinearLayout hp = hbox();
        hp.setPadding(dp(16), dp(14), dp(16), dp(14));
        hp.setBackground(rip(0, 24));
        hp.addView(circle(ic, 40, 22, Theme.SURF3, Theme.PRI));
        LinearLayout ht = column();
        ht.addView(t(title, 16, Theme.TXT, 1));
        ht.addView(t(desc, 12, Theme.TXT2, 0));
        LinearLayout.LayoutParams htp = new LinearLayout.LayoutParams(0, WRAP, 1);
        htp.leftMargin = dp(12);
        hp.addView(ht, htp);
        hp.addView(icon(IconView.CHEVRON, 20, Theme.TXT2));
        hp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        press(hp);
        return hp;
    }

    /** Fila con título, descripción e interruptor. */
    View swRow(String title, String desc, boolean on, BoolCb cb) {
        LinearLayout r = hbox();
        LinearLayout tx = column();
        tx.addView(t(title, 15, Theme.TXT, 1));
        tx.addView(t(desc, 12, Theme.TXT2, 0), lp(MATCH, WRAP, 2));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, WRAP, 1);
        tp.rightMargin = dp(12);
        r.addView(tx, tp);
        r.addView(sw(on, cb));
        return r;
    }

    /** Contenido de la tarjeta «Bola flotante» (la usan Ajustes y el tutorial). */
    void fillBall(final LinearLayout box) {
        box.removeAllViews();
        box.addView(t("Bola flotante", 17, Theme.TXT, 1));
        box.addView(t("Un botón que flota sobre tus juegos para empezar, pausar y tomar capturas sin salir.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
        // ventanita roja: la bola es una capa extra sobre el juego, mejor en equipos potentes
        LinearLayout warn = vbox(10);
        warn.setBackground(cardBg(Theme.SURF3, 14));
        warn.addView(t("Recomendado para gama alta", 13, Theme.REC, 1));
        warn.addView(t("No se recomienda activarla en gama media ni gama baja: puede sumar retraso al jugar.", 12, Theme.REC, 0), lp(MATCH, WRAP, 2));
        box.addView(warn, lp(MATCH, WRAP, 10));
        box.addView(swRow("Mostrar la bola", "Se esconde sola cuando abres RecLite", sp.getBoolean(FloatService.K_ON, false) && hasOverlay(), new BoolCb() {
            public void on(boolean v) {
                if (v && !hasOverlay()) {
                    sp.edit().putBoolean(FloatService.K_ON, false).apply();
                    toast("Falta el permiso «Mostrar sobre otras apps»");
                    openOverlaySettings();
                    fillBall(box);
                    return;
                }
                sp.edit().putBoolean(FloatService.K_ON, v).apply();
                FloatService.sync(MainActivity.this, true);
                if (v) toast("Listo: sal de RecLite para ver la bola");
            }
        }), lp(MATCH, WRAP, 14));
        box.addView(swRow("Ocultar la bola mientras grabo", "Se esconde del todo y deja una barrita fina en el borde", sp.getBoolean(FloatService.K_HIDE, false), new BoolCb() {
            public void on(boolean v) {
                sp.edit().putBoolean(FloatService.K_HIDE, v).apply();
                if (sp.getBoolean(FloatService.K_ON, false)) FloatService.sync(MainActivity.this, true);
            }
        }), lp(MATCH, WRAP, 14));
        LinearLayout how = vbox(12);
        how.setBackground(cardBg(Theme.SURF3, 16));
        how.addView(t("¿Cómo funciona al grabar?", 13, Theme.PRI, 1));
        how.addView(t("Opción apagada: a los 3 segundos sin tocarla, la bola se guarda por la mitad en el borde y se pone un poco transparente. Tócala para que salga entera.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 4));
        how.addView(t("Opción encendida: la bola desaparece y queda una barrita blanca fina en el borde. Toca la barrita para que vuelva la bola. Así no sale en el video.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 6));
        box.addView(how, lp(MATCH, WRAP, 10));
        box.addView(swRow("Guardar capturas también en la galería", "Se copian a Pictures/GrabaPantalla", sp.getBoolean(Shots.K_GAL, true), new BoolCb() {
            public void on(boolean v) { sp.edit().putBoolean(Shots.K_GAL, v).apply(); }
        }), lp(MATCH, WRAP, 14));
    }

    void addExtra(LinearLayout c) {
        section(c, "Idioma", IconView.NEWS);
        LinearLayout lc = vbox(18);
        lc.setBackground(cardBg(Theme.SURF2, 24));
        lc.addView(t("Idioma", 17, Theme.TXT, 1));
        lc.addView(t("Elige el idioma de la app. Automático usa el de tu teléfono.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
        FlowLayout fl = new FlowLayout(this, dp(8), dp(8));
        final int cur = L.mode(this);
        for (int i = 0; i < L.NAMES.length; i++) {
            final int mi = i;
            fl.addView(chip(L.NAMES[i], cur == i, new View.OnClickListener() {
                public void onClick(View v) {
                    if (L.mode(MainActivity.this) == mi) return;
                    L.setMode(MainActivity.this, mi);
                    fadeRecreate();
                }
            }));
        }
        lc.addView(fl, lp(MATCH, WRAP, 14));
        c.addView(lc, lp(MATCH, WRAP, 8));

        section(c, "Rendimiento y rescate", IconView.BOLT);

        LinearLayout rc = vbox(18);
        rc.setBackground(cardBg(Theme.SURF2, 24));
        LinearLayout rr = hbox();
        LinearLayout tx = column();
        tx.addView(t("Copia de rescate", 17, Theme.TXT, 1));
        tx.addView(t("Guarda una copia en bruto mientras grabas para reparar el video si la app se cierra o el archivo se daña. Usa más escritura en disco.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
        LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, WRAP, 1);
        txp.rightMargin = dp(14);
        rr.addView(tx, txp);
        rr.addView(sw(sp.getBoolean("recov", true), new BoolCb() {
            public void on(boolean v) { sp.edit().putBoolean("recov", v).apply(); }
        }));
        rc.addView(rr);
        c.addView(rc, lp(MATCH, WRAP, 8));

        if (Build.VERSION.SDK_INT >= 23) c.addView(batteryCard(), lp(MATCH, WRAP, 8));
    }

    /** Tarjeta "Ejecutar en segundo plano": un solo botón Activar (aviso directo del sistema, sin buscar en Ajustes). */
    View batteryCard() {
        LinearLayout card = vbox(18);
        card.setBackground(cardBg(Theme.SURF2, 24));
        boolean on = ignoringBatt();
        card.addView(t("Ejecutar en segundo plano", 17, Theme.TXT, 1));
        card.addView(t(on ? "Activado: Android no cerrará RecLite mientras grabas."
                : "Evita que Android cierre RecLite mientras grabas. Un toque y listo.", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
        if (!on) {
            TextView b = t("Activar", 14, Theme.ON_PRI, 1);
            b.setGravity(Gravity.CENTER);
            b.setBackground(rip(Theme.PRI, 22));
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { enableBackground(false); } });
            press(b);
            card.addView(b, lp(MATCH, dp(48), 12));
        }
        return card;
    }

    boolean benching;
    boolean battThenRec;

    /** Prueba de rendimiento: mide el equipo y arma un perfil personalizado (según su gama) que se aplica y se guarda en «Mis perfiles». */
    void startBench() {
        if (RecorderService.recording || RecorderService.starting) { toast("Detén la grabación para cambiar esto"); return; }
        if (benching) return;
        dlg("Prueba de rendimiento", "Prueba tu teléfono unos segundos y te recomienda 3 perfiles hechos para él: Alto, Medio y Bajo. Según su RAM, su procesador y su codificador, en gama baja usa valores más suaves para que aguante y grabe bien.", null, "Empezar", false,
                new Runnable() { public void run() { runBench(); } });
    }

    void runBench() {
        benching = true;
        toast("Probando tu equipo…");
        Bench.run(this, new Bench.Cb() {
            public void progress(final String s) {
                runOnUiThread(new Runnable() { public void run() { toast(L.tr("Probando: ") + s); } });
            }
            public void done(final int[] vals, final int tier, final String detail) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        benching = false;
                        if (isFinishing()) return;
                        showRecProfiles(vals, detail);
                    }
                });
            }
        });
    }

    long pixRate(int[] v) {
        int[] s = Cfg.size(getApplicationContext(), v[0], 0, false);
        return (long) s[0] * s[1] * Cfg.FPS_V[v[1]];
    }

    /** Nivel (0 Alto, 1 Medio, 2 Bajo) recomendado: el de la clase del equipo, o uno mas ligero si la prueba real no lo aguanto. */
    int levelByBench(int[][] pf, int best, int[] bench) {
        if (bench == null) return best;
        long br = pixRate(bench);
        int bm = Cfg.BRM_V[bench[4]];
        for (int i = best; i < pf.length; i++) {
            if (pixRate(pf[i]) <= br && Cfg.BRM_V[pf[i][4]] <= bm * 1.5) return i;
        }
        return pf.length - 1;
    }

    /**
     * Ventana de perfiles recomendados: Alto / Medio / Bajo hechos para ESTE equipo (algoritmo de clase por RAM, procesador,
     * codificador y pantalla) y, si la prueba de rendimiento termino, limitados a lo que aguanto. Se elige uno y se guarda en Mis perfiles.
     */
    void showRecProfiles(int[] bench, String detail) {
        final int[][] pf = Cfg.deviceProfiles(this);
        final int best = levelByBench(pf, Cfg.recommendedLevel(this), bench);
        final int[] pick = {best};
        final ProfView[] pw = new ProfView[3];
        LinearLayout list = column();
        for (int i = 0; i < pf.length; i++) {
            final int k = i;
            pw[i] = new ProfView(pf[i], Cfg.LEVEL_NAMES[i], Cfg.LEVEL_DESC[i], Cfg.LEVEL_ICON[i], new View.OnClickListener() {
                public void onClick(View v) {
                    pick[0] = k;
                    for (int j = 0; j < pw.length; j++) if (pw[j] != null) pw[j].style(j == k, true);
                }
            });
            if (i == best) pw[i].badge("Recomendado");
            pw[i].style(i == best, false);
            list.addView(pw[i].row, lp(MATCH, WRAP, i == 0 ? 0 : 10));
        }
        ScrollView sv = new ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                int cap = (int) (getResources().getDisplayMetrics().heightPixels * 0.5f);
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(cap, MeasureSpec.AT_MOST));
            }
        };
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH, WRAP));

        String msg = Cfg.CLASS_TAG[Cfg.deviceClass(this)] + " · " + Cfg.deviceWhy(this);
        if (detail != null && detail.length() > 0) {
            int nl = detail.indexOf('\n');
            String rest = detail.startsWith("Tu equipo es de") && nl > 0 ? detail.substring(nl + 1) : detail;
            if (rest.length() > 0) msg += "\n\n" + L.tr("Prueba: ") + rest.replace('\n', ' ');
        }
        dlg("Perfiles recomendados para tu teléfono", msg, sv, "Aplicar y guardar", false, new Runnable() {
            public void run() {
                if (RecorderService.recording || RecorderService.starting) { toast("Detén la grabación para cambiar esto"); return; }
                int[] v = pf[pick[0]];
                Cfg.applyVals(sp, v);
                String name = "Equipo " + Cfg.LEVEL_NAMES[pick[0]];
                int r = Cfg.addMine(sp, name);
                mineSel = -1;
                ArrayList<Cfg.Mine> nl = Cfg.mine(sp);
                for (int q = 0; q < nl.size(); q++) if (nl.get(q).name.equalsIgnoreCase(name)) mineSel = q;
                toast(r > 0 ? L.tr("Perfil aplicado: ") + L.tr(Cfg.LEVEL_NAMES[pick[0]]) + " · " + Cfg.valsNums(v)
                        : "Perfil aplicado (tienes 6 perfiles guardados: borra uno para guardar este)");
                showPage(page, false);
            }
        });
    }

    boolean ignoringBatt() {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            return ((android.os.PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable e) { return true; }
    }

    /** Aviso antes de la primera grabación: botón Activar directo. */
    void askBattery() {
        sp.edit().putBoolean("batt_asked", true).apply();
        dlg("Ejecutar en segundo plano",
                "Muchos teléfonos cierran las apps en segundo plano y la grabación se pierde. Toca Activar y permite que RecLite se ejecute en segundo plano.",
                null, "Activar", false, new Runnable() {
                    public void run() { enableBackground(true); }
                });
    }

    /**
     * Pide con UN toque la excepción de batería: muestra el aviso del sistema «¿Permitir que RecLite se ejecute siempre en segundo plano?»
     * (no hay que buscar nada en Ajustes). Si el fabricante no lo permite, abre la lista de optimización de batería como respaldo.
     */
    void enableBackground(boolean thenRec) {
        sp.edit().putBoolean("batt_asked", true).apply();
        if (ignoringBatt()) { toast("Ya está activado"); if (thenRec) onRecClick(); return; }
        battThenRec = thenRec;
        leftForLink = true;
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
            startActivityForResult(i, 78);
        } catch (Throwable e) {
            battThenRec = false;
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
            catch (Throwable x) { toast("No se pudo abrir los ajustes"); }
        }
    }

    void section(LinearLayout c, String name, int ic) {
        LinearLayout h = hbox();
        h.setPadding(dp(4), 0, 0, 0);
        h.addView(icon(ic, 18, Theme.PRI));
        TextView tv = t(name, 14, Theme.PRI, 1);
        tv.setPadding(dp(8), 0, 0, 0);
        h.addView(tv);
        c.addView(h, lp(WRAP, WRAP, 22));
    }

    void divider(LinearLayout box) {
        View v = new View(this);
        v.setBackgroundColor((Theme.OUTLINE & 0x00FFFFFF) | 0x80000000);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(1)));
        p.leftMargin = p.rightMargin = dp(4);
        box.addView(v, p);
    }

    /** Título de un ajuste con su icono. */
    View settingTitle(int k) {
        // mismo orden que los índices de Cfg
        final int[] ic = {IconView.RES, IconView.SPEED, IconView.IMAGE, IconView.VIDEO, IconView.MIC, IconView.TIMER, IconView.STOP,
                IconView.LIBRARY, IconView.PALETTE, IconView.EYE, IconView.RESET, IconView.CHIP, IconView.STORAGE, IconView.BOLT, IconView.PALETTE};
        LinearLayout h = hbox();
        h.addView(icon(ic[k], 20, Theme.PRI));
        TextView tv = t(Cfg.TITLES[k], 16, Theme.TXT, 1);
        tv.setPadding(dp(10), 0, 0, 0);
        h.addView(tv, new LinearLayout.LayoutParams(0, WRAP, 1));
        return h;
    }

    void addGroup(LinearLayout c, String name, int[] ks) {
        section(c, name, name.equals("Video") ? IconView.VIDEO : name.equals("Audio") ? IconView.SPEAKER
                : name.equals("Grabación") ? IconView.REC : IconView.PALETTE);
        LinearLayout box = column();
        box.setPadding(dp(16), dp(2), dp(16), dp(2));
        box.setBackground(cardBg(Theme.SURF2, 24));
        for (int i = 0; i < ks.length; i++) {
            final int k = ks[i];
            if (i > 0) divider(box);
            if (k == Cfg.THM_I) { box.addView(themeCard()); continue; }
            LinearLayout item = column();
            item.setPadding(0, dp(16), 0, dp(16));
            if (k == Cfg.GAL_I || k == Cfg.AMO_I || k == Cfg.PRO_I) {
                LinearLayout r = hbox();
                LinearLayout tx = column();
                tx.addView(settingTitle(k));
                tx.addView(t(Cfg.DESCS[k], 13, Theme.TXT2, 0), lp(MATCH, WRAP, 4));
                LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, WRAP, 1);
                txp.rightMargin = dp(14);
                r.addView(tx, txp);
                r.addView(sw(g(k) == 1, new BoolCb() {
                    public void on(boolean v) {
                        sp.edit().putInt(Cfg.KEYS[k], v ? 1 : 0).apply();
                        if (k == Cfg.AMO_I) fadeRecreate();
                    }
                }));
                item.addView(r);
            } else {
                item.addView(settingTitle(k));
                item.addView(t(Cfg.DESCS[k], 13, Theme.TXT2, 0), lp(MATCH, WRAP, 4));
                FlowLayout fl = new FlowLayout(this, dp(8), dp(8));
                fillChips(fl, k, false);
                item.addView(fl, lp(MATCH, WRAP, 12));
            }
            box.addView(item);
        }
        c.addView(box, lp(MATCH, WRAP, 8));
    }

    void fillChips(final FlowLayout fl, final int k, boolean animate) {
        fl.removeAllViews();
        for (int o = 0; o < Cfg.OPTS[k].length; o++) {
            final int oo = o;
            if (k == Cfg.AUD_I && o >= 2 && Build.VERSION.SDK_INT < 29) continue;
            View ch = chip(Cfg.OPTS[k][o], g(k) == o, new View.OnClickListener() {
                public void onClick(View v) {
                    if (RecorderService.recording) {
                        toast("Detén la grabación para cambiar esto");
                        return;
                    }
                    sp.edit().putInt(Cfg.KEYS[k], oo).apply();
                    fillChips(fl, k, true);
                    updSummary();
                    updInfo();
                    if (k == Cfg.MOD_I) fadeRecreate();
                }
            });
            fl.addView(ch);
            if (animate && g(k) == o) pop(ch);
        }
    }

    View themeCard() {
        LinearLayout card = column();
        card.setPadding(0, dp(16), 0, dp(16));
        card.addView(settingTitle(Cfg.THM_I));
        card.addView(t(Cfg.DESCS[Cfg.THM_I], 13, Theme.TXT2, 0), lp(MATCH, WRAP, 4));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int cur = g(Cfg.THM_I);
        for (int i = 0; i < Theme.NAMES.length; i++) {
            final int ti = i;
            boolean sel = i == cur;
            int[] pal = Theme.palette(this, i, Theme.LIGHT);
            LinearLayout it = column();
            it.setGravity(Gravity.CENTER_HORIZONTAL);
            it.setPadding(dp(4), dp(4), dp(4), dp(4));
            FrameLayout swc = new FrameLayout(this);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{pal[4], pal[8]});
            gd.setShape(GradientDrawable.OVAL);
            gd.setStroke(dp(sel ? 3 : 1), sel ? Theme.TXT : Theme.OUTLINE);
            swc.setBackground(gd);
            if (sel) swc.addView(new IconView(this, IconView.CHECK, pal[5]), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            it.addView(swc, new LinearLayout.LayoutParams(dp(52), dp(52)));
            it.addView(t(i == 0 ? "Automático" : Theme.NAMES[i], 12, sel ? Theme.TXT : Theme.TXT2, 1), lp(WRAP, WRAP, 6));
            it.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putInt(Cfg.KEYS[Cfg.THM_I], ti).apply();
                    fadeRecreate();
                }
            });
            press(it);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(WRAP, WRAP);
            ip.rightMargin = dp(10);
            row.addView(it, ip);
        }
        hs.addView(row);
        card.addView(hs, lp(MATCH, WRAP, 14));
        return card;
    }

    void addPermCard(LinearLayout c) {
        section(c, "Permisos", IconView.CHECK);
        LinearLayout card = vbox(8);
        card.setBackground(cardBg(Theme.SURF2, 24));
        permRow(card, IconView.MIC, "Micrófono", "Obligatorio para grabar", hasAudio(), 0);
        if (Build.VERSION.SDK_INT >= 33) permRow(card, IconView.BELL, "Notificaciones", "Obligatorio para grabar · pausa y detener desde la barra", hasNotif(), 1);
        if (Build.VERSION.SDK_INT >= 23) permRow(card, IconView.OVERLAY, "Mostrar sobre otras apps", "Obligatorio para grabar (cuenta atrás animada)", hasOverlay(), 2);
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 29) permRow(card, IconView.STORAGE, "Almacenamiento", "Obligatorio para grabar (copia a la galería)", hasStorage(), 3);
        c.addView(card, lp(MATCH, WRAP, 8));
    }

    void permRow(LinearLayout card, int ic, String name, String desc, boolean ok, final int which) {
        LinearLayout r = hbox();
        r.setPadding(dp(8), dp(8), dp(8), dp(8));
        r.addView(circle(ic, 40, 20, ok ? Theme.PRI_C : Theme.SURF3, ok ? Theme.ON_PRI_C : Theme.PRI));
        LinearLayout tx = column();
        tx.addView(t(name, 15, Theme.TXT, 1));
        tx.addView(t(desc, 12, Theme.TXT2, 0));
        LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, WRAP, 1);
        txp.leftMargin = dp(12);
        r.addView(tx, txp);
        if (ok) {
            r.addView(icon(IconView.CHECK, 22, Theme.PRI));
        } else {
            TextView bt = t("Conceder", 13, Theme.ON_PRI, 1);
            bt.setGravity(Gravity.CENTER);
            bt.setPadding(dp(14), 0, dp(14), 0);
            bt.setBackground(rip(Theme.PRI, 18));
            bt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { grantPerm(which); } });
            press(bt);
            r.addView(bt, new LinearLayout.LayoutParams(WRAP, dp(36)));
        }
        card.addView(r);
    }

    /** Tarjeta "Tu equipo": qué puede grabar de verdad este teléfono + botón de prueba de rendimiento (crea un perfil personalizado). */
    View deviceCard() {
        LinearLayout card = vbox(18);
        card.setBackground(cardBg(Theme.SURF2, 24));
        card.addView(t("Tu equipo", 17, Theme.TXT, 1));
        card.addView(t("Lo que tu teléfono puede grabar de verdad", 13, Theme.TXT2, 0), lp(MATCH, WRAP, 3));
        for (String line : Cfg.deviceReport(this).split("\n")) {
            line = L.tr(line);      // traducir antes de partir: las claves llevan los dos puntos
            int cut = line.indexOf(": ");
            divider(card);
            ((LinearLayout.LayoutParams) card.getChildAt(card.getChildCount() - 1).getLayoutParams()).topMargin = dp(10);
            if (cut < 0) { card.addView(t(line, 13, Theme.TXT, 0), lp(MATCH, WRAP, 8)); continue; }
            card.addView(t(line.substring(0, cut), 12, Theme.PRI, 1), lp(MATCH, WRAP, 8));
            card.addView(t(line.substring(cut + 2), 14, Theme.TXT, 0), lp(MATCH, WRAP, 1));
        }
        TextView b = t("Prueba de rendimiento\nCrea un perfil personalizado para tu teléfono", 14, Theme.ON_PRI, 1);
        b.setGravity(Gravity.CENTER);
        b.setBackground(rip(Theme.PRI, 22));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startBench(); } });
        press(b);
        card.addView(b, lp(MATCH, dp(60), 14));
        return card;
    }

    void updSummary() {
        if (tvSetHint != null) {
            String hs = Cfg.hint(this, sp);
            tvSetHint.setText(hs == null ? "" : hs);
            tvSetHint.setVisibility(hs == null ? View.GONE : View.VISIBLE);
        }
        if (tvSetEst == null) return;
        String[] part = (Cfg.summary(this, sp) + " · " + (Cfg.BRM_V[Cfg.get(sp, Cfg.BRM_I)] > 0 ? Cfg.BRM[Cfg.get(sp, Cfg.BRM_I)] : "bitrate automático")).split(" · ");
        tvSetEst.setText(part[0]);
        if (flSet == null) return;
        flSet.removeAllViews();
        for (int i = 1; i < part.length; i++) flSet.addView(chipTxt(part[i], Theme.ON_PRI_C, Theme.mix(Theme.PRI_C, Theme.ON_PRI_C, 0.16f)));
    }

    // ---------- tutorial de bienvenida: permisos -> perfil -> audio -> tema -> listo ----------

    void showTutorial(Runnable after) { showTutorial(after, 0, true); }

    void showTutorial(Runnable after, int start, boolean fade) {
        if (tutRoot != null) return;
        tutAfter = after;
        tutRoot = new FrameLayout(this);
        tutRoot.setBackground(Bg.solid(this));
        tutRoot.setClickable(true);
        if (Build.VERSION.SDK_INT >= 21) tutRoot.setElevation(dp(40));   // por encima de la barra inferior (que tiene elevación)
        if (navView != null) navView.setVisibility(View.INVISIBLE);
        // fondo con un degradado suave y quieto: se dibuja una sola vez (sin animaciones de fondo, menos CPU y RAM)
        View glow = new View(this);
        glow.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{(Theme.PRI & 0x00FFFFFF) | 0x26000000, Theme.PRI & 0x00FFFFFF}));
        tutRoot.addView(glow, new FrameLayout.LayoutParams(MATCH, dp(280), Gravity.TOP));

        LinearLayout col = column();
        FrameLayout top = new FrameLayout(this);
        tutBack = t("Atrás", 15, Theme.TXT2, 1);
        tutBack.setPadding(dp(20), dp(14), dp(20), dp(14));
        tutBack.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { goTut(tutIdx - 1); } });
        top.addView(tutBack, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.START | Gravity.CENTER_VERTICAL));
        TextView skip = t("Saltar", 15, Theme.TXT2, 1);
        skip.setPadding(dp(20), dp(14), dp(20), dp(14));
        skip.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { endTutorial(); } });
        top.addView(skip, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.END | Gravity.CENTER_VERTICAL));
        tutStep = t("", 13, Theme.PRI, 1);
        top.addView(tutStep, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        col.addView(top, new LinearLayout.LayoutParams(MATCH, WRAP));

        // barra de progreso por tramos
        LinearLayout dots = hbox();
        dots.setPadding(dp(21), 0, dp(21), dp(6));
        tutDots = new View[TUT_N];
        for (int i = 0; i < TUT_N; i++) {
            View dv = new View(this);
            dv.setBackground(shape(Theme.OUTLINE, 3));
            LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(0, dp(5), 1);
            dp1.leftMargin = dp(3);
            dp1.rightMargin = dp(3);
            dots.addView(dv, dp1);
            tutDots[i] = dv;
        }
        col.addView(dots, new LinearLayout.LayoutParams(MATCH, WRAP));

        tutBody = new FrameLayout(this);
        col.addView(tutBody, new LinearLayout.LayoutParams(MATCH, 0, 1));

        LinearLayout bottom = column();
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        bottom.setPadding(0, dp(8), 0, dp(14));
        tutBtn = t("Siguiente", 16, Theme.ON_PRI, 1);
        tutBtn.setGravity(Gravity.CENTER);
        GradientDrawable btnBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Theme.PRI, Theme.mix(Theme.PRI, Theme.ON_PRI, 0.18f)});
        btnBg.setCornerRadius(dp(28));
        tutBtn.setBackground(rip(btnBg, 28, Theme.RIPPLE));
        tutBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (tutIdx == 0 && missingPerms() > 0) tutPermAll(); else goTut(tutIdx + 1);
            }
        });
        press(tutBtn);
        LinearLayout.LayoutParams btnP = lp(MATCH, dp(56), 8);
        btnP.leftMargin = dp(24);
        btnP.rightMargin = dp(24);
        bottom.addView(tutBtn, btnP);
        tutLater = t("Ahora no", 14, Theme.TXT2, 1);
        tutLater.setPadding(dp(20), dp(10), dp(20), dp(10));
        tutLater.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { goTut(tutIdx + 1); } });
        bottom.addView(tutLater, lp(WRAP, WRAP, 2));
        col.addView(bottom, new LinearLayout.LayoutParams(MATCH, WRAP));
        tutRoot.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));

        rootF.addView(tutRoot, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (fade) {
            tutRoot.setAlpha(0f);
            tutRoot.animate().alpha(1f).setStartDelay(0).setDuration(260).setInterpolator(Theme.OUT).start();
        }
        tutIdx = -1;
        goTut(Math.max(0, Math.min(start, TUT_N - 1)));
    }

    void updTutBtn() {
        if (tutBtn == null) return;
        boolean needPerms = tutIdx == 0 && missingPerms() > 0;
        tutBtn.setText(needPerms ? "Permitir todo" : (tutIdx == TUT_N - 1 ? "¡Empezar!" : "Siguiente"));
        if (tutLater != null) tutLater.setVisibility(needPerms ? View.VISIBLE : View.INVISIBLE);
        if (tutBack != null) tutBack.setVisibility(tutIdx > 0 ? View.VISIBLE : View.INVISIBLE);
    }

    void goTut(int to) {
        if (tutRoot == null || to < 0) return;
        if (to >= TUT_N) { endTutorial(); return; }
        if (to == tutIdx) return;
        boolean fwd = to >= tutIdx;
        View old = null;
        int n = tutBody.getChildCount();
        if (n > 0) old = tutBody.getChildAt(n - 1);
        while (tutBody.getChildCount() > 1) tutBody.removeViewAt(0);
        tutPermList = null;
        tutProfList = null;
        tutAudList = null;
        ballBox = null;
        tutIdx = to;
        View nv = tutSlide(to);
        for (int i = 0; i < tutDots.length; i++) {
            boolean on = i == to;
            ((GradientDrawable) tutDots[i].getBackground()).setColor(i <= to ? Theme.PRI : Theme.OUTLINE);
            tutDots[i].setAlpha(on || i > to ? 1f : 0.55f);
        }
        tutStep.setText(L.f("Paso %d de %d", to + 1, TUT_N));
        updTutBtn();
        final View o = old;
        if (o != null) {
            o.animate().alpha(0f).translationX(fwd ? -dp(50) : dp(50)).setStartDelay(0).setDuration(160).setInterpolator(Theme.IN)
                    .withEndAction(new Runnable() { public void run() { tutBody.removeView(o); } }).start();
        }
        tutBody.addView(nv, new FrameLayout.LayoutParams(MATCH, MATCH));
        nv.setAlpha(0f);
        nv.setTranslationX(fwd ? dp(60) : -dp(60));
        nv.animate().alpha(1f).translationX(0f).setStartDelay(o != null ? 120 : 0).setDuration(340).setInterpolator(Theme.OUT).start();
    }

    /** Ilustración de cada paso: onda del botón de grabar, dos halos y disco con degradado. */
    FrameLayout tutIll(int box, int heroDp, int icType, boolean recBtn) {
        FrameLayout ill = new FrameLayout(this);
        View hero;
        if (recBtn) {
            hero = new RecButton(this);
            ill.addView(hero, new FrameLayout.LayoutParams(dp(heroDp), dp(heroDp), Gravity.CENTER));
        } else {   // el botón de grabar ya trae su propia onda
            ill.addView(new Wave(this, Theme.PRI, heroDp / (float) box), new FrameLayout.LayoutParams(dp(box), dp(box), Gravity.CENTER));
            if (icType == IconView.LOGO) {   // cuadrito con borde suave, como el ícono de las novedades
                View frame = new View(this);
                frame.setBackground(shape((Theme.PRI & 0x00FFFFFF) | 0x30000000, (heroDp + 18) * 36 / 100));
                ill.addView(frame, new FrameLayout.LayoutParams(dp(heroDp + 18), dp(heroDp + 18), Gravity.CENTER));
                FrameLayout plate = new FrameLayout(this);
                GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{Theme.PRI_C, Theme.mix(Theme.PRI_C, Theme.BG, 0.35f)});
                pg.setCornerRadius(dp(heroDp * 34 / 100));
                pg.setStroke(dp(2), Theme.PRI);
                plate.setBackground(pg);
                plate.addView(new IconView(this, IconView.LOGO, Theme.ON_PRI_C),
                        new FrameLayout.LayoutParams(dp(heroDp * 3 / 4), dp(heroDp * 3 / 4), Gravity.CENTER));
                hero = plate;
                ill.addView(plate, new FrameLayout.LayoutParams(dp(heroDp), dp(heroDp), Gravity.CENTER));
            } else {
                tutHalo(ill, box, 0x14);
                tutHalo(ill, (box + heroDp) / 2, 0x24);
                FrameLayout disc = new FrameLayout(this);
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{Theme.PRI, Theme.mix(Theme.PRI, Theme.PRI_C, 0.55f)});
                g.setCornerRadius(dp(heroDp * 3 / 8));
                disc.setBackground(g);
                disc.addView(new IconView(this, icType, Theme.ON_PRI), new FrameLayout.LayoutParams(dp(heroDp / 2), dp(heroDp / 2), Gravity.CENTER));
                hero = disc;
                ill.addView(disc, new FrameLayout.LayoutParams(dp(heroDp), dp(heroDp), Gravity.CENTER));
            }
        }
        hero.setScaleX(0.7f);
        hero.setScaleY(0.7f);
        hero.animate().scaleX(1f).scaleY(1f).setStartDelay(180).setDuration(420).setInterpolator(Theme.OUT).start();
        ill.setLayoutParams(new LinearLayout.LayoutParams(dp(box), dp(box)));
        return ill;
    }

    void tutHalo(FrameLayout ill, int size, int alpha) {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor((Theme.PRI & 0x00FFFFFF) | (alpha << 24));
        v.setBackground(g);
        ill.addView(v, new FrameLayout.LayoutParams(dp(size), dp(size), Gravity.CENTER));
    }

    void tutText(LinearLayout l, String title, String desc) {
        TextView tt = t(title, 26, Theme.TXT, 1);
        tt.setGravity(Gravity.CENTER);
        l.addView(tt, lp(MATCH, WRAP, 6));
        TextView d = t(desc, 15, Theme.TXT2, 0);
        d.setGravity(Gravity.CENTER);
        d.setLineSpacing(0, 1.2f);
        l.addView(d, lp(MATCH, WRAP, 10));
    }

    /** Los bloques del paso (menos la ilustración) suben y aparecen uno tras otro. */
    void tutIn(LinearLayout l) {
        for (int i = 1; i < l.getChildCount() && i < 7; i++) {
            View v = l.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(18));
            v.animate().alpha(1f).translationY(0f).setStartDelay(160 + i * 60L).setDuration(380).setInterpolator(Theme.OUT).start();
        }
    }

    View tutSlide(int i) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(24), dp(4), dp(24), dp(12));
        if (i == 0) {
            l.addView(tutIll(150, 76, IconView.LOGO, false));
            tutText(l, "Primero, los permisos", "Son obligatorios: sin todos los permisos no se puede grabar. Acéptalos de una vez.");
            tutPermList = column();
            l.addView(tutPermList, lp(MATCH, WRAP, 16));
            fillTutPerms();
        } else if (i == 1) {
            l.addView(tutIll(120, 60, IconView.BOLT, false));
            tutText(l, "Elige un perfil", "Son 5 perfiles, los mismos de la pantalla principal: cada uno ajusta resolución, fluidez y bitrate (Mbps). Podrás cambiarlo cuando quieras.");
            tutProfList = column();
            l.addView(tutProfList, lp(MATCH, WRAP, 16));
            fillTutProf();
        } else if (i == 2) {
            l.addView(tutIll(120, 60, IconView.MIC, false));
            tutText(l, "Elige el audio", "Decide qué se escucha en tus videos. Lo puedes cambiar cuando quieras en la pantalla principal o en Ajustes.");
            tutAudList = column();
            l.addView(tutAudList, lp(MATCH, WRAP, 16));
            fillTutAud();
            l.addView(t("Con sonido del teléfono, algunas apps (llamadas, ciertas apps de video) bloquean la captura y esa parte queda en silencio.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 12));
        } else if (i == 3) {
            l.addView(tutIll(120, 60, IconView.PALETTE, false));
            tutText(l, "Tu estilo", "Elige el modo y el color. La app cambia al instante; luego puedes ajustarlo en Ajustes.");
            l.addView(t("Modo", 14, Theme.PRI, 1), lp(MATCH, WRAP, 16));
            LinearLayout mr = new LinearLayout(this);
            mr.setOrientation(LinearLayout.HORIZONTAL);
            int cm = curMode();
            for (int k = 0; k < 3; k++) {
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, WRAP, 1);
                if (k > 0) mp.leftMargin = dp(8);
                mr.addView(modeCard(k, k == cm), mp);
            }
            l.addView(mr, lp(MATCH, WRAP, 8));
            l.addView(t("Color", 14, Theme.PRI, 1), lp(MATCH, WRAP, 16));
            l.addView(colorRow(), lp(MATCH, WRAP, 8));
        } else if (i == 4) {
            l.addView(tutIll(120, 60, IconView.OVERLAY, false));
            tutText(l, "Bola flotante", "Un botón que flota sobre tu juego: toca la bola y elige grabar, pausar o tomar una captura. Graba sin abrir la app. Al grabar se guarda por la mitad en el borde, o puedes ocultarla del todo.");
            ballBox = vbox(18);
            ballBox.setBackground(cardBg(Theme.SURF2, 24));
            fillBall(ballBox);
            l.addView(ballBox, lp(MATCH, WRAP, 12));
            l.addView(t("Es opcional: lo puedes cambiar cuando quieras en Ajustes.", 12, Theme.TXT2, 0), lp(MATCH, WRAP, 12));
        } else {
            l.addView(tutIll(200, 190, 0, true));
            tutText(l, "¡Todo listo!", "Toca el botón grande para grabar: verás una cuenta atrás y la grabación sigue aunque cambies de app. Para parar, toca de nuevo o usa la notificación. Todo se puede cambiar en Ajustes.");
            l.addView(t("Hecho por " + CREATOR, 12, Theme.TXT2, 0), lp(WRAP, WRAP, 18));
        }
        tutIn(l);
        sv.addView(l, new ViewGroup.LayoutParams(MATCH, WRAP));
        return sv;
    }

    // ----- paso 1: permisos -----

    void fillTutPerms() {
        if (tutPermList == null) return;
        tutPermList.removeAllViews();
        tutPermRow(IconView.MIC, "Micrófono", "Para grabar tu voz", hasAudio(), 0);
        if (Build.VERSION.SDK_INT >= 33) tutPermRow(IconView.BELL, "Notificaciones", "Para pausar o detener desde la barra", hasNotif(), 1);
        if (Build.VERSION.SDK_INT >= 23) tutPermRow(IconView.OVERLAY, "Mostrar sobre otras apps", "Para la cuenta atrás encima de cualquier app", hasOverlay(), 2);
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 29) tutPermRow(IconView.STORAGE, "Almacenamiento", "Para copiar a la galería", hasStorage(), 3);
        updTutBtn();
    }

    void tutPermRow(int ic, String name, String desc, boolean ok, final int which) {
        LinearLayout r = hbox();
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.setBackground(cardBg(Theme.SURF2, 20));
        r.addView(circle(ic, 40, 20, ok ? Theme.PRI_C : Theme.SURF3, ok ? Theme.ON_PRI_C : Theme.PRI));
        LinearLayout tx = column();
        tx.addView(t(name, 15, Theme.TXT, 1));
        tx.addView(t(desc, 12, Theme.TXT2, 0));
        LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, WRAP, 1);
        txp.leftMargin = dp(12);
        r.addView(tx, txp);
        if (ok) {
            r.addView(icon(IconView.CHECK, 22, Theme.PRI));
        } else {
            TextView bt = t("Permitir", 13, Theme.ON_PRI, 1);
            bt.setGravity(Gravity.CENTER);
            bt.setPadding(dp(14), 0, dp(14), 0);
            bt.setBackground(rip(Theme.PRI, 18));
            bt.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { grantPerm(which); } });
            press(bt);
            r.addView(bt, new LinearLayout.LayoutParams(WRAP, dp(36)));
        }
        tutPermList.addView(r, lp(MATCH, WRAP, tutPermList.getChildCount() == 0 ? 0 : 8));
    }

    /** "Permitir todo": primero los permisos normales de golpe y luego "Mostrar sobre otras apps". */
    void tutPermAll() {
        if (Build.VERSION.SDK_INT >= 23) {
            ArrayList<String> need = new ArrayList<String>();
            boolean stuck = false;
            ArrayList<String> all = new ArrayList<String>();
            if (!hasAudio()) all.add("android.permission.RECORD_AUDIO");
            if (Build.VERSION.SDK_INT >= 33 && !hasNotif() && !notifNeedsSwitch()) all.add(POST_N);
            if (Build.VERSION.SDK_INT < 29 && !hasStorage()) all.add("android.permission.WRITE_EXTERNAL_STORAGE");
            for (int i = 0; i < all.size(); i++) {
                if (blocked(all.get(i))) stuck = true; else need.add(all.get(i));
            }
            if (!need.isEmpty()) {
                SharedPreferences.Editor e = sp.edit();
                for (int i = 0; i < need.size(); i++) e.putBoolean("asked_" + need.get(i), true);
                e.apply();
                if (need.contains(POST_N)) ensureChannel();
                requestPermissions(need.toArray(new String[0]), 12);
                return;
            }
            if (Build.VERSION.SDK_INT >= 33 && notifNeedsSwitch()) { openNotifSettings(); return; }
            if (stuck) { openAppSettings(); return; }
            if (!hasOverlay()) { tutOverlay(); return; }
        }
        fillTutPerms();
    }

    void tutOverlay() {
        sp.edit().putBoolean("ovl_asked", true).apply();
        toast("Activa RecLite y vuelve");
        openOverlaySettings();
    }

    // ----- paso 2: perfil -----

    void fillTutProf() {
        if (tutProfList == null) return;
        tutProfList.removeAllViews();
        int cur = Cfg.matchPreset(sp);
        for (int i = 0; i < Cfg.PRESET_NAMES.length; i++) {
            final int p = i;
            tpv[i] = new ProfView(p, Cfg.PRESET_NAMES[i], Cfg.PRESET_DESC[i], Cfg.PRESET_ICON[i], new View.OnClickListener() {
                public void onClick(View v) {
                    Cfg.applyPreset(sp, p);
                    mineSel = -1;
                    for (int j = 0; j < tpv.length; j++) if (tpv[j] != null) tpv[j].style(j == p, true);
                }
            });
            tpv[i].style(cur == p, false);
            tutProfList.addView(tpv[i].row, lp(MATCH, WRAP, i == 0 ? 0 : 10));
        }
    }

    // ----- paso 3: audio -----

    /** Fila seleccionable de una opción de audio (mismo estilo que las tarjetas de perfil). */
    class AudView {
        LinearLayout row;
        GradientDrawable bg, icBg, ckBg;
        IconView icon, ck;
        TextView name, desc;
        boolean on;

        AudView(String nm, String ds, int icType, View.OnClickListener l) {
            Context cx = MainActivity.this;
            row = hbox();
            row.setPadding(dp(14), dp(14), dp(14), dp(14));
            bg = cardBg(Theme.SURF2, 24);
            row.setBackground(rip(bg, 24, Theme.RIPPLE));

            FrameLayout ic = new FrameLayout(cx);
            icBg = shape(Theme.SURF3, 24);
            ic.setBackground(icBg);
            icon = new IconView(cx, icType, Theme.PRI);
            ic.addView(icon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            row.addView(ic, new LinearLayout.LayoutParams(dp(48), dp(48)));

            LinearLayout mid = column();
            name = t(nm, 16, Theme.TXT, 1);
            desc = t(ds, 12, Theme.TXT2, 0);
            mid.addView(name);
            mid.addView(desc, lp(MATCH, WRAP, 2));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, WRAP, 1);
            mp.leftMargin = dp(14);
            row.addView(mid, mp);

            FrameLayout ckf = new FrameLayout(cx);
            ckBg = new GradientDrawable();
            ckBg.setShape(GradientDrawable.OVAL);
            ckf.setBackground(ckBg);
            ck = new IconView(cx, IconView.CHECK, Theme.ON_PRI);
            ckf.addView(ck, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(26), dp(26));
            cp.leftMargin = dp(10);
            row.addView(ckf, cp);

            row.setOnClickListener(l);
            press(row);
            style(false, false);
        }

        void style(boolean now, boolean animate) {
            int to = now ? Theme.PRI_C : Theme.SURF2, from = now ? Theme.SURF2 : Theme.PRI_C;
            if (animate && now != on) animColor(bg, from, to); else bg.setColor(to);
            name.setTextColor(now ? Theme.ON_PRI_C : Theme.TXT);
            desc.setTextColor(now ? Theme.ON_PRI_C : Theme.TXT2);
            icBg.setColor(now ? Theme.PRI : Theme.SURF3);
            icon.setColor(now ? Theme.ON_PRI : Theme.PRI);
            ckBg.setColor(now ? Theme.PRI : 0);
            ckBg.setStroke(now ? 0 : dp(2), Theme.OUTLINE);
            ck.setAlpha(now ? 1f : 0f);
            if (now && animate && !on) { pop(ck); pop(icon); }
            on = now;
        }
    }

    void fillTutAud() {
        if (tutAudList == null) return;
        tutAudList.removeAllViews();
        int cur = g(Cfg.AUD_I);
        for (int i = 0; i < tav.length; i++) tav[i] = null;
        for (int i = 0; i < Cfg.AUD.length && i < tav.length; i++) {
            if (i >= 2 && Build.VERSION.SDK_INT < 29) continue;   // el sonido interno pide Android 10
            final int a = i;
            tav[i] = new AudView(Cfg.AUD_TITLE[i], Cfg.AUD_DESC[i], Cfg.AUD_ICON[i], new View.OnClickListener() {
                public void onClick(View v) {
                    sp.edit().putInt(Cfg.KEYS[Cfg.AUD_I], a).apply();
                    for (int j = 0; j < tav.length; j++) if (tav[j] != null) tav[j].style(j == a, true);
                    if (a > 0 && !hasAudio()) grantPerm(0);   // el micrófono y el sonido interno piden este permiso
                }
            });
            tav[i].style(cur == i, false);
            tutAudList.addView(tav[i].row, lp(MATCH, WRAP, tutAudList.getChildCount() == 0 ? 0 : 10));
        }
    }

    // ----- paso 4: tema (claro / oscuro / AMOLED + color) -----

    /** 0 claro, 1 oscuro, 2 AMOLED */
    int curMode() { return Theme.AMO ? 2 : (Theme.LIGHT ? 0 : 1); }

    View modeCard(final int k, boolean sel) {
        LinearLayout it = column();
        it.setGravity(Gravity.CENTER_HORIZONTAL);
        it.setPadding(dp(6), dp(10), dp(6), dp(10));
        it.setBackground(rip(cardBg(sel ? Theme.PRI_C : Theme.SURF2, 20), 20, Theme.RIPPLE));
        int[] bg = {0xFFF6F6F8, 0xFF1D1B20, 0xFF000000};
        int[] fg = {0xFF1B1B1F, 0xFFE6E0E9, 0xFFFFFFFF};
        String[] nm = {"Claro", "Oscuro", "AMOLED"};
        FrameLayout sw = new FrameLayout(this);
        GradientDrawable gd = shape(bg[k], 14);
        gd.setStroke(dp(sel ? 2 : 1), sel ? Theme.PRI : 0x66808080);
        sw.setBackground(gd);
        View b1 = new View(this);
        b1.setBackground(shape(fg[k], 3));
        b1.setAlpha(0.75f);
        FrameLayout.LayoutParams l1 = new FrameLayout.LayoutParams(dp(30), dp(6), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        l1.topMargin = dp(12);
        sw.addView(b1, l1);
        View b2 = new View(this);
        b2.setBackground(shape(fg[k], 3));
        b2.setAlpha(0.4f);
        FrameLayout.LayoutParams l2 = new FrameLayout.LayoutParams(dp(20), dp(6), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        l2.topMargin = dp(23);
        sw.addView(b2, l2);
        if (sel) {
            FrameLayout.LayoutParams l3 = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            l3.bottomMargin = dp(6);
            sw.addView(new IconView(this, IconView.CHECK, fg[k]), l3);
        }
        it.addView(sw, new LinearLayout.LayoutParams(dp(64), dp(64)));
        it.addView(t(nm[k], 13, sel ? Theme.ON_PRI_C : Theme.TXT, 1), lp(WRAP, WRAP, 8));
        it.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { applyMode(k); } });
        press(it);
        return it;
    }

    void applyMode(int k) {
        if (k == curMode()) return;
        SharedPreferences.Editor e = sp.edit();
        e.putInt(Cfg.KEYS[Cfg.MOD_I], k == 0 ? 1 : 2);
        e.putInt(Cfg.KEYS[Cfg.AMO_I], k == 2 ? 1 : 0);
        e.apply();
        tutRecreate();
    }

    View colorRow() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int cur = g(Cfg.THM_I);
        for (int i = 0; i < Theme.NAMES.length; i++) {
            final int ti = i;
            boolean sel = i == cur;
            int[] pal = Theme.palette(this, i, Theme.LIGHT);
            LinearLayout it = column();
            it.setGravity(Gravity.CENTER_HORIZONTAL);
            it.setPadding(dp(4), dp(4), dp(4), dp(4));
            FrameLayout swc = new FrameLayout(this);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{pal[4], pal[8]});
            gd.setShape(GradientDrawable.OVAL);
            gd.setStroke(dp(sel ? 3 : 1), sel ? Theme.TXT : Theme.OUTLINE);
            swc.setBackground(gd);
            if (sel) swc.addView(new IconView(this, IconView.CHECK, pal[5]), new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            it.addView(swc, new LinearLayout.LayoutParams(dp(52), dp(52)));
            it.addView(t(i == 0 ? "Automático" : Theme.NAMES[i], 12, sel ? Theme.TXT : Theme.TXT2, 1), lp(WRAP, WRAP, 6));
            it.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (g(Cfg.THM_I) == ti) return;
                    sp.edit().putInt(Cfg.KEYS[Cfg.THM_I], ti).apply();
                    tutRecreate();
                }
            });
            press(it);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(WRAP, WRAP);
            ip.rightMargin = dp(10);
            row.addView(it, ip);
        }
        hs.addView(row);
        return hs;
    }

    /** Recrea la pantalla con los colores nuevos y vuelve al mismo paso del tutorial. */
    void tutRecreate() {
        tutResume = tutIdx;
        fadeRecreate();
    }

    void endTutorial() {
        if (tutRoot == null) return;
        sp.edit().putBoolean("tut_done", true).apply();
        final FrameLayout tr = tutRoot;
        final Runnable after = tutAfter;
        tutRoot = null;
        tutAfter = null;
        tutPermList = null;
        tutProfList = null;
        tutAudList = null;
        if (navView != null) navView.setVisibility(View.VISIBLE);
        tr.animate().alpha(0f).setStartDelay(0).setDuration(260).setInterpolator(Theme.IN)
                .withEndAction(new Runnable() {
                    public void run() {
                        rootF.removeView(tr);
                        if (after != null) after.run();
                    }
                }).start();
    }
}
