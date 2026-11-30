package app.prisma.tv;

import android.app.ActivityManager;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import app.prisma.tv.core.InputRule;

/** Leituras rápidas do estado do aparelho (sem localização: o nome do Wi-Fi não é lido). */
final class Status {
    private Status() {}

    static boolean wifiOn(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkInfo n = cm.getActiveNetworkInfo();
        return n != null && n.isConnected();
    }

    static String wifiLabel(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
        if (n == null || !n.isConnected()) return "Desconectado";
        return n.getType() == ConnectivityManager.TYPE_ETHERNET ? "Conectado por cabo" : "Conectado";
    }

    static boolean bluetoothOn() {
        try {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            return a != null && a.isEnabled();
        } catch (SecurityException e) {
            return false;
        }
    }

    static long ramFreeMb(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem / (1024 * 1024);
    }

    /** Existe alguma porta HDMI (TVs; sticks não têm). */
    static boolean hasInputs(Context c) {
        TvInputManager tim = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
        if (tim == null) return false;
        try {
            for (TvInputInfo i : tim.getTvInputList()) if (InputRule.keep(i.getType(), i.getParentId())) return true;
        } catch (Exception ignored) { }
        return false;
    }
}
