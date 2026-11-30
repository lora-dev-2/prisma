package app.prisma.tv;

import android.app.Activity;
import android.app.ActivityManager;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.FrameLayout;

import java.time.LocalTime;

import app.prisma.tv.core.Theme;
import app.prisma.tv.core.ThemeMode;
import app.prisma.tv.core.ThemeRule;
import app.prisma.tv.core.Wallpaper;
import app.prisma.tv.core.Weather;
import app.prisma.tv.core.WeatherParser;

/** Tela inicial da Prisma. */
public class HomeActivity extends Activity {
    private static final long WEATHER_EVERY_MS = 30 * 60 * 1000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private HomeView home;
    private Weather weather;
    private Wallpaper current;
    private Bitmap blurred;
    private boolean visible;

    // Valores fixos até a Tarefa 8 (Config)
    private final ThemeMode themeMode = ThemeMode.AUTO;
    private final Wallpaper wallDay = Wallpaper.PRISMA_LIGHT, wallNight = Wallpaper.PRISMA_DARK;
    private final String city = "Belo Horizonte";
    private final double lat = -19.92, lon = -43.94;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!visible) return;
            applyTheme();
            refreshStatus();
            home.invalidate();
            long now = System.currentTimeMillis();
            long step = home.seconds ? 1000 : 60_000;
            ui.postDelayed(this, step - (now % step) + 20);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout root = new FrameLayout(this);
        home = new HomeView(this);
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        weather = WeatherParser.parse(prefs().getString("weather_json", null));
        home.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) { current = null; applyTheme(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        home.setWeather(weather, city);
        ui.removeCallbacks(tick);
        tick.run();
        maybeFetchWeather();
    }

    @Override
    protected void onPause() {
        visible = false;
        ui.removeCallbacks(tick);
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        // Na tela inicial, Voltar não faz nada.
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN && blurred != null && !visible) {
            blurred.recycle();
            blurred = null;
            current = null; // recria ao voltar
        }
    }

    private SharedPreferences prefs() { return getSharedPreferences("prisma", MODE_PRIVATE); }

    /** Escolhe o fundo pelo tema; só refaz o desfoque quando o fundo muda. */
    private void applyTheme() {
        if (home.getWidth() == 0) return;
        LocalTime t = LocalTime.now();
        Theme theme = ThemeRule.pick(themeMode, t.getHour() * 60 + t.getMinute(),
                weather != null ? weather.sunriseMin : null, weather != null ? weather.sunsetMin : null);
        Wallpaper wp = theme == Theme.DARK ? wallNight : wallDay;
        if (wp == current && blurred != null) return;
        Bitmap old = blurred;
        blurred = Wallpapers.blurred(wp, home.getWidth(), home.getHeight());
        current = wp;
        home.setBackdrop(wp, blurred);
        if (old != null) old.recycle();
    }

    private void refreshStatus() {
        boolean wifi = false;
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo n = cm.getActiveNetworkInfo();
            wifi = n != null && n.isConnected();
        }
        boolean bt = false;
        try {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            bt = a != null && a.isEnabled();
        } catch (SecurityException ignored) { }
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        home.setStatus(wifi, bt, mi.availMem / (1024 * 1024), false);
    }

    /** Clima: no máximo a cada 30 min, e só com a tela visível. */
    private void maybeFetchWeather() {
        long last = prefs().getLong("weather_at", 0);
        if (System.currentTimeMillis() - last < WEATHER_EVERY_MS && weather != null) return;
        new Thread(() -> {
            String json = WeatherClient.fetch(lat, lon);
            Weather w = WeatherParser.parse(json);
            if (w == null) return;
            prefs().edit().putString("weather_json", json).putLong("weather_at", System.currentTimeMillis()).apply();
            ui.post(() -> {
                weather = w;
                home.setWeather(w, city);
                applyTheme();
            });
        }, "prisma-clima").start();
    }
}
