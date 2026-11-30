package app.prisma.tv.core;

/**
 * Cores do relógio de "vidro fino", no fundo claro e no escuro.
 * No claro, o contorno é azul-marinho translúcido (um contorno branco sumia no fundo quase branco: 1,09:1)
 * e um filete branco por cima faz o brilho do vidro.
 */
public final class GlassClock {
    private GlassClock() { }

    /** Corpo translúcido dos números. */
    public static int fill(boolean dark) { return dark ? 0x38A0C4FF : 0x61FFFFFF; }

    /** Contorno: é ele que deixa a hora legível de longe (pelo menos 3:1 em todos os fundos, ver GlassClockTest). */
    public static int edge(boolean dark) { return dark ? 0xD9BEDCFF : 0xB3243050; }

    /** Filete de brilho logo acima do contorno (só no fundo claro; 0 = não desenha). */
    public static int shine(boolean dark) { return dark ? 0 : 0xE6FFFFFF; }

    /** Sombra suave embaixo dos números. */
    public static int shadow(boolean dark) { return dark ? 0x553C82E6 : 0x3828325A; }
}
