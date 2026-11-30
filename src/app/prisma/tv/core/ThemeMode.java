package app.prisma.tv.core;

/** Escolha do usuário: automático (sol), ou travado em claro/escuro. (Sem enum: ver Theme.) */
public final class ThemeMode {
    public static final ThemeMode AUTO = new ThemeMode("AUTO");
    public static final ThemeMode LIGHT = new ThemeMode("LIGHT");
    public static final ThemeMode DARK = new ThemeMode("DARK");
    private static final ThemeMode[] ALL = { AUTO, LIGHT, DARK };

    public final String name;
    private ThemeMode(String name) { this.name = name; }

    /** Pelo nome; null se não existir. */
    public static ThemeMode of(String name) {
        for (ThemeMode m : ALL) if (m.name.equals(name)) return m;
        return null;
    }

    @Override public String toString() { return name; }
}
