package app.prisma.tv.core;

import java.time.LocalDate;

import org.json.JSONArray;
import org.json.JSONObject;

/** Lê a resposta do Open-Meteo. Devolve null se o texto não for uma resposta válida. */
public final class WeatherParser {
    private static final String[] WEEKDAYS = { "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom" };

    private WeatherParser() {}

    public static Weather parse(String json) {
        if (json == null || json.isEmpty()) return null;
        try {
            JSONObject root = new JSONObject(json);
            JSONObject cur = root.optJSONObject("current");
            JSONObject daily = root.optJSONObject("daily");
            if (cur == null || daily == null) return null;

            Weather w = new Weather();
            w.tempNow = (int) Math.round(cur.getDouble("temperature_2m"));
            w.code = cur.getInt("weather_code");
            w.isDay = cur.optInt("is_day", 1) == 1;

            JSONArray dTime = daily.getJSONArray("time");
            JSONArray dMax = daily.getJSONArray("temperature_2m_max");
            JSONArray dMin = daily.getJSONArray("temperature_2m_min");
            JSONArray dCode = daily.getJSONArray("weather_code");
            for (int i = 0; i < dTime.length(); i++) {
                LocalDate date = LocalDate.parse(dTime.getString(i));
                w.days.add(new Weather.Day(WEEKDAYS[date.getDayOfWeek().getValue() - 1],
                        (int) Math.round(dMax.getDouble(i)), (int) Math.round(dMin.getDouble(i)), dCode.getInt(i)));
            }
            if (w.days.isEmpty()) return null;
            w.max = w.days.get(0).max;
            w.min = w.days.get(0).min;
            w.sunriseMin = minutes(daily.optJSONArray("sunrise"));
            w.sunsetMin = minutes(daily.optJSONArray("sunset"));

            JSONObject hourly = root.optJSONObject("hourly");
            if (hourly != null) {
                JSONArray hTime = hourly.getJSONArray("time");
                JSONArray hTemp = hourly.getJSONArray("temperature_2m");
                JSONArray hCode = hourly.getJSONArray("weather_code");
                for (int i = 0; i < hTime.length(); i++) {
                    w.hours.add(new Weather.Hour(hourOf(hTime.getString(i)),
                            (int) Math.round(hTemp.getDouble(i)), hCode.getInt(i)));
                }
            }
            return w;
        } catch (Exception e) {
            // No Android, JSONException é checada; no org.json do PC, não. Pegar Exception cobre os dois.
            return null;
        }
    }

    /** "2026-11-30T05:21" -> 321 */
    private static Integer minutes(JSONArray a) {
        if (a == null || a.length() == 0) return null;
        String s = a.optString(0, "");
        int t = s.indexOf('T');
        if (t < 0 || s.length() < t + 6) return null;
        return Integer.parseInt(s.substring(t + 1, t + 3)) * 60 + Integer.parseInt(s.substring(t + 4, t + 6));
    }

    private static int hourOf(String iso) {
        int t = iso.indexOf('T');
        return Integer.parseInt(iso.substring(t + 1, t + 3));
    }
}
