package app.prisma.tv.core;

import java.util.ArrayList;
import java.util.List;

/** Clima já interpretado. Temperaturas em °C, arredondadas. */
public final class Weather {
    public int tempNow;
    public int code;
    public boolean isDay;
    public int max;
    public int min;
    /** Minutos desde 0h; null se a resposta não trouxe. */
    public Integer sunriseMin;
    public Integer sunsetMin;
    public final List<Hour> hours = new ArrayList<>();
    public final List<Day> days = new ArrayList<>();

    public static final class Hour {
        public final int hour, temp, code;
        public Hour(int hour, int temp, int code) { this.hour = hour; this.temp = temp; this.code = code; }
    }

    public static final class Day {
        public final String weekday;
        public final int max, min, code;
        public Day(String weekday, int max, int min, int code) {
            this.weekday = weekday; this.max = max; this.min = min; this.code = code;
        }
    }
}
