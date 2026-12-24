package br.launcher.firetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.ByteMatrix;
import com.google.zxing.qrcode.encoder.Encoder;

import java.util.Collections;

/** QR code escuro sobre um cartão claro de cantos arredondados. */
final class Qr extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ByteMatrix m;

    Qr(Context c) {
        super(c);
        setContentDescription("QR code para ler a matéria no celular");
    }

    void setLink(String link) {
        try {
            m = Encoder.encode(link, ErrorCorrectionLevel.L,
                    Collections.singletonMap(EncodeHintType.CHARACTER_SET, "UTF-8")).getMatrix();
        } catch (WriterException e) {
            m = null;
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth();
        p.setColor(Ui.BRANCO);
        cv.drawRoundRect(0, 0, w, w, Ui.px(getContext(), 40), Ui.px(getContext(), 40), p);
        if (m == null) return;
        p.setColor(0xFF1D1D1F);
        int n = m.getWidth();
        // Quadradinhos em pixels inteiros: nítidos, e o celular lê de longe.
        int lado = Math.max(1, (w - 2 * Ui.px(getContext(), 30)) / n), borda = (w - lado * n) / 2;
        p.setAntiAlias(false);
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                if (m.get(x, y) == 1)
                    cv.drawRect(borda + x * lado, borda + y * lado, borda + (x + 1) * lado, borda + (y + 1) * lado, p);
        p.setAntiAlias(true);
    }
}
