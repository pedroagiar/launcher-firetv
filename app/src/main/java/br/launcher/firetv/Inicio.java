package br.launcher.firetv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static android.widget.LinearLayout.LayoutParams.MATCH_PARENT;
import static android.widget.LinearLayout.LayoutParams.WRAP_CONTENT;

/** A tela inicial, igual ao desenho aprovado, e a notícia aberta. */
public class Inicio extends Activity {
    private static final long INTERVALO = 10 * 60_000;

    private final Handler mao = new Handler(Looper.getMainLooper());
    private final ExecutorService rede = Executors.newSingleThreadExecutor();
    private final Runnable relogio = this::bater;
    private Dados dados;
    private long ultimaBusca = -INTERVALO;
    private boolean buscando;

    private View telaInicial;
    private View telaNoticia;
    private TextView hora, dia, temp, frase;
    private ImageView iconeTempo;
    private final Linha[] linhas = new Linha[3];
    private final Bloco[] blocos = new Bloco[Apps.NOMES.length];
    private final Apps.App[] apps = new Apps.App[Apps.NOMES.length];
    private Painel painel;
    private TextView nTitulo, nLead, nFonte;
    private Qr qr;
    private int aberta = -1;
    private View escuro;
    private ImageView repouso;
    private final Runnable conferirRepouso = this::escurecerSePreciso;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dados = new Dados(getApplicationContext());
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackground(new Ui.Planos());
        telaInicial = montarInicio();
        telaNoticia = montarNoticia();
        telaNoticia.setVisibility(View.GONE);
        raiz.addView(telaInicial);
        raiz.addView(telaNoticia);
        escuro = new View(this);
        escuro.setBackgroundColor(0xFF000000);
        escuro.setFocusable(true);
        escuro.setVisibility(View.GONE);
        raiz.addView(escuro);
        setContentView(raiz);
        linhas[0].requestFocus();
    }

    @Override protected void onStart() {
        super.onStart();
        Dados.acertarFuso();
        carregarApps();
        mostrarDados();
        bater();
        painel.ligar();
    }

    @Override protected void onResume() {
        super.onResume();
        if (Servico.chamadoEm > 0) {
            Registro.add(this, "Launcher de volta em " + (SystemClock.elapsedRealtime() - Servico.chamadoEm) + " ms");
            Servico.chamadoEm = 0;
        }
    }

    @Override protected void onStop() {
        mao.removeCallbacks(relogio);
        mao.removeCallbacks(conferirRepouso);
        clarear();
        painel.desligar();
        super.onStop();
    }

    @Override protected void onDestroy() {
        rede.shutdownNow();
        super.onDestroy();
    }

    /** Home apertado com o launcher já aberto: volta ao começo. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        fechar();
        linhas[0].requestFocus();
    }

    // ---------- repouso

    private void repousar() {
        boolean ok = Servico.repousar();
        Registro.add(this, "Repouso pedido: " + (ok ? "aceito" : "recusado"));
        // Se em 2,5 s o aparelho não dormiu, ao menos a tela fica toda preta.
        mao.postDelayed(conferirRepouso, ok ? 2500 : 0);
    }

    private void escurecerSePreciso() {
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        Registro.add(this, "O aparelho não dormiu. Tela preta no lugar.");
        escuro.setVisibility(View.VISIBLE);
        escuro.requestFocus();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // sem protetor de tela por cima
    }

    private void clarear() {
        if (escuro.getVisibility() != View.VISIBLE) return;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        escuro.setVisibility(View.GONE);
        repouso.requestFocus();
    }

    /** Com a tela preta, qualquer botão só acende de novo. */
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (escuro.getVisibility() == View.VISIBLE) {
            if (e.getAction() == KeyEvent.ACTION_UP) clarear();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override public void onBackPressed() {
        if (aberta >= 0) fechar(); // na tela inicial, Voltar não faz nada
    }

    @Override public boolean onKeyUp(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_MENU && aberta < 0) {
            startActivity(new Intent(this, TodosApps.class));
            return true;
        }
        return super.onKeyUp(k, e);
    }

    // ---------- dados

    private void bater() {
        Dados.acertarFuso();
        Date d = new Date();
        hora.setText(new SimpleDateFormat("HH:mm", Dados.BR).format(d));
        dia.setText(Clima.maiuscula(new SimpleDateFormat("EEEE, d 'de' MMMM", Dados.BR).format(d)));
        if (d.getMinutes() % 5 == 0) mostrarDados(); // "há 12 min" e a hora da previsão
        if (!buscando && SystemClock.elapsedRealtime() - ultimaBusca >= INTERVALO) buscar();
        mao.removeCallbacks(relogio);
        mao.postDelayed(relogio, 60_000 - System.currentTimeMillis() % 60_000 + 50);
    }

    private void buscar() {
        buscando = true;
        rede.execute(() -> {
            dados.atualizar();
            mao.post(() -> {
                buscando = false;
                ultimaBusca = SystemClock.elapsedRealtime();
                mostrarDados();
            });
        });
    }

    private void mostrarDados() {
        for (int i = 0; i < linhas.length; i++) linhas[i].mostrar(dados.noticia(i));
        Clima c = null;
        JSONObject j = dados.ler("clima");
        try {
            if (j != null) c = new Clima(j, new Date());
        } catch (JSONException e) {
            Registro.add(this, "Clima: " + e.getMessage());
        }
        temp.setText(c == null ? "" : c.agora);
        frase.setText(c == null ? "" : c.curto);
        if (c == null) iconeTempo.setImageDrawable(null);
        else iconeTempo.setImageResource(c.icone);
        painel.setDados(dados, c);
    }

    private void carregarApps() {
        List<Apps.App> todos = Apps.todos(this);
        for (int i = 0; i < blocos.length; i++) {
            apps[i] = Apps.doBloco(this, i, todos);
            blocos[i].mostrar(apps[i] == null ? Apps.NOMES[i] : apps[i].nome, apps[i]);
        }
    }

    // ---------- tela inicial

    private int px(float v) { return Ui.px(this, v); }

    private View montarInicio() {
        LinearLayout t = Ui.pilha(this, true);
        t.setPadding(px(96), px(64), px(96), px(64));

        LinearLayout topo = Ui.pilha(this, false);
        LinearLayout esq = Ui.pilha(this, true);
        hora = Ui.numeros(Ui.texto(this, "", 128, 600, Ui.BRANCO));
        hora.setLetterSpacing(-0.04f);
        hora.setGravity(Gravity.CENTER_VERTICAL);
        esq.addView(hora, Ui.lp(WRAP_CONTENT, px(128)));
        dia = Ui.texto(this, "", 32, 400, Ui.CINZA);
        dia.setPadding(0, px(20), 0, 0);
        esq.addView(dia);
        topo.addView(esq, Ui.lp(0, WRAP_CONTENT, 1));
        LinearLayout dir = Ui.pilha(this, true);
        dir.setGravity(Gravity.END);
        LinearLayout agora = Ui.pilha(this, false);
        agora.setGravity(Gravity.CENTER_VERTICAL);
        iconeTempo = new ImageView(this);
        agora.addView(iconeTempo, Ui.lp(px(76), px(76)));
        temp = Ui.texto(this, "", 88, 500, Ui.BRANCO);
        temp.setLetterSpacing(-0.03f);
        temp.setPadding(px(24), 0, 0, 0);
        agora.addView(temp);
        dir.addView(agora, Ui.lp(WRAP_CONTENT, px(128)));
        frase = Ui.texto(this, "", 32, 400, Ui.CINZA);
        frase.setPadding(0, px(20), 0, 0);
        dir.addView(frase);
        LinearLayout.LayoutParams rl = Ui.lp(px(88), px(88));
        rl.topMargin = px(20);
        rl.rightMargin = px(56);
        repouso = new ImageView(this);
        repouso.setImageResource(R.drawable.ic_repouso);
        repouso.setContentDescription("Repouso");
        repouso.setPadding(px(22), px(22), px(22), px(22));
        repouso.setFocusable(true);
        repouso.setClickable(true);
        repouso.setOnClickListener(v -> repousar());
        View.OnFocusChangeListener rf = (v, tem) -> {
            v.setBackground(Ui.caixa(this, tem ? Ui.BRANCO : Ui.BLOCO, 44));
            repouso.setColorFilter(tem ? 0xFF000000 : Ui.BRANCO);
        };
        rf.onFocusChange(repouso, false);
        repouso.setOnFocusChangeListener(rf);
        topo.addView(repouso, rl);
        topo.addView(dir);
        t.addView(topo, Ui.lp(MATCH_PARENT, WRAP_CONTENT));

        t.addView(Ui.vazio(this), Ui.lp(0, 0, 1));
        LinearLayout meio = Ui.pilha(this, false);
        meio.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout noticias = Ui.pilha(this, true);
        for (int i = 0; i < linhas.length; i++) {
            int n = i;
            linhas[i] = new Linha(this);
            linhas[i].setOnClickListener(v -> abrir(n));
            LinearLayout.LayoutParams lp = Ui.lp(MATCH_PARENT, WRAP_CONTENT);
            if (i > 0) lp.topMargin = px(8);
            noticias.addView(linhas[i], lp);
        }
        LinearLayout.LayoutParams nl = Ui.lp(0, WRAP_CONTENT, 1);
        nl.leftMargin = -px(32);
        meio.addView(noticias, nl);
        painel = new Painel(this);
        LinearLayout.LayoutParams pl = Ui.lp(px(584), WRAP_CONTENT);
        pl.leftMargin = px(64);
        pl.rightMargin = -px(32);
        meio.addView(painel, pl);
        t.addView(meio, Ui.lp(MATCH_PARENT, WRAP_CONTENT));
        // Para cima, tanto das notícias quanto do painel, chega ao botão de repouso.
        repouso.setId(View.generateViewId());
        painel.setId(View.generateViewId());
        linhas[0].setId(View.generateViewId());
        linhas[0].setNextFocusUpId(repouso.getId());
        painel.setNextFocusUpId(repouso.getId());
        repouso.setNextFocusDownId(painel.getId());
        repouso.setNextFocusLeftId(linhas[0].getId());
        t.addView(Ui.vazio(this), Ui.lp(0, 0, 1));

        LinearLayout fila = Ui.pilha(this, false);
        int largura = (px(1728) - 6 * px(24)) / 7;
        for (int i = 0; i < blocos.length; i++) {
            int n = i;
            blocos[i] = new Bloco(this);
            blocos[i].setOnClickListener(v -> abrirApp(n));
            blocos[i].setOnLongClickListener(v -> {
                startActivity(new Intent(this, TodosApps.class).putExtra("bloco", n));
                return true;
            });
            LinearLayout.LayoutParams lp = Ui.lp(largura, largura * 9 / 16);
            if (i > 0) lp.leftMargin = px(24);
            fila.addView(blocos[i], lp);
        }
        t.addView(fila);
        return t;
    }

    private void abrirApp(int i) {
        if (apps[i] != null) Apps.abrir(this, apps[i]);
        else Toast.makeText(this, "Não achei " + Apps.NOMES[i] + ". Segure OK para escolher o app deste lugar.",
                Toast.LENGTH_LONG).show();
    }

    /** "Economia" em destaque, seguido da fonte e da hora. */
    private static CharSequence tema(JSONObject n) {
        SpannableString s = new SpannableString(n.optString("tema") + "   " + Dados.fonte(n));
        s.setSpan(new StyleSpan(Typeface.BOLD), 0, n.optString("tema").length(), 0);
        return s;
    }

    /** Uma manchete na tela inicial. */
    private static final class Linha extends LinearLayout {
        private final TextView titulo, fonte;

        Linha(Context c) {
            super(c);
            setOrientation(VERTICAL);
            setFocusable(true);
            setClickable(true);
            setPadding(Ui.px(c, 32), Ui.px(c, 22), Ui.px(c, 32), Ui.px(c, 22));
            titulo = Ui.linhas(Ui.texto(c, "Buscando notícias…", 36, 600, Ui.BRANCO), 2);
            titulo.setLetterSpacing(-0.02f);
            titulo.setLineSpacing(0, 1.02f);
            addView(titulo);
            fonte = Ui.texto(c, "", 26, 400, Ui.CINZA);
            fonte.setPadding(0, Ui.px(c, 8), 0, 0);
            addView(fonte);
        }

        void mostrar(JSONObject n) {
            if (n == null) return;
            titulo.setText(n.optString("titulo"));
            fonte.setText(tema(n));
        }

        @Override protected void onFocusChanged(boolean tem, int d, android.graphics.Rect r) {
            super.onFocusChanged(tem, d, r);
            setBackground(tem ? Ui.caixa(getContext(), Ui.BRANCO, 28) : null);
            titulo.setTextColor(tem ? 0xFF000000 : Ui.BRANCO);
            fonte.setTextColor(tem ? Ui.CINZA_NO_BRANCO : Ui.CINZA);
        }
    }

    // ---------- notícia aberta

    private View montarNoticia() {
        LinearLayout t = Ui.pilha(this, false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(px(96), px(64), px(96), px(64));
        LinearLayout txt = Ui.pilha(this, true);
        nTitulo = Ui.linhas(Ui.texto(this, "", 72, 600, Ui.BRANCO), 5);
        nTitulo.setLetterSpacing(-0.03f);
        nTitulo.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
        txt.addView(nTitulo);
        nLead = Ui.linhas(Ui.texto(this, "", 38, 400, Ui.CLARO), 6);
        nLead.setLineSpacing(0, 1.2f);
        nLead.setPadding(0, px(36), 0, 0);
        txt.addView(nLead);
        nFonte = Ui.texto(this, "", 30, 400, Ui.CINZA);
        nFonte.setPadding(0, px(36), 0, 0);
        txt.addView(nFonte);
        t.addView(txt, Ui.lp(0, WRAP_CONTENT, 1));
        LinearLayout lado = Ui.pilha(this, true);
        lado.setGravity(Gravity.CENTER_HORIZONTAL);
        qr = new Qr(this);
        lado.addView(qr, Ui.lp(px(304), px(304)));
        TextView leg = Ui.texto(this, "Ler no celular", 28, 400, Ui.CINZA);
        leg.setPadding(0, px(24), 0, 0);
        lado.addView(leg);
        LinearLayout.LayoutParams lp = Ui.lp(px(304), WRAP_CONTENT);
        lp.leftMargin = px(140);
        t.addView(lado, lp);

        FrameLayout f = new FrameLayout(this);
        f.setFocusable(true);
        f.addView(t);
        TextView voltar = Ui.texto(this, "‹  Voltar", 30, 400, Ui.CINZA);
        voltar.setPadding(px(96), px(76), 0, 0);
        f.addView(voltar, new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        return f;
    }

    private void abrir(int i) {
        JSONObject n = dados.noticia(i);
        if (n == null) return;
        aberta = i;
        nTitulo.setText(n.optString("titulo"));
        nLead.setText(n.optString("lead"));
        nLead.setVisibility(n.optString("lead").isEmpty() ? View.GONE : View.VISIBLE);
        nFonte.setText(tema(n));
        qr.setLink(n.optString("link"));
        telaInicial.setVisibility(View.GONE);
        telaNoticia.setVisibility(View.VISIBLE);
        telaNoticia.requestFocus();
    }

    private void fechar() {
        if (aberta < 0) return;
        telaNoticia.setVisibility(View.GONE);
        telaInicial.setVisibility(View.VISIBLE);
        linhas[aberta].requestFocus();
        aberta = -1;
    }
}
