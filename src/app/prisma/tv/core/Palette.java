package app.prisma.tv.core;

/** Cores de texto e dos blocos, num lugar só (antes cada tela tinha os seus tons). */
public final class Palette {
    private Palette() { }

    /** Texto principal. */
    public static int ink(boolean dark) { return dark ? 0xFFFFFFFF : 0xFF121829; }

    /** Texto secundário (datas, subtítulos, valores): pelo menos 4,5:1 nos fundos e no vidro (ver PaletteTest). */
    public static int soft(boolean dark) { return dark ? 0xCCFFFFFF : 0xB3121829; }

    /** Fundo de um bloco da Central / linha dos ajustes. Em foco é sempre branco (texto escuro por cima). */
    public static int tile(boolean dark, boolean focused) {
        if (focused) return 0xFFFFFFFF;
        // no escuro o bloco é um pouco MAIS escuro que o vidro (antes era mais claro e apagava o texto branco)
        return dark ? 0x26081428 : 0x9EFFFFFF;
    }
}
