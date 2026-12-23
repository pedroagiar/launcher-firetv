package br.launcher.firetv.teste;

import android.content.Context;
import android.util.Log;
import android.view.KeyEvent;

import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** Guarda o que aconteceu no teste: aparece na tela e vai para um arquivo. */
final class Registro {
    private static final int MAX = 400;
    private static final ArrayDeque<String> linhas = new ArrayDeque<>();
    static volatile String ultimaTecla = "nenhuma ainda";
    static volatile Runnable aoMudar;

    static synchronized void add(Context c, String texto) {
        String hora = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
        linhas.addLast(hora + "  " + texto);
        while (linhas.size() > MAX) linhas.removeFirst();
        Log.i("LauncherTeste", texto);
        try (FileOutputStream f = c.openFileOutput("relatorio.txt", Context.MODE_PRIVATE)) {
            f.write(String.join("\n", linhas).concat("\n").getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.w("LauncherTeste", "relatório não gravado", e);
        }
        Runnable r = aoMudar;
        if (r != null) r.run();
    }

    static void tecla(Context c, String origem, KeyEvent e, String efeito) {
        String nome = KeyEvent.keyCodeToString(e.getKeyCode()).replace("KEYCODE_", "");
        ultimaTecla = nome + " (" + e.getKeyCode() + "), via " + origem;
        add(c, "Tecla " + ultimaTecla + ", scan " + e.getScanCode() + efeito);
    }

    static synchronized String ultimas(int n) {
        StringBuilder s = new StringBuilder();
        int pular = Math.max(0, linhas.size() - n), i = 0;
        for (String l : linhas) if (i++ >= pular) s.append(l).append('\n');
        return s.toString();
    }

    private Registro() { }
}
