package app.prisma.tv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.accessibility.AccessibilityNodeProvider;

import java.time.LocalDateTime;

import app.prisma.tv.core.ClockText;
import app.prisma.tv.core.GlassClock;
import app.prisma.tv.core.Palette;
import app.prisma.tv.core.Spoken;
import app.prisma.tv.core.Wallpaper;
import app.prisma.tv.core.Weather;
import app.prisma.tv.core.WeatherCodes;

/**
 * Camada de cima da tela inicial: fundo, linha de info, relógio gigante, status e botões redondos.
 * Redesenha 1×/min (ou 1×/s com segundos). A dock é outra View, para não redesenhar isto no foco.
 */
final class HomeView extends View {
    // ---- aparência (vira Config na Tarefa 8) ----
    boolean clockGlass = true;
    boolean h24 = true;
    boolean seconds = false;
    boolean clockCenter = false;
    float clockScale = 1f;
    float glassStrength = 1f;
    boolean prismEdge = true;
    boolean showDate = true, showWeather = true, showStatus = true, showRam = false;
    boolean showForecast = true, forecastDays = false, showNowPlaying = false;
    /** Para alinhar a previsão logo acima da dock. */
    float cardScale = 1f;
    boolean dockMiddle = false;
    /** {app, título, pacote} ou null. */
    String[] nowPlaying;

    // ---- dados ----
    private Wallpaper wallpaper = Wallpaper.PRISMA_LIGHT;
    private Weather weather;
    private String city = "";
    private boolean wifiOn, btOn, hasInputs;
    private long ramFreeMb = -1;
    /** -1 nenhum; 0 entradas; 1 central de controle. */
    int focusedButton = -1;
    /** Com a Central aberta por cima, o botão de trás não mostra foco (o anel aparecia na quina do painel). */
    boolean hideFocus;

    final Glass glass;
    private final Icons icons = new Icons();
    private final float dp;
    /** Tamanho de fonte do sistema (0,85–1,3). */
    private final float fs;
    private Typeface tLight, tMedium, tBold, tHeavy;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint clockFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    /** Retângulos dos botões redondos (para foco/clique na Tarefa 7). */
    final RectF inputsButton = new RectF(), controlButton = new RectF();

    HomeView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        fs = Ui.fontScale(c);
        glass = new Glass(dp);
        tLight = c.getResources().getFont(R.font.inter_extralight);
        tMedium = c.getResources().getFont(R.font.inter_medium);
        tBold = c.getResources().getFont(R.font.inter_bold);
        tHeavy = c.getResources().getFont(R.font.inter_extrabold);
        clockStroke.setStyle(Paint.Style.STROKE);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        setWillNotDraw(false);
        a11y = new A11y(this, new A11y.Items() {
            @Override public int count() { return hasInputs ? 3 : 2; }
            @Override public String text(int i) {
                int w = topAt(i);
                return w < 0 ? summaryText() : w == 0 ? "Entradas" : "Central de Controle";
            }
            @Override public void bounds(int i, Rect out) {
                int w = topAt(i);
                RectF src = w < 0 ? summaryRect : w == 0 ? inputsButton : controlButton;
                out.set(Math.round(src.left), Math.round(src.top), Math.round(src.right), Math.round(src.bottom));
            }
            @Override public int kind(int i) { return topAt(i) < 0 ? A11y.TEXT : A11y.BUTTON; }
            @Override public boolean enabled(int i) { return true; }
            @Override public boolean checked(int i) { return false; }
            @Override public String hint(int i) { return null; }
            @Override public int focused() { return focusedButton < 0 ? -1 : posOf(focusedButton); }
            @Override public void click(int i) { int w = topAt(i); if (w >= 0 && top != null) top.onTopClick(w); }
            @Override public void focus(int i) { int w = topAt(i); if (w >= 0 && top != null) top.onTopFocus(w); }
        });
    }

    /** Botões de cima acionados pelo leitor de tela. which: 0 entradas, 1 Central de Controle. */
    interface TopListener {
        void onTopFocus(int which);
        void onTopClick(int which);
    }

    private final A11y a11y;
    private TopListener top;
    /** Área do relógio e da linha de data/clima (para o leitor de tela). */
    private final RectF summaryRect = new RectF();

    void setTopListener(TopListener l) { top = l; }

    @Override public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    /** Posição na lista do leitor de tela → -1 resumo, 0 entradas, 1 Central de Controle. */
    private int topAt(int pos) { return pos == 0 ? -1 : hasInputs ? pos - 1 : 1; }
    private int posOf(int which) { return which == 0 ? (hasInputs ? 1 : -1) : (hasInputs ? 2 : 1); }

    /** O foco do controle foi para um botão de cima. */
    void topFocusChanged() { if (focusedButton >= 0) a11y.focusChanged(posOf(focusedButton)); }

    /** Hora, data e clima como aparecem na tela. */
    String summaryText() {
        LocalDateTime now = LocalDateTime.now();
        String time = ClockText.format(now.getHour(), now.getMinute(), now.getSecond(), h24, false);
        String date = showDate ? ClockText.dateLine(now.getDayOfWeek().getValue(), now.getDayOfMonth(), now.getMonthValue()) : "";
        boolean w = showWeather && weather != null;
        return Spoken.home(time, date, w ? Integer.valueOf(weather.tempNow) : null,
                w ? WeatherCodes.describe(weather.code) : null, w ? city : null);
    }

    /** Fala o resumo da tela inicial e onde está o foco (ao abrir ou voltar para a Prisma). */
    void announce(String focusText) {
        a11y.say(summaryText() + (focusText == null ? "" : " Foco em " + focusText + "."));
    }

    void setFonts(Fonts f) { tLight = f.light; tMedium = f.medium; tBold = f.bold; tHeavy = f.heavy; invalidate(); }

    Typeface medium() { return tMedium; }
    Typeface bold() { return tBold; }

    void setBackdrop(Wallpaper wp, Bitmap blurred) {
        wallpaper = wp;
        glass.setBackdrop(blurred, getWidth(), getHeight(), wp.dark, wp.isSolid());
        invalidate();
    }

    Wallpaper wallpaper() { return wallpaper; }

    boolean hasInputsButton() { return hasInputs; }

    void setWeather(Weather w, String cityName) { weather = w; city = cityName == null ? "" : cityName; invalidate(); }

    void setStatus(boolean wifi, boolean bt, long ramMb, boolean inputs) {
        wifiOn = wifi; btOn = bt; ramFreeMb = ramMb; hasInputs = inputs; invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        boolean dark = wallpaper.dark;
        Wallpapers.draw(c, wallpaper, w, h);

        float left = Ui.SAFE_H * dp, right = w - Ui.SAFE_H * dp, top = 30 * dp;
        int ink = Palette.ink(dark);
        int soft = Palette.soft(dark);

        // ---- botões redondos (topo direito) ----
        float d = 42 * dp, gap = 11 * dp;
        controlButton.set(right - d, top, right, top + d);
        roundButton(c, controlButton, 'g', focusedButton == 1 && !hideFocus, dark);
        float statusRight = controlButton.left - gap;
        if (hasInputs) {
            inputsButton.set(controlButton.left - gap - d, top, controlButton.left - gap, top + d);
            roundButton(c, inputsButton, 'i', focusedButton == 0 && !hideFocus, dark);
            statusRight = inputsButton.left - gap;
        } else {
            inputsButton.setEmpty();
        }

        // ---- status: Wi-Fi, Bluetooth, RAM ----
        if (showStatus) {
            float cy = top + d / 2, x = statusRight - 6 * dp;
            text.setTypeface(tMedium);
            text.setTextSize(14 * dp * fs);
            text.setColor(soft);
            if (showRam && ramFreeMb >= 0) {
                String s = "RAM livre " + ramFreeMb + " MB";
                float tw = text.measureText(s);
                c.drawText(s, x - tw, cy + 5f * dp * fs, text);
                x -= tw + 12 * dp;
            }
            float is = 18 * dp * fs;
            if (btOn) { icons.draw(c, 'b', x - is / 2, cy, is, soft); x -= is + 6 * dp; }
            if (wifiOn) icons.draw(c, 'w', x - is / 2, cy, is, soft);
        }

        // ---- linha de info: data · clima · cidade ----
        LocalDateTime now = LocalDateTime.now();
        text.setTypeface(tMedium);
        text.setTextSize(19 * dp * fs);
        text.setLetterSpacing(-0.01f);
        text.setColor(soft);
        float infoBase = 118 * dp; // como nas maquetes (prisma/docs/mockups/01)
        StringBuilder info = new StringBuilder();
        if (showDate) info.append(ClockText.dateLine(now.getDayOfWeek().getValue(), now.getDayOfMonth(), now.getMonthValue()));
        boolean hasWeather = showWeather && weather != null;
        String wText = hasWeather ? weather.tempNow + "° " + WeatherCodes.describe(weather.code) : null;
        float infoW = text.measureText(info.toString())
                + (hasWeather ? text.measureText("  ·  " + wText) + 24 * dp : 0)
                + (hasWeather && !city.isEmpty() ? text.measureText("  ·  " + city) : 0);
        String cityShown = city;
        if (infoW > right - left && hasWeather && !city.isEmpty()) { // fonte grande: a cidade sai antes de passar da borda
            infoW -= text.measureText("  ·  " + city);
            cityShown = "";
        }
        float x = clockCenter ? (w - infoW) / 2 : left;
        c.drawText(info.toString(), x, infoBase, text);
        x += text.measureText(info.toString());
        if (hasWeather) {
            String sep = info.length() > 0 ? "  ·  " : "";
            c.drawText(sep, x, infoBase, text);
            x += text.measureText(sep);
            icons.draw(c, WeatherCodes.icon(weather.code, weather.isDay), x + 10 * dp, infoBase - 6.5f * dp, 20 * dp, soft);
            x += 24 * dp;
            c.drawText(wText, x, infoBase, text);
            x += text.measureText(wText);
            if (!cityShown.isEmpty()) c.drawText("  ·  " + cityShown, x, infoBase, text);
        }
        text.setLetterSpacing(0f);

        // ---- relógio ----
        String time = ClockText.format(now.getHour(), now.getMinute(), now.getSecond(), h24, seconds);
        drawClock(c, time, w, left, infoBase, dark, ink);
        summaryRect.set(left, infoBase - 24 * dp, right, infoBase + 22 * dp + 165 * dp * clockScale * 0.75f);

        // ---- previsão (esquerda) e tocando agora (direita), na mesma linha, logo acima da dock ----
        if (!dockMiddle) {
            float cardH = 74 * dp * fs;
            float dockTop = h - 30 * dp - (120 * dp * cardScale * 9f / 16f + 20 * dp);
            float rowBottom = dockTop - 20 * dp, rowTop = rowBottom - cardH;
            if (showForecast && weather != null) drawForecast(c, left, rowTop, cardH, dark, ink, soft);
            if (showNowPlaying && nowPlaying != null) drawNowPlaying(c, right, rowTop, cardH, dark, ink, soft);
        }
    }

    private void drawForecast(Canvas c, float left, float top, float h, boolean dark, int ink, int soft) {
        float cw = 58 * dp * fs, gap = 8 * dp, x = left;
        int n = forecastDays ? Math.min(4, weather.days.size() - 1) : Math.min(5, weather.hours.size() - 1);
        for (int i = 0; i < n; i++) {
            String label; int temp; int code;
            if (forecastDays) { Weather.Day d = weather.days.get(i + 1); label = d.weekday; temp = d.max; code = d.code; }
            else { Weather.Hour hr = weather.hours.get(i + 1); label = hr.hour + "h"; temp = hr.temp; code = hr.code; }
            tmp.set(x, top, x + cw, top + h);
            glass.draw(c, tmp, 12 * dp, 0, 0, glassStrength);
            float cx = tmp.centerX();
            text.setTypeface(tMedium); text.setTextSize(14 * dp * fs); text.setColor(soft);
            c.drawText(label, cx - text.measureText(label) / 2, top + 20 * dp * fs, text);
            text.setTypeface(tBold); text.setTextSize(16 * dp * fs); text.setColor(ink);
            String t = temp + "°";
            c.drawText(t, cx - text.measureText(t) / 2 + 2 * dp, top + 42 * dp * fs, text);
            icons.draw(c, WeatherCodes.icon(code, true), cx, top + 59 * dp * fs, 15 * dp * fs, soft);
            x += cw + gap;
        }
    }

    private void drawNowPlaying(Canvas c, float right, float top, float h, boolean dark, int ink, int soft) {
        text.setTypeface(tBold); text.setTextSize(15 * dp * fs);
        String line1 = "Tocando agora";
        String line2 = nowPlaying[1].isEmpty() ? nowPlaying[0] : nowPlaying[0] + " · " + nowPlaying[1];
        text.setTypeface(tMedium); text.setTextSize(13 * dp * fs);
        float textW = Math.min(260 * dp, Math.max(text.measureText(line2), 120 * dp));
        float w = 16 * dp + 40 * dp + 12 * dp + textW + 16 * dp;
        tmp.set(right - w, top, right, top + h);
        glass.draw(c, tmp, 14 * dp, 0, 0, glassStrength);
        // ícone do app
        float ix = tmp.left + 16 * dp, iy = tmp.centerY() - 20 * dp;
        android.graphics.drawable.Drawable icon = null;
        try { icon = getContext().getPackageManager().getApplicationIcon(nowPlaying[2]); } catch (Exception ignored) { }
        if (icon != null) { icon.setBounds((int) ix, (int) iy, (int) (ix + 40 * dp), (int) (iy + 40 * dp)); icon.draw(c); }
        float tx = ix + 52 * dp;
        text.setTypeface(tBold); text.setTextSize(15 * dp * fs); text.setColor(ink);
        c.drawText(line1, tx, tmp.centerY() - 2 * dp, text);
        text.setTypeface(tMedium); text.setTextSize(13 * dp * fs); text.setColor(soft);
        while (text.measureText(line2) > textW && line2.length() > 2) line2 = line2.substring(0, line2.length() - 2);
        c.drawText(line2, tx, tmp.centerY() + 14 * dp, text);
    }

    private void drawClock(Canvas c, String time, int w, float left, float infoBase, boolean dark, int ink) {
        float size = (clockGlass ? 165 : 160) * dp * clockScale;
        Paint p = clockFill;
        p.setTypeface(clockGlass ? tLight : tHeavy);
        p.setTextSize(size);
        p.setFontFeatureSettings("'tnum' 1");
        p.setLetterSpacing(clockGlass ? -0.05f : -0.025f);
        float tw = p.measureText(time);
        float baseline = infoBase + 22 * dp + size * 0.73f;
        float x = clockCenter ? (w - tw) / 2 : left - size * 0.035f;

        if (!clockGlass) {
            p.setShader(null);
            p.clearShadowLayer();
            p.setColor(ink);
            c.drawText(time, x, baseline, p);
            return;
        }
        // vidro fino: sombra suave + preenchimento translúcido + contorno brilhante + arco-íris embaixo
        p.setShader(null);
        p.setColor(GlassClock.fill(dark));
        p.setShadowLayer(22 * dp, 0, 8 * dp, GlassClock.shadow(dark));
        c.drawText(time, x, baseline, p);
        p.clearShadowLayer();

        clockStroke.set(p);
        clockStroke.setStyle(Paint.Style.STROKE);
        int shine = GlassClock.shine(dark);
        if (shine != 0) { // brilho primeiro (um pouco acima), contorno por cima: as laterais ficam com a linha escura
            clockStroke.setStrokeWidth(Math.max(1f, 0.9f * dp));
            clockStroke.setColor(shine);
            c.drawText(time, x, baseline - 1.2f * dp, clockStroke);
        }
        clockStroke.setStrokeWidth(Math.max(1f, 1.1f * dp));
        clockStroke.setColor(GlassClock.edge(dark));
        c.drawText(time, x, baseline, clockStroke);

        if (prismEdge) {
            float topY = baseline - size * 0.75f;
            tmp.set(x, topY, x + tw, baseline + size * 0.05f);
            int layer = c.saveLayer(tmp, null);
            clockStroke.setColor(0xFFFFFFFF);
            clockStroke.setStrokeWidth(Math.max(1.5f, 1.6f * dp));
            clockStroke.setShader(new LinearGradient(x, 0, x + tw, 0,
                    new int[] { 0x00FFFFFF, 0x99FF78AA, 0x99FFD66E, 0xA678EBD2, 0x8C8CAAFF, 0x00FFFFFF },
                    new float[] { 0.25f, 0.42f, 0.52f, 0.62f, 0.72f, 0.88f }, Shader.TileMode.CLAMP));
            c.drawText(time, x, baseline, clockStroke);
            clockStroke.setShader(null);
            // mostra só a parte de baixo dos números (refração)
            mask.setShader(new LinearGradient(0, topY + size * 0.45f, 0, topY + size * 0.68f,
                    0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
            c.drawRect(tmp, mask);
            c.restoreToCount(layer);
        }
    }

    private void roundButton(Canvas c, RectF r, char icon, boolean focused, boolean dark) {
        float cx = r.centerX(), cy = r.centerY(), rad = r.width() / 2;
        if (focused) {
            c.save();
            c.scale(1.1f, 1.1f, cx, cy);
        }
        glass.draw(c, r, rad, getLeftOnScreen(), getTopOnScreen(), glassStrength);
        if (prismEdge && icon == 'g') glass.prismEdge(c, r, rad);
        icons.draw(c, icon, cx, cy, 20 * dp, dark ? 0xFFFFFFFF : 0xFF1C2233);
        if (focused) {
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(1.5f * dp);
            ring.setColor(0xF2FFFFFF);
            c.drawCircle(cx, cy, rad + 0.5f * dp, ring);
            c.restore();
        }
    }

    private float getLeftOnScreen() { return 0; }
    private float getTopOnScreen() { return 0; }
}
