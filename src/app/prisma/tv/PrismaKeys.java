package app.prisma.tv;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import app.prisma.tv.core.Config;

/**
 * Serviço de acessibilidade da Prisma: (1) uma tecla do controle abre um app escolhido;
 * (2) timer de desligar (ao fim, põe a TV para dormir com a ação global de bloqueio).
 * Só vê teclas. Não lê telas nem textos.
 */
public class PrismaKeys extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static PrismaKeys running;
    private static long timerEndsAt = 0;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Config cfg = new Config();

    private final Runnable sleep = () -> {
        timerEndsAt = 0;
        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    };

    @Override
    protected void onServiceConnected() {
        running = this;
        cfg = Prefs.load(this);
        Prefs.sp(this).registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onDestroy() {
        Prefs.sp(this).unregisterOnSharedPreferenceChangeListener(this);
        h.removeCallbacks(sleep);
        if (running == this) running = null;
        timerEndsAt = 0;
        super.onDestroy();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sp, String key) {
        if ("keyCode".equals(key) || "keyApp".equals(key)) cfg = Prefs.load(this);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (cfg.keyCode == 0 || TextUtils.isEmpty(cfg.keyApp) || e.getKeyCode() != cfg.keyCode) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) {
            Intent i = Banners.launchIntent(getPackageManager(), cfg.keyApp);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(i); } catch (Exception ignored) { }
            }
        }
        return true; // consome a tecla escolhida (descer e subir)
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    // ------------------------------------------------------------------ usado pela Prisma

    /** O serviço está ligado nos ajustes de acessibilidade? */
    static boolean isEnabled(Context c) {
        String list = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        String me = new ComponentName(c, PrismaKeys.class).flattenToString();
        return list != null && (list.contains(me) || list.contains(c.getPackageName() + "/.PrismaKeys"));
    }

    /** Liga o timer (minutos > 0) ou desliga (0). @return false se o serviço não estiver ativo. */
    static boolean setTimer(int minutes) {
        PrismaKeys s = running;
        if (s == null) return false;
        s.h.removeCallbacks(s.sleep);
        if (minutes <= 0) { timerEndsAt = 0; return true; }
        timerEndsAt = System.currentTimeMillis() + minutes * 60_000L;
        s.h.postDelayed(s.sleep, minutes * 60_000L);
        return true;
    }

    /** Minutos que faltam (arredondado para cima), ou 0 se não há timer. */
    static int timerLeft() {
        if (timerEndsAt == 0) return 0;
        long ms = timerEndsAt - System.currentTimeMillis();
        return ms <= 0 ? 0 : (int) ((ms + 59_999) / 60_000);
    }

    static Intent accessibilitySettings() {
        return new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
