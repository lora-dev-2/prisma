package app.prisma.tv.core;

/** Clima guardado só é mostrado se for recente (sem internet, o antigo some em vez de enganar). */
public final class WeatherAge {
    public static final long MAX_AGE_MS = 3L * 60 * 60 * 1000; // 3 horas

    private WeatherAge() {}

    public static boolean showable(long savedAtMs, long nowMs) {
        return savedAtMs > 0 && nowMs >= savedAtMs && nowMs - savedAtMs < MAX_AGE_MS;
    }
}
