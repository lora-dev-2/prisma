package app.prisma.tv;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * Dock de vidro no estilo Apple TV: cartões 16:9 com o banner de cada app.
 * Camada própria (transparente, tela cheia) para que o foco não redesenhe o relógio e o fundo.
 */
final class DockView extends View {
    interface Listener {
        void onOpen(String pkg);
        void onOptions(String pkg);
    }

    // aparência (Config na Tarefa 8)
    boolean animations = true, sounds = true, prismEdge = true, whiteCards = false, dockMiddle = false;
    float cardScale = 1f, glassStrength = 1f;

    private final float dp;
    private final Banners banners;
    private final Glass glass;
    private final List<String> apps = new ArrayList<>();
    private final Paint card = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmpR = new RectF();
    private final Matrix m = new Matrix();
    private final RectF bar = new RectF(), r = new RectF();
    private Listener listener;

    private int focus = 0;        // índice do app em foco
    private boolean active = true; // false quando o foco está nos botões de cima
    private float anim = 1f;       // 0→1 da animação de foco
    private int prevFocus = -1;
    private float press = 1f;      // 0,96 ao apertar OK
    private float scrollX = 0f;
    private ValueAnimator focusAnim, pressAnim;

    DockView(Context c, Glass sharedGlass) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        banners = new Banners(c);
        glass = sharedGlass;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(2 * dp);
        ring.setColor(0xF2FFFFFF);
        halo.setColor(0xFFFFFFFF);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(1 * dp);
        edge.setColor(0x1F0D1220); // contorno escuro bem sutil por fora do branco
    }

    void setListener(Listener l) { listener = l; }

    void setApps(List<String> pkgs) {
        apps.clear();
        apps.addAll(pkgs);
        if (focus >= apps.size()) focus = Math.max(0, apps.size() - 1);
        invalidate();
    }

    List<String> apps() { return apps; }
    String focused() { return apps.isEmpty() ? null : apps.get(focus); }
    void setActive(boolean a) { active = a; invalidate(); }
    boolean isActive() { return active; }
    void clearImages() { banners.clear(); }

    /** @return true se moveu */
    boolean move(int delta) {
        int n = focus + delta;
        if (n < 0 || n >= apps.size()) return false;
        prevFocus = focus;
        focus = n;
        if (sounds) playSoundEffect(delta < 0 ? SoundEffectConstants.NAVIGATION_LEFT : SoundEffectConstants.NAVIGATION_RIGHT);
        animateFocus();
        return true;
    }

    void click() {
        String pkg = focused();
        if (pkg == null) return;
        if (sounds) playSoundEffect(SoundEffectConstants.CLICK);
        if (animations) {
            if (pressAnim != null) pressAnim.cancel();
            pressAnim = ValueAnimator.ofFloat(0.96f, 1f);
            pressAnim.setDuration(100);
            pressAnim.addUpdateListener(a -> { press = (float) a.getAnimatedValue(); invalidate(); });
            pressAnim.start();
        }
        if (listener != null) listener.onOpen(pkg);
    }

    void options() { String p = focused(); if (p != null && listener != null) listener.onOptions(p); }

    private void animateFocus() {
        if (focusAnim != null) focusAnim.cancel();
        if (!animations) { anim = 1f; invalidate(); return; }
        focusAnim = ValueAnimator.ofFloat(0f, 1f);
        focusAnim.setDuration(200);
        focusAnim.setInterpolator(new DecelerateInterpolator());
        focusAnim.addUpdateListener(a -> { anim = (float) a.getAnimatedValue(); invalidate(); });
        focusAnim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (apps.isEmpty()) return;
        int w = getWidth(), h = getHeight();
        float cw = 120 * dp * cardScale, ch = cw * 9f / 16f, gap = 10 * dp, pad = 10 * dp;
        float maxW = w - 80 * dp;
        float content = apps.size() * cw + (apps.size() - 1) * gap;
        float barW = Math.min(maxW, content + 2 * pad), barH = ch + 2 * pad;
        float barLeft = (w - barW) / 2f;
        float barTop = dockMiddle ? (h - barH) / 2f + 90 * dp : h - 30 * dp - barH;
        bar.set(barLeft, barTop, barLeft + barW, barTop + barH);

        // rolagem: mantém o foco visível quando os apps não cabem
        float inner = barW - 2 * pad;
        if (content > inner) {
            float fx = focus * (cw + gap);
            if (fx - scrollX < 0) scrollX = fx;
            if (fx + cw - scrollX > inner) scrollX = fx + cw - inner;
        } else {
            scrollX = 0;
        }

        glass.draw(c, bar, 22 * dp, 0, 0, glassStrength);
        if (prismEdge) glass.prismEdge(c, bar, 22 * dp);

        c.save();
        // só corta nas bordas quando há rolagem; senão o cartão em foco pode passar da barra
        if (content > inner) c.clipRect(bar.left + 2, bar.top - 40 * dp, bar.right - 2, bar.bottom + 40 * dp);
        float x0 = barLeft + pad + (content < inner ? (inner - content) / 2f : 0) - scrollX;
        int bw = Math.round(cw), bh = Math.round(ch);
        for (int pass = 0; pass < 2; pass++) { // desenha o foco por último (por cima dos vizinhos)
            for (int i = 0; i < apps.size(); i++) {
                boolean isFocus = active && i == focus;
                if ((pass == 0) == isFocus) continue;
                float x = x0 + i * (cw + gap);
                if (x + cw < bar.left || x > bar.right) continue;
                float s = 1f;
                if (isFocus) s = 1f + 0.10f * anim;
                else if (active && i == prevFocus) s = 1f + 0.10f * (1f - anim);
                if (isFocus) s *= press;
                r.set(x, barTop + pad, x + cw, barTop + pad + ch);
                c.save();
                c.scale(s, s, r.centerX(), r.centerY());
                float rad = 9 * dp;
                // sombra
                shadow.setColor(0xFF000000);
                shadow.setShadowLayer(isFocus ? 22 * dp : 5 * dp, 0, isFocus ? 12 * dp : 2.5f * dp, isFocus ? 0x80141932 : 0x29141932);
                c.drawRoundRect(r, rad, rad, shadow);
                if (isFocus) { // halo branco suave em volta (aparece até em cartão branco)
                    halo.setShadowLayer(14 * dp, 0, 0, 0xB3FFFFFF);
                    c.drawRoundRect(r, rad, rad, halo);
                }
                // banner
                Bitmap b = banners.load(apps.get(i), bw, bh, whiteCards);
                card.setShader(new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
                m.setTranslate(r.left, r.top);
                card.getShader().setLocalMatrix(m);
                c.drawRoundRect(r, rad, rad, card);
                if (isFocus) {
                    c.drawRoundRect(r, rad, rad, ring);
                    tmpR.set(r.left - 2 * dp, r.top - 2 * dp, r.right + 2 * dp, r.bottom + 2 * dp);
                    c.drawRoundRect(tmpR, rad + 2 * dp, rad + 2 * dp, edge);
                }
                c.restore();
            }
        }
        c.restore();
    }
}
