package br.launcher.firetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Bloco de um app: imagem oficial em 16:9, ou ícone e nome quando ela não existe. */
final class Bloco extends FrameLayout {
    private final FrameLayout miolo;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Bloco(Context c) {
        super(c);
        setFocusable(true);
        setClickable(true);
        setWillNotDraw(false);
        setClipChildren(false);
        miolo = new FrameLayout(c);
        miolo.setBackground(Ui.caixa(c, Ui.BLOCO, 28));
        miolo.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.px(getContext(), 28));
            }
        });
        miolo.setClipToOutline(true);
        addView(miolo, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.BRANCO);
        p.setStrokeWidth(Ui.px(c, 6));
    }

    void mostrar(String nome, Apps.App a) {
        Context c = getContext();
        setContentDescription(nome);
        miolo.removeAllViews();
        if (a != null && a.imagem != null) {
            ImageView i = new ImageView(c);
            i.setImageDrawable(a.imagem);
            i.setScaleType(ImageView.ScaleType.CENTER_CROP);
            miolo.addView(i, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            return;
        }
        LinearLayout l = Ui.pilha(c, true);
        l.setGravity(Gravity.CENTER);
        if (a != null) {
            ImageView i = new ImageView(c);
            i.setImageDrawable(a.icone);
            l.addView(i, Ui.lp(Ui.px(c, 56), Ui.px(c, 56)));
        }
        TextView t = Ui.linhas(Ui.texto(c, nome, a == null ? 30 : 22, 600, a == null ? Ui.CINZA : Ui.BRANCO), 1);
        t.setPadding(Ui.px(c, 14), Ui.px(c, a == null ? 0 : 10), Ui.px(c, 14), 0);
        l.addView(t);
        miolo.addView(l, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    @Override protected void onFocusChanged(boolean tem, int d, android.graphics.Rect r) {
        super.onFocusChanged(tem, d, r);
        animate().scaleX(tem ? 1.04f : 1).scaleY(tem ? 1.04f : 1).setDuration(120);
        invalidate();
    }

    /** Contorno branco, por fora da imagem, no app selecionado. */
    @Override public void draw(Canvas cv) {
        super.draw(cv);
        if (!isFocused()) return;
        float f = Ui.px(getContext(), 7), raio = Ui.px(getContext(), 34);
        cv.drawRoundRect(-f, -f, getWidth() + f, getHeight() + f, raio, raio, p);
    }
}
