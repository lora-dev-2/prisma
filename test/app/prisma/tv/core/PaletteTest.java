package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Textos secundários (datas, subtítulos, valores) legíveis do sofá: pelo menos 4,5:1 onde aparecem. */
public class PaletteTest {
    /** Fundos claros da Prisma (base, manchas e branco liso). */
    private static final int[] LIGHT = { 0xFFF3F4F7, 0xFFD9D3FF, 0xFFCFE6FF, 0xFFFFE1CF, 0xFFD6F3EC, 0xFFFFFFFF };
    /** Fundos escuros (Prisma escuro, brilho azul, preto, azul escuro). */
    private static final int[] DARK = { 0xFF081427, 0xFF0B1F3C, 0xFF06101F, 0xFF1D4F8A, 0xFF000000 };
    /** Vidro da Central de Controle no tema escuro, medido no Mi Stick (o topo, com brilho, é o mais claro). */
    private static final int[] DARK_PANEL = { 0xFF375D8C, 0xFF25456F, 0xFF213550 };

    private static void atLeast(double min, int fg, int bg) {
        double r = Contrast.ratio(fg, bg);
        assertTrue(String.format("texto %08X sobre %08X: %.2f:1", fg, bg, r), r >= min);
    }

    @Test public void secundarioClaroNosFundosClaros() { for (int bg : LIGHT) atLeast(4.5, Palette.soft(false), bg); }
    @Test public void secundarioEscuroNosFundosEscuros() { for (int bg : DARK) atLeast(4.5, Palette.soft(true), bg); }
    @Test public void secundarioEscuroNoVidroDaCentral() { for (int bg : DARK_PANEL) atLeast(4.5, Palette.soft(true), bg); }

    @Test public void secundarioNosBlocosEscurosDaCentral() {
        for (int panel : DARK_PANEL) atLeast(4.5, Palette.soft(true), Contrast.over(Palette.tile(true, false), panel));
    }

    @Test public void blocoEmFocoEBrancoComTextoEscuroLegivel() {
        assertEquals(0xFFFFFFFF, Palette.tile(false, true));
        assertEquals(0xFFFFFFFF, Palette.tile(true, true));
        atLeast(4.5, Palette.soft(false), 0xFFFFFFFF);
        atLeast(7.0, Palette.ink(false), 0xFFFFFFFF);
    }

    @Test public void tamanhoDaFonteDoSistemaTemLimite() {
        assertEquals(1f, TextScale.of(1f), 0.001f);
        assertEquals(1.15f, TextScale.of(1.15f), 0.001f);
        assertEquals(1.3f, TextScale.of(2f), 0.001f);     // maior que isso quebra a grade da TV
        assertEquals(0.85f, TextScale.of(0.5f), 0.001f);  // menor que isso fica ilegível de longe
    }
}
