package br.launcher.firetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Medidas, cores e fonte do desenho. Tudo é medido numa tela de 1920 x 1080. */
final class Ui {
    static final int BRANCO = 0xFFF5F5F7, CINZA = 0xFFA1A1A6, CLARO = 0xFFD2D2D7, BLOCO = 0xFF2C2C2F,
            CINZA_NO_BRANCO = 0xFF515154, PONTO = 0xFF77777C, SOBE = 0xFF30D158, DESCE = 0xFFFF6961;
    private static final Typeface[] pesos = new Typeface[3];

    static int px(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().widthPixels / 1920f);
    }

    /** peso: 400, 500 ou 600. */
    static Typeface fonte(Context c, int peso) {
        int i = (peso - 400) / 100;
        if (pesos[i] == null) pesos[i] = Typeface.createFromAsset(c.getAssets(), "inter" + peso + ".ttf");
        return pesos[i];
    }

    static TextView texto(Context c, String s, float tam, int peso, int cor) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(c, tam));
        t.setTypeface(fonte(c, peso));
        t.setTextColor(cor);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Algarismos de largura igual, para colunas de números e o relógio. */
    static TextView numeros(TextView t) {
        t.setFontFeatureSettings("tnum");
        return t;
    }

    static TextView linhas(TextView t, int max) {
        t.setMaxLines(max);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    static GradientDrawable caixa(Context c, int cor, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(px(c, raio));
        return g;
    }

    static LinearLayout pilha(Context c, boolean vertical) {
        LinearLayout l = new LinearLayout(c) {
            // O padrão do Android estica os filhos na largura; aqui cada um ocupa só o que precisa.
            @Override protected LayoutParams generateDefaultLayoutParams() {
                return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            }
        };
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams lp(int w, int h, float peso) { return new LinearLayout.LayoutParams(w, h, peso); }

    static View vazio(Context c) { return new View(c); }

    /** Fundo cinza com os grandes planos geométricos. */
    static final class Planos extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final float[][] FORMAS = {
            {.05f, 1240, 0, 1920, 0, 1920, 760},
            {.022f, 1240, 0, 1920, 760, 1920, 1080, 1500, 1080, 700, 300},
            {.04f, 0, 420, 860, 1080, 0, 1080},
            {.01f, 0, 420, 520, 0, 1240, 0, 700, 300, 860, 1080},
            {.034f, 700, 300, 1500, 1080, 860, 1080},
        };

        @Override public void draw(Canvas cv) {
            cv.drawColor(0xFF121214);
            float u = getBounds().width() / 1920f;
            for (float[] f : FORMAS) {
                Path s = new Path();
                s.moveTo(f[1] * u, f[2] * u);
                for (int i = 3; i < f.length; i += 2) s.lineTo(f[i] * u, f[i + 1] * u);
                s.close();
                p.setColor(Math.round(f[0] * 255) << 24 | 0xFFFFFF);
                cv.drawPath(s, p);
            }
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    private Ui() { }
}
