package app.prisma.tv;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.SoundEffectConstants;
import android.widget.FrameLayout;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.prisma.tv.core.Config;
import app.prisma.tv.core.DockModel;
import app.prisma.tv.core.Theme;
import app.prisma.tv.core.ThemeMode;
import app.prisma.tv.core.ThemeRule;
import app.prisma.tv.core.Wallpaper;
import app.prisma.tv.core.Weather;
import app.prisma.tv.core.WeatherAge;
import app.prisma.tv.core.WeatherParser;

/** Tela inicial da Prisma. */
public class HomeActivity extends Activity {
    private static final long WEATHER_EVERY_MS = 30 * 60 * 1000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private HomeView home;
    private DockView dock;
    private ControlPanel panel;
    private boolean hasInputs;
    private Fonts fonts;
    private FrameLayout root;
    private Weather weather;
    private Wallpaper current;
    private Bitmap blurred;
    private boolean visible;

    private Config cfg;
    private long weatherAt;
    private boolean fetching;
    /** A tela inicial já apareceu desde que o processo começou (o BootReceiver não a reabre por cima de um app). */
    static volatile boolean resumedSinceBoot;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!visible) return;
            applyTheme();
            refreshStatus();
            showWeather();
            home.invalidate();
            long now = System.currentTimeMillis();
            long step = home.seconds ? 1000 : 60_000;
            ui.postDelayed(this, step - (now % step) + 20);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new FrameLayout(this);
        home = new HomeView(this);
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
        // Relógio, fundo e status ficam guardados como uma imagem na GPU: a dock e a Central animam por cima
        // sem redesenhar o relógio (sombra grande + borda arco-íris) a cada quadro. Medido no Mi Stick: 53 → 23 ms.
        home.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        dock = new DockView(this, home.glass);
        root.addView(dock, new FrameLayout.LayoutParams(-1, -1));
        dock.setListener(new DockView.Listener() {
            @Override public void onOpen(String pkg) { openApp(pkg); }
            @Override public void onOptions(String pkg) { showAppOptions(pkg); }
            @Override public void onDockFocused() { home.focusedButton = -1; home.invalidate(); }
        });
        home.setTopListener(new HomeView.TopListener() {
            @Override public void onTopFocus(int which) { dock.setActive(false); focusTop(which); }
            @Override public void onTopClick(int which) { dock.setActive(false); home.focusedButton = which; home.invalidate(); onTopButton(which); }
        });
        android.view.View scrim = new android.view.View(this);
        scrim.setBackgroundColor(0x2E0F1423); // escurece um pouco o fundo com a Central aberta
        scrim.setAlpha(0f);
        scrim.setVisibility(android.view.View.GONE);
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        panel = new ControlPanel(this, home.glass, home.medium(), home.bold());
        panel.setScrim(scrim);
        float density = getResources().getDisplayMetrics().density;
        root.addView(panel, new FrameLayout.LayoutParams(Math.round(ControlPanel.widthDp() * density), -1,
                android.view.Gravity.END));
        panel.setHost(new ControlPanel.Host() {
            // com a Central aberta, o leitor de tela não "vê" o relógio e a dock que ficam atrás dela
            @Override public void onPanelOpened() { behindPanel(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS); }
            @Override public void onPanelClosed() { behindPanel(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES); }
            @Override public void openPrismaSettings() { openSettings(); }
        });
        setContentView(root);
        hasInputs = Status.hasInputs(this);
        cfg = Prefs.load(this);
        weather = WeatherParser.parse(prefs().getString("weather_json", null));
        weatherAt = prefs().getLong("weather_at", 0);
        home.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) { current = null; applyTheme(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        resumedSinceBoot = true;
        applyConfig();
        loadDock();
        showWeather();
        ui.removeCallbacks(tick);
        tick.run();
        maybeFetchWeather();
        home.announce(dock.focusedText()); // só fala com o leitor de tela ligado
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Home apertado com a Prisma já aberta: fecha painéis e volta o foco para a dock
        if (panel.isOpen()) panel.close();
        home.focusedButton = -1;
        home.invalidate();
        dock.setActive(true); // o onResume que vem depois fala o resumo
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
            dock.releaseBar();
            blurred.recycle();
            blurred = null;
            current = null; // recria ao voltar
        }
    }

    private SharedPreferences prefs() { return getSharedPreferences("prisma", MODE_PRIVATE); }

    // ---------------- dock ----------------

    /** Padrão: os apps de vídeo/música mais comuns que estiverem instalados, nesta ordem. */
    private static final String[] DEFAULT_DOCK = { "com.netflix.ninja", "com.google.android.youtube.tv",
            "com.globo.globotv", "com.disney.disneyplus", "com.spotify.tv.android" };

    private DockModel dockModel;

    private Set<String> installedLaunchable() {
        Set<String> s = new HashSet<>();
        PackageManager pm = getPackageManager();
        for (String cat : new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER }) {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(i, 0)) s.add(ri.activityInfo.packageName);
        }
        s.remove(getPackageName());
        return s;
    }

    private void loadDock() {
        Set<String> installed = installedLaunchable();
        String saved = cfg.dock;
        if (saved == null || saved.isEmpty()) {
            List<String> d = new ArrayList<>();
            for (String p : DEFAULT_DOCK) if (installed.contains(p)) d.add(p);
            dockModel = new DockModel(d, new HashSet<>());
        } else {
            dockModel = DockModel.decode(saved);
        }
        dockModel.prune(installed);
        saveDock();
    }

    private void saveDock() {
        cfg.dock = dockModel.encode();
        Prefs.save(this, cfg);
        dock.setApps(dockModel.visible());
    }

    private void openApp(String pkg) {
        Intent i = Banners.launchIntent(getPackageManager(), pkg);
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); } catch (Exception ignored) { }
    }

    /** Opções de um app da dock, no mesmo vidro da Central (antes era a caixa cinza do Android). */
    private void showAppOptions(String pkg) {
        List<String> shown = dockModel.visible();
        int pos = shown.indexOf(pkg);
        boolean first = pos <= 0, last = pos < 0 || pos == shown.size() - 1;
        List<ControlPanel.Item> opts = new ArrayList<>();
        opts.add(new ControlPanel.Item('<', "Mover para a esquerda", first ? "Já é o primeiro" : null, false,
                first ? null : () -> { dockModel.moveLeft(pkg); dock.move(-1); saveDock(); panel.close(); }));
        opts.add(new ControlPanel.Item('>', "Mover para a direita", last ? "Já é o último" : null, false,
                last ? null : () -> { dockModel.moveRight(pkg); dock.move(+1); saveDock(); panel.close(); }));
        opts.add(new ControlPanel.Item('-', "Tirar da dock", "Continua instalado; volta pelos Ajustes", false,
                () -> { dockModel.remove(pkg); saveDock(); panel.close(); }));
        opts.add(new ControlPanel.Item('o', "Esconder app", "Some da dock e da lista de apps", false,
                () -> { dockModel.hide(pkg); saveDock(); panel.close(); }));
        opts.add(new ControlPanel.Item('j', "Informações do app", "Armazenamento, permissões, desinstalar", false,
                () -> { panel.close(); startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }));
        panel.openList(new Banners(this).label(pkg), "Opções do app", opts);
    }

    // ---------------- controle remoto ----------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (panel.isOpen() && panel.onKey(e)) return true;
        int k = e.getKeyCode();
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER;
        // OK: abre ao SOLTAR; segurado (repetição) abre as opções do app em vez de abrir o app
        if (ok && e.getAction() == KeyEvent.ACTION_UP) {
            if (okPending) { okPending = false; if (dock.isActive()) dock.click(); else onTopButton(home.focusedButton); }
            return true;
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(e);
        boolean inDock = dock.isActive();
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (inDock) dock.move(-1); else focusTop(home.focusedButton == 1 && home.hasInputsButton() ? 0 : home.focusedButton);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (inDock) dock.move(+1); else focusTop(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (inDock) { dock.setActive(false); focusTop(1); }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (!inDock) { home.focusedButton = -1; home.invalidate(); dock.setActive(true); }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (e.getRepeatCount() == 0) { okPending = true; return true; }
                if (e.getRepeatCount() == 1 && okPending) { okPending = false; if (inDock) dock.options(); }
                return true;
            case KeyEvent.KEYCODE_MENU:
                if (inDock) dock.options();
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    private boolean okPending;

    private void behindPanel(int mode) {
        home.hideFocus = mode != android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES;
        home.invalidate();
        home.setImportantForAccessibility(mode);
        dock.setImportantForAccessibility(mode);
    }

    private void focusTop(int which) {
        home.focusedButton = which;
        home.invalidate();
        home.topFocusChanged();
        if (dock.sounds) home.playSoundEffect(SoundEffectConstants.NAVIGATION_RIGHT);
    }

    /** Botões de cima: 0 entradas, 1 Central de Controle. */
    private void onTopButton(int which) {
        if (which == 0) panel.openInputs();
        else if (which == 1) panel.openMain();
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    /** Lê a Config e aplica nas camadas (ao abrir e ao voltar dos ajustes). */
    private void applyConfig() {
        Config old = cfg;
        cfg = Prefs.load(this);
        home.clockGlass = "GLASS".equals(cfg.clockStyle);
        home.h24 = cfg.h24;
        home.seconds = cfg.seconds;
        home.clockCenter = "CENTER".equals(cfg.clockPos);
        home.clockScale = cfg.clockScale;
        home.glassStrength = cfg.glassStrength;
        home.prismEdge = cfg.prismEdge;
        home.showDate = cfg.showDate;
        home.showWeather = cfg.showWeather;
        home.showStatus = cfg.showStatus;
        home.showRam = cfg.showRam;
        home.showForecast = cfg.showForecast;
        home.forecastDays = "DAYS".equals(cfg.forecastMode);
        home.showNowPlaying = cfg.showNowPlaying;
        home.cardScale = cfg.cardSize;
        home.dockMiddle = "MIDDLE".equals(cfg.dockPos);
        dock.animations = cfg.animations;
        dock.sounds = cfg.sounds;
        dock.prismEdge = cfg.prismEdge;
        dock.whiteCards = "WHITE".equals(cfg.cardStyle);
        dock.dockMiddle = "MIDDLE".equals(cfg.dockPos);
        dock.cardScale = cfg.cardSize;
        dock.glassStrength = cfg.glassStrength;
        if (old.cardSize != cfg.cardSize || !old.cardStyle.equals(cfg.cardStyle)) dock.clearImages();
        panel.animations = cfg.animations;
        panel.sounds = cfg.sounds;
        panel.glassStrength = cfg.glassStrength;
        panel.accent = cfg.accent;
        if (!old.font.equals(cfg.font) || fonts == null) { fonts = Fonts.load(this, cfg); home.setFonts(fonts); panel.setFonts(fonts); }
        if (old.wallDay != cfg.wallDay || old.wallNight != cfg.wallNight || old.themeMode != cfg.themeMode) current = null;
        if (old.lat != cfg.lat || old.lon != cfg.lon) weather = null;
        home.invalidate();
        dock.invalidate();
    }

    /** Escolhe o fundo pelo tema; só refaz o desfoque quando o fundo muda. */
    private void applyTheme() {
        if (home.getWidth() == 0) return;
        LocalTime t = LocalTime.now();
        Theme theme = ThemeRule.pick(cfg.themeMode, t.getHour() * 60 + t.getMinute(),
                weather != null ? weather.sunriseMin : null, weather != null ? weather.sunsetMin : null);
        Wallpaper wp = theme == Theme.DARK ? cfg.wallNight : cfg.wallDay;
        if (wp == current && blurred != null) return;
        Bitmap old = blurred;
        blurred = Wallpapers.blurred(wp, home.getWidth(), home.getHeight());
        current = wp;
        home.setBackdrop(wp, blurred);
        dock.invalidate();
        if (old != null) old.recycle();
    }

    private void refreshStatus() {
        home.setStatus(Status.wifiOn(this), Status.bluetoothOn(), Status.ramFreeMb(this), hasInputs);
        home.nowPlaying = cfg.showNowPlaying ? NowPlaying.current(this) : null;
    }

    /** Clima: no máximo a cada 30 min, e só com a tela visível. */
    /** Mostra o clima só se for recente; o antigo some (mas o nascer/pôr do sol dele ainda vale para o tema). */
    private void showWeather() {
        home.setWeather(WeatherAge.showable(weatherAt, System.currentTimeMillis()) ? weather : null, cfg.city);
    }

    private void maybeFetchWeather() {
        long last = prefs().getLong("weather_at", 0);
        if (fetching || (System.currentTimeMillis() - last < WEATHER_EVERY_MS && weather != null)) return;
        fetching = true;
        new Thread(() -> {
            String json = WeatherClient.fetch(cfg.lat, cfg.lon);
            Weather w = WeatherParser.parse(json);
            long now = System.currentTimeMillis();
            if (w != null) prefs().edit().putString("weather_json", json).putLong("weather_at", now).apply();
            ui.post(() -> {
                fetching = false;
                if (w == null) { showWeather(); return; }
                weather = w;
                weatherAt = now;
                showWeather();
                applyTheme();
            });
        }, "prisma-clima").start();
    }
}
