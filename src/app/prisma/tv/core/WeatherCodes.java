package app.prisma.tv.core;

/** Códigos WMO do Open-Meteo em português, e um ícone simples para cada um. */
public final class WeatherCodes {
    private WeatherCodes() {}

    public static String describe(int code) {
        switch (code) {
            case 0: return "Céu limpo";
            case 1: return "Poucas nuvens";
            case 2: return "Parcialmente nublado";
            case 3: return "Nublado";
            case 45: case 48: return "Neblina";
            case 51: case 53: case 55: case 56: case 57: return "Garoa";
            case 61: case 63: case 65: case 66: case 67: case 80: case 81: case 82: return "Chuva";
            case 71: case 73: case 75: case 77: case 85: case 86: return "Neve";
            case 95: case 96: case 99: return "Tempestade";
            default: return "";
        }
    }

    /** Glifo desenhado pela HomeView. 's' sol, 'm' lua, 'p' parcial, 'c' nuvem, 'f' neblina, 'r' chuva, 'n' neve, 't' tempestade. */
    public static char icon(int code, boolean isDay) {
        if (code == 0) return isDay ? 's' : 'm';
        if (code == 1 || code == 2) return 'p';
        if (code == 3) return 'c';
        if (code == 45 || code == 48) return 'f';
        if (code >= 51 && code <= 67 || code >= 80 && code <= 82) return 'r';
        if (code >= 71 && code <= 77 || code == 85 || code == 86) return 'n';
        if (code >= 95) return 't';
        return 'c';
    }
}
