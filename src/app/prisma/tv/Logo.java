package app.prisma.tv;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * Logo da Prisma (opção A): um prisma de vidro fosco que transforma um feixe de luz branca em arco-íris.
 * Desenho vetorial em código, sem imagens. Coordenadas numa grade de 340×340 (como a maquete 06-logos).
 */
final class Logo {
    static final int[] RAINBOW = { 0xFFFF78AA, 0xFFFFD66E, 0xFF78EBD2, 0xFF8CAAFF, 0xFFC58CFF };

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beam = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fan = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path prism = new Path(), fanPath = new Path();

    Logo() {
        rim.setStyle(Paint.Style.STROKE);
        beam.setStyle(Paint.Style.STROKE);
        beam.setStrokeCap(Paint.Cap.ROUND);
    }

    /** Contorno do prisma (triângulo de cantos arredondados) na grade 340, já escalado. */
    Path prismPath(float cx, float cy, float size) {
        float s = size / 340f, ox = cx - 170 * s, oy = cy - 170 * s;
        prism.reset();
        prism.moveTo(ox + 170 * s, oy + 52 * s);
        prism.quadTo(ox + 178 * s, oy + 52 * s, ox + 183 * s, oy + 60 * s);
        prism.lineTo(ox + 284 * s, oy + 238 * s);
        prism.quadTo(ox + 290 * s, oy + 250 * s, ox + 276 * s, oy + 252 * s);
        prism.lineTo(ox + 64 * s, oy + 252 * s);
        prism.quadTo(ox + 50 * s, oy + 250 * s, ox + 56 * s, oy + 238 * s);
        prism.lineTo(ox + 157 * s, oy + 60 * s);
        prism.quadTo(ox + 162 * s, oy + 52 * s, ox + 170 * s, oy + 52 * s);
        prism.close();
        return prism;
    }

    /**
     * @param beamT 0–1: quanto do feixe de luz já entrou
     * @param fanT  0–1: quanto o leque arco-íris já abriu
     * @param alpha 0–1: opacidade geral
     */
    void draw(Canvas c, float cx, float cy, float size, float beamT, float fanT, float alpha) {
        float s = size / 340f, ox = cx - 170 * s, oy = cy - 170 * s;
        int a = Math.round(255 * alpha);

        // feixe branco entrando pela esquerda
        if (beamT > 0) {
            beam.setStrokeWidth(8 * s);
            beam.setMaskFilter(new BlurMaskFilter(4 * s, BlurMaskFilter.Blur.NORMAL));
            beam.setColor(0xFFFFFFFF);
            beam.setAlpha(Math.round(230 * alpha));
            float sx = ox - 160 * s, sy = oy + 204 * s, ex = ox + 128 * s, ey = oy + 170 * s;
            c.drawLine(sx, sy, sx + (ex - sx) * beamT, sy + (ey - sy) * beamT, beam);
        }
        // leque arco-íris saindo pela direita
        if (fanT > 0) {
            float len = 126 * fanT;
            fanPath.reset();
            fanPath.moveTo(ox + 214 * s, oy + 176 * s);
            fanPath.lineTo(ox + (214 + len) * s, oy + (176 - 56 * fanT) * s);
            fanPath.lineTo(ox + (214 + len) * s, oy + (176 + 74 * fanT) * s);
            fanPath.close();
            fan.setShader(new LinearGradient(0, oy + (176 - 56 * fanT) * s, 0, oy + (176 + 74 * fanT) * s,
                    RAINBOW, null, Shader.TileMode.CLAMP));
            fan.setMaskFilter(new BlurMaskFilter(6 * s, BlurMaskFilter.Blur.NORMAL));
            fan.setAlpha(Math.round(220 * alpha));
            c.drawPath(fanPath, fan);
        }
        // corpo de vidro fosco
        Path p = prismPath(cx, cy, size);
        fill.setShader(new LinearGradient(0, oy + 52 * s, 0, oy + 252 * s, 0xFFFFFFFF, 0xFFE9EDF5, Shader.TileMode.CLAMP));
        fill.setAlpha(a);
        fill.setShadowLayer(18 * s, 0, 14 * s, (Math.round(0x40 * alpha) << 24) | 0x1E2850);
        c.drawPath(p, fill);
        fill.clearShadowLayer();
        // brilho interno
        fill.setShader(new RadialGradient(ox + 150 * s, oy + 120 * s, 60 * s, 0x99FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(p, fill);
        // contorno de vidro
        rim.setStrokeWidth(3 * s);
        rim.setShader(new LinearGradient(ox, oy, ox + 340 * s, oy + 340 * s,
                new int[] { 0xF2FFFFFF, 0x66FFFFFF, 0xE6FFFFFF }, null, Shader.TileMode.CLAMP));
        rim.setAlpha(a);
        c.drawPath(p, rim);
        // refração arco-íris na base
        rim.setStrokeWidth(4 * s);
        rim.setShader(new LinearGradient(ox + 90 * s, 0, ox + 262 * s, 0, RAINBOW, null, Shader.TileMode.CLAMP));
        rim.setAlpha(Math.round(190 * alpha));
        Path base = new Path();
        base.moveTo(ox + 90 * s, oy + 236 * s);
        base.quadTo(ox + 170 * s, oy + 250 * s, ox + 262 * s, oy + 232 * s);
        c.drawPath(base, rim);
        rim.setShader(null);
    }
}
