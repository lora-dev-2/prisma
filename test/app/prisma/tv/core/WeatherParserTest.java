package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.util.Scanner;

import org.junit.Test;

public class WeatherParserTest {
    private static String fixture(String name) {
        InputStream in = WeatherParserTest.class.getResourceAsStream("/" + name);
        try (Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) { return s.next(); }
    }

    @Test public void leTempAtualEMaxMin() {
        Weather w = WeatherParser.parse(fixture("openmeteo-bh.json"));
        assertNotNull(w);
        assertTrue(w.max >= w.min);
        assertEquals(5, w.days.size());
        assertEquals(26, w.tempNow);
        assertEquals(3, w.code);
        assertTrue(w.isDay);
    }

    @Test public void leNascerEPorEmMinutos() {
        Weather w = WeatherParser.parse(fixture("openmeteo-bh.json"));
        assertTrue(w.sunriseMin > 4 * 60 && w.sunriseMin < 7 * 60);
        assertTrue(w.sunsetMin > 17 * 60 && w.sunsetMin < 20 * 60);
    }

    @Test public void leHorasEDias() {
        Weather w = WeatherParser.parse(fixture("openmeteo-bh.json"));
        assertEquals(6, w.hours.size());
        assertEquals(16, w.hours.get(0).hour);
        assertEquals("Seg", w.days.get(0).weekday);
    }

    @Test public void textoInvalidoDevolveNull() {
        assertNull(WeatherParser.parse(""));
        assertNull(WeatherParser.parse("{oops"));
        assertNull(WeatherParser.parse(null));
        assertNull(WeatherParser.parse("{}"));
    }

    @Test public void codigosEmPortugues() {
        assertEquals("Céu limpo", WeatherCodes.describe(0));
        assertEquals("Nublado", WeatherCodes.describe(3));
        assertEquals("Chuva", WeatherCodes.describe(63));
        assertEquals("Garoa", WeatherCodes.describe(53));
        assertEquals("Tempestade", WeatherCodes.describe(95));
    }
}
