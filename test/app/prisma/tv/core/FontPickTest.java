package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FontPickTest {
    @Test public void arquivoRuimUsaInter() {
        assertEquals("INTER", FontPick.choose("CUSTOM", true, 100));
        assertEquals("INTER", FontPick.choose("CUSTOM", false, 0));
        assertEquals("INTER", FontPick.choose("CUSTOM", true, 50L * 1024 * 1024));
    }
    @Test public void arquivoBomUsaPersonalizada() { assertEquals("CUSTOM", FontPick.choose("CUSTOM", true, 300_000)); }
    @Test public void modoInterSempreInter() { assertEquals("INTER", FontPick.choose("INTER", true, 300_000)); }
    /** Android 8–9: arquivo corrompido não dá erro, vira a fonte padrão do sistema. Aí deve voltar para a Inter. */
    @Test public void carregouComoFontePadraoUsaInter() { assertEquals("INTER", FontPick.afterLoad(true)); }
    @Test public void carregouDeVerdadeUsaPersonalizada() { assertEquals("CUSTOM", FontPick.afterLoad(false)); }
}
