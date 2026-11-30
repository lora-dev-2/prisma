package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** O relógio de vidro precisa ser lido do sofá: contorno com contraste de texto grande (3:1) em todos os fundos. */
public class GlassClockTest {
    /** Cores dos fundos claros da Prisma: base, manchas lilás, azul, pêssego e menta, e o branco liso. */
    private static final int[] LIGHT = { 0xFFF3F4F7, 0xFFD9D3FF, 0xFFCFE6FF, 0xFFFFE1CF, 0xFFD6F3EC, 0xFFFFFFFF };
    /** Fundos escuros: Prisma escuro (três tons e o brilho azul), preto e azul escuro. */
    private static final int[] DARK = { 0xFF081427, 0xFF0B1F3C, 0xFF06101F, 0xFF1D4F8A, 0xFF000000 };

    @Test public void contornoLegivelEmTodosOsFundosClaros() {
        for (int bg : LIGHT) {
            double r = Contrast.ratio(GlassClock.edge(false), bg);
            assertTrue(String.format("fundo %08X: %.2f:1", bg, r), r >= 3.0);
        }
    }

    @Test public void contornoLegivelEmTodosOsFundosEscuros() {
        for (int bg : DARK) {
            double r = Contrast.ratio(GlassClock.edge(true), bg);
            assertTrue(String.format("fundo %08X: %.2f:1", bg, r), r >= 3.0);
        }
    }

    @Test public void contrasteDePretoNoBrancoE21() { assertEquals(21.0, Contrast.ratio(0xFF000000, 0xFFFFFFFF), 0.01); }
    @Test public void mesmaCorTemContrasteUm() { assertEquals(1.0, Contrast.ratio(0xFF808080, 0xFF808080), 0.001); }
    @Test public void corTranslucidaMisturaComOFundo() { assertEquals(0xFF7F7F7F, Contrast.over(0x80000000, 0xFFFFFFFF)); }
}
