package app.prisma.tv;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * "Liquid Glass" sem desfoque em tempo real: cada painel desenha o seu pedaço do fundo já desfocado
 * (bitmap minúsculo esticado com filtro), mais preenchimento, brilho no topo, contorno e sombra.
 */
final class Glass {
    private final Paint blurPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint prism = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final float dp;

    private Bitmap blur;
    private int screenW, screenH;
    private boolean dark, solid;
    /** Muda a cada troca de fundo: quem guarda vidro pronto em bitmap sabe que precisa refazer. */
    private int version;

    int version() { return version; }

    Glass(float density) {
        dp = density;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, 0.75f * dp));
        prism.setStyle(Paint.Style.STROKE);
        prism.setStrokeWidth(Math.max(1f, 0.9f * dp));
    }

    /** Troca o fundo de referência (chamar quando o fundo/tema mudar). */
    void setBackdrop(Bitmap blurred, int screenW, int screenH, boolean dark, boolean solid) {
        this.blur = blurred; this.screenW = screenW; this.screenH = screenH; this.dark = dark; this.solid = solid;
        version++;
        blurPaint.setShader(blurred == null ? null
                : new BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
    }

    boolean isDark() { return dark; }

    /**
     * @param r        retângulo em coordenadas da View
     * @param screenX  posição da View na tela (para alinhar o pedaço do fundo)
     * @param strength 0,5–1,5 (ajuste "intensidade do vidro")
     */
    void draw(Canvas c, RectF r, float radius, float screenX, float screenY, float strength) {
        // sombra
        shadow.setColor(0);
        int sa = solid ? 90 : (dark ? 110 : 45);
        shadow.setShadowLayer(12 * dp, 0, 4 * dp, (sa << 24));
        shadow.setColor(dark ? 0x01000000 : 0x01FFFFFF);
        c.drawRoundRect(r, radius, radius, shadow);

        // fundo desfocado, alinhado com a tela
        if (blur != null) {
            m.setScale(screenW / (float) blur.getWidth(), screenH / (float) blur.getHeight());
            m.postTranslate(-screenX, -screenY);
            blurPaint.getShader().setLocalMatrix(m);
            c.drawRoundRect(r, radius, radius, blurPaint);
        }

        // preenchimento
        // claro: branco ~58%; escuro: branco ~10% (o fundo escuro já dá o tom)
        float s = Math.max(0.5f, Math.min(1.5f, strength));
        int a = Math.min(255, (int) ((dark ? 0.10f : 0.58f) * 255 * s));
        fill.setColor((a << 24) | 0xFFFFFF);
        c.drawRoundRect(r, radius, radius, fill);

        // brilho interno no topo
        shine.setShader(new LinearGradient(0, r.top, 0, r.top + r.height() * 0.32f,
                dark ? 0x22FFFFFF : 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, radius, radius, shine);

        // contorno fino (mais forte em fundo liso)
        stroke.setColor(dark ? (solid ? 0x55FFFFFF : 0x38FFFFFF) : (solid ? 0x33000000 : 0xBFFFFFFF));
        c.drawRoundRect(r, radius, radius, stroke);
    }

    /** Borda arco-íris sutil (detalhe de marca da Prisma). */
    void prismEdge(Canvas c, RectF r, float radius) {
        prism.setShader(new LinearGradient(r.left, 0, r.right, 0,
                new int[] { 0x00FFFFFF, 0xC0FF78AA, 0xC0FFD66E, 0xCC78EBD2, 0xB38CAAFF, 0x00FFFFFF },
                new float[] { 0.50f, 0.66f, 0.74f, 0.82f, 0.90f, 0.98f }, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, radius, radius, prism);
    }
}
