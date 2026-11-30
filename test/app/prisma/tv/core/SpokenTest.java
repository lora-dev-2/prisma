package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** O que o leitor de tela (TalkBack) fala em cada parte da Prisma. */
public class SpokenTest {
    @Test public void appDaDockDizNomeEPosicao() { assertEquals("YouTube, 2 de 5", Spoken.dockApp("YouTube", 1, 5)); }

    @Test public void blocoComSubtituloJuntaOsDois() { assertEquals("Wi-Fi, Conectado", Spoken.tile("Wi-Fi", "Conectado")); }
    @Test public void blocoSemSubtituloSoTitulo() {
        assertEquals("Timer", Spoken.tile("Timer", ""));
        assertEquals("Timer", Spoken.tile("Timer", null));
    }

    @Test public void ajusteComValor() { assertEquals("Estilo: Vidro fino", Spoken.setting("Estilo", "Vidro fino")); }
    @Test public void ajusteSemValor() { assertEquals("Prisma", Spoken.setting("Prisma", "")); }

    @Test public void inicioComClimaECidade() {
        assertEquals("17:48. Segunda, 30 de novembro. 26 graus, Nublado, em Belo Horizonte.",
                Spoken.home("17:48", "Segunda, 30 de novembro", 26, "Nublado", "Belo Horizonte"));
    }
    @Test public void inicioSemCidadeEUmGrau() {
        assertEquals("9:05. Terça, 1 de dezembro. 1 grau, Limpo.", Spoken.home("9:05", "Terça, 1 de dezembro", 1, "Limpo", ""));
    }
    @Test public void inicioSemClimaNemData() { assertEquals("17:48.", Spoken.home("17:48", "", null, null, null)); }
    @Test public void temperaturaNegativa() { assertEquals("6:00. Menos 3 graus, Neve.", Spoken.home("6:00", "", -3, "Neve", "")); }
}
