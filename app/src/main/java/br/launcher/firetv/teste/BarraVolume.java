package br.launcher.firetv.teste;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Pílula de volume, igual à do desenho aprovado. */
final class BarraVolume extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path falante = new Path();
    private int nivel;

    BarraVolume(Context c) { super(c); }

    void setNivel(int n) {
        nivel = n;
        setContentDescription("Volume em " + n + "%");
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), u = h / 88f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3A3A3D);
        cv.drawRoundRect(0, 0, w, h, h / 2, h / 2, p);

        p.setColor(0xFFF5F5F7);
        falante.reset();
        falante.moveTo(38 * u, 37 * u);
        falante.lineTo(45 * u, 37 * u);
        falante.lineTo(55 * u, 28 * u);
        falante.lineTo(55 * u, 60 * u);
        falante.lineTo(45 * u, 51 * u);
        falante.lineTo(38 * u, 51 * u);
        falante.close();
        cv.drawPath(falante, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (nivel > 0) cv.drawArc(50 * u, 34 * u, 70 * u, 54 * u, -50, 100, false, p);
        if (nivel > 50) cv.drawArc(44 * u, 27 * u, 78 * u, 61 * u, -50, 100, false, p);

        p.setStyle(Paint.Style.FILL);
        float x0 = 98 * u, x1 = w - 36 * u, y = h / 2, r = 5 * u;
        p.setColor(0xFF636366);
        cv.drawRoundRect(x0, y - r, x1, y + r, r, r, p);
        if (nivel > 0) {
            p.setColor(0xFFF5F5F7);
            cv.drawRoundRect(x0, y - r, x0 + (x1 - x0) * nivel / 100f, y + r, r, r, p);
        }
    }
}
