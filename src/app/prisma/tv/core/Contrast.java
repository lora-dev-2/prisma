package app.prisma.tv.core;

/** Contraste WCAG entre duas cores ARGB (a da frente pode ser translúcida; a de trás é opaca). */
public final class Contrast {
    private Contrast() { }

    public static double ratio(int front, int back) {
        int shown = over(front, back);
        double a = luminance(shown), b = luminance(back);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    /** Cor que aparece ao pintar `front` (com alfa) por cima de `back` (opaca). */
    public static int over(int front, int back) {
        double al = ((front >>> 24) & 0xFF) / 255.0;
        int r = mix((front >> 16) & 0xFF, (back >> 16) & 0xFF, al);
        int g = mix((front >> 8) & 0xFF, (back >> 8) & 0xFF, al);
        int bl = mix(front & 0xFF, back & 0xFF, al);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int mix(int f, int b, double a) { return (int) Math.round(f * a + b * (1 - a)); }

    private static double luminance(int c) {
        return 0.2126 * lin((c >> 16) & 0xFF) + 0.7152 * lin((c >> 8) & 0xFF) + 0.0722 * lin(c & 0xFF);
    }

    private static double lin(int v) {
        double s = v / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
