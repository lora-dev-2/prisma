package app.prisma.tv;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.accessibility.AccessibilityNodeProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.prisma.tv.core.InputRule;
import app.prisma.tv.core.Spoken;
import app.prisma.tv.core.SettingsLinks;
import app.prisma.tv.core.SettingsLinks.Link;

/**
 * Central de Controle: painel de vidro que entra pela direita, dentro da própria tela inicial.
 * Modo grade (atalhos) e modo lista (entradas HDMI, tela antiga).
 */
final class ControlPanel extends View {
    static final class Item {
        final char icon; final String title; final String sub; final Runnable action; final boolean on;
        Item(char icon, String title, String sub, boolean on, Runnable action) {
            this.icon = icon; this.title = title; this.sub = sub; this.on = on; this.action = action;
        }
    }

    interface Host {
        void onPanelOpened();
        void onPanelClosed();
        void openPrismaSettings();
    }

    boolean sounds = true, animations = true;
    float glassStrength = 1f;
    int accent = 0xFF1F6BFF;

    private final float dp;
    private final Glass glass;
    private final Icons icons = new Icons();
    private Typeface tMedium, tBold;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF panel = new RectF(), r = new RectF();
    private Host host;

    private boolean open;
    private boolean listMode;
    private String title = "", subtitle = "";
    private final List<Item> items = new ArrayList<>();
    private int focus;
    private float slide = 0f; // 0 fechado … 1 aberto
    private Tween anim;
    /** Escurecimento atrás do painel (View própria: só muda a transparência, sem redesenhar). */
    private View scrim;

    /** Largura da View: painel + margem dos dois lados (a sombra do vidro cabe na margem). */
    static float widthDp() { return 420 + 2 * 20; }

    void setScrim(View s) { scrim = s; }

    ControlPanel(Context c, Glass glass, Typeface medium, Typeface bold) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        this.glass = glass;
        tMedium = medium;
        tBold = bold;
        setVisibility(GONE);
        a11y = new A11y(this, new A11y.Items() {
            @Override public int count() { return items.size(); }
            @Override public String text(int i) { return Spoken.tile(items.get(i).title, items.get(i).sub); }
            @Override public void bounds(int i, Rect out) {
                RectF t = i < tiles.size() ? tiles.get(i) : null;
                if (t == null || t.isEmpty()) { out.setEmpty(); return; }
                out.set(Math.round(t.left), Math.round(t.top), Math.round(t.right), Math.round(t.bottom));
            }
            @Override public int kind(int i) { return A11y.BUTTON; }
            @Override public boolean enabled(int i) { return items.get(i).action != null; }
            @Override public boolean checked(int i) { return false; }
            @Override public String hint(int i) { return null; }
            @Override public int focused() { return open ? focus : -1; }
            @Override public void click(int i) {
                focus = i; invalidate();
                if (sounds) playSoundEffect(SoundEffectConstants.CLICK);
                if (items.get(i).action != null) items.get(i).action.run();
            }
            @Override public void focus(int i) { focus = i; invalidate(); }
        });
    }

    private final A11y a11y;
    /** Onde cada bloco foi desenhado (vazio se rolou para fora), para o leitor de tela. */
    private final List<RectF> tiles = new ArrayList<>();

    @Override public AccessibilityNodeProvider getAccessibilityNodeProvider() { return a11y; }

    void setHost(Host h) { host = h; }
    void setFonts(Fonts f) { tMedium = f.medium; tBold = f.bold; invalidate(); }
    boolean isOpen() { return open; }

    // ------------------------------------------------------------------ abrir / fechar

    void openMain() {
        listMode = false;
        title = "Central de Controle";
        subtitle = "Tudo da TV, sem sair da Prisma";
        items.clear();
        Context c = getContext();
        items.add(link('w', "Wi-Fi", Status.wifiLabel(c), Status.wifiOn(c), Link.WIFI));
        items.add(link('b', "Bluetooth", "Controles e fones", Status.bluetoothOn(), Link.BLUETOOTH));
        items.add(link('v', "Som", "Volume e saída", false, Link.SOUND));
        items.add(link('d', "Tela", "Resolução e imagem", false, Link.DISPLAY));
        List<Item> inputs = inputItems(c);
        if (!inputs.isEmpty()) {
            items.add(new Item('i', "Entradas", inputsSummary(inputs), false, this::openInputs));
        }
        // Timer de desligar: sem ADB o Android TV não deixa um app pôr a TV para dormir
        // (testado: a ação de bloqueio da acessibilidade não faz nada em TV). Fica na Prisma Max.
        items.add(new Item('k', "Timer", "Disponível na Prisma Max", false, null));
        items.add(link('h', "Data e hora", "Fuso e relógio", false, Link.DATETIME));
        items.add(link('x', "Armazenamento", freeStorage(), false, Link.STORAGE));
        items.add(new Item('*', "Ajustes da Prisma", "Relógio, cores, fundos", false, () -> {
            close(); if (host != null) host.openPrismaSettings();
        }));
        items.add(link('g', "Todos os ajustes", "Do Android", false, Link.ALL_SETTINGS));
        items.add(new Item('<', "Tela antiga", "Abrir outra tela inicial", false, this::openOldHomes));
        focus = 0;
        show();
    }

    void openInputs() {
        listMode = true;
        title = "Entradas";
        subtitle = "Escolha o que mostrar na TV";
        items.clear();
        items.addAll(inputItems(getContext()));
        focus = 0;
        show();
    }

    void openOldHomes() {
        listMode = true;
        title = "Tela antiga";
        subtitle = "Abre outra tela inicial (o Início padrão continua a Prisma)";
        items.clear();
        PackageManager pm = getContext().getPackageManager();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : pm.queryIntentActivities(home, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getContext().getPackageName()) || ri.activityInfo.name.endsWith("FallbackHome")) continue;
            String label = ri.loadLabel(pm).toString();
            ComponentName cn = new ComponentName(pkg, ri.activityInfo.name);
            items.add(new Item('<', label, pkg, false, () -> launch(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME).setComponent(cn))));
        }
        if (items.isEmpty()) items.add(new Item('<', "Nenhuma outra tela inicial", "Instale ou reative uma", false, null));
        focus = 0;
        show();
    }

    private void show() {
        boolean wasOpen = open;
        open = true;
        // o painel vira uma imagem na GPU: deslizar é só mover a imagem (no Mi Stick: 65 ms → ver medir-fluidez.ps1)
        setLayerType(LAYER_TYPE_HARDWARE, null);
        // leitor de tela: diz o nome do painel (Android 9+ anuncia o painel sozinho ao aparecer) e o bloco em foco
        if (!wasOpen && Build.VERSION.SDK_INT >= 28) setAccessibilityPaneTitle(title); else a11y.say(title);
        if (!wasOpen && host != null) host.onPanelOpened();
        a11y.listChanged();
        post(() -> a11y.focusChanged(focus));
        setVisibility(VISIBLE);
        if (scrim != null) scrim.setVisibility(VISIBLE);
        invalidate();
        if (!wasOpen) animateTo(1f, null);
    }

    void close() {
        if (!open) return;
        open = false;
        animateTo(0f, () -> {
            setVisibility(GONE);
            if (scrim != null) scrim.setVisibility(GONE);
            setLayerType(LAYER_TYPE_NONE, null); // solta a memória da imagem
            if (host != null) host.onPanelClosed();
        });
    }

    private void animateTo(float target, Runnable end) {
        if (anim != null) anim.cancel();
        if (!animations) { applySlide(target); if (end != null) end.run(); return; }
        float from = slide;
        anim = Tween.run(this, 220, true, x -> applySlide(from + (target - from) * x), end);
    }

    /** Desliza movendo a View (sem redesenhar) e esmaece o fundo. */
    private void applySlide(float s) {
        slide = s;
        setTranslationX((1f - s) * widthDp() * dp); // não usa getWidth(): na 1ª abertura a View ainda não foi medida
        if (scrim != null) scrim.setAlpha(s);
    }

    // ------------------------------------------------------------------ teclas

    boolean onKey(KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return true;
        int cols = listMode ? 1 : 2;
        int n = items.size();
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
                if (listMode) openMain(); else close();
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (cols == 2 && focus % 2 == 1) moveTo(focus - 1, SoundEffectConstants.NAVIGATION_LEFT);
                else if (focus % 2 == 0) close();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (cols == 2 && focus % 2 == 0 && focus + 1 < n) moveTo(focus + 1, SoundEffectConstants.NAVIGATION_RIGHT);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (focus - cols >= 0) moveTo(focus - cols, SoundEffectConstants.NAVIGATION_UP);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focus + cols < n) moveTo(focus + cols, SoundEffectConstants.NAVIGATION_DOWN);
                else if (cols == 2 && focus + 1 < n && focus % 2 == 0) moveTo(n - 1, SoundEffectConstants.NAVIGATION_DOWN);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (e.getRepeatCount() == 1 && focus < n && "Timer".equals(items.get(focus).title)) {
                    testTimerOneMinute(); // OK segurado no Timer: teste de 1 minuto
                    return true;
                }
                if (e.getRepeatCount() == 0 && focus < n && items.get(focus).action != null) {
                    if (sounds) playSoundEffect(SoundEffectConstants.CLICK);
                    items.get(focus).action.run();
                }
                return true;
            case KeyEvent.KEYCODE_HOME:
                return false;
            default:
                return true;
        }
    }

    private void moveTo(int i, int sound) {
        focus = i;
        if (sounds) playSoundEffect(sound);
        invalidate();
        a11y.focusChanged(i);
    }

    // ------------------------------------------------------------------ ações

    private Item link(char icon, String title, String sub, boolean on, Link l) {
        return new Item(icon, title, sub, on, () -> openLink(l));
    }

    private void openLink(Link l) {
        PackageManager pm = getContext().getPackageManager();
        for (String[] t : SettingsLinks.chain(l)) {
            Intent i = new Intent();
            if (t[0] != null) i.setAction(t[0]);
            if (t[1] != null) i.setPackage(t[1]);
            if (t[2] != null) i.setComponent(ComponentName.unflattenFromString(t[2]));
            if (i.resolveActivity(pm) != null && launch(i)) return;
        }
    }

    private static final int[] TIMER_STEPS = { 0, 15, 30, 60, 90, 120 };

    /** OK no Timer: desligado → 15 → 30 → 60 → 90 → 120 → desligado. */
    private void cycleTimer() {
        if (!PrismaKeys.isEnabled(getContext())) { launch(PrismaKeys.accessibilitySettings()); return; }
        int left = PrismaKeys.timerLeft(), next = 0;
        for (int s : TIMER_STEPS) if (s > left) { next = s; break; }
        if (left >= 120) next = 0;
        if (!PrismaKeys.setTimer(next)) { launch(PrismaKeys.accessibilitySettings()); return; }
        int keep = focus;
        openMain();
        focus = keep;
        invalidate();
    }

    /** Teste (OK segurado no Timer): desliga em 1 minuto. */
    void testTimerOneMinute() { if (PrismaKeys.setTimer(1)) { int keep = focus; openMain(); focus = keep; } }

    private boolean launch(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            close();
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private List<Item> inputItems(Context c) {
        List<Item> out = new ArrayList<>();
        TvInputManager tim = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
        if (tim == null) return out;
        boolean tcl = Build.MANUFACTURER.toLowerCase(Locale.ROOT).contains("tcl") || isInstalled(c, "com.tcl.tv");
        try {
            for (TvInputInfo info : tim.getTvInputList()) {
                if (!InputRule.keep(info.getType(), info.getParentId())) continue;
                boolean on = InputRule.isConnected(tim.getInputState(info.getId()), tcl);
                CharSequence label = info.loadLabel(c);
                String id = info.getId();
                out.add(new Item('i', TextUtils.isEmpty(label) ? "HDMI" : label.toString(),
                        on ? "Conectado" : "Nada conectado", on,
                        () -> launch(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(id)))));
            }
        } catch (Exception ignored) { }
        Intent live = c.getPackageManager().getLaunchIntentForPackage("com.tcl.tv");
        if (live == null) live = c.getPackageManager().getLeanbackLaunchIntentForPackage("com.tcl.tv");
        if (live != null) {
            Intent l2 = live;
            out.add(new Item('i', "TV ao vivo", "Canais da antena", false, () -> launch(l2)));
        }
        return out;
    }

    private static String inputsSummary(List<Item> inputs) {
        StringBuilder b = new StringBuilder();
        for (Item i : inputs) {
            if (!i.on && !"TV ao vivo".equals(i.title)) continue;
            if (b.length() > 0) b.append(" · ");
            b.append(i.title);
        }
        return b.length() > 0 ? b.toString() : inputs.size() + " entradas";
    }

    private static boolean isInstalled(Context c, String pkg) {
        try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Exception e) { return false; }
    }

    private static String freeStorage() {
        try {
            StatFs s = new StatFs(Environment.getDataDirectory().getPath());
            double gb = s.getAvailableBytes() / 1e9;
            return String.format(new Locale("pt", "BR"), "%.1f GB livres", gb);
        } catch (Exception e) {
            return "";
        }
    }

    // ------------------------------------------------------------------ desenho

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        boolean dark = glass.isDark();
        float m = 20 * dp;
        panel.set(m, m, w - m, h - m);
        // o vidro pega o pedaço do fundo pela posição da View na tela (ela fica encostada à direita)
        glass.draw(c, panel, 24 * dp, getLeft(), getTop(), glassStrength * 1.15f);
        glass.prismEdge(c, panel, 24 * dp);

        int ink = dark ? 0xFFFFFFFF : 0xFF121829, soft = dark ? 0x99FFFFFF : 0x8C121829;
        float x = panel.left + 22 * dp, y = panel.top + 46 * dp;
        text.setTypeface(tBold); text.setTextSize(24 * dp); text.setColor(ink); text.setLetterSpacing(-0.02f);
        c.drawText(title, x, y, text);
        text.setTypeface(tMedium); text.setTextSize(12.5f * dp); text.setColor(soft); text.setLetterSpacing(0f);
        c.drawText(subtitle, x, y + 22 * dp, text);

        float top = y + 40 * dp, gap = 8 * dp;
        int cols = listMode ? 1 : 2;
        float tw = (panel.width() - 44 * dp - (cols - 1) * gap) / cols;
        float th = listMode ? 50 * dp : 56 * dp;
        int rows = (items.size() + cols - 1) / cols;
        float maxRows = (panel.bottom - 18 * dp - top) / (th + gap);
        int firstRow = 0;
        int focusRow = focus / cols;
        if (rows > maxRows) firstRow = Math.max(0, Math.min(focusRow - (int) maxRows + 1, rows - (int) maxRows));
        while (tiles.size() < items.size()) tiles.add(new RectF());
        for (RectF t : tiles) t.setEmpty();

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < items.size(); i++) {
                boolean f = i == focus;
                if ((pass == 0) == f) continue;
                int row = i / cols - firstRow, col = i % cols;
                if (row < 0 || row >= (int) maxRows) continue;
                // último item sozinho na grade ocupa a linha inteira
                boolean full = !listMode && i == items.size() - 1 && items.size() % 2 == 1;
                float lx = x + col * (tw + gap);
                r.set(lx, top + row * (th + gap), full ? x + 2 * tw + gap : lx + tw, top + row * (th + gap) + th);
                tiles.get(i).set(r);
                drawTile(c, items.get(i), r, f, dark);
            }
        }
    }

    private void drawTile(Canvas c, Item it, RectF r, boolean focused, boolean dark) {
        c.save();
        if (focused) c.scale(1.04f, 1.04f, r.centerX(), r.centerY());
        fill.setShadowLayer(focused ? 14 * dp : 0, 0, focused ? 6 * dp : 0, 0x40141932);
        fill.setColor(focused ? 0xFFFFFFFF : (dark ? 0x1AFFFFFF : 0x9EFFFFFF));
        c.drawRoundRect(r, 14 * dp, 14 * dp, fill);
        fill.clearShadowLayer();
        float cx = r.left + 26 * dp, cy = r.centerY();
        fill.setColor(it.on ? accent : (focused || !dark ? 0xFFE9ECF3 : 0x26FFFFFF));
        c.drawCircle(cx, cy, 14 * dp, fill);
        int iconColor = it.on ? 0xFFFFFFFF : (focused || !dark ? 0xFF1C2233 : 0xFFFFFFFF);
        icons.draw(c, it.icon, cx, cy, 16 * dp, iconColor);
        int ink = focused || !dark ? 0xFF121829 : 0xFFFFFFFF, soft = focused || !dark ? 0x8C121829 : 0x99FFFFFF;
        float tx = cx + 24 * dp;
        text.setTypeface(tBold); text.setTextSize(13.5f * dp); text.setColor(ink);
        boolean hasSub = it.sub != null && !it.sub.isEmpty();
        c.drawText(ellipsize(it.title, r.right - tx - 10 * dp), tx, hasSub ? cy - 1 * dp : cy + 5 * dp, text);
        if (hasSub) {
            text.setTypeface(tMedium); text.setTextSize(11 * dp); text.setColor(soft);
            c.drawText(ellipsize(it.sub, r.right - tx - 10 * dp), tx, cy + 14 * dp, text);
        }
        c.restore();
    }

    private String ellipsize(String s, float max) {
        if (text.measureText(s) <= max) return s;
        while (s.length() > 1 && text.measureText(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
