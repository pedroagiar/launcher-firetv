package br.launcher.firetv;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import static android.widget.LinearLayout.LayoutParams.MATCH_PARENT;
import static android.widget.LinearLayout.LayoutParams.WRAP_CONTENT;

/** Lista completa de apps, ajustes, e a escolha do app de cada bloco. */
public class TodosApps extends Activity {
    private static final int COLUNAS = 6;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int bloco = getIntent().getIntExtra("bloco", -1);
        boolean escolhendo = bloco >= 0 && bloco < Apps.NOMES.length;

        LinearLayout t = Ui.pilha(this, true);
        t.setPadding(px(96), px(64), px(96), px(64));
        TextView titulo = Ui.texto(this, escolhendo ? "Escolha o app deste lugar" : "Todos os apps", 56, 600, Ui.BRANCO);
        titulo.setLetterSpacing(-0.03f);
        t.addView(titulo);

        if (!escolhendo) {
            LinearLayout f = Ui.pilha(this, false);
            f.setPadding(0, px(36), 0, 0);
            f.addView(chave("Volume em « e »", "setas"), margem());
            f.addView(chave("Home abre o launcher", "home"), margem());
            TextView s = pilula();
            s.setText("Configurações do Fire TV");
            s.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                } catch (ActivityNotFoundException e) {
                    Registro.add(this, "Configurações não abriram: " + e.getMessage());
                }
            });
            f.addView(s, margem());
            TextView z = pilula();
            z.setText("Tela da Amazon");
            z.setOnClickListener(v -> {
                Servico.abrirAmazon(this);
                finish();
            });
            f.addView(z, margem());
            t.addView(f);
        }

        List<Apps.App> todos = Apps.todos(this);
        int largura = (px(1728) - (COLUNAS - 1) * px(24)) / COLUNAS;
        LinearLayout fila = null;
        View primeiro = null;
        for (int i = 0; i < todos.size(); i++) {
            Apps.App a = todos.get(i);
            if (i % COLUNAS == 0) {
                fila = Ui.pilha(this, false);
                fila.setPadding(0, px(44), 0, 0);
                t.addView(fila, Ui.lp(MATCH_PARENT, WRAP_CONTENT));
            }
            LinearLayout item = Ui.pilha(this, true);
            Bloco q = new Bloco(this);
            q.mostrar(a.nome, a);
            q.setOnClickListener(v -> {
                if (escolhendo) Apps.escolher(this, bloco, a);
                else Apps.abrir(this, a);
                finish();
            });
            item.addView(q, Ui.lp(largura, largura * 9 / 16));
            TextView nome = Ui.linhas(Ui.texto(this, a.nome, 24, 400, Ui.CINZA), 1);
            nome.setGravity(Gravity.CENTER_HORIZONTAL);
            nome.setPadding(0, px(18), 0, 0);
            item.addView(nome, Ui.lp(largura, WRAP_CONTENT));
            LinearLayout.LayoutParams lp = Ui.lp(largura, WRAP_CONTENT);
            if (i % COLUNAS > 0) lp.leftMargin = px(24);
            fila.addView(item, lp);
            if (primeiro == null) primeiro = q;
        }

        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackground(new Ui.Planos());
        rolagem.setVerticalScrollBarEnabled(false);
        rolagem.setClipChildren(false);
        rolagem.addView(t);
        setContentView(rolagem);
        if (primeiro != null) primeiro.requestFocus();
    }

    private int px(float v) { return Ui.px(this, v); }

    private LinearLayout.LayoutParams margem() {
        LinearLayout.LayoutParams lp = Ui.lp(WRAP_CONTENT, px(76));
        lp.rightMargin = px(20);
        return lp;
    }

    private TextView pilula() {
        TextView v = Ui.texto(this, "", 26, 500, Ui.BRANCO);
        v.setGravity(Gravity.CENTER);
        v.setPadding(px(34), 0, px(34), 0);
        v.setFocusable(true);
        v.setClickable(true);
        View.OnFocusChangeListener f = (x, tem) -> {
            x.setBackground(Ui.caixa(this, tem ? Ui.BRANCO : Ui.BLOCO, 38));
            ((TextView) x).setTextColor(tem ? 0xFF000000 : Ui.BRANCO);
        };
        f.onFocusChange(v, false);
        v.setOnFocusChangeListener(f);
        return v;
    }

    private TextView chave(String nome, String ajuste) {
        SharedPreferences p = Servico.ajustes(this);
        TextView v = pilula();
        v.setText(nome + ": " + (p.getBoolean(ajuste, true) ? "sim" : "não"));
        v.setOnClickListener(x -> {
            boolean novo = !p.getBoolean(ajuste, true);
            p.edit().putBoolean(ajuste, novo).apply();
            v.setText(nome + ": " + (novo ? "sim" : "não"));
        });
        return v;
    }
}
