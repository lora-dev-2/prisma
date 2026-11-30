package app.prisma.tv;

import android.os.SystemClock;
import android.view.View;

/**
 * Animação simples de 0→1 com o relógio próprio (SystemClock + postOnAnimation).
 * Não usa ValueAnimator de propósito: se o usuário desligou as animações do sistema (escala 0,
 * como no "pro max" do Mi Stick), um ValueAnimator termina na hora. As animações da Prisma são
 * controladas pelo ajuste "Animações" da própria Prisma.
 */
final class Tween {
    interface Update { void at(float t); }

    private final View view;
    private final long duration;
    private final boolean decelerate;
    private final Update update;
    private final Runnable end;
    private long start;
    private boolean cancelled;

    private Tween(View v, long duration, boolean decelerate, Update u, Runnable end) {
        this.view = v; this.duration = duration; this.decelerate = decelerate; this.update = u; this.end = end;
    }

    /** Começa já. duration 0 = pula direto para o fim. */
    static Tween run(View v, long duration, boolean decelerate, Update u, Runnable end) {
        Tween t = new Tween(v, duration, decelerate, u, end);
        t.start = SystemClock.uptimeMillis();
        if (duration <= 0) { u.at(1f); if (end != null) end.run(); return t; }
        u.at(0f);
        v.postOnAnimation(t.frame);
        return t;
    }

    void cancel() { cancelled = true; view.removeCallbacks(frame); }

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            if (cancelled) return;
            float x = Math.min(1f, (SystemClock.uptimeMillis() - start) / (float) duration);
            float y = decelerate ? 1f - (1f - x) * (1f - x) : x;
            update.at(y);
            if (x >= 1f) { if (end != null) end.run(); }
            else view.postOnAnimation(this);
        }
    };
}
