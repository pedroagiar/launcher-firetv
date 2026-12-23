package br.launcher.firetv.teste;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.DynamicsProcessing;

/**
 * Baixa o som de todos os apps antes de ele sair pelo HDMI.
 * O volume do sistema é travado no máximo, então aplicamos um ganho negativo na
 * mistura final de áudio (sessão 0).
 */
final class MotorVolume {
    static final int PASSO = 5;
    private static final float FAIXA_DB = 50f;
    private static MotorVolume unico;

    static synchronized MotorVolume get(Context c) {
        if (unico == null) unico = new MotorVolume(c.getApplicationContext());
        return unico;
    }

    private final SharedPreferences prefs;
    private DynamicsProcessing efeito;
    private int nivel;
    private boolean mudo;
    private String erro = "ainda não iniciado";

    private MotorVolume(Context c) {
        prefs = c.getSharedPreferences("volume", Context.MODE_PRIVATE);
        nivel = prefs.getInt("nivel", 100);
    }

    synchronized boolean iniciar() {
        if (efeito != null) return true;
        try {
            DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
                    false, 0, false, 0, false, 0, false)
                    .setInputGainAllChannelsTo(ganho())
                    .build();
            efeito = new DynamicsProcessing(1000, 0, cfg);
            efeito.setEnabled(true);
            erro = null;
            return aplicar();
        } catch (Throwable t) {
            falhar(t);
            return false;
        }
    }

    private float ganho() {
        if (mudo || nivel <= 0) return -100f;
        return FAIXA_DB * (nivel / 100f - 1f);
    }

    private boolean aplicar() {
        try {
            efeito.setInputGainAllChannelsTo(ganho());
            return true;
        } catch (Throwable t) {
            falhar(t);
            return false;
        }
    }

    private void falhar(Throwable t) {
        erro = t.getClass().getSimpleName() + ": " + t.getMessage();
        if (efeito != null) {
            try { efeito.release(); } catch (Throwable ignorado) { }
            efeito = null;
        }
    }

    /** Devolve true se o som foi mesmo alterado. */
    synchronized boolean mudar(int delta) {
        if (!iniciar()) return false;
        mudo = false;
        nivel = Math.max(0, Math.min(100, nivel + delta));
        prefs.edit().putInt("nivel", nivel).apply();
        return aplicar();
    }

    synchronized boolean alternarMudo() {
        if (!iniciar()) return false;
        mudo = !mudo;
        return aplicar();
    }

    synchronized void parar() {
        if (efeito != null) efeito.release();
        efeito = null;
        erro = "desligado";
    }

    synchronized int nivelVisivel() { return mudo ? 0 : nivel; }

    synchronized String estado() {
        if (efeito == null) return "ERRO (" + erro + ")";
        return "ativo, " + (mudo ? "mudo" : nivel + "%")
                + (efeito.hasControl() ? "" : " (outro app assumiu o efeito)");
    }
}
