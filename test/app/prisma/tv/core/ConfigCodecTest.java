package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class ConfigCodecTest {
    @Test public void idaEVolta() {
        Config c = new Config();
        c.h24 = false;
        c.clockScale = 1.2f;
        c.themeMode = ThemeMode.DARK;
        c.wallNight = Wallpaper.NAVY;
        c.city = "Belo Horizonte";
        c.lat = -19.92;
        c.dock = "a,b|c";
        Config d = ConfigCodec.fromMap(ConfigCodec.toMap(c));
        assertFalse(d.h24);
        assertEquals(1.2f, d.clockScale, 0.001);
        assertSame(ThemeMode.DARK, d.themeMode);
        assertSame(Wallpaper.NAVY, d.wallNight);
        assertEquals("Belo Horizonte", d.city);
        assertEquals(-19.92, d.lat, 1e-9);
        assertEquals("a,b|c", d.dock);
    }
    @Test public void valorInvalidoVoltaAoPadrao() {
        Map<String, String> m = new HashMap<>();
        m.put("clockScale", "abc");
        m.put("themeMode", "XYZ");
        m.put("h24", "talvez");
        Config c = ConfigCodec.fromMap(m);
        assertEquals(1.0f, c.clockScale, 0.001);
        assertSame(ThemeMode.AUTO, c.themeMode);
        assertTrue(c.h24);
    }
    @Test public void escalaForaDoLimiteEhCortada() {
        Map<String, String> m = new HashMap<>();
        m.put("clockScale", "9");
        m.put("glassStrength", "0.1");
        Config c = ConfigCodec.fromMap(m);
        assertEquals(1.3f, c.clockScale, 0.001);
        assertEquals(0.5f, c.glassStrength, 0.001);
    }
    @Test public void mapaVazioDaPadroes() {
        Config c = ConfigCodec.fromMap(new HashMap<>());
        assertSame(ThemeMode.AUTO, c.themeMode);
        assertTrue(c.h24);
        assertSame(Wallpaper.PRISMA_LIGHT, c.wallDay);
        assertSame(Wallpaper.PRISMA_DARK, c.wallNight);
        assertEquals("GLASS", c.clockStyle);
        assertEquals("Belo Horizonte", c.city);
        assertTrue(c.prismEdge);
    }
    @Test public void chaveDesconhecidaEhIgnorada() {
        Map<String, String> m = new HashMap<>();
        m.put("coisaNova", "1");
        assertTrue(ConfigCodec.fromMap(m).showDate);
    }
}
