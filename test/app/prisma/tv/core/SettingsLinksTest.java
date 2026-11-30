package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class SettingsLinksTest {
    @Test public void todaCadeiaTerminaEmAjustesEMainSettings() {
        for (SettingsLinks.Link l : SettingsLinks.Link.ALL) {
            List<String[]> c = SettingsLinks.chain(l);
            assertEquals(l.name, "android.settings.SETTINGS", c.get(c.size() - 2)[0]);
            assertEquals(l.name, "com.android.tv.settings/.MainSettings", c.get(c.size() - 1)[2]);
        }
    }
    @Test public void wifiComecaPeloWifi() {
        assertEquals("android.settings.WIFI_SETTINGS", SettingsLinks.chain(SettingsLinks.Link.WIFI).get(0)[0]);
    }
    @Test public void bluetoothComecaPeloParear() {
        assertEquals("com.google.android.intent.action.CONNECT_INPUT", SettingsLinks.chain(SettingsLinks.Link.BLUETOOTH).get(0)[0]);
    }
    @Test public void telaTentaPrimeiroNoAppDeAjustesDaTv() {
        String[] first = SettingsLinks.chain(SettingsLinks.Link.DISPLAY).get(0);
        assertEquals("android.settings.DISPLAY_SETTINGS", first[0]);
        assertEquals("com.android.tv.settings", first[1]);
        assertNull(SettingsLinks.chain(SettingsLinks.Link.DISPLAY).get(1)[1]);
    }
    @Test public void tclStandbyNaoContaComoConectado() {
        assertFalse(InputRule.isConnected(1, true));
        assertTrue(InputRule.isConnected(1, false));
        assertTrue(InputRule.isConnected(0, true));
        assertFalse(InputRule.isConnected(2, false));
    }
    @Test public void soHdmiSemPai() {
        assertTrue(InputRule.keep(1007, null));
        assertFalse(InputRule.keep(1007, "pai"));
        assertFalse(InputRule.keep(0, null));
    }
}
