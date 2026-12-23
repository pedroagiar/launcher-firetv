package br.launcher.firetv.teste;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Arrays;
import java.util.List;

/** Tela única do app de teste: botões à esquerda, o que aconteceu à direita. */
public class TelaTeste extends Activity {
    static volatile boolean visivel;

    private BarraVolume barra;
    private TextView estado, log;
    private Button setas;
    private SharedPreferences prefs;
    private AudioTrack som;
    private boolean testandoFontes;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("volume", MODE_PRIVATE);
        MotorVolume.get(this).iniciar();

        LinearLayout raiz = new LinearLayout(this);
        raiz.setBackgroundColor(0xFF121214);
        raiz.setPadding(dp(48), dp(30), dp(48), dp(30));

        LinearLayout esq = coluna();
        esq.addView(texto("Teste do Launcher", 26, 0xFFF5F5F7, true));
        espaco(esq, 14);
        botao(esq, "Tocar som de teste", v -> tocar());
        botao(esq, "Abrir Netflix", v -> abrirNetflix());
        setas = botao(esq, "", v -> {
            prefs.edit().putBoolean("setas", !ServicoVolume.usarSetas(this)).apply();
            atualizar();
        });
        botao(esq, "Testar notícias e dados", v -> testarFontes());
        botao(esq, "Listar apps instalados", v -> listarApps());
        raiz.addView(esq, new LinearLayout.LayoutParams(dp(290), LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout dir = coluna();
        dir.setPadding(dp(40), 0, 0, 0);
        barra = new BarraVolume(this);
        dir.addView(barra, new LinearLayout.LayoutParams(dp(240), dp(44)));
        espaco(dir, 12);
        estado = texto("", 15, 0xFFF5F5F7, false);
        dir.addView(estado);
        espaco(dir, 12);
        log = texto("", 11, 0xFFA1A1A6, false);
        log.setGravity(Gravity.BOTTOM);
        dir.addView(log, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        raiz.addView(dir, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        setContentView(raiz);
        esq.getChildAt(2).requestFocus();

        if (b == null) diagnostico();
    }

    @Override protected void onResume() {
        super.onResume();
        visivel = true;
        Registro.aoMudar = () -> runOnUiThread(this::atualizar);
        atualizar();
    }

    @Override protected void onPause() {
        visivel = false;
        Registro.aoMudar = null;
        super.onPause();
    }

    @Override protected void onDestroy() {
        pararSom();
        super.onDestroy();
    }

    /** A própria tela também ouve os botões, para sabermos por onde eles chegam. */
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean mais = k == KeyEvent.KEYCODE_VOLUME_UP, menos = k == KeyEvent.KEYCODE_VOLUME_DOWN;
        // Tecla de volume que chega aqui não passou pelo serviço, então tratamos na tela.
        if (e.getAction() == KeyEvent.ACTION_DOWN && (mais || menos || !ServicoVolume.ativo)) {
            if (mais || menos) MotorVolume.get(this).mudar(mais ? MotorVolume.PASSO : -MotorVolume.PASSO);
            if (e.getRepeatCount() == 0) Registro.tecla(this, "tela", e, "");
            atualizar();
        }
        return mais || menos || super.dispatchKeyEvent(e);
    }

    private void atualizar() {
        MotorVolume m = MotorVolume.get(this);
        barra.setNivel(m.nivelVisivel());
        setas.setText(ServicoVolume.usarSetas(this) ? "Volume em « e »: ligado" : "Volume em « e »: desligado");
        estado.setText("Controle do som: " + m.estado()
                + "\nBotões fora deste app: " + (ServicoVolume.ativo ? "ligado" : "DESLIGADO (rode o instalar.sh)")
                + "\nÚltima tecla: " + Registro.ultimaTecla);
        log.setText(Registro.ultimas(16));
    }

    private void diagnostico() {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        Registro.add(this, "Aparelho: " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + ", " + Build.DISPLAY);
        Registro.add(this, "Volume do sistema travado: " + (am.isVolumeFixed() ? "sim" : "não") + ", "
                + am.getStreamVolume(AudioManager.STREAM_MUSIC) + " de " + am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            Registro.add(this, "Saída de áudio tipo " + d.getType() + " (" + d.getProductName() + "), formatos "
                    + Arrays.toString(d.getEncodings()));
        Registro.add(this, "Controle do som: " + MotorVolume.get(this).estado());
    }

    private void tocar() {
        pararSom();
        int taxa = 48000, n = taxa * 6;
        short[] onda = new short[n];
        double[] notas = {261.63, 329.63, 392.0, 523.25};
        int trecho = taxa / 2;
        for (int i = 0; i < n; i++) {
            double t = (i % trecho) / (double) taxa;
            double env = Math.min(1, t * 60) * Math.exp(-3 * t);
            onda[i] = (short) (9000 * env * Math.sin(2 * Math.PI * notas[(i / trecho) % notas.length] * t));
        }
        som = new AudioTrack(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                new AudioFormat.Builder().setSampleRate(taxa).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                n * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE);
        som.write(onda, 0, n);
        som.play();
        Registro.add(this, "Som de teste por 6 segundos. Aperte + e − e ouça se muda.");
    }

    private void pararSom() {
        if (som != null) som.release();
        som = null;
    }

    private void abrirNetflix() {
        Intent i = getPackageManager().getLeanbackLaunchIntentForPackage("com.netflix.ninja");
        if (i == null) i = getPackageManager().getLaunchIntentForPackage("com.netflix.ninja");
        if (i == null) {
            Registro.add(this, "Netflix não encontrada com o nome esperado. Use a lista de apps.");
            return;
        }
        Registro.add(this, "Abrindo a Netflix");
        startActivity(i);
    }

    private void testarFontes() {
        if (testandoFontes) return;
        testandoFontes = true;
        Registro.add(this, "Testando notícias e dados...");
        new Thread(() -> {
            for (Fontes.Fonte f : Fontes.TODAS) Registro.add(getApplicationContext(), f.testar());
            Registro.add(getApplicationContext(), "Fim do teste de dados");
            runOnUiThread(() -> testandoFontes = false);
        }).start();
    }

    private void listarApps() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0);
        Registro.add(this, apps.size() + " apps de TV:");
        for (ResolveInfo r : apps)
            Registro.add(this, "  " + r.loadLabel(pm) + " = " + r.activityInfo.packageName
                    + (r.activityInfo.loadBanner(pm) != null ? " (tem imagem oficial)" : " (sem imagem 16:9)"));
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout coluna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void espaco(LinearLayout l, int h) {
        l.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, dp(h)));
    }

    private TextView texto(String s, int sp, int cor, boolean forte) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(cor);
        t.setLineSpacing(0, 1.2f);
        if (forte) t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        return t;
    }

    private Button botao(LinearLayout l, String s, android.view.View.OnClickListener acao) {
        Button b = new Button(this, null, 0);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(18), 0, dp(18), 0);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(acao);
        android.view.View.OnFocusChangeListener foco = (v, tem) -> {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(14));
            g.setColor(tem ? 0xFFF5F5F7 : 0xFF2C2C2F);
            v.setBackground(g);
            ((Button) v).setTextColor(tem ? Color.BLACK : 0xFFF5F5F7);
        };
        foco.onFocusChange(b, false);
        b.setOnFocusChangeListener(foco);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.bottomMargin = dp(10);
        l.addView(b, lp);
        return b;
    }
}
