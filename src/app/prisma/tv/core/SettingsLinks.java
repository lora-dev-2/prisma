package app.prisma.tv.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Para cada atalho da Central de Controle, a ordem de intents a tentar.
 * Cada item é {action ou null, pacote ou null, componente "pacote/.Classe" ou null}.
 * Toda cadeia termina em ACTION_SETTINGS e depois na tela principal de ajustes da TV.
 * (Ações verificadas no código do app de ajustes do Android TV 9 e no Free My TV.)
 */
public final class SettingsLinks {
    private SettingsLinks() {}

    /** Atalhos. (Sem enum: ver Theme.) */
    public static final class Link {
        public static final Link WIFI = new Link("WIFI");
        public static final Link BLUETOOTH = new Link("BLUETOOTH");
        public static final Link SOUND = new Link("SOUND");
        public static final Link DISPLAY = new Link("DISPLAY");
        public static final Link DATETIME = new Link("DATETIME");
        public static final Link STORAGE = new Link("STORAGE");
        public static final Link APPS = new Link("APPS");
        public static final Link ALL_SETTINGS = new Link("ALL_SETTINGS");
        public static final Link[] ALL = { WIFI, BLUETOOTH, SOUND, DISPLAY, DATETIME, STORAGE, APPS, ALL_SETTINGS };

        public final String name;
        private Link(String n) { name = n; }
        @Override public String toString() { return name; }
    }

    static final String TV_SETTINGS = "com.android.tv.settings";

    public static List<String[]> chain(Link l) {
        List<String[]> c = new ArrayList<>();
        if (l == Link.WIFI) c.add(a("android.settings.WIFI_SETTINGS"));
        else if (l == Link.BLUETOOTH) {
            c.add(a("com.google.android.intent.action.CONNECT_INPUT"));
            c.add(a("android.settings.BLUETOOTH_SETTINGS"));
        } else if (l == Link.SOUND) c.add(a("android.settings.SOUND_SETTINGS"));
        else if (l == Link.DISPLAY) {
            c.add(new String[] { "android.settings.DISPLAY_SETTINGS", TV_SETTINGS, null });
            c.add(a("android.settings.DISPLAY_SETTINGS"));
        } else if (l == Link.DATETIME) c.add(a("android.settings.DATE_SETTINGS"));
        else if (l == Link.STORAGE) c.add(a("android.settings.INTERNAL_STORAGE_SETTINGS"));
        else if (l == Link.APPS) c.add(a("android.settings.MANAGE_APPLICATIONS_SETTINGS"));
        c.add(a("android.settings.SETTINGS"));
        c.add(new String[] { null, null, TV_SETTINGS + "/.MainSettings" });
        return c;
    }

    private static String[] a(String action) { return new String[] { action, null, null }; }
}
