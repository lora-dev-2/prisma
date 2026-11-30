package app.prisma.tv.core;

/** Todas as escolhas do usuário, com os padrões do design. Salva/lida por ConfigCodec. */
public final class Config {
    // tema e fundo
    public ThemeMode themeMode = ThemeMode.AUTO;
    public Wallpaper wallDay = Wallpaper.PRISMA_LIGHT;
    public Wallpaper wallNight = Wallpaper.PRISMA_DARK;

    // relógio
    /** "GLASS" (vidro fino) ou "SOLID" (sólido e grosso). */
    public String clockStyle = "GLASS";
    public float clockScale = 1.0f;      // 0,7–1,3
    public boolean h24 = true;
    public boolean seconds = false;
    /** "LEFT" ou "CENTER". */
    public String clockPos = "LEFT";

    // cores e vidro
    public int accent = 0xFF1F6BFF;
    public float glassStrength = 1.0f;   // 0,5–1,5
    public boolean prismEdge = true;

    // o que aparece
    public boolean showDate = true, showWeather = true, showForecast = true, showNowPlaying = false;
    public boolean showStatus = true, showRam = false, showAppNames = false;
    /** "HOURS" ou "DAYS". */
    public String forecastMode = "HOURS";

    // disposição da dock
    /** "BOTTOM" ou "MIDDLE". */
    public String dockPos = "BOTTOM";
    public float cardSize = 1.0f;        // 0,8–1,3
    /** "BANNER" (cores da marca) ou "WHITE" (cartão branco com ícone). */
    public String cardStyle = "BANNER";

    // movimento e som
    public boolean animations = true, sounds = true;

    // cidade (clima)
    public String city = "Belo Horizonte";
    public double lat = -19.92, lon = -43.94;

    // fonte: "INTER" ou "CUSTOM"
    public String font = "INTER";

    // ao ligar a TV, abrir a Prisma
    public boolean bootToHome = true;

    // dock (DockModel.encode); vazio = padrão
    public String dock = "";

    // protetor de tela
    public boolean dreamClock = true, dreamColors = true, dreamWeather = true, dreamNightDim = true;
    public int dreamNightStart = 0, dreamNightEnd = 6;   // horas

    // botão do controle (acessibilidade): keycode e app; 0/"" = desligado
    public int keyCode = 0;
    public String keyApp = "";
}
