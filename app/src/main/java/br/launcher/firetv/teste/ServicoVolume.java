package br.launcher.firetv.teste;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Recebe as teclas do controle em qualquer app e mostra a barra de volume. */
public class ServicoVolume extends AccessibilityService {
    static volatile boolean ativo;

    private final Handler mao = new Handler(Looper.getMainLooper());
    private final Runnable esconder = this::tirarBarra;
    private BarraVolume barra;
    private boolean naTela;
    private CharSequence appAtual = "";

    static boolean usarSetas(Context c) {
        return c.getSharedPreferences("volume", MODE_PRIVATE).getBoolean("setas", false);
    }

    @Override protected void onServiceConnected() {
        ativo = true;
        MotorVolume.get(this).iniciar();
        Registro.add(this, "Serviço ligado. Volume: " + MotorVolume.get(this).estado());
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        MotorVolume motor = MotorVolume.get(this);
        int k = e.getKeyCode();
        boolean setas = usarSetas(this);
        boolean mais = k == KeyEvent.KEYCODE_VOLUME_UP || setas && k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD;
        boolean menos = k == KeyEvent.KEYCODE_VOLUME_DOWN || setas && k == KeyEvent.KEYCODE_MEDIA_REWIND;
        boolean mudo = k == KeyEvent.KEYCODE_VOLUME_MUTE || k == KeyEvent.KEYCODE_MUTE;

        if (!mais && !menos && !mudo) {
            // Só registra teclas soltas enquanto a tela de teste está aberta.
            if (TelaTeste.visivel && e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0)
                Registro.tecla(this, "serviço", e, "");
            return false;
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN) return true;
        if (mudo && e.getRepeatCount() > 0) return true;

        boolean ok = mudo ? motor.alternarMudo() : motor.mudar(mais ? MotorVolume.PASSO : -MotorVolume.PASSO);
        if (e.getRepeatCount() == 0)
            Registro.tecla(this, "serviço", e, ". Em " + appAtual + ". Volume: " + motor.estado());
        if (ok) mostrarBarra(motor.nivelVisivel());
        return ok;
    }

    private void mostrarBarra(int nivel) {
        if (TelaTeste.visivel) return; // a tela de teste já tem a sua barra
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (barra == null) barra = new BarraVolume(this);
        barra.setNivel(nivel);
        if (!naTela) {
            int largura = getResources().getDisplayMetrics().widthPixels;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    largura / 4, largura * 88 / 1920,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = largura * 64 / 1920;
            try {
                wm.addView(barra, lp);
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

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() != null && !getPackageName().contentEquals(e.getPackageName()) || TelaTeste.visivel)
            appAtual = e.getPackageName() == null ? "" : e.getPackageName();
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        ativo = false;
        mao.removeCallbacks(esconder);
        tirarBarra();
        MotorVolume.get(this).parar();
        Registro.add(this, "Serviço desligado");
        super.onDestroy();
    }
}
