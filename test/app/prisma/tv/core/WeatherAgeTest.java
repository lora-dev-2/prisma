package app.prisma.tv.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeatherAgeTest {
    private static final long H = 60L * 60 * 1000;

    @Test public void climaDeUmaHoraAindaAparece() { assertTrue(WeatherAge.showable(10 * H, 11 * H)); }
    @Test public void climaDeQuatroHorasSome() { assertFalse(WeatherAge.showable(10 * H, 14 * H)); }
    @Test public void semDataNaoAparece() { assertFalse(WeatherAge.showable(0, 14 * H)); }
    @Test public void relogioVoltandoNaoMostraClimaDoFuturo() { assertFalse(WeatherAge.showable(20 * H, 10 * H)); }
}
