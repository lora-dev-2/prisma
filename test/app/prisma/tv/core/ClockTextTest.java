package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ClockTextTest {
    @Test public void formato24h() { assertEquals("20:15", ClockText.format(20, 15, 0, true, false)); }
    @Test public void formato12h() { assertEquals("8:15", ClockText.format(20, 15, 0, false, false)); }
    @Test public void meiaNoite12h() { assertEquals("12:00", ClockText.format(0, 0, 0, false, false)); }
    @Test public void comSegundos() { assertEquals("20:15:07", ClockText.format(20, 15, 7, true, true)); }
    @Test public void zeroAEsquerdaNasHoras24h() { assertEquals("07:05", ClockText.format(7, 5, 0, true, false)); }
    @Test public void dataPorExtenso() { assertEquals("Segunda, 30 de novembro", ClockText.dateLine(1, 30, 11)); }
    @Test public void dataDomingoMarco() { assertEquals("Domingo, 1 de março", ClockText.dateLine(7, 1, 3)); }
    @Test public void dataSabado() { assertEquals("Sábado, 5 de dezembro", ClockText.dateLine(6, 5, 12)); }
}
