package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ThemeRuleTest {
    @Test public void autoDiaEntreNascerEPor() {
        assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.AUTO, 12 * 60, 5 * 60 + 30, 18 * 60 + 40));
    }
    @Test public void autoNoiteNoMinutoDoPor() {
        assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.AUTO, 18 * 60 + 40, 5 * 60 + 30, 18 * 60 + 40));
    }
    @Test public void autoDiaNoMinutoDoNascer() {
        assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.AUTO, 5 * 60 + 30, 5 * 60 + 30, 18 * 60 + 40));
    }
    @Test public void autoMadrugadaEhNoite() {
        assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.AUTO, 2 * 60, 5 * 60 + 30, 18 * 60 + 40));
    }
    @Test public void autoSemDadosUsa6a18() {
        assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.AUTO, 6 * 60, null, null));
        assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.AUTO, 18 * 60, null, null));
    }
    @Test public void travadoIgnoraHorario() {
        assertEquals(Theme.DARK, ThemeRule.pick(ThemeMode.DARK, 12 * 60, 360, 1080));
        assertEquals(Theme.LIGHT, ThemeRule.pick(ThemeMode.LIGHT, 23 * 60, 360, 1080));
    }
}
