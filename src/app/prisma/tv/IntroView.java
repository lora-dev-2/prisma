package app.prisma.tv;

import android.os.SystemClock;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.SweepGradient;
import android.view.View;


import java.util.Random;

/**
 * Abertura ao ligar a TV (~2,3 s): o prisma de vidro aparece, a luz entra e vira arco-íris,
 * o prisma se desfaz em partículas de vidro e um círculo arco-íris se abre revelando a tela inicial.
 * Fica por cima da tela inicial; qualquer tecla pula.
 */
final class IntroView extends View {
    static final long DURATION = 2300;

    private final float dp;
    private final Logo logo = new Logo();
    private final Paint black = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mask = new Path();
    private float[] px, py, vx, vy, sz;
    private int[] col;
    private float t; // ms
    private Runnable onEnd;


    IntroView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        black.setColor(0xFF000000);
        mask.setFillType(Path.FillType.INVERSE_EVEN_ODD);
        ring.setStyle(Paint.Style.STROKE);
    }

    /**
     * Toca a abertura com o próprio relógio (SystemClock), e não com ValueAnimator: se o usuário
     * desligou as animações do sistema (escala 0, como no "pro max"), um ValueAnimator terminaria na hora.
     */
    void play(Runnable end) {
        onEnd = end;
        start = SystemClock.uptimeMillis();
        postOnAnimation(frame);
    }

    private long start;
    private final Runnable frame = new Runnable() {
        @Override public void run() {
            if (onEnd == null) return;
            t = SystemClock.uptimeMillis() - start;
            invalidate();
            if (t >= DURATION) finish(); else postOnAnimation(this);
        }
    };

    /** Pula a abertura (qualquer tecla). */
    void skip() { t = DURATION; finish(); }

    private void finish() {
        Runnable r = onEnd;
        onEnd = null;
        if (r != null) r.run();
    }

    private void makeParticles(float cx, float cy, float size) {
        int n = 140;
        px = new float[n]; py = new float[n]; vx = new float[n]; vy = new float[n]; sz = new float[n]; col = new int[n];
        Random r = new Random(7);
        float s = size / 340f;
        for (int i = 0; i < n; i++) {
            // ponto aleatório dentro do triângulo (60,252) (170,52) (280,252)
            float u = r.nextFloat(), v = r.nextFloat();
            if (u + v > 1) { u = 1 - u; v = 1 - v; }
            float gx = 60 + u * (170 - 60) + v * (280 - 60), gy = 252 + u * (52 - 252) + v * 0;
            px[i] = cx + (gx - 170) * s;
            py[i] = cy + (gy - 170) * s;
            float ang = (float) Math.atan2(py[i] - cy, px[i] - cx) + (r.nextFloat() - 0.5f) * 0.8f;
            float speed = (220 + r.nextFloat() * 520) * dp;
            vx[i] = (float) Math.cos(ang) * speed;
            vy[i] = (float) Math.sin(ang) * speed;
            sz[i] = (1.5f + r.nextFloat() * 3.5f) * dp;
            col[i] = r.nextFloat() < 0.55f ? 0xFFFFFFFF : Logo.RAINBOW[r.nextInt(Logo.RAINBOW.length)];
        }
    }

    private static float seg(float t, float a, float b) { return t <= a ? 0 : t >= b ? 1 : (t - a) / (b - a); }
    private static float ease(float x) { return x < 0.5f ? 2 * x * x : 1 - (float) Math.pow(-2 * x + 2, 2) / 2; }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, size = Math.min(w, h) * 0.42f;
        if (px == null) makeParticles(cx, cy, size);

        float appear = ease(seg(t, 0, 500));
        float beamT = ease(seg(t, 450, 1000));
        float fanT = ease(seg(t, 800, 1250));
        float burst = seg(t, 1250, 2100);
        float reveal = ease(seg(t, 1300, 2200));

        // máscara preta com um "buraco" circular que cresce e revela a tela inicial
        float maxR = (float) Math.hypot(w, h) / 2f + 40 * dp;
        float r = reveal * maxR;
        mask.reset();
        if (r > 0.5f) mask.addCircle(cx, cy, r, Path.Direction.CW);
        black.setAlpha(Math.round(255 * (1 - seg(t, 2100, DURATION))));
        if (r > 0.5f) c.drawPath(mask, black); else c.drawRect(0, 0, w, h, black);

        // anel arco-íris na borda do círculo
        if (r > 0.5f && reveal < 1f) {
            ring.setStrokeWidth((14 - 8 * reveal) * dp);
            ring.setShader(new SweepGradient(cx, cy, new int[] { Logo.RAINBOW[0], Logo.RAINBOW[1], Logo.RAINBOW[2],
                    Logo.RAINBOW[3], Logo.RAINBOW[4], Logo.RAINBOW[0] }, null));
            ring.setAlpha(Math.round(200 * (1 - reveal)));
            c.drawCircle(cx, cy, r, ring);
        }

        // o prisma: aparece, recebe a luz, e some quando se desfaz
        float logoAlpha = appear * (1 - seg(t, 1250, 1500));
        if (logoAlpha > 0.01f) {
            float sc = 0.92f + 0.08f * appear;
            logo.draw(c, cx, cy, size * sc, beamT, fanT, logoAlpha);
        }

        // partículas de vidro voando para fora
        if (burst > 0 && burst < 1) {
            float secs = burst * 0.85f;
            for (int i = 0; i < px.length; i++) {
                float x = px[i] + vx[i] * secs, y = py[i] + vy[i] * secs + 120 * dp * secs * secs;
                dot.setColor(col[i]);
                dot.setAlpha(Math.round(255 * (1 - burst)));
                c.drawRoundRect(x - sz[i], y - sz[i], x + sz[i], y + sz[i], sz[i] * 0.4f, sz[i] * 0.4f, dot);
            }
        }
    }
}
