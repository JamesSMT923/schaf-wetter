package de.schafwetter;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Holt Wetter von Open-Meteo (ohne Konto, ohne Schlüssel) und übersetzt es in die 12 Szenen. */
final class Weather {
    private Weather() {}

    static String get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(12000); c.setUseCaches(false);
        // Ohne das schickt Android "Dalvik/… (Linux; Android 14; <Handymodell> Build/…)" mit, also Gerät und Systemstand
        c.setRequestProperty("User-Agent", "Schaf-Wetter"); c.setRequestProperty("Accept-Language", "de");
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
                while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 1 << 20) throw new IOException("Antwort zu groß"); }
                return new String(o.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally { c.disconnect(); }
    }

    static JSONObject fetch(double lat, double lon) throws IOException, JSONException {
        // Auf zwei Stellen gerundet (etwa 1 km), genauer braucht es fürs Wetter nicht
        String at = String.format(java.util.Locale.ROOT, "latitude=%.2f&longitude=%.2f", lat, lon);
        String w = get("https://api.open-meteo.com/v1/forecast?" + at
                + "&current=temperature_2m,weather_code,wind_gusts_10m"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,wind_gusts_10m_max"
                + "&timezone=auto&timeformat=unixtime&forecast_days=4");
        double dust = 0;
        try { dust = new JSONObject(get("https://air-quality-api.open-meteo.com/v1/air-quality?" + at + "&current=dust")).getJSONObject("current").optDouble("dust", 0); }
        catch (IOException | JSONException e) { /* Staubwert ist nur Zugabe */ }
        return parse(new JSONObject(w), dust, System.currentTimeMillis());
    }

    /** Antwort von Open-Meteo in das kompakte Format, das Widget und App lesen. */
    static JSONObject parse(JSONObject j, double dust, long now) throws JSONException {
        JSONObject cur = j.getJSONObject("current"), d = j.getJSONObject("daily"), o = new JSONObject();
        o.put("at", now).put("off", j.optLong("utc_offset_seconds", 0));
        o.put("temp", cur.getDouble("temperature_2m"));
        o.put("scene", scene(cur.getInt("weather_code"), cur.optDouble("wind_gusts_10m", 0), dust));
        JSONArray days = new JSONArray();
        for (int i = 0; i < d.getJSONArray("time").length(); i++) {
            days.put(new JSONObject().put("t", d.getJSONArray("time").getLong(i))
                    .put("hi", d.getJSONArray("temperature_2m_max").getDouble(i)).put("lo", d.getJSONArray("temperature_2m_min").getDouble(i))
                    .put("up", d.getJSONArray("sunrise").optLong(i)).put("down", d.getJSONArray("sunset").optLong(i))
                    .put("scene", scene(d.getJSONArray("weather_code").getInt(i), d.getJSONArray("wind_gusts_10m_max").optDouble(i, 0), 0)));
        }
        return o.put("days", days);
    }

    /** WMO-Wettercode, Böen (km/h) und Staub (µg/m³) auf eine Szene abbilden. */
    static String scene(int c, double gust, double dust) {
        if (c >= 95) return "thunder";
        if (c == 75 || c == 86) return "heavysnow";
        if (c == 71 || c == 73 || c == 77 || c == 85) return "snow";
        if (c == 56 || c == 57 || c == 66 || c == 67) return "sleet";
        if (c == 65 || c == 82) return "heavyrain";
        if (c >= 51) return "rain";
        if (c == 45 || c == 48) return "fog";
        if (dust >= 200) return "sand";
        if (gust >= 75) return "storm";
        if (gust >= 45) return "windy";
        return c >= 2 ? "cloudy" : "sunny";
    }

    static boolean night(JSONObject data, long nowMs) {
        long s = nowMs / 1000; JSONArray d = data.optJSONArray("days");
        if (d != null) for (int i = 0; i < d.length(); i++) { JSONObject x = d.optJSONObject(i); if (s >= x.optLong("up") && s < x.optLong("down")) return false; }
        return true;
    }

    static JSONArray search(String q) throws IOException, JSONException {
        JSONArray r = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=de&format=json&name=" + URLEncoder.encode(q, "UTF-8"))).optJSONArray("results"), o = new JSONArray();
        if (r != null) for (int i = 0; i < r.length(); i++) { JSONObject x = r.getJSONObject(i);
            o.put(new JSONObject().put("name", x.getString("name")).put("sub", (x.optString("admin1", "") + ", " + x.optString("country", "")).replaceAll("^, |, $", "")).put("lat", x.getDouble("latitude")).put("lon", x.getDouble("longitude"))); }
        return o;
    }
}
