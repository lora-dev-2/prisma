package app.prisma.tv.core;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Config ↔ mapa de textos (SharedPreferences). Valor inválido volta ao padrão; números são limitados. */
public final class ConfigCodec {
    private ConfigCodec() {}

    public static Map<String, String> toMap(Config c) {
        Map<String, String> m = new HashMap<>();
        m.put("themeMode", c.themeMode.name);
        m.put("wallDay", c.wallDay.name);
        m.put("wallNight", c.wallNight.name);
        m.put("clockStyle", c.clockStyle);
        m.put("clockScale", f(c.clockScale));
        m.put("h24", b(c.h24));
        m.put("seconds", b(c.seconds));
        m.put("clockPos", c.clockPos);
        m.put("accent", Integer.toString(c.accent));
        m.put("glassStrength", f(c.glassStrength));
        m.put("prismEdge", b(c.prismEdge));
        m.put("showDate", b(c.showDate));
        m.put("showWeather", b(c.showWeather));
        m.put("showForecast", b(c.showForecast));
        m.put("showNowPlaying", b(c.showNowPlaying));
        m.put("showStatus", b(c.showStatus));
        m.put("showRam", b(c.showRam));
        m.put("showAppNames", b(c.showAppNames));
        m.put("forecastMode", c.forecastMode);
        m.put("dockPos", c.dockPos);
        m.put("cardSize", f(c.cardSize));
        m.put("cardStyle", c.cardStyle);
        m.put("animations", b(c.animations));
        m.put("sounds", b(c.sounds));
        m.put("city", c.city);
        m.put("lat", Double.toString(c.lat));
        m.put("lon", Double.toString(c.lon));
        m.put("font", c.font);
        m.put("bootToHome", b(c.bootToHome));
        m.put("dock", c.dock);
        m.put("dreamClock", b(c.dreamClock));
        m.put("dreamColors", b(c.dreamColors));
        m.put("dreamWeather", b(c.dreamWeather));
        m.put("dreamNightDim", b(c.dreamNightDim));
        m.put("dreamNightStart", Integer.toString(c.dreamNightStart));
        m.put("dreamNightEnd", Integer.toString(c.dreamNightEnd));
        m.put("keyCode", Integer.toString(c.keyCode));
        m.put("keyApp", c.keyApp);
        return m;
    }

    public static Config fromMap(Map<String, String> m) {
        Config d = new Config(), c = new Config();
        ThemeMode tm = ThemeMode.of(m.get("themeMode"));
        c.themeMode = tm != null ? tm : d.themeMode;
        Wallpaper w = Wallpaper.of(m.get("wallDay"));
        c.wallDay = w != null ? w : d.wallDay;
        w = Wallpaper.of(m.get("wallNight"));
        c.wallNight = w != null ? w : d.wallNight;
        c.clockStyle = oneOf(m.get("clockStyle"), d.clockStyle, "GLASS", "SOLID");
        c.clockScale = fl(m.get("clockScale"), d.clockScale, 0.7f, 1.3f);
        c.h24 = bo(m.get("h24"), d.h24);
        c.seconds = bo(m.get("seconds"), d.seconds);
        c.clockPos = oneOf(m.get("clockPos"), d.clockPos, "LEFT", "CENTER");
        c.accent = in(m.get("accent"), d.accent, Integer.MIN_VALUE, Integer.MAX_VALUE);
        c.glassStrength = fl(m.get("glassStrength"), d.glassStrength, 0.5f, 1.5f);
        c.prismEdge = bo(m.get("prismEdge"), d.prismEdge);
        c.showDate = bo(m.get("showDate"), d.showDate);
        c.showWeather = bo(m.get("showWeather"), d.showWeather);
        c.showForecast = bo(m.get("showForecast"), d.showForecast);
        c.showNowPlaying = bo(m.get("showNowPlaying"), d.showNowPlaying);
        c.showStatus = bo(m.get("showStatus"), d.showStatus);
        c.showRam = bo(m.get("showRam"), d.showRam);
        c.showAppNames = bo(m.get("showAppNames"), d.showAppNames);
        c.forecastMode = oneOf(m.get("forecastMode"), d.forecastMode, "HOURS", "DAYS");
        c.dockPos = oneOf(m.get("dockPos"), d.dockPos, "BOTTOM", "MIDDLE");
        c.cardSize = fl(m.get("cardSize"), d.cardSize, 0.8f, 1.3f);
        c.cardStyle = oneOf(m.get("cardStyle"), d.cardStyle, "BANNER", "WHITE");
        c.animations = bo(m.get("animations"), d.animations);
        c.sounds = bo(m.get("sounds"), d.sounds);
        String city = m.get("city");
        c.city = city != null && !city.trim().isEmpty() ? city.trim() : d.city;
        c.lat = db(m.get("lat"), d.lat, -90, 90);
        c.lon = db(m.get("lon"), d.lon, -180, 180);
        c.font = oneOf(m.get("font"), d.font, "INTER", "CUSTOM");
        c.bootToHome = bo(m.get("bootToHome"), d.bootToHome);
        String dock = m.get("dock");
        c.dock = dock != null ? dock : d.dock;
        c.dreamClock = bo(m.get("dreamClock"), d.dreamClock);
        c.dreamColors = bo(m.get("dreamColors"), d.dreamColors);
        c.dreamWeather = bo(m.get("dreamWeather"), d.dreamWeather);
        c.dreamNightDim = bo(m.get("dreamNightDim"), d.dreamNightDim);
        c.dreamNightStart = in(m.get("dreamNightStart"), d.dreamNightStart, 0, 23);
        c.dreamNightEnd = in(m.get("dreamNightEnd"), d.dreamNightEnd, 0, 23);
        c.keyCode = in(m.get("keyCode"), d.keyCode, 0, 1000);
        String app = m.get("keyApp");
        c.keyApp = app != null ? app : d.keyApp;
        return c;
    }

    private static String b(boolean v) { return v ? "1" : "0"; }
    private static String f(float v) { return String.format(Locale.US, "%.3f", v); }

    private static boolean bo(String s, boolean def) {
        if ("1".equals(s) || "true".equals(s)) return true;
        if ("0".equals(s) || "false".equals(s)) return false;
        return def;
    }

    private static float fl(String s, float def, float lo, float hi) {
        try { return Math.max(lo, Math.min(hi, Float.parseFloat(s))); } catch (Exception e) { return def; }
    }

    private static double db(String s, double def, double lo, double hi) {
        try { double v = Double.parseDouble(s); return v < lo || v > hi ? def : v; } catch (Exception e) { return def; }
    }

    private static int in(String s, int def, int lo, int hi) {
        try { return Math.max(lo, Math.min(hi, Integer.parseInt(s))); } catch (Exception e) { return def; }
    }

    private static String oneOf(String s, String def, String... ok) {
        for (String o : ok) if (o.equals(s)) return s;
        return def;
    }
}
