package app.prisma.tv.core;

/** Decide claro/escuro. Puro Java (testado no PC). */
public final class ThemeRule {
    /** Sem dados de sol, o dia vai das 6h às 18h. */
    static final int DEFAULT_SUNRISE = 6 * 60;
    static final int DEFAULT_SUNSET = 18 * 60;

    private ThemeRule() {}

    /**
     * @param nowMin     minutos desde 0h
     * @param sunriseMin minutos desde 0h, ou null se não há dado
     * @param sunsetMin  minutos desde 0h, ou null se não há dado
     */
    public static Theme pick(ThemeMode mode, int nowMin, Integer sunriseMin, Integer sunsetMin) {
        if (mode == ThemeMode.LIGHT) return Theme.LIGHT;
        if (mode == ThemeMode.DARK) return Theme.DARK;
        int rise = sunriseMin != null ? sunriseMin : DEFAULT_SUNRISE;
        int set = sunsetMin != null ? sunsetMin : DEFAULT_SUNSET;
        if (rise >= set) { rise = DEFAULT_SUNRISE; set = DEFAULT_SUNSET; }
        return (nowMin >= rise && nowMin < set) ? Theme.LIGHT : Theme.DARK;
    }
}
