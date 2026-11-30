package app.prisma.tv.core;

/** Fundos disponíveis. (Sem enum: ver Theme.) */
public final class Wallpaper {
    public static final Wallpaper PRISMA_LIGHT = new Wallpaper("PRISMA_LIGHT", false);
    public static final Wallpaper PRISMA_DARK = new Wallpaper("PRISMA_DARK", true);
    public static final Wallpaper BLACK = new Wallpaper("BLACK", true);
    public static final Wallpaper WHITE = new Wallpaper("WHITE", false);
    public static final Wallpaper NAVY = new Wallpaper("NAVY", true);
    public static final Wallpaper[] ALL = { PRISMA_LIGHT, PRISMA_DARK, BLACK, WHITE, NAVY };

    public final String name;
    /** Fundo escuro: textos e vidro em versão escura. */
    public final boolean dark;

    private Wallpaper(String name, boolean dark) { this.name = name; this.dark = dark; }

    /** Cor lisa, sem manchas: o vidro precisa de contorno e sombra mais fortes. */
    public boolean isSolid() { return this == BLACK || this == WHITE || this == NAVY; }

    public static Wallpaper of(String name) {
        for (Wallpaper w : ALL) if (w.name.equals(name)) return w;
        return null;
    }

    @Override public String toString() { return name; }
}
