package de.schafwetter;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Fetches weather from Open-Meteo (no account, no key) and maps it onto the 17 scenes. */
final class Weather {
    private Weather() {}

    static String get(String url) throws IOException { return get(url, 1 << 20); }
    /** GET with a size limit in bytes (warning lists of whole countries can be a few MB) */
    static String get(String url, int limit) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(12000); c.setUseCaches(false);
        // Without this Android sends "Dalvik/… (Linux; Android 14; <phone model> Build/…)", i.e. device and OS version
        c.setRequestProperty("User-Agent", "WeatherSheep"); c.setRequestProperty("Accept-Language", lang());
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
                while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > limit) throw new IOException("response too large"); }
                return new String(o.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally { c.disconnect(); }
    }

    /** Device language for place names, "de" or "en" style ISO code */
    static String lang() { String l = java.util.Locale.getDefault().getLanguage(); return l.isEmpty() ? "en" : l; }

    static final String[][] HOURLY = {{"temp", "temperature_2m"}, {"feels", "apparent_temperature"}, {"rain", "precipitation"}, {"pop", "precipitation_probability"}, {"wind", "wind_speed_10m"}, {"gust", "wind_gusts_10m"},
            {"hum", "relative_humidity_2m"}, {"dew", "dew_point_2m"}, {"press", "pressure_msl"}, {"uv", "uv_index"}, {"cloud", "cloud_cover"}, {"vis", "visibility"}, {"soil", "soil_temperature_0cm"}, {"code", "weather_code"}},
        HOURLY_AIR = {{"aqi", "european_aqi"}, {"pm25", "pm2_5"}, {"pm10", "pm10"}, {"o3", "ozone"}, {"no2", "nitrogen_dioxide"}, {"dust", "dust"}, {"p_erle", "alder_pollen"}, {"p_birke", "birch_pollen"}, {"p_gras", "grass_pollen"}, {"p_beifuss", "mugwort_pollen"}, {"p_ambrosia", "ragweed_pollen"}};
    private static String names(String[][] m) { StringBuilder b = new StringBuilder(); for (String[] k : m) b.append(b.length() > 0 ? "," : "").append(k[1]); return b.toString(); }

    static JSONObject fetch(double lat, double lon) throws IOException, JSONException { return fetch(lat, lon, 1, 7); }
    /** past: days of history (1, 3, 7), fc: days of forecast (3 to 16). Hourly series cover at most 7 forecast days, the daily list all of them. */
    static JSONObject fetch(double lat, double lon, int past, int fc) throws IOException, JSONException {
        past = Math.max(1, Math.min(7, past)); fc = Math.max(3, Math.min(16, fc)); int fh = Math.min(fc, 7) * 24;
        // Rounded to two decimals (about 1 km); weather needs no more precision
        String at = String.format(java.util.Locale.ROOT, "latitude=%.2f&longitude=%.2f", lat, lon);
        String w = get("https://api.open-meteo.com/v1/forecast?" + at
                + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,dew_point_2m,precipitation,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,visibility,weather_code,soil_temperature_0cm"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,wind_gusts_10m_max,uv_index_max,precipitation_sum,precipitation_probability_max"
                + "&hourly=" + names(HOURLY) + "&past_hours=" + past * 24 + "&forecast_hours=" + fh
                + "&timezone=auto&timeformat=unixtime&past_days=" + past + "&forecast_days=" + fc);
        JSONObject air = null, airH = null;
        try { JSONObject q = new JSONObject(get("https://air-quality-api.open-meteo.com/v1/air-quality?" + at
                + "&current=european_aqi,pm10,pm2_5,nitrogen_dioxide,ozone,dust,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,ragweed_pollen"
                + "&hourly=" + names(HOURLY_AIR) + "&past_hours=" + past * 24 + "&forecast_hours=" + Math.min(fh, 120) + "&timeformat=unixtime")); air = q.optJSONObject("current"); airH = q.optJSONObject("hourly"); }
        catch (IOException | JSONException e) { /* air values are a bonus */ }
        JSONObject o = parse(new JSONObject(w), air, System.currentTimeMillis());
        o.put("h", hourly(new JSONObject(w).optJSONObject("hourly"), airH));
        return o;
    }

    /** Hourly history and forecast (as set in the settings) for the charts: {"t":[unix…], "temp":[…], …} */
    static JSONObject hourly(JSONObject h, JSONObject air) throws JSONException {
        JSONObject o = new JSONObject(); if (h == null || h.optJSONArray("time") == null) return o;
        JSONArray t = h.getJSONArray("time"); o.put("t", t);
        for (String[] k : HOURLY) copy(h, k, o, t, null);
        if (air != null && air.optJSONArray("time") != null) for (String[] k : HOURLY_AIR) copy(air, k, o, t, air.getJSONArray("time"));
        return o;
    }
    /** Copies one series, aligned to the forecast time axis, rounded to one decimal; missing values become null */
    private static void copy(JSONObject src, String[] k, JSONObject o, JSONArray t, JSONArray st) throws JSONException {
        JSONArray v = src.optJSONArray(k[1]); if (v == null) return; JSONArray r = new JSONArray(); boolean any = false;
        java.util.Map<Long, Integer> at = new java.util.HashMap<>(); if (st != null) for (int i = 0; i < st.length(); i++) at.put(st.getLong(i), i);
        for (int i = 0; i < t.length(); i++) { Integer j = st == null ? Integer.valueOf(i) : at.get(t.getLong(i));
            if (j == null || j >= v.length() || v.isNull(j)) r.put(JSONObject.NULL); else { r.put(Math.round(v.getDouble(j) * 10) / 10.0); any = true; } }
        if (any) o.put(k[0], r);
    }

    static JSONObject parse(JSONObject j, double dust, long now) throws JSONException { return parse(j, new JSONObject().put("dust", dust), now); }

    /** Turns the Open-Meteo answer into the compact format that widget and app read. */
    static JSONObject parse(JSONObject j, JSONObject air, long now) throws JSONException {
        JSONObject cur = j.getJSONObject("current"), d = j.getJSONObject("daily"), o = new JSONObject();
        if (air == null) air = new JSONObject();
        double t = cur.getDouble("temperature_2m"), dew = cur.optDouble("dew_point_2m", -99), soil = cur.optDouble("soil_temperature_0cm", t), wind = cur.optDouble("wind_speed_10m", 99);
        // with past_days the daily list starts in the past: find today (times are local midnight)
        long s = now / 1000; JSONArray dt = d.getJSONArray("time"); int i0 = 0;
        while (i0 < dt.length() - 1 && dt.getLong(i0) + 86400 <= s) i0++;
        long up = d.getJSONArray("sunrise").optLong(i0), up2 = d.getJSONArray("sunrise").optLong(i0 + 1);
        boolean morning = s > up - 7200 && s < up + 10800 || s > up2 - 7200 && s < up2 + 10800;
        o.put("at", now).put("off", j.optLong("utc_offset_seconds", 0)).put("temp", t);
        o.put("scene", scene(cur.getInt("weather_code"), cur.optDouble("wind_gusts_10m", 0), air.optDouble("dust", 0), t, dew, soil, wind, morning));
        // Values for the details view in the app (missing values are simply left out)
        JSONObject x = new JSONObject();
        String[][] m = {{"feels", "apparent_temperature"}, {"hum", "relative_humidity_2m"}, {"dew", "dew_point_2m"}, {"rain", "precipitation"}, {"cloud", "cloud_cover"}, {"press", "pressure_msl"},
                {"wind", "wind_speed_10m"}, {"wdir", "wind_direction_10m"}, {"gust", "wind_gusts_10m"}, {"uv", "uv_index"}, {"vis", "visibility"}, {"soil", "soil_temperature_0cm"}};
        for (String[] k : m) if (!cur.isNull(k[1]) && cur.has(k[1])) x.put(k[0], cur.getDouble(k[1]));
        String[][] a = {{"aqi", "european_aqi"}, {"pm10", "pm10"}, {"pm25", "pm2_5"}, {"no2", "nitrogen_dioxide"}, {"o3", "ozone"}, {"dust", "dust"},
                {"p_erle", "alder_pollen"}, {"p_birke", "birch_pollen"}, {"p_gras", "grass_pollen"}, {"p_beifuss", "mugwort_pollen"}, {"p_ambrosia", "ragweed_pollen"}};
        for (String[] k : a) if (air.has(k[1]) && !air.isNull(k[1])) x.put(k[0], air.getDouble(k[1]));
        o.put("det", x);
        JSONArray days = new JSONArray(), past = new JSONArray();
        for (int i = 0; i < d.getJSONArray("time").length(); i++) {
            double lo = d.getJSONArray("temperature_2m_min").getDouble(i);
            JSONObject q = new JSONObject().put("t", d.getJSONArray("time").getLong(i))
                    .put("hi", d.getJSONArray("temperature_2m_max").getDouble(i)).put("lo", lo)
                    .put("up", d.getJSONArray("sunrise").optLong(i)).put("down", d.getJSONArray("sunset").optLong(i))
                    .put("scene", scene(d.getJSONArray("weather_code").getInt(i), d.getJSONArray("wind_gusts_10m_max").optDouble(i, 0), 0, lo, -99, lo, 99, false));
            for (String[] k : new String[][]{{"uv", "uv_index_max"}, {"rain", "precipitation_sum"}, {"pop", "precipitation_probability_max"}}) { JSONArray v = d.optJSONArray(k[1]); if (v != null && !v.isNull(i)) q.put(k[0], v.getDouble(i)); }
            (i < i0 ? past : days).put(q);
        }
        return o.put("days", days).put("past", past);
    }

    static String scene(int c, double gust, double dust) { return scene(c, gust, dust, 10, -99, 10, 99, false); }

    /** Maps WMO weather code, gusts (km/h), dust (µg/m³), air, dew point and ground temperature (°C) and wind (km/h) onto a scene. */
    static String scene(int c, double gust, double dust, double t, double dew, double soil, double wind, boolean morning) {
        if (c >= 95) return "thunder";
        if (c == 75 || c == 86) return "heavysnow";
        if (c == 71 || c == 73 || c == 77 || c == 85) return "snow";
        if (c == 56 || c == 57 || c == 66 || c == 67) return "glaze";
        if (c >= 51 && t <= 1.5) return "sleet";
        if (c == 65 || c == 82) return "heavyrain";
        if (c >= 51) return "rain";
        if (c == 45 || c == 48) return "fog";
        if (dust >= 200) return "sand";
        if (gust >= 75) return "storm";
        if (gust >= 45) return "windy";
        if (c <= 2 && (soil <= 0 || t <= 0)) return "frost";
        if (c <= 2 && morning && t > 0 && t - dew <= 1.5 && wind < 12) return "dew";
        return c == 0 ? "sunny" : c == 1 ? "partly" : c == 2 ? "cloudy" : "overcast";
    }

    static boolean night(JSONObject data, long nowMs) {
        long s = nowMs / 1000; JSONArray d = data.optJSONArray("days");
        if (d != null) for (int i = 0; i < d.length(); i++) { JSONObject x = d.optJSONObject(i); if (s >= x.optLong("up") && s < x.optLong("down")) return false; }
        return true;
    }

    static JSONArray search(String q) throws IOException, JSONException {
        JSONArray r = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=" + lang() + "&format=json&name=" + URLEncoder.encode(q, "UTF-8"))).optJSONArray("results"), o = new JSONArray();
        if (r != null) for (int i = 0; i < r.length(); i++) { JSONObject x = r.getJSONObject(i);
            o.put(new JSONObject().put("name", x.getString("name")).put("sub", (x.optString("admin1", "") + ", " + x.optString("country", "")).replaceAll("^, |, $", "")).put("lat", x.getDouble("latitude")).put("lon", x.getDouble("longitude"))); }
        return o;
    }
}
