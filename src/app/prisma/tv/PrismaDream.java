package app.prisma.tv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.service.dreams.DreamService;
import android.view.View;

import java.time.LocalDateTime;
import java.util.Random;

import app.prisma.tv.core.ClockText;
import app.prisma.tv.core.Config;
import app.prisma.tv.core.Theme;
import app.prisma.tv.core.ThemeRule;
import app.prisma.tv.core.Wallpaper;
import app.prisma.tv.core.Weather;
import app.prisma.tv.core.WeatherCodes;
import app.prisma.tv.core.WeatherParser;

/**
 * Protetor de tela da Prisma: relógio grande que muda de lugar a cada minuto (não marca a tela),
 * fundo Prisma girando de cor bem devagar, clima, e quase preto de madrugada. Tudo configurável.
 */
public class PrismaDream extends DreamService {
    private DreamView view;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        view = new DreamView(this, Prefs.load(this),
                WeatherParser.parse(Prefs.sp(this).getString("weather_json", null)));
        setContentView(view);
    }

    @Override
    public void onDreamingStarted() { super.onDreamingStarted(); if (view != null) view.start(); }

    @Override
    public void onDreamingStopped() { if (view != null) view.stop(); super.onDreamingStopped(); }

    static final class DreamView extends View {
        private final Config cfg;
        private final Weather weather;
        private final float dp;
        private final Typeface tLight, tHeavy, tMedium;
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Paint layer = new Paint();
        private final ColorMatrix cm = new ColorMatrix();
        private final Icons icons = new Icons();
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Random rnd = new Random();
        private float hue = 0f, posX = 0.5f, posY = 0.45f, alpha = 1f;
        private long lastMove = 0;
        private boolean running;

        DreamView(Context c, Config cfg, Weather w) {
            super(c);
            this.cfg = cfg;
            this.weather = w;
            dp = c.getResources().getDisplayMetrics().density;
            tLight = c.getResources().getFont(R.font.inter_extralight);
            tHeavy = c.getResources().getFont(R.font.inter_extrabold);
            tMedium = c.getResources().getFont(R.font.inter_medium);
        }

        private final Runnable frame = new Runnable() {
            @Override public void run() {
                if (!running) return;
                long now = System.currentTimeMillis();
                if (cfg.dreamColors) hue = (hue + 3f) % 360f;      // ~3° a cada 2 s: uma volta em 4 min
                if (now - lastMove >= 60_000) {                    // muda de lugar a cada minuto, com fade
                    lastMove = now;
                    fadeTo(0f, () -> {
                        posX = 0.3f + rnd.nextFloat() * 0.4f;
                        posY = 0.3f + rnd.nextFloat() * 0.35f;
                        fadeTo(1f, null);
                    });
                }
                invalidate();
                h.postDelayed(this, 2000);
            }
        };

        void start() { running = true; lastMove = System.currentTimeMillis(); h.post(frame); }
        void stop() { running = false; h.removeCallbacksAndMessages(null); }

        private void fadeTo(float target, Runnable end) {
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(alpha, target);
            a.setDuration(cfg.animations ? 1000 : 0);
            a.addUpdateListener(v -> { alpha = (float) v.getAnimatedValue(); invalidate(); });
            if (end != null) a.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(android.animation.Animator x) { end.run(); }
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), hgt = getHeight();
            LocalDateTime now = LocalDateTime.now();
            int hour = now.getHour();
            boolean night = cfg.dreamNightDim && inRange(hour, cfg.dreamNightStart, cfg.dreamNightEnd);

            Theme th = ThemeRule.pick(cfg.themeMode, hour * 60 + now.getMinute(),
                    weather != null ? weather.sunriseMin : null, weather != null ? weather.sunsetMin : null);
            Wallpaper wp = th == Theme.DARK ? cfg.wallNight : cfg.wallDay;
            if (night) {
                c.drawColor(0xFF000000);
            } else if (cfg.dreamColors && !wp.isSolid()) {
                cm.setRotate(0, hue); // gira o matiz do fundo inteiro
                ColorMatrix r = new ColorMatrix(); r.setRotate(1, hue); cm.postConcat(r);
                ColorMatrix b = new ColorMatrix(); b.setRotate(2, hue); cm.postConcat(b);
                layer.setColorFilter(new ColorMatrixColorFilter(cm));
                int s = c.saveLayer(0, 0, w, hgt, layer);
                Wallpapers.draw(c, wp, w, hgt);
                c.restoreToCount(s);
            } else {
                Wallpapers.draw(c, wp, w, hgt);
            }
            if (!cfg.dreamClock && !cfg.dreamWeather) return;

            boolean dark = night || wp.dark;
            int ink = night ? 0x40FFFFFF : (dark ? 0xFFFFFFFF : 0xFF0D1220);
            int soft = night ? 0x33FFFFFF : (dark ? 0xB8FFFFFF : 0x9E191E2D);
            int a = Math.round(alpha * 255);
            float cx = w * posX, cy = hgt * posY;

            if (cfg.dreamClock) {
                String time = ClockText.format(hour, now.getMinute(), 0, cfg.h24, false);
                text.setTypeface("SOLID".equals(cfg.clockStyle) ? tHeavy : tLight);
                text.setTextSize(150 * dp);
                text.setLetterSpacing(-0.04f);
                text.setFontFeatureSettings("'tnum' 1");
                text.setColor(ink);
                text.setAlpha(Math.round(Color.alphaOf(ink) * alpha));
                c.drawText(time, cx - text.measureText(time) / 2, cy, text);
            }
            text.setTypeface(tMedium);
            text.setTextSize(20 * dp);
            text.setLetterSpacing(0f);
            text.setFontFeatureSettings(null);
            text.setColor(soft);
            text.setAlpha(Math.round(Color.alphaOf(soft) * alpha));
            String line = ClockText.dateLine(now.getDayOfWeek().getValue(), now.getDayOfMonth(), now.getMonthValue());
            if (cfg.dreamWeather && weather != null) line += "  ·  " + weather.tempNow + "° " + WeatherCodes.describe(weather.code);
            c.drawText(line, cx - text.measureText(line) / 2, cy + 40 * dp, text);
        }

        private static boolean inRange(int hour, int start, int end) {
            return start <= end ? hour >= start && hour < end : hour >= start || hour < end;
        }
    }

    /** Pequeno auxiliar para o canal alfa de uma cor ARGB. */
    static final class Color {
        static int alphaOf(int argb) { return (argb >>> 24) & 0xFF; }
    }
}
