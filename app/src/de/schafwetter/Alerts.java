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

    /** Looks at the next 24 hours of every place and posts what is new. */
    static void check(Context c) {
        if (!allowed(c)) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH, c.getString(R.string.n_channel), NotificationManager.IMPORTANCE_DEFAULT));
        JSONArray a = Store.cities(c); SharedPreferences p = Store.p(c); SharedPreferences.Editor e = p.edit();
        String day = new java.text.SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
        for (int i = 0; i < a.length(); i++) {
            JSONObject city = a.optJSONObject(i), d = city == null ? null : city.optJSONObject("data"); if (d == null) continue;
            for (String[] w : find(c, d)) {
                String key = "n_" + day + "_" + w[0] + "_" + city.optString("name").hashCode();
                if (p.getBoolean(key, false)) continue; e.putBoolean(key, true);
                Intent open = new Intent(c, MainActivity.class).setAction("open.details").putExtra("page", "details").putExtra("city", i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Notification n = new Notification.Builder(c, CH).setSmallIcon(R.drawable.ic_stat).setContentTitle(city.optString("name") + ": " + w[1]).setContentText(w[2])
                        .setStyle(new Notification.BigTextStyle().bigText(w[2])).setAutoCancel(true)
                        .setContentIntent(PendingIntent.getActivity(c, key.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build();
                nm.notify(key.hashCode(), n);
            }
        }
        // forget keys of earlier days so the preferences do not grow
        for (String k : p.getAll().keySet()) if (k.startsWith("n_") && !k.startsWith("n_" + day)) e.remove(k);
        e.apply();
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

    /** {id, title, text} for every threshold that is crossed in the next 24 hours */
    static List<String[]> find(Context c, JSONObject d) {
        List<String[]> r = new ArrayList<>();
        double aqi = max(d, "aqi", 24), uv = max(d, "uv", 24), gust = max(d, "gust", 24), rain = max(d, "rain", 24), hot = max(d, "temp", 24), cold = min(d, "temp", 24);
        if (aqi >= 60) r.add(new String[]{"aqi", c.getString(R.string.n_aqi), c.getString(R.string.n_aqi_t, Math.round(aqi))});
        if (uv >= 6) r.add(new String[]{"uv", c.getString(R.string.n_uv), c.getString(R.string.n_uv_t, String.format(Locale.getDefault(), "%.0f", uv))});
        if (gust >= 75) r.add(new String[]{"storm", c.getString(R.string.n_storm), c.getString(R.string.n_storm_t, Math.round(gust))});
        if (rain >= 10) r.add(new String[]{"rain", c.getString(R.string.n_rain), c.getString(R.string.n_rain_t, String.format(Locale.getDefault(), "%.0f", rain))});
        if (hot >= 30) r.add(new String[]{"heat", c.getString(R.string.n_heat), c.getString(R.string.n_heat_t, Store.temp(c, hot))});
        if ("glaze".equals(d.optString("scene")) || today(d, "glaze")) r.add(new String[]{"glaze", c.getString(R.string.n_glaze), c.getString(R.string.n_glaze_t)});
        else if (!Double.isNaN(cold) && cold <= -10) r.add(new String[]{"cold", c.getString(R.string.n_cold), c.getString(R.string.n_cold_t, Store.temp(c, cold))});
        return r;
    }
    private static boolean today(JSONObject d, String scene) { JSONArray a = d.optJSONArray("days"); long now = System.currentTimeMillis() / 1000;
        if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (Math.abs(x.optLong("t") + 43200 - now) < 43200 && scene.equals(x.optString("scene"))) return true; } return false; }
}
