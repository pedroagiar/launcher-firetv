package br.launcher.firetv;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Recebe os botões do controle em qualquer app: volume e Home. */
public class Servico extends AccessibilityService {
    static volatile boolean ativo;

    private final Handler mao = new Handler(Looper.getMainLooper());
    private final Runnable esconder = this::tirarBarra;
    private final Runnable segurouHome = () -> {
        homeSegurado = true;
        performGlobalAction(GLOBAL_ACTION_HOME);
    };
    private BarraVolume barra;
    private boolean naTela, homeSegurado;

    static SharedPreferences ajustes(Context c) { return c.getSharedPreferences("ajustes", MODE_PRIVATE); }
    static boolean volumeNasSetas(Context c) { return ajustes(c).getBoolean("setas", true); }
    static boolean homeNosso(Context c) { return ajustes(c).getBoolean("home", true); }

    @Override protected void onServiceConnected() {
        ativo = true;
        MotorVolume.get(this).iniciar();
        Registro.add(this, "Serviço ligado. Volume: " + MotorVolume.get(this).estado());
        // Fire Stick acabou de ligar: começa já no nosso launcher.
        if (homeNosso(this) && SystemClock.elapsedRealtime() < 180_000) abrirInicio();
    }

    private void abrirInicio() {
        startActivity(new Intent(this, Inicio.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean baixou = e.getAction() == KeyEvent.ACTION_DOWN;
        if (k == KeyEvent.KEYCODE_HOME) return home(baixou, e.getRepeatCount());

        boolean setas = volumeNasSetas(this);
        boolean mais = k == KeyEvent.KEYCODE_VOLUME_UP || setas && k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD;
        boolean menos = k == KeyEvent.KEYCODE_VOLUME_DOWN || setas && k == KeyEvent.KEYCODE_MEDIA_REWIND;
        boolean mudo = k == KeyEvent.KEYCODE_VOLUME_MUTE || k == KeyEvent.KEYCODE_MUTE;
        if (!mais && !menos && !mudo) return false;
        if (!baixou || mudo && e.getRepeatCount() > 0) return true;

        MotorVolume motor = MotorVolume.get(this);
        boolean ok = mudo ? motor.alternarMudo() : motor.mudar(mais ? MotorVolume.PASSO : -MotorVolume.PASSO);
        if (e.getRepeatCount() == 0) Registro.tecla(this, "serviço", e, ". Volume: " + motor.estado());
        if (ok) mostrarBarra(motor.nivelVisivel());
        return ok;
    }

    /** Toque curto abre o nosso launcher. Segurar abre a tela original da Amazon. */
    private boolean home(boolean baixou, int repeticoes) {
        if (!homeNosso(this)) return false;
        if (baixou) {
            if (repeticoes == 0) {
                homeSegurado = false;
                mao.postDelayed(segurouHome, 700);
            }
        } else {
            mao.removeCallbacks(segurouHome);
            if (!homeSegurado) {
                Registro.add(this, "Home: abrindo o launcher");
                abrirInicio();
            }
        }
        return true;
    }

    private void mostrarBarra(int nivel) {
        if (barra == null) barra = new BarraVolume(this);
        barra.setNivel(nivel);
        if (!naTela) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    Ui.px(this, 480), Ui.px(this, 88),
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = Ui.px(this, 64);
            try {
                ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(barra, lp);
                naTela = true;
            } catch (RuntimeException ex) {
                Registro.add(this, "A barra não abriu: " + ex);
            }
        }
        mao.removeCallbacks(esconder);
        mao.postDelayed(esconder, 1800);
    }

    private void tirarBarra() {
        if (!naTela) return;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(barra);
        naTela = false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        ativo = false;
        mao.removeCallbacksAndMessages(null);
        tirarBarra();
        MotorVolume.get(this).parar();
        Registro.add(this, "Serviço desligado");
        super.onDestroy();
    }
}
