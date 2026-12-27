package de.schafwetter;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import org.json.*;
import java.util.*;

/** Optional warnings as notifications after each refresh: poor air, high UV, storm, freezing rain, heavy rain, heat, frost.
 *  Everything is computed on the device from the data already loaded; each warning fires at most once per place and day. */
final class Alerts {
    private Alerts() {}
    static final String CH = "warn";

    static boolean allowed(Context c) {
        return Store.p(c).getBoolean("alerts", false) && (android.os.Build.VERSION.SDK_INT < 33 || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED);
    }

    /** Looks ahead (settings: hours) at every place and posts what is new. A warning repeats after the chosen interval at the earliest; quiet hours hold it back. */
    static void check(Context c) {
        if (!allowed(c)) return;
        JSONObject cfg = Cfg.get(c); int freq = cfg.optInt("freq", 24);
        Calendar k = Calendar.getInstance(); int hr = k.get(Calendar.HOUR_OF_DAY);
        if (cfg.optInt("quiet", 1) == 1 && (hr >= 22 || hr < 7)) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH, c.getString(R.string.n_channel), NotificationManager.IMPORTANCE_DEFAULT));
        JSONArray a = Store.cities(c); SharedPreferences p = Store.p(c); SharedPreferences.Editor e = p.edit();
        long nowS = System.currentTimeMillis() / 1000;
        for (int i = 0; i < a.length(); i++) {
            JSONObject city = a.optJSONObject(i), d = city == null ? null : city.optJSONObject("data"); if (d == null) continue;
            for (String[] w : find(c, d, cfg)) {
                String key = "n_" + w[0] + "_" + city.optString("name").hashCode();
                if (nowS - p.getLong(key, 0) < freq * 3600L - 600) continue; e.putLong(key, nowS);
                Intent open = new Intent(c, MainActivity.class).setAction("open.details").putExtra("page", "details").putExtra("city", i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Notification n = new Notification.Builder(c, CH).setSmallIcon(R.drawable.ic_stat).setContentTitle(city.optString("name") + ": " + w[1]).setContentText(w[2])
                        .setStyle(new Notification.BigTextStyle().bigText(w[2])).setAutoCancel(true)
                        .setContentIntent(PendingIntent.getActivity(c, key.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build();
                nm.notify(key.hashCode(), n);
            }
        }
        // forget keys older than two days so the preferences do not grow (old 1.3 keys were booleans)
        for (Map.Entry<String, ?> x : p.getAll().entrySet()) if (x.getKey().startsWith("n_") && (!(x.getValue() instanceof Long) || nowS - (Long) x.getValue() > 172800)) e.remove(x.getKey());
        e.apply();
    }

    /** Once a day at the chosen hour: short weather summary of the first place */
    static void remind(Context c) {
        JSONObject cfg = Cfg.get(c); int h = cfg.optInt("remind", -1); if (h < 0 || !allowed(c)) return;
        Calendar k = Calendar.getInstance(); if (k.get(Calendar.HOUR_OF_DAY) < h) return;
        String day = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(k.getTime());
        SharedPreferences p = Store.p(c); if (day.equals(p.getString("r_day", ""))) return;
        JSONObject city = Store.cities(c).optJSONObject(0), d = city == null ? null : city.optJSONObject("data"); if (d == null) return;
        JSONObject t = todayObj(d); if (t == null) return;
        p.edit().putString("r_day", day).apply();
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("remind", c.getString(R.string.r_channel), NotificationManager.IMPORTANCE_LOW));
        int sid = res(c, "string", "sc_" + t.optString("scene")); String sc = sid == 0 ? t.optString("scene") : c.getString(sid);
        double uv = max(d, "uv", 16), pop = max(d, "pop", 16);
        String text = c.getString(R.string.r_text, Store.temp(c, t.optDouble("lo")), Store.temp(c, t.optDouble("hi")), Double.isNaN(pop) ? 0 : (int) Math.round(pop), Double.isNaN(uv) ? "–" : String.format(Locale.getDefault(), "%.0f", uv));
        Intent open = new Intent(c, MainActivity.class).setAction("open.details").putExtra("page", "details").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        nm.notify(4711, new Notification.Builder(c, "remind").setSmallIcon(R.drawable.ic_stat).setContentTitle(c.getString(R.string.r_title, city.optString("name"), sc)).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 4711, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
    }
    static int res(Context c, String type, String name) { return c.getResources().getIdentifier(name, type, c.getPackageName()); }
    static JSONObject todayObj(JSONObject d) { JSONArray a = d.optJSONArray("days"); long now = System.currentTimeMillis() / 1000;
        if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (Math.abs(x.optLong("t") + 43200 - now) <= 43200) return x; } return a == null ? null : a.optJSONObject(0); }

    /** The most important current warning for the speech bubble ({id, title, text}), or null if the user closed it today or turned bubbles off */
    static String[] bubble(Context c, JSONObject d, String place) {
        JSONObject cfg = Cfg.get(c); if (d == null || cfg.optInt("bubble", 1) != 1) return null;
        List<String[]> l = find(c, d, cfg); String day = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
        for (String[] w : l) if (!Store.p(c).getBoolean("b_" + day + "_" + w[0] + "_" + place.hashCode(), false)) return w;
        return null;
    }
    static void dismiss(Context c, String id, String place) {
        String day = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date()); SharedPreferences p = Store.p(c); SharedPreferences.Editor e = p.edit();
        for (String k : p.getAll().keySet()) if (k.startsWith("b_") && !k.startsWith("b_" + day)) e.remove(k);
        e.putBoolean("b_" + day + "_" + id + "_" + place.hashCode(), true).apply();
    }

    /** Maximum of an hourly series from now on for the given number of hours, or NaN */
    static double max(JSONObject d, String k, int hours) {
        JSONObject h = d.optJSONObject("h"); if (h == null) return Double.NaN; JSONArray t = h.optJSONArray("t"), v = h.optJSONArray(k); if (t == null || v == null) return Double.NaN;
        long now = System.currentTimeMillis() / 1000 - 3600; double m = Double.NaN;
        for (int i = 0; i < t.length() && i < v.length(); i++) { long s = t.optLong(i); if (s < now || s > now + hours * 3600L || v.isNull(i)) continue; double x = v.optDouble(i); if (Double.isNaN(m) || x > m) m = x; }
        return m;
    }
    static double min(JSONObject d, String k, int hours) { JSONObject h = d.optJSONObject("h"); if (h == null || h.optJSONArray(k) == null) return Double.NaN;
        try { JSONObject neg = new JSONObject().put("h", new JSONObject().put("t", h.getJSONArray("t")).put("x", negate(h.getJSONArray(k))));  return -max(neg, "x", hours); } catch (JSONException e) { return Double.NaN; } }
    private static JSONArray negate(JSONArray a) throws JSONException { JSONArray r = new JSONArray(); for (int i = 0; i < a.length(); i++) r.put(a.isNull(i) ? JSONObject.NULL : -a.getDouble(i)); return r; }

    private static boolean on(JSONObject cfg, String id) { JSONArray a = cfg.optJSONObject("w") == null ? null : cfg.optJSONObject("w").optJSONArray(id); return a != null && a.optInt(0) == 1; }
    private static double lim(JSONObject cfg, String id) { return cfg.optJSONObject("w").optJSONArray(id).optDouble(1); }
    static List<String[]> find(Context c, JSONObject d) { return find(c, d, Cfg.get(c)); }
    /** {id, title, text} for every threshold (from the settings) crossed in the look-ahead window, most severe first */
    static List<String[]> find(Context c, JSONObject d, JSONObject cfg) {
        List<String[]> r = new ArrayList<>(); int h = cfg.optInt("look", 24);
        // official warnings (MeteoAlarm, NINA) first: from the chosen level on, if they apply within the look-ahead window
        JSONArray off = cfg.optInt("off", 0) == 1 ? d.optJSONArray("ow") : null; long nowMs = System.currentTimeMillis();
        if (off != null) for (int i = 0; i < off.length(); i++) { JSONObject w = off.optJSONObject(i); if (w == null || w.optInt("lvl") < cfg.optInt("offl", 2)) continue;
            long to = w.optLong("to"), from = w.optLong("from"); if (to > 0 && to < nowMs || from > nowMs + h * 3600_000L) continue;
            String txt = w.optString("text"); if (txt.isEmpty()) txt = w.optString("area"); if (from > nowMs) txt = c.getString(R.string.o_from, java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new Date(from))) + (txt.isEmpty() ? "" : " · " + txt);
            r.add(new String[]{"o" + Long.toString(w.optString("id").hashCode() & 0xffffffffL, 36), Official.title(c, w), txt.length() > 300 ? txt.substring(0, 297) + "…" : txt}); }
        double aqi = max(d, "aqi", h), uv = max(d, "uv", h), gust = max(d, "gust", h), rain = max(d, "rain", h), hot = max(d, "temp", h), cold = min(d, "temp", h);
        if (on(cfg, "glaze") && ("glaze".equals(d.optString("scene")) || today(d, "glaze"))) r.add(new String[]{"glaze", c.getString(R.string.n_glaze), c.getString(R.string.n_glaze_t)});
        if (on(cfg, "storm") && gust >= lim(cfg, "storm")) r.add(new String[]{"storm", c.getString(R.string.n_storm), c.getString(R.string.n_storm_t, Math.round(gust))});
        if (on(cfg, "rain") && rain >= lim(cfg, "rain")) r.add(new String[]{"rain", c.getString(R.string.n_rain), c.getString(R.string.n_rain_t, String.format(Locale.getDefault(), "%.0f", rain))});
        if (on(cfg, "heat") && hot >= lim(cfg, "heat")) r.add(new String[]{"heat", c.getString(R.string.n_heat), c.getString(R.string.n_heat_t, Store.temp(c, hot))});
        if (on(cfg, "cold") && !Double.isNaN(cold) && cold <= lim(cfg, "cold")) r.add(new String[]{"cold", c.getString(R.string.n_cold), c.getString(R.string.n_cold_t, Store.temp(c, cold))});
        if (on(cfg, "aqi") && aqi >= lim(cfg, "aqi")) r.add(new String[]{"aqi", c.getString(R.string.n_aqi), c.getString(R.string.n_aqi_t, Math.round(aqi))});
        if (on(cfg, "uv") && uv >= lim(cfg, "uv")) r.add(new String[]{"uv", c.getString(R.string.n_uv), c.getString(R.string.n_uv_t, String.format(Locale.getDefault(), "%.0f", uv))});
        if (on(cfg, "pollen")) { double[] p = Cfg.pollen(cfg, d, Math.min(h, 24));
            if (p != null) r.add(new String[]{"pollen", c.getString(R.string.n_pollen), c.getString(R.string.n_pollen_t, c.getString(res(c, "string", "pl_" + Cfg.POL[(int) p[0]])), c.getString(res(c, "string", "p_l" + (int) p[1])), Math.round(p[2]))}); }
        return r;
    }
    private static boolean today(JSONObject d, String scene) { JSONArray a = d.optJSONArray("days"); long now = System.currentTimeMillis() / 1000;
        if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (Math.abs(x.optLong("t") + 43200 - now) < 43200 && scene.equals(x.optString("scene"))) return true; } return false; }
}
