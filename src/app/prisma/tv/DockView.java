package app.prisma.tv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.accessibility.AccessibilityNodeProvider;

import java.util.ArrayList;
import java.util.List;

import app.prisma.tv.core.Spoken;

/**
 * Dock de vidro no estilo Apple TV: cartões 16:9 com o banner de cada app.
 * Camada própria (transparente, tela cheia) para que o foco não redesenhe o relógio e o fundo.
 */
final class DockView extends View {
    interface Listener {
        void onOpen(String pkg);
        void onOptions(String pkg);
        /** O leitor de tela pôs o foco na dock (tirar o foco dos botões de cima). */
        void onDockFocused();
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
    private final RectF bar = new RectF(), r = new RectF();
    private Listener listener;

    private int focus = 0;        // índice do app em foco
    private boolean active = true; // false quando o foco está nos botões de cima
    private float anim = 1f;       // 0→1 da animação de foco
    private int prevFocus = -1;
    private float press = 1f;      // 0,96 ao apertar OK
    private float scrollX = 0f;
    private Tween focusAnim, pressAnim;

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
        a11y = new A11y(this, new A11y.Items() {
            @Override public int count() { return apps.size(); }
            @Override public String text(int i) { return Spoken.dockApp(banners.label(apps.get(i)), i, apps.size()); }
            @Override public void bounds(int i, Rect out) {
                float x = cardX0 + i * cardStep;
                if (cardW == 0 || x + cardW < bar.left || x > bar.right) { out.setEmpty(); return; }
                out.set(Math.round(x), Math.round(cardTop), Math.round(x + cardW), Math.round(cardTop + cardH));
            }
            @Override public int kind(int i) { return A11y.BUTTON; }
            @Override public boolean enabled(int i) { return true; }
            @Override public boolean checked(int i) { return false; }
            @Override public String hint(int i) { return "Segure OK para mover, tirar ou esconder"; }
            @Override public int focused() { return active ? focus : -1; }
            @Override public void click(int i) { focusAt(i); DockView.this.click(); }
            @Override public void focus(int i) { focusAt(i); }
        });
    }

    private final A11y a11y;
    /** Geometria do último desenho, para dizer ao leitor de tela onde está cada cartão. */
    private float cardX0, cardStep, cardTop, cardW, cardH;

    @Override public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    /** Foco num cartão vindo do leitor de tela. */
    private void focusAt(int i) {
        if (i < 0 || i >= apps.size()) return;
        if (i != focus) { prevFocus = focus; focus = i; animateFocus(); }
        if (!active) { active = true; if (listener != null) listener.onDockFocused(); }
        invalidate();
    }

    void setListener(Listener l) { listener = l; }

    void setApps(List<String> pkgs) {
        apps.clear();
        apps.addAll(pkgs);
        if (focus >= apps.size()) focus = Math.max(0, apps.size() - 1);
        invalidate();
        a11y.listChanged();
    }

    List<String> apps() { return apps; }
    String focused() { return apps.isEmpty() ? null : apps.get(focus); }
    void setActive(boolean a) {
        boolean was = active;
        active = a;
        invalidate();
        if (a && !was) a11y.focusChanged(focus);
    }

    /** Texto falado do app em foco, ou null se o foco está nos botões de cima. */
    String focusedText() { return active && !apps.isEmpty() ? Spoken.dockApp(banners.label(apps.get(focus)), focus, apps.size()) : null; }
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
        a11y.focusChanged(focus);
        return true;
    }

    void click() {
        String pkg = focused();
        if (pkg == null) return;
        if (sounds) playSoundEffect(SoundEffectConstants.CLICK);
        if (animations) {
            if (pressAnim != null) pressAnim.cancel();
            pressAnim = Tween.run(this, 100, false, x -> { press = 0.96f + 0.04f * x; invalidate(); }, null);
        }
        if (listener != null) listener.onOpen(pkg);
    }

    void options() { String p = focused(); if (p != null && listener != null) listener.onOptions(p); }

    private void animateFocus() {
        if (focusAnim != null) focusAnim.cancel();
        if (!animations) { anim = 1f; invalidate(); return; }
        focusAnim = Tween.run(this, 200, true, x -> { anim = x; invalidate(); }, null);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (apps.isEmpty()) return;
        int w = getWidth(), h = getHeight();
        float cw = 120 * dp * cardScale, ch = cw * 9f / 16f, gap = 10 * dp, pad = 10 * dp;
        float maxW = w - 2 * Ui.SAFE_H * dp;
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

        drawBar(c);
        float rad = 9 * dp;
        int bw = Math.round(cw), bh = Math.round(ch);
        ensureShadows(bw, bh, rad);

        c.save();
        // só corta nas bordas quando há rolagem; senão o cartão em foco pode passar da barra
        if (content > inner) c.clipRect(bar.left + 2, bar.top - 40 * dp, bar.right - 2, bar.bottom + 40 * dp);
        float x0 = barLeft + pad + (content < inner ? (inner - content) / 2f : 0) - scrollX;
        cardX0 = x0; cardStep = cw + gap; cardTop = barTop + pad; cardW = cw; cardH = ch;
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
                // sombra (e, no foco, o halo branco) já pronta em bitmap: desfocar a cada quadro travava o Mi Stick
                Bitmap sh = isFocus ? focusShadow : restShadow;
                c.drawBitmap(sh, r.left - shadowPad, r.top - shadowPad, card);
                // banner (cantos já arredondados)
                c.drawBitmap(banners.load(apps.get(i), bw, bh, whiteCards, rad), null, r, card);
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

    // ---------------------------------------------------------------- partes prontas em bitmap

    private Bitmap barCache;
    private final RectF barKey = new RectF();
    private int barGlassVersion = -1;
    private float barStrength = -1;
    private boolean barPrism;

    /** A barra de vidro só muda com o fundo, o tamanho ou os ajustes: desenha uma vez e copia. */
    private void drawBar(Canvas c) {
        float pad = 18 * dp; // espaço para a sombra do vidro
        if (barCache == null || barCache.isRecycled() || !barKey.equals(bar) || barGlassVersion != glass.version()
                || barStrength != glassStrength || barPrism != prismEdge) {
            if (barCache != null) barCache.recycle();
            barCache = Bitmap.createBitmap(Math.round(bar.width() + 2 * pad), Math.round(bar.height() + 2 * pad),
                    Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(barCache);
            bc.translate(-(bar.left - pad), -(bar.top - pad)); // mesmas coordenadas da tela: o vidro alinha com o fundo
            glass.draw(bc, bar, 22 * dp, 0, 0, glassStrength);
            if (prismEdge) glass.prismEdge(bc, bar, 22 * dp);
            barKey.set(bar);
            barGlassVersion = glass.version();
            barStrength = glassStrength;
            barPrism = prismEdge;
        }
        c.drawBitmap(barCache, bar.left - pad, bar.top - pad, null);
    }

    private Bitmap restShadow, focusShadow;
    private float shadowPad;
    private int shadowW, shadowH;

    /** Sombra normal e sombra de foco (com halo) de um cartão, feitas uma vez por tamanho de cartão. */
    private void ensureShadows(int w, int h, float rad) {
        if (restShadow != null && shadowW == w && shadowH == h) return;
        if (restShadow != null) { restShadow.recycle(); focusShadow.recycle(); }
        shadowW = w; shadowH = h;
        shadowPad = 40 * dp; // cobre o desfoque de 22 dp + deslocamento de 12 dp
        int bw = Math.round(w + 2 * shadowPad), bh = Math.round(h + 2 * shadowPad);
        RectF cr = new RectF(shadowPad, shadowPad, shadowPad + w, shadowPad + h);

        restShadow = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas rc = new Canvas(restShadow);
        shadow.setColor(0xFF000000);
        shadow.setShadowLayer(5 * dp, 0, 2.5f * dp, 0x29141932);
        rc.drawRoundRect(cr, rad, rad, shadow);

        focusShadow = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas fc = new Canvas(focusShadow);
        shadow.setShadowLayer(22 * dp, 0, 12 * dp, 0x80141932);
        fc.drawRoundRect(cr, rad, rad, shadow);
        halo.setShadowLayer(14 * dp, 0, 0, 0xB3FFFFFF); // halo branco suave (aparece até em cartão branco)
        fc.drawRoundRect(cr, rad, rad, halo);
    }

    /** Solta a barra pronta (ela depende do fundo desfocado, que também é solto quando o app vai para o fundo). */
    void releaseBar() { if (barCache != null) { barCache.recycle(); barCache = null; } }
}
