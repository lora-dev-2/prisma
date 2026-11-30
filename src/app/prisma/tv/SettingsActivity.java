package app.prisma.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.widget.EditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import app.prisma.tv.core.Config;
import app.prisma.tv.core.DockModel;
import app.prisma.tv.core.Palette;
import app.prisma.tv.core.Weather;
import app.prisma.tv.core.WeatherParser;
import app.prisma.tv.core.Spoken;
import app.prisma.tv.core.Theme;
import app.prisma.tv.core.ThemeMode;
import app.prisma.tv.core.ThemeRule;
import app.prisma.tv.core.Wallpaper;

/** Ajustes da Prisma: lista de vidro navegável pelo controle. Tudo é salvo na hora. */
public class SettingsActivity extends Activity {
    /** Uma linha da lista. */
    static final class Row {
        final String title; final boolean header;
        final String[] labels; final java.util.function.IntSupplier get; final java.util.function.IntConsumer set;
        final Runnable action; final java.util.function.Supplier<String> value;
        Row(String title, boolean header, String[] labels, java.util.function.IntSupplier get,
            java.util.function.IntConsumer set, Runnable action, java.util.function.Supplier<String> value) {
            this.title = title; this.header = header; this.labels = labels; this.get = get; this.set = set;
            this.action = action; this.value = value;
        }
    }

    private Config cfg;
    private SettingsView view;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean inSub;

    private static final String[] ACCENT_NAMES = { "Azul", "Rosa", "Verde", "Laranja", "Roxo", "Grafite" };
    private static final int[] ACCENTS = { 0xFF1F6BFF, 0xFFFF4F8B, 0xFF22C55E, 0xFFFF8A00, 0xFF7B5CFF, 0xFF3A3F4B };
    private static final String[] WALL_NAMES = { "Prisma claro", "Prisma escuro", "Preto", "Branco", "Azul escuro" };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        cfg = Prefs.load(this);
        sun = WeatherParser.parse(Prefs.sp(this).getString("weather_json", null));
        setTitle("Ajustes da Prisma"); // o leitor de tela fala o título da janela ao abrir
        view = new SettingsView(this);
        setContentView(view);
        showMain();
    }

    private void save() { Prefs.save(this, cfg); view.invalidate(); }

    /** Último clima salvo: só para o nascer/pôr do sol do tema automático (igual à tela inicial). */
    private Weather sun;
    /** Linha dos ajustes que recebe o foco ao voltar de uma sublista. */
    private String backTo = "Apps da dock";

    /** Volta da sublista para a lista principal, com o foco na linha de onde saiu. */
    private void backToMain() { showMain(); view.focusTitle(backTo); }

    // ------------------------------------------------------------------ linhas

    private Row header(String t) { return new Row(t, true, null, null, null, null, null); }

    private Row toggle(String t, java.util.function.BooleanSupplier g, java.util.function.Consumer<Boolean> s) {
        return new Row(t, false, new String[] { "Desligado", "Ligado" }, () -> g.getAsBoolean() ? 1 : 0,
                i -> { s.accept(i == 1); save(); }, null, null);
    }

    private Row choice(String t, String[] labels, java.util.function.IntSupplier g, java.util.function.IntConsumer s) {
        return new Row(t, false, labels, g, i -> { s.accept(i); save(); }, null, null);
    }

    private Row action(String t, java.util.function.Supplier<String> v, Runnable a) {
        return new Row(t, false, null, null, null, a, v);
    }

    private static int idx(String v, String... opts) { for (int i = 0; i < opts.length; i++) if (opts[i].equals(v)) return i; return 0; }
    private static int wallIdx(Wallpaper w) { for (int i = 0; i < Wallpaper.ALL.length; i++) if (Wallpaper.ALL[i] == w) return i; return 0; }
    private static int accentIdx(int c) { for (int i = 0; i < ACCENTS.length; i++) if (ACCENTS[i] == c) return i; return 0; }

    private static String[] steps(float lo, float hi, float step) {
        List<String> s = new ArrayList<>();
        for (float v = lo; v <= hi + 0.001f; v += step) s.add(Math.round(v * 100) + "%");
        return s.toArray(new String[0]);
    }

    private void showMain() {
        inSub = false;
        List<Row> r = new ArrayList<>();
        r.add(header("Relógio"));
        r.add(choice("Estilo", new String[] { "Vidro fino", "Sólido e grosso" }, () -> idx(cfg.clockStyle, "GLASS", "SOLID"),
                i -> cfg.clockStyle = i == 0 ? "GLASS" : "SOLID"));
        r.add(choice("Tamanho", steps(0.7f, 1.3f, 0.1f), () -> Math.round((cfg.clockScale - 0.7f) * 10),
                i -> cfg.clockScale = 0.7f + i * 0.1f));
        r.add(choice("Formato", new String[] { "24 horas", "12 horas" }, () -> cfg.h24 ? 0 : 1, i -> cfg.h24 = i == 0));
        r.add(toggle("Segundos", () -> cfg.seconds, v -> cfg.seconds = v));
        r.add(choice("Posição", new String[] { "À esquerda", "No centro" }, () -> idx(cfg.clockPos, "LEFT", "CENTER"),
                i -> cfg.clockPos = i == 0 ? "LEFT" : "CENTER"));

        r.add(header("Cores e vidro"));
        r.add(choice("Cor de destaque", ACCENT_NAMES, () -> accentIdx(cfg.accent), i -> cfg.accent = ACCENTS[i]));
        r.add(choice("Intensidade do vidro", steps(0.5f, 1.5f, 0.25f), () -> Math.round((cfg.glassStrength - 0.5f) * 4),
                i -> cfg.glassStrength = 0.5f + i * 0.25f));
        r.add(toggle("Borda arco-íris", () -> cfg.prismEdge, v -> cfg.prismEdge = v));

        r.add(header("O que aparece"));
        r.add(toggle("Data", () -> cfg.showDate, v -> cfg.showDate = v));
        r.add(toggle("Clima", () -> cfg.showWeather, v -> cfg.showWeather = v));
        r.add(toggle("Previsão", () -> cfg.showForecast, v -> cfg.showForecast = v));
        r.add(choice("Tipo de previsão", new String[] { "Próximas horas", "Próximos dias" },
                () -> idx(cfg.forecastMode, "HOURS", "DAYS"), i -> cfg.forecastMode = i == 0 ? "HOURS" : "DAYS"));
        if (NowPlaying.supported(this)) {
            r.add(toggle("Tocando agora", () -> cfg.showNowPlaying, v -> { cfg.showNowPlaying = v; NowPlayingGate.apply(this, v); }));
        } else {
            r.add(action("Tocando agora", () -> "Indisponível neste aparelho", null));
        }
        r.add(toggle("Ícones de Wi-Fi e Bluetooth", () -> cfg.showStatus, v -> cfg.showStatus = v));
        r.add(toggle("Memória livre", () -> cfg.showRam, v -> cfg.showRam = v));

        r.add(header("Dock"));
        r.add(action("Apps da dock", this::dockSummary, this::showDockApps));
        r.add(choice("Posição", new String[] { "Embaixo", "No meio" }, () -> idx(cfg.dockPos, "BOTTOM", "MIDDLE"),
                i -> cfg.dockPos = i == 0 ? "BOTTOM" : "MIDDLE"));
        r.add(choice("Tamanho dos cartões", steps(0.8f, 1.3f, 0.1f), () -> Math.round((cfg.cardSize - 0.8f) * 10),
                i -> cfg.cardSize = 0.8f + i * 0.1f));
        r.add(choice("Estilo dos cartões", new String[] { "Cores da marca", "Branco com ícone" },
                () -> idx(cfg.cardStyle, "BANNER", "WHITE"), i -> cfg.cardStyle = i == 0 ? "BANNER" : "WHITE"));

        r.add(header("Fundo e tema"));
        r.add(choice("Tema", new String[] { "Automático", "Claro", "Escuro" },
                () -> cfg.themeMode == ThemeMode.LIGHT ? 1 : cfg.themeMode == ThemeMode.DARK ? 2 : 0,
                i -> cfg.themeMode = i == 1 ? ThemeMode.LIGHT : i == 2 ? ThemeMode.DARK : ThemeMode.AUTO));
        r.add(choice("Fundo de dia", WALL_NAMES, () -> wallIdx(cfg.wallDay), i -> cfg.wallDay = Wallpaper.ALL[i]));
        r.add(choice("Fundo de noite", WALL_NAMES, () -> wallIdx(cfg.wallNight), i -> cfg.wallNight = Wallpaper.ALL[i]));

        r.add(header("Movimento e som"));
        r.add(toggle("Animações", () -> cfg.animations, v -> cfg.animations = v));
        r.add(toggle("Sons de clique", () -> cfg.sounds, v -> cfg.sounds = v));

        r.add(header("Clima"));
        r.add(action("Cidade", () -> cfg.city, this::askCity));

        r.add(header("Sistema"));
        r.add(choice("Fonte", new String[] { "Inter", "Personalizada" }, () -> idx(cfg.font, "INTER", "CUSTOM"),
                i -> cfg.font = i == 0 ? "INTER" : "CUSTOM"));
        r.add(toggle("Abrir a Prisma ao ligar", () -> cfg.bootToHome, v -> cfg.bootToHome = v));

        r.add(header("Botão do controle"));
        r.add(action("Serviço da Prisma", () -> PrismaKeys.isEnabled(this) ? "Ativo" : "Ativar na acessibilidade",
                () -> startActivity(PrismaKeys.accessibilitySettings())));
        r.add(action("Tecla", () -> cfg.keyCode == 0 ? "Nenhuma" : KeyEvent.keyCodeToString(cfg.keyCode).replace("KEYCODE_", ""),
                this::captureKey));
        r.add(action("Abre o app", () -> cfg.keyApp.isEmpty() ? "Nenhum" : new Banners(this).label(cfg.keyApp), this::chooseKeyApp));

        r.add(header("Protetor de tela"));
        r.add(toggle("Relógio", () -> cfg.dreamClock, v -> cfg.dreamClock = v));
        r.add(toggle("Fundo mudando de cor", () -> cfg.dreamColors, v -> cfg.dreamColors = v));
        r.add(toggle("Clima", () -> cfg.dreamWeather, v -> cfg.dreamWeather = v));
        r.add(toggle("Escurecer de madrugada", () -> cfg.dreamNightDim, v -> cfg.dreamNightDim = v));

        r.add(header("Sobre"));
        r.add(action("Prisma", () -> versionName(), null));
        r.add(action("Dados de clima", () -> "Open-Meteo.com (CC BY 4.0)", null));
        r.add(action("Fonte", () -> "Inter, de Rasmus Andersson (SIL OFL)", null));
        r.add(action("Inspirado em", () -> "Free My TV e Glass TV (MIT)", null));
        view.setRows("Ajustes da Prisma", r);
    }

    private String versionName() {
        try { return "Versão " + getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }

    // ------------------------------------------------------------------ apps da dock

    private String dockSummary() {
        DockModel d = DockModel.decode(cfg.dock);
        return d.visible().size() + " na dock";
    }

    private void showDockApps() {
        inSub = true;
        backTo = "Apps da dock";
        PackageManager pm = getPackageManager();
        TreeMap<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String cat : new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER }) {
            for (ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                String p = ri.activityInfo.packageName;
                if (!p.equals(getPackageName())) apps.put(ri.loadLabel(pm).toString() + " ", p);
            }
        }
        DockModel d = DockModel.decode(cfg.dock);
        List<Row> r = new ArrayList<>();
        r.add(header("OK muda: na dock · fora · escondido. ← → mudam a ordem."));
        Set<String> seen = new HashSet<>();
        for (java.util.Map.Entry<String, String> e : apps.entrySet()) {
            String pkg = e.getValue();
            if (!seen.add(pkg)) continue;
            String label = e.getKey().trim();
            r.add(new Row(label, false, null, null, null, () -> {
                DockModel m = DockModel.decode(cfg.dock);
                if (m.isHidden(pkg)) m.unhide(pkg);
                else if (m.contains(pkg)) m.hide(pkg);
                else m.add(pkg);
                cfg.dock = m.encode();
                save();
            }, () -> {
                DockModel m = DockModel.decode(cfg.dock);
                if (m.isHidden(pkg)) return "Escondido";
                int pos = m.visible().indexOf(pkg);
                return pos >= 0 ? "Na dock · #" + (pos + 1) : "Fora";
            }));
            rowPkg.put(r.get(r.size() - 1), pkg);
        }
        view.setRows("Apps da dock", r);
    }

    private final java.util.Map<Row, String> rowPkg = new java.util.HashMap<>();

    /** ← → numa linha de app da dock: muda a ordem. */
    private boolean moveDockApp(Row row, int delta) {
        String pkg = rowPkg.get(row);
        if (pkg == null) return false;
        DockModel m = DockModel.decode(cfg.dock);
        if (!m.contains(pkg)) return true;
        if (delta < 0) m.moveLeft(pkg); else m.moveRight(pkg);
        cfg.dock = m.encode();
        save();
        return true;
    }

    // ------------------------------------------------------------------ cidade

    private void askCity() {
        EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        in.setHint("Digite o nome da cidade");
        Dialogs.show(Dialogs.builder(this, view.dark())
                .setTitle("Cidade")
                .setView(in)
                .setPositiveButton("Buscar", (d, w) -> searchCity(in.getText().toString().trim()))
                .setNegativeButton("Cancelar", null), view.dark());
    }

    private void searchCity(String name) {
        if (name.isEmpty()) return;
        new Thread(() -> {
            List<String> labels = new ArrayList<>();
            List<double[]> coords = new ArrayList<>();
            List<String> names = new ArrayList<>();
            try {
                String json = WeatherClient.get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=pt&format=json&name="
                        + URLEncoder.encode(name, "UTF-8"));
                JSONArray res = new JSONObject(json).optJSONArray("results");
                for (int i = 0; res != null && i < res.length(); i++) {
                    JSONObject o = res.getJSONObject(i);
                    String n = o.optString("name");
                    labels.add(n + ", " + o.optString("admin1", "") + ", " + o.optString("country", ""));
                    coords.add(new double[] { o.getDouble("latitude"), o.getDouble("longitude") });
                    names.add(n);
                }
            } catch (Exception ignored) { }
            ui.post(() -> {
                if (isFinishing() || isDestroyed()) return; // saiu dos ajustes durante a busca
                showCityResults(labels, coords, names);
            });
        }, "prisma-cidade").start();
    }

    /** Resultado da busca como sublista no mesmo vidro (antes era uma caixa cinza do Android). */
    private void showCityResults(List<String> labels, List<double[]> coords, List<String> names) {
        inSub = true;
        backTo = "Cidade";
        List<Row> r = new ArrayList<>();
        if (labels.isEmpty()) {
            r.add(header("Nenhuma cidade encontrada (ou sem internet)"));
            r.add(action("Buscar de novo", null, this::askCity));
        } else {
            r.add(header("Escolha a cidade"));
            for (int i = 0; i < labels.size(); i++) {
                final int k = i;
                r.add(action(labels.get(i), null, () -> {
                    cfg.city = names.get(k);
                    cfg.lat = coords.get(k)[0];
                    cfg.lon = coords.get(k)[1];
                    Prefs.sp(this).edit().remove("weather_at").apply(); // busca o clima novo ao voltar
                    save();
                    backToMain();
                    view.a11y.say("Cidade: " + names.get(k));
                }));
            }
        }
        view.setRows("Cidade", r);
    }

    // ------------------------------------------------------------------ botão do controle

    private boolean capturing;
    private AlertDialog captureDialog;

    private void captureKey() {
        capturing = true;
        captureDialog = Dialogs.show(Dialogs.builder(this, view.dark())
                .setTitle("Tecla do controle")
                .setMessage("Aperte agora a tecla que vai abrir o app.\n(Setas, OK, Voltar e Início não servem.)")
                .setNegativeButton("Nenhuma", (d, w) -> { capturing = false; cfg.keyCode = 0; save(); })
                .setOnDismissListener(d -> capturing = false), view.dark());
        captureDialog.setOnKeyListener((d, code, ev) -> {
            if (!capturing || ev.getAction() != KeyEvent.ACTION_UP) return false;
            if (isNavKey(code)) return false;
            cfg.keyCode = code;
            capturing = false;
            save();
            d.dismiss();
            return true;
        });
    }

    private static boolean isNavKey(int code) {
        return code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN || code == KeyEvent.KEYCODE_DPAD_LEFT
                || code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_HOME;
    }

    private void chooseKeyApp() {
        PackageManager pm = getPackageManager();
        TreeMap<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String cat : new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER }) {
            for (ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                if (!ri.activityInfo.packageName.equals(getPackageName())) apps.put(ri.loadLabel(pm).toString(), ri.activityInfo.packageName);
            }
        }
        // sublista no mesmo vidro (antes era uma caixa cinza do Android)
        inSub = true;
        backTo = "Abre o app";
        List<Row> r = new ArrayList<>();
        r.add(header("Escolha o app que a tecla abre"));
        r.add(action("Nenhum", () -> cfg.keyApp.isEmpty() ? "Escolhido" : "", () -> { cfg.keyApp = ""; save(); backToMain(); }));
        for (java.util.Map.Entry<String, String> e : apps.entrySet()) {
            String pkg = e.getValue();
            r.add(action(e.getKey(), () -> pkg.equals(cfg.keyApp) ? "Escolhido" : "", () -> { cfg.keyApp = pkg; save(); backToMain(); }));
        }
        view.setRows("Abre o app", r);
    }

    // ------------------------------------------------------------------ teclas

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (capturing) return super.dispatchKeyEvent(e);
        if (e.getAction() != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(e);
        Row row = view.focusedRow();
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK:
                if (inSub) backToMain(); else finish();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP: view.move(-1); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: view.move(+1); return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_DPAD_RIGHT: {
                int d = e.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1;
                if (row != null && row.labels != null) {
                    int n = row.labels.length;
                    row.set.accept(Math.max(0, Math.min(n - 1, row.get.getAsInt() + d)));
                    if (cfg.sounds) view.playSoundEffect(d < 0 ? SoundEffectConstants.NAVIGATION_LEFT : SoundEffectConstants.NAVIGATION_RIGHT);
                    view.a11y.say(valueOf(row));
                } else if (row != null && inSub) {
                    moveDockApp(row, d);
                    view.a11y.say(valueOf(row));
                }
                return true;
            }
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (e.getRepeatCount() > 0 || row == null) return true;
                activate(row);
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    /** OK numa linha: muda a opção, liga/desliga ou abre a ação. */
    private void activate(Row row) {
        if (cfg.sounds) view.playSoundEffect(SoundEffectConstants.CLICK);
        if (row.labels != null) row.set.accept((row.get.getAsInt() + 1) % row.labels.length);
        else if (row.action != null) row.action.run();
        if (row.labels != null || rowPkg.containsKey(row)) view.a11y.say(valueOf(row));
    }

    private static boolean isToggle(Row row) {
        return row.labels != null && row.labels.length == 2 && "Ligado".equals(row.labels[1]);
    }

    /** Valor atual de uma linha, como aparece na tela. */
    private static String valueOf(Row row) {
        if (row.labels != null) return row.labels[Math.max(0, Math.min(row.labels.length - 1, row.get.getAsInt()))];
        return row.value != null ? row.value.get() : "";
    }

    // ------------------------------------------------------------------ desenho

    /** Fundo da Prisma + painel de vidro com a lista. */
    final class SettingsView extends View {
        private final float dp = getResources().getDisplayMetrics().density;
        private final Glass glass = new Glass(dp);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF panel = new RectF(), r = new RectF(), sw = new RectF();
        private final android.graphics.Typeface tBold = Fonts.load(SettingsActivity.this, cfg).bold;
        private final android.graphics.Typeface tMedium = Fonts.load(SettingsActivity.this, cfg).medium;
        private Wallpaper wp;
        private Bitmap blur;
        private String title = "";
        private List<Row> rows = Collections.emptyList();
        private int focus = 0, first = 0;

        /** Onde cada linha foi desenhada (vazio se está fora da tela), para o leitor de tela. */
        private final List<RectF> rowRects = new ArrayList<>();
        final A11y a11y;

        SettingsView(Context c) {
            super(c);
            a11y = new A11y(this, new A11y.Items() {
                @Override public int count() { return rows.size(); }
                @Override public String text(int i) {
                    Row row = rows.get(i);
                    return row.header || isToggle(row) ? row.title : Spoken.setting(row.title, valueOf(row));
                }
                @Override public void bounds(int i, android.graphics.Rect out) {
                    RectF t = i < rowRects.size() ? rowRects.get(i) : null;
                    if (t == null || t.isEmpty()) { out.setEmpty(); return; }
                    out.set(Math.round(t.left), Math.round(t.top), Math.round(t.right), Math.round(t.bottom));
                }
                @Override public int kind(int i) {
                    Row row = rows.get(i);
                    if (row.header) return A11y.HEADING;
                    if (isToggle(row)) return A11y.SWITCH;
                    return row.labels != null || row.action != null ? A11y.BUTTON : A11y.TEXT;
                }
                @Override public boolean enabled(int i) { return true; }
                @Override public boolean checked(int i) { Row row = rows.get(i); return isToggle(row) && row.get.getAsInt() == 1; }
                @Override public String hint(int i) {
                    Row row = rows.get(i);
                    if (rowPkg.containsKey(row)) return "OK muda entre na dock, fora e escondido. Esquerda e direita mudam a ordem";
                    if (row.labels != null && !isToggle(row)) return "Esquerda e direita mudam";
                    return null;
                }
                @Override public int focused() { return focus; }
                @Override public void click(int i) { focus = i; invalidate(); activate(rows.get(i)); }
                @Override public void focus(int i) { focus = i; invalidate(); }
            });
        }

        @Override public android.view.accessibility.AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

        void setRows(String t, List<Row> list) {
            title = t; rows = list; focus = 0; first = 0;
            while (focus < rows.size() && rows.get(focus).header) focus++;
            invalidate();
            a11y.listChanged();
            a11y.say(t);
            post(() -> a11y.focusChanged(focus));
        }

        void focusTitle(String t) {
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).title.equals(t)) { focus = i; break; }
            invalidate();
            post(() -> a11y.focusChanged(focus));
        }

        Row focusedRow() { return focus < rows.size() ? rows.get(focus) : null; }

        void move(int d) {
            int i = focus + d;
            while (i >= 0 && i < rows.size() && rows.get(i).header) i += d;
            if (i < 0 || i >= rows.size()) return;
            focus = i;
            if (cfg.sounds) playSoundEffect(d < 0 ? SoundEffectConstants.NAVIGATION_UP : SoundEffectConstants.NAVIGATION_DOWN);
            invalidate();
            a11y.focusChanged(i);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { wp = null; }

        /** Tema da tela agora (para as caixas do sistema combinarem). */
        boolean dark() { return wp != null ? wp.dark : cfg.themeMode == ThemeMode.DARK; }

        /** Tamanho de fonte do sistema (0,85–1,3). */
        private final float fs = Ui.fontScale(getContext());

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            LocalTime t = LocalTime.now();
            Theme th = ThemeRule.pick(cfg.themeMode, t.getHour() * 60 + t.getMinute(),
                    sun != null ? sun.sunriseMin : null, sun != null ? sun.sunsetMin : null);
            Wallpaper want = th == Theme.DARK ? cfg.wallNight : cfg.wallDay;
            if (want != wp) {
                if (blur != null) blur.recycle();
                wp = want;
                blur = Wallpapers.blurred(wp, w, h);
                glass.setBackdrop(blur, w, h, wp.dark, wp.isSolid());
            }
            Wallpapers.draw(c, wp, w, h);
            boolean dark = wp.dark;
            int ink = Palette.ink(dark), soft = Palette.soft(dark);

            panel.set(Ui.SAFE_H * dp, Ui.SAFE_V * dp, Ui.SAFE_H * dp + 560 * dp, h - Ui.SAFE_V * dp);
            // intensidade limitada a 100% aqui: acima disso o vidro clareia demais para o texto (ver PaletteTest)
            glass.draw(c, panel, 24 * dp, 0, 0, Math.min(cfg.glassStrength, 1f) * 1.15f);
            if (cfg.prismEdge) glass.prismEdge(c, panel, 24 * dp);

            float x = panel.left + 24 * dp;
            text.setTypeface(tBold);
            text.setTextSize(24 * dp * fs); text.setColor(ink); text.setLetterSpacing(-0.02f);
            c.drawText(title, x, panel.top + 46 * dp * fs, text);
            text.setLetterSpacing(0f);

            float top = panel.top + 66 * dp * fs, rowH = 40 * dp * fs;
            int visible = (int) ((panel.bottom - 16 * dp - top) / rowH);
            if (focus < first) first = focus;
            if (focus >= first + visible) first = focus - visible + 1;
            if (first > 0 && rows.get(first - 1).header && focus - (first - 1) < visible) first--;

            while (rowRects.size() < rows.size()) rowRects.add(new RectF());
            for (RectF rr : rowRects) rr.setEmpty();
            for (int i = first; i < rows.size() && i < first + visible; i++) {
                Row row = rows.get(i);
                float y = top + (i - first) * rowH;
                rowRects.get(i).set(panel.left + 12 * dp, y + 2 * dp, panel.right - 12 * dp, y + rowH - 2 * dp);
                if (row.header) {
                    text.setTypeface(tBold);
                    text.setTextSize(13 * dp * fs); text.setColor(soft);
                    c.drawText(row.title.toUpperCase(new java.util.Locale("pt", "BR")), x, y + 27 * dp * fs, text);
                    continue;
                }
                boolean f = i == focus;
                r.set(panel.left + 12 * dp, y + 2 * dp, panel.right - 12 * dp, y + rowH - 2 * dp);
                if (f) {
                    fill.setShadowLayer(10 * dp, 0, 4 * dp, 0x33141932);
                    fill.setColor(0xFFFFFFFF);
                    c.drawRoundRect(r, 10 * dp, 10 * dp, fill);
                    fill.clearShadowLayer();
                }
                boolean light = f || !dark;
                text.setTypeface(tMedium);
                text.setTextSize(16 * dp * fs); text.setColor(Palette.ink(!light));
                c.drawText(row.title, x, y + rowH / 2 + 5.5f * dp * fs, text);

                String val = row.labels != null ? row.labels[Math.max(0, Math.min(row.labels.length - 1, row.get.getAsInt()))]
                        : row.value != null ? row.value.get() : "";
                if (row.labels != null && row.labels.length == 2 && "Ligado".equals(row.labels[1])) {
                    // interruptor
                    boolean on = row.get.getAsInt() == 1;
                    float sw = 36 * dp * fs, sh = 21 * dp * fs, sx = r.right - 12 * dp - sw, sy = r.centerY() - sh / 2;
                    fill.setColor(on ? cfg.accent : (f || !dark ? 0x33121829 : 0x33FFFFFF));
                    this.sw.set(sx, sy, sx + sw, sy + sh); c.drawRoundRect(this.sw, sh / 2, sh / 2, fill);
                    fill.setColor(0xFFFFFFFF);
                    c.drawCircle(on ? sx + sw - sh / 2 : sx + sh / 2, sy + sh / 2, sh / 2 - 2.5f * dp, fill);
                } else if (val != null && !val.isEmpty()) {
                    text.setColor(Palette.soft(!light));
                    String shown = row.labels != null && f ? "‹  " + val + "  ›" : val;
                    c.drawText(shown, r.right - 12 * dp - text.measureText(shown), y + rowH / 2 + 5.5f * dp * fs, text);
                }
            }
        }
    }

    /** Liga/desliga o serviço de "tocando agora" e avisa se falta liberar o acesso. */
    static final class NowPlayingGate {
        static void apply(SettingsActivity a, boolean on) {
            NowPlaying.setEnabled(a, on);
            if (!on || NowPlaying.allowed(a)) return;
            Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            if (i.resolveActivity(a.getPackageManager()) != null) {
                try { a.startActivity(i); return; } catch (Exception ignored) { }
            }
            Dialogs.show(Dialogs.builder(a, a.view.dark())
                    .setTitle("Tocando agora")
                    .setMessage("Esta TV não tem a tela de \"acesso a notificações\". Libere pelo PC:\n\n"
                            + "scripts\\instalar.ps1 -Aparelho <IP> -TocandoAgora")
                    .setPositiveButton("OK", null), a.view.dark());
        }
    }
}
