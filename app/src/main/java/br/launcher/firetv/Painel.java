package br.launcher.firetv;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import static android.widget.LinearLayout.LayoutParams.MATCH_PARENT;
import static android.widget.LinearLayout.LayoutParams.WRAP_CONTENT;

/** Economia, Hoje e Próximos dias no mesmo espaço, trocando a cada 10 segundos. */
final class Painel extends LinearLayout {
    private static final String[] TITULOS = {"Economia", "Hoje", "Próximos dias"};
    private static final long TROCA = 10_000;

    private final TextView titulo;
    private final TextView seta;
    private final View[] pontos = new View[TITULOS.length];
    private final LinearLayout corpo;
    private final Runnable girar = this::proximo;
    private Dados dados;
    private Clima clima;
    private int pagina;

    Painel(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setFocusable(true);
        setClickable(true);
        setPadding(px(32), px(24), px(32), px(28));
        setOnClickListener(v -> proximo());

        LinearLayout topo = Ui.pilha(c, false);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        titulo = Ui.texto(c, "", 32, 600, Ui.BRANCO);
        topo.addView(titulo, Ui.lp(0, WRAP_CONTENT, 1));
        for (int i = 0; i < pontos.length; i++) {
            pontos[i] = new View(c);
            LayoutParams lp = Ui.lp(px(12), px(12));
            lp.leftMargin = px(16);
            topo.addView(pontos[i], lp);
        }
        seta = Ui.texto(c, "›", 44, 400, Ui.CINZA);
        seta.setPadding(px(22), 0, 0, px(6));
        topo.addView(seta);
        LayoutParams lp = Ui.lp(MATCH_PARENT, px(48));
        lp.bottomMargin = px(16);
        addView(topo, lp);

        corpo = Ui.pilha(c, true);
        addView(corpo, Ui.lp(MATCH_PARENT, px(372)));
    }

    private int px(float v) { return Ui.px(getContext(), v); }

    void setDados(Dados d, Clima c) {
        dados = d;
        clima = c;
        desenhar();
    }

    void ligar() {
        removeCallbacks(girar);
        postDelayed(girar, TROCA);
    }

    void desligar() { removeCallbacks(girar); }

    private void proximo() {
        pagina = (pagina + 1) % TITULOS.length;
        desenhar();
        ligar();
    }

    /** Direita ou OK avança. Esquerda volta para as notícias. */
    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (e.getRepeatCount() == 0) proximo();
            return true;
        }
        return super.onKeyDown(k, e);
    }

    @Override protected void onFocusChanged(boolean tem, int d, android.graphics.Rect r) {
        super.onFocusChanged(tem, d, r);
        setBackground(tem ? Ui.caixa(getContext(), Ui.BLOCO, 36) : null);
        seta.setTextColor(tem ? Ui.BRANCO : Ui.CINZA);
    }

    private void desenhar() {
        titulo.setText(TITULOS[pagina]);
        for (int i = 0; i < pontos.length; i++)
            pontos[i].setBackground(Ui.caixa(getContext(), i == pagina ? Ui.BRANCO : Ui.PONTO, 6));
        corpo.removeAllViews();
        if (dados == null) return;
        if (pagina == 0) economia();
        else if (clima == null) corpo.addView(Ui.texto(getContext(), "Previsão indisponível no momento.", 30, 400, Ui.CINZA));
        else if (pagina == 1) hoje();
        else semana();
    }

    private void economia() {
        linhaEconomia("Dólar", "dolar", "R$ ", 2);
        linhaEconomia("Euro", "euro", "R$ ", 2);
        linhaEconomia("Ibovespa", "ibovespa", "", 0);
        JSONObject s = dados.ler("selic");
        linhaEconomia("Selic", s == null ? null : Dados.numero(s.optDouble("valor"), 2) + "%", "ao ano", Ui.CINZA);
        linhaEconomia("Bitcoin", "bitcoin", "R$ ", 0);
        linhaEconomia("Ethereum", "ethereum", "R$ ", 0);
    }

    private void linhaEconomia(String nome, String chave, String antes, int casas) {
        JSONObject o = dados.ler(chave);
        if (o == null) {
            linhaEconomia(nome, null, "", Ui.CINZA);
            return;
        }
        double p = o.optDouble("pct", 0);
        boolean zero = Math.abs(p) < 0.05;
        linhaEconomia(nome, antes + Dados.numero(o.optDouble("valor"), casas),
                (zero ? "" : p > 0 ? "+" : "−") + Dados.numero(Math.abs(p), 1) + "%",
                zero ? Ui.CINZA : p > 0 ? Ui.SOBE : Ui.DESCE);
    }

    private void linhaEconomia(String nome, String valor, String lado, int cor) {
        if (valor == null && nome.equals("Ibovespa")) return; // só aparece com a chave da brapi
        LinearLayout l = linha(62);
        l.addView(Ui.texto(getContext(), nome, 30, 400, Ui.CINZA), Ui.lp(0, WRAP_CONTENT, 1));
        l.addView(Ui.texto(getContext(), valor == null ? "–" : valor, 30, 500, Ui.BRANCO));
        l.addView(direita(Ui.texto(getContext(), valor == null ? "" : lado, 26, 400, cor)), Ui.lp(px(120), WRAP_CONTENT));
    }

    private void hoje() {
        Context c = getContext();
        TextView r = Ui.linhas(Ui.texto(c, clima.resumo, 34, 500, Ui.BRANCO), 3);
        r.setLineSpacing(0, 1.12f);
        r.setPadding(0, px(8), 0, 0);
        corpo.addView(r);
        corpo.addView(Ui.vazio(c), Ui.lp(0, 0, 1));
        LinearLayout hs = Ui.pilha(c, false);
        for (Clima.Hora h : clima.horas) {
            LinearLayout col = Ui.pilha(c, true);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.addView(Ui.texto(c, h.rotulo, 26, 400, Ui.CINZA));
            LayoutParams lp = Ui.lp(px(44), px(44));
            lp.topMargin = lp.bottomMargin = px(12);
            col.addView(icone(h.icone), lp);
            col.addView(Ui.texto(c, h.temp, 30, 500, Ui.BRANCO));
            hs.addView(col, Ui.lp(0, WRAP_CONTENT, 1));
        }
        corpo.addView(hs, Ui.lp(MATCH_PARENT, WRAP_CONTENT));
        corpo.addView(Ui.vazio(c), Ui.lp(0, 0, 1));
        LinearLayout pe = Ui.pilha(c, false);
        par(pe, "Mín. ", clima.min);
        pe.addView(Ui.vazio(c), Ui.lp(0, 1, 1));
        par(pe, "Máx. ", clima.max);
        pe.addView(Ui.vazio(c), Ui.lp(0, 1, 1));
        par(pe, "Chuva ", clima.chuva);
        corpo.addView(pe, Ui.lp(MATCH_PARENT, WRAP_CONTENT));
    }

    private void par(LinearLayout l, String nome, String valor) {
        l.addView(Ui.texto(getContext(), nome, 28, 400, Ui.CINZA));
        l.addView(Ui.texto(getContext(), valor, 28, 500, Ui.BRANCO));
    }

    private void semana() {
        for (Clima.Dia d : clima.dias) {
            LinearLayout l = linha(53);
            l.addView(Ui.texto(getContext(), d.nome, 28, 400, Ui.BRANCO), Ui.lp(0, WRAP_CONTENT, 1));
            l.addView(icone(d.icone), Ui.lp(px(38), px(38)));
            l.addView(direita(Ui.texto(getContext(), d.chuva, 24, 400, Ui.CINZA)), Ui.lp(px(100), WRAP_CONTENT));
            l.addView(direita(Ui.texto(getContext(), d.min, 28, 400, Ui.CINZA)), Ui.lp(px(76), WRAP_CONTENT));
            l.addView(direita(Ui.texto(getContext(), d.max, 28, 500, Ui.BRANCO)), Ui.lp(px(76), WRAP_CONTENT));
        }
    }

    private LinearLayout linha(int altura) {
        LinearLayout l = Ui.pilha(getContext(), false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        corpo.addView(l, Ui.lp(MATCH_PARENT, px(altura)));
        return l;
    }

    private static TextView direita(TextView t) {
        t.setGravity(Gravity.END);
        return t;
    }

    private ImageView icone(int r) {
        ImageView i = new ImageView(getContext());
        i.setImageResource(r);
        return i;
    }
}
