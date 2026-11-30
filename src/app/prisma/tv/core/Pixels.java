package app.prisma.tv.core;

/**
 * Operações de imagem em int[] ARGB, sem Android (testadas no PC).
 * Usadas uma vez por fundo para gerar o "vidro": reduzir, desfocar e ajustar cor.
 */
public final class Pixels {
    private Pixels() {}

    /** Reduz a imagem por um fator inteiro, fazendo a média de cada bloco. */
    public static int[] downscale(int[] src, int w, int h, int factor) {
        int nw = Math.max(1, w / factor), nh = Math.max(1, h / factor);
        int[] out = new int[nw * nh];
        for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
                int a = 0, r = 0, g = 0, b = 0, n = 0;
                for (int dy = 0; dy < factor; dy++) {
                    int sy = y * factor + dy;
                    if (sy >= h) break;
                    for (int dx = 0; dx < factor; dx++) {
                        int sx = x * factor + dx;
                        if (sx >= w) break;
                        int c = src[sy * w + sx];
                        a += c >>> 24; r += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; b += c & 0xFF;
                        n++;
                    }
                }
                out[y * nw + x] = ((a / n) << 24) | ((r / n) << 16) | ((g / n) << 8) | (b / n);
            }
        }
        return out;
    }

    /** Desfoque aproximadamente gaussiano: três passadas de média móvel (horizontal + vertical), no lugar. */
    public static void blur(int[] px, int w, int h, int radius) {
        if (radius < 1) return;
        int[] tmp = new int[px.length];
        for (int pass = 0; pass < 3; pass++) {
            boxH(px, tmp, w, h, radius);
            boxV(tmp, px, w, h, radius);
        }
    }

    private static void boxH(int[] in, int[] out, int w, int h, int r) {
        int div = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w, a = 0, rr = 0, g = 0, b = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[row + clamp(i, 0, w - 1)];
                a += c >>> 24; rr += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; b += c & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                out[row + x] = ((a / div) << 24) | ((rr / div) << 16) | ((g / div) << 8) | (b / div);
                int cOut = in[row + clamp(x - r, 0, w - 1)], cIn = in[row + clamp(x + r + 1, 0, w - 1)];
                a += (cIn >>> 24) - (cOut >>> 24);
                rr += ((cIn >> 16) & 0xFF) - ((cOut >> 16) & 0xFF);
                g += ((cIn >> 8) & 0xFF) - ((cOut >> 8) & 0xFF);
                b += (cIn & 0xFF) - (cOut & 0xFF);
            }
        }
    }

    private static void boxV(int[] in, int[] out, int w, int h, int r) {
        int div = 2 * r + 1;
        for (int x = 0; x < w; x++) {
            int a = 0, rr = 0, g = 0, b = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[clamp(i, 0, h - 1) * w + x];
                a += c >>> 24; rr += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; b += c & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = ((a / div) << 24) | ((rr / div) << 16) | ((g / div) << 8) | (b / div);
                int cOut = in[clamp(y - r, 0, h - 1) * w + x], cIn = in[clamp(y + r + 1, 0, h - 1) * w + x];
                a += (cIn >>> 24) - (cOut >>> 24);
                rr += ((cIn >> 16) & 0xFF) - ((cOut >> 16) & 0xFF);
                g += ((cIn >> 8) & 0xFF) - ((cOut >> 8) & 0xFF);
                b += (cIn & 0xFF) - (cOut & 0xFF);
            }
        }
    }

    /** Ajusta saturação (1 = igual, 0 = cinza) e brilho (multiplica), no lugar. */
    public static void tune(int[] px, float saturation, float brightness) {
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            float r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            float l = 0.299f * r + 0.587f * g + 0.114f * b;
            r = (l + (r - l) * saturation) * brightness;
            g = (l + (g - l) * saturation) * brightness;
            b = (l + (b - l) * saturation) * brightness;
            px[i] = (c & 0xFF000000) | (to8(r) << 16) | (to8(g) << 8) | to8(b);
        }
    }

    /** Tamanho que cabe em maxSide mantendo a proporção; nunca aumenta. */
    public static int[] fit(int w, int h, int maxSide) {
        int big = Math.max(w, h);
        if (big <= maxSide) return new int[] { w, h };
        return new int[] { Math.round(w * (float) maxSide / big), Math.round(h * (float) maxSide / big) };
    }

    private static int to8(float v) { return v <= 0 ? 0 : v >= 255 ? 255 : Math.round(v); }
    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : v > hi ? hi : v; }
}
