package app.prisma.tv;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import app.prisma.tv.core.Pixels;
import app.prisma.tv.core.Wallpaper;

/**
 * Fundos da Prisma, desenhados por gradientes (sem imagem grande na memória).
 * O "vidro" usa só uma cópia minúscula e desfocada (1/8 da tela).
 */
final class Wallpapers {
    private Wallpapers() {}

    /** Desenha o fundo inteiro em w×h. */
    static void draw(Canvas c, Wallpaper wp, int w, int h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        if (wp == Wallpaper.BLACK) { c.drawColor(Color.BLACK); return; }
        if (wp == Wallpaper.WHITE) { c.drawColor(Color.WHITE); return; }
        if (wp == Wallpaper.NAVY) { c.drawColor(0xFF0B1F3C); return; }

        if (wp == Wallpaper.PRISMA_DARK) {
            p.setShader(new LinearGradient(0, 0, w * 0.4f, h, new int[] { 0xFF081427, 0xFF0B1F3C, 0xFF06101F },
                    new float[] { 0f, 0.45f, 1f }, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            glow(c, p, w * 0.85f, 0, w * 0.68f, 0xAA1D4F8A);
            glow(c, p, 0, h, w * 0.6f, 0x990F2F5C);
            // ondas: arcos enormes, finos e translúcidos
            Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeWidth(Math.max(2f, w / 960f));
            s.setColor(0x2978B4FF);
            c.save(); c.rotate(-12, w / 2f, h / 2f);
            c.drawOval(new RectF(-w * 0.47f, h * 0.28f, w * 0.88f, h * 1.67f), s);
            c.restore();
            c.save(); c.rotate(18, w / 2f, h / 2f);
            c.drawOval(new RectF(w * 0.16f, -h * 0.83f, w * 1.3f, h * 0.37f), s);
            c.restore();
            return;
        }
        // PRISMA_LIGHT: branco gelo com manchas suaves de cor
        c.drawColor(0xFFF3F4F7);
        glow(c, p, w * 0.12f, h * 0.18f, w * 0.47f, 0xFFD9D3FF);
        glow(c, p, w * 0.88f, h * 0.12f, w * 0.52f, 0xFFCFE6FF);
        glow(c, p, w * 0.70f, h * 0.95f, w * 0.47f, 0xFFFFE1CF);
        glow(c, p, w * 0.15f, h * 0.90f, w * 0.42f, 0xFFD6F3EC);
    }

    private static void glow(Canvas c, Paint p, float cx, float cy, float r, int color) {
        p.setShader(new RadialGradient(cx, cy, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
    }

    /**
     * Cópia pequena e desfocada do fundo, para o vidro.
     * Desenha a 1/4, reduz para 1/8 (média), desfoca (~20 px na tela), satura ×1,3 e clareia +5%.
     */
    static Bitmap blurred(Wallpaper wp, int screenW, int screenH) {
        int w4 = Math.max(8, screenW / 4), h4 = Math.max(8, screenH / 4);
        Bitmap quarter = Bitmap.createBitmap(w4, h4, Bitmap.Config.ARGB_8888);
        draw(new Canvas(quarter), wp, w4, h4);
        int[] px = new int[w4 * h4];
        quarter.getPixels(px, 0, w4, 0, 0, w4, h4);
        quarter.recycle();
        int bw = w4 / 2, bh = h4 / 2;
        int[] small = Pixels.downscale(px, w4, h4, 2);
        Pixels.blur(small, bw, bh, 3);
        Pixels.tune(small, 1.3f, 1.05f);
        Bitmap out = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        out.setPixels(small, 0, bw, 0, 0, bw, bh);
        return out;
    }
}
