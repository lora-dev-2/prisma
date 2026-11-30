package app.prisma.tv.core;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

public class PixelsTest {
    private static int[] fill(int n, int c) { int[] p = new int[n]; Arrays.fill(p, c); return p; }

    /** Metade esquerda cor a, metade direita cor b. */
    private static int[] half(int w, int h, int a, int b) {
        int[] p = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) p[y * w + x] = x < w / 2 ? a : b;
        return p;
    }

    @Test public void downscaleReduzTamanho() { assertEquals(4, Pixels.downscale(new int[64], 8, 8, 4).length); }

    @Test public void downscaleFazMedia() {
        int[] p = half(2, 1, 0xFF000000, 0xFFFFFFFF);
        int c = Pixels.downscale(p, 2, 1, 2)[0];
        assertTrue((c & 0xFF) > 120 && (c & 0xFF) < 135);
    }

    @Test public void blurNaoMudaCorUniforme() {
        int[] p = fill(16 * 16, 0xFF336699);
        Pixels.blur(p, 16, 16, 5);
        assertEquals(0xFF336699, p[100]);
    }

    @Test public void blurSuavizaBorda() {
        int[] p = half(16, 16, 0xFF000000, 0xFFFFFFFF);
        Pixels.blur(p, 16, 16, 3);
        int mid = p[8 * 16 + 8] & 0xFF;
        assertTrue("meio=" + mid, mid > 20 && mid < 235);
    }

    @Test public void tuneSaturacaoZeroViraCinza() {
        int[] p = { 0xFFFF0000 };
        Pixels.tune(p, 0f, 1f);
        int r = (p[0] >> 16) & 0xFF, g = (p[0] >> 8) & 0xFF, b = p[0] & 0xFF;
        assertEquals(r, g); assertEquals(g, b);
    }

    @Test public void tuneBrilhoNaoPassaDe255() {
        int[] p = { 0xFFF0F0F0 };
        Pixels.tune(p, 1f, 1.5f);
        assertEquals(0xFFFFFFFF, p[0]);
    }

    @Test public void fitMantemProporcao() { assertArrayEquals(new int[] { 640, 360 }, Pixels.fit(1920, 1080, 640)); }
    @Test public void fitNaoAumenta() { assertArrayEquals(new int[] { 320, 180 }, Pixels.fit(320, 180, 640)); }
    @Test public void fitRetrato() { assertArrayEquals(new int[] { 360, 640 }, Pixels.fit(1080, 1920, 640)); }
}
