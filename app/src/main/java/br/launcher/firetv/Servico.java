package br.launcher.firetv;

import android.accessibilityservice.AccessibilityService;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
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

    private static Servico vivo;
    /** A pessoa pediu a tela da Amazon: não puxa de volta enquanto ela estiver nela. */
    private static boolean amazonLiberada;
    /** Quando a tela da Amazon apareceu, para medir a volta. */
    static long chamadoEm;
    private String telaOriginal = "";

    static SharedPreferences ajustes(Context c) { return c.getSharedPreferences("ajustes", MODE_PRIVATE); }
    static boolean volumeNasSetas(Context c) { return ajustes(c).getBoolean("setas", true); }
    static boolean homeNosso(Context c) { return ajustes(c).getBoolean("home", true); }

    @Override protected void onServiceConnected() {
        Dados.acertarFuso();
        ativo = true;
        vivo = this;
        ResolveInfo r = getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        if (r != null) telaOriginal = r.activityInfo.packageName;
        Registro.add(this, "Tela inicial original: " + telaOriginal);
        garantirAlarmeRapido();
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

    /**
     * O Fire OS não entrega o botão Home aos apps. Então, quando a tela da Amazon
     * aparece, chamamos a nossa por cima.
     */
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null) return;
        String pacote = e.getPackageName().toString(), classe = String.valueOf(e.getClassName());
        if (pacote.equals(telaOriginal) || pacote.equals("com.amazon.tv.launcher")) {
            Registro.add(this, "Tela original na frente: " + pacote + " " + classe);
            boolean menuRapido = classe.matches("(?i).*(dialog|hud|quick|popup|menu).*");
            if (homeNosso(this) && !amazonLiberada && !menuRapido) chamarInicio();
        } else if (!pacote.equals(getPackageName()) && !pacote.equals("com.android.systemui")) {
            amazonLiberada = false;
            alarme().cancel(pedido());
        }
    }

    /**
     * Logo depois do Home, o Android segura por 5 segundos as telas abertas por apps.
     * Um alarme é disparado pelo próprio sistema, que não tem essa trava.
     * O instalar.sh zera a espera mínima dos alarmes (min_futurity).
     */
    private void chamarInicio() {
        garantirAlarmeRapido();
        chamadoEm = SystemClock.elapsedRealtime();
        alarme().setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, chamadoEm, pedido());
    }

    /** O sistema pode apagar o ajuste do instalar.sh. A permissão para regravar também vem de lá. */
    private void garantirAlarmeRapido() {
        String chave = "alarm_manager_constants", v = Settings.Global.getString(getContentResolver(), chave);
        if (v != null && ("," + v + ",").contains(",min_futurity=0,")) return;
        try {
            Settings.Global.putString(getContentResolver(), chave,
                    v == null || v.isEmpty() ? "min_futurity=0" : v + ",min_futurity=0");
            Registro.add(this, "Alarme rápido regravado");
        } catch (SecurityException e) {
            Registro.add(this, "Sem permissão para o alarme rápido: a volta leva 5 s");
        }
    }

    private AlarmManager alarme() { return (AlarmManager) getSystemService(ALARM_SERVICE); }

    private PendingIntent pedido() {
        return PendingIntent.getActivity(this, 1, new Intent(this, Inicio.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void abrirAmazon(Context c) {
        amazonLiberada = true;
        c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Põe o Fire Stick para dormir. Devolve false se o serviço não estiver ligado. */
    static boolean repousar() {
        return vivo != null && vivo.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        ativo = false;
        vivo = null;
        alarme().cancel(pedido());
        mao.removeCallbacksAndMessages(null);
        tirarBarra();
        MotorVolume.get(this).parar();
        Registro.add(this, "Serviço desligado");
        super.onDestroy();
    }
}
