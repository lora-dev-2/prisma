package app.prisma.tv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.time.LocalDateTime;

import app.prisma.tv.core.ClockText;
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

    // ---- dados ----
    private Wallpaper wallpaper = Wallpaper.PRISMA_LIGHT;
    private Weather weather;
    private String city = "";
    private boolean wifiOn, btOn, hasInputs;
    private long ramFreeMb = -1;
    /** -1 nenhum; 0 entradas; 1 central de controle. */
    int focusedButton = -1;

    final Glass glass;
    private final Icons icons = new Icons();
    private final float dp;
    private final Typeface tLight, tMedium, tBold, tHeavy;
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
        glass = new Glass(dp);
        tLight = c.getResources().getFont(R.font.inter_extralight);
        tMedium = c.getResources().getFont(R.font.inter_medium);
        tBold = c.getResources().getFont(R.font.inter_bold);
        tHeavy = c.getResources().getFont(R.font.inter_extrabold);
        clockStroke.setStyle(Paint.Style.STROKE);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        setWillNotDraw(false);
    }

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

        float left = 40 * dp, right = w - 40 * dp, top = 30 * dp;
        int ink = dark ? 0xFFFFFFFF : 0xFF0D1220;
        int soft = dark ? 0xB8FFFFFF : 0x9E191E2D;

        // ---- botões redondos (topo direito) ----
        float d = 42 * dp, gap = 11 * dp;
        controlButton.set(right - d, top, right, top + d);
        roundButton(c, controlButton, 'g', focusedButton == 1, dark);
        float statusRight = controlButton.left - gap;
        if (hasInputs) {
            inputsButton.set(controlButton.left - gap - d, top, controlButton.left - gap, top + d);
            roundButton(c, inputsButton, 'i', focusedButton == 0, dark);
            statusRight = inputsButton.left - gap;
        } else {
            inputsButton.setEmpty();
        }

        // ---- status: Wi-Fi, Bluetooth, RAM ----
        if (showStatus) {
            float cy = top + d / 2, x = statusRight - 6 * dp;
            text.setTypeface(tMedium);
            text.setTextSize(12 * dp);
            text.setColor(soft);
            if (showRam && ramFreeMb >= 0) {
                String s = "RAM livre " + ramFreeMb + " MB";
                float tw = text.measureText(s);
                c.drawText(s, x - tw, cy + 4.3f * dp, text);
                x -= tw + 10 * dp;
            }
            if (btOn) { icons.draw(c, 'b', x - 8 * dp, cy, 16 * dp, soft); x -= 22 * dp; }
            if (wifiOn) icons.draw(c, 'w', x - 8 * dp, cy, 16 * dp, soft);
        }

        // ---- linha de info: data · clima · cidade ----
        LocalDateTime now = LocalDateTime.now();
        text.setTypeface(tMedium);
        text.setTextSize(19 * dp);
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
            if (!city.isEmpty()) c.drawText("  ·  " + city, x, infoBase, text);
        }
        text.setLetterSpacing(0f);

        // ---- relógio ----
        String time = ClockText.format(now.getHour(), now.getMinute(), now.getSecond(), h24, seconds);
        drawClock(c, time, w, left, infoBase, dark, ink);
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
        p.setColor(dark ? 0x38A0C4FF : 0x61FFFFFF);
        p.setShadowLayer(22 * dp, 0, 8 * dp, dark ? 0x553C82E6 : 0x2E28325A);
        c.drawText(time, x, baseline, p);
        p.clearShadowLayer();

        clockStroke.set(p);
        clockStroke.setStyle(Paint.Style.STROKE);
        clockStroke.setStrokeWidth(Math.max(1f, 1.1f * dp));
        clockStroke.setColor(dark ? 0xD9BEDCFF : 0xF2FFFFFF);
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
