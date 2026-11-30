package app.prisma.tv;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

import app.prisma.tv.core.Config;
import app.prisma.tv.core.ConfigCodec;

/** Config ↔ SharedPreferences ("prisma"). */
final class Prefs {
    static final String FILE = "prisma";

    private Prefs() {}

    static SharedPreferences sp(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    static Config load(Context c) {
        Map<String, String> m = new HashMap<>();
        for (Map.Entry<String, ?> e : sp(c).getAll().entrySet()) {
            if (e.getValue() instanceof String) m.put(e.getKey(), (String) e.getValue());
        }
        return ConfigCodec.fromMap(m);
    }

    static void save(Context c, Config cfg) {
        SharedPreferences.Editor ed = sp(c).edit();
        for (Map.Entry<String, String> e : ConfigCodec.toMap(cfg).entrySet()) ed.putString(e.getKey(), e.getValue());
        ed.apply();
    }
}
