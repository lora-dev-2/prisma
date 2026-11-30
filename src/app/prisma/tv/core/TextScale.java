package app.prisma.tv.core;

/** Tamanho de fonte escolhido no sistema, dentro do que cabe na tela da TV. */
public final class TextScale {
    private TextScale() { }

    public static final float MIN = 0.85f, MAX = 1.3f;

    /** Fora de 0,85–1,3 a grade da TV quebra (maior) ou fica ilegível de longe (menor). */
    public static float of(float system) { return Math.max(MIN, Math.min(MAX, system)); }
}
