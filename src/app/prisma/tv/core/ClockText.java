package app.prisma.tv.core;

/** Texto do relógio. Puro Java (testado no PC). */
public final class ClockText {
    private ClockText() {}

    /**
     * @param h24     true = 24h com zero à esquerda ("07:05"); false = 12h sem zero ("7:05", meia-noite "12:00")
     * @param seconds true = acrescenta ":ss"
     */
    public static String format(int h, int m, int s, boolean h24, boolean seconds) {
        StringBuilder b = new StringBuilder(8);
        if (h24) {
            two(b, h);
        } else {
            int h12 = h % 12;
            b.append(h12 == 0 ? 12 : h12);
        }
        b.append(':');
        two(b, m);
        if (seconds) { b.append(':'); two(b, s); }
        return b.toString();
    }

    private static void two(StringBuilder b, int v) {
        if (v < 10) b.append('0');
        b.append(v);
    }
}
