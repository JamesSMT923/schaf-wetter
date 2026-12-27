package de.schafwetter;

import android.content.*;
import org.json.*;

/** Places with their last weather data, and settings. Stored only on the device. */
final class Store {
    static final int MAX = 7;
    private static final Object LOCK = new Object();
    private Store() {}
    static SharedPreferences p(Context c) { return c.getSharedPreferences("schaf", Context.MODE_PRIVATE); }

    static JSONArray cities(Context c) {
        try { return new JSONArray(p(c).getString("cities", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }
    private static void save(Context c, JSONArray a) { p(c).edit().putString("cities", a.toString()).commit(); }

    static boolean add(Context c, JSONObject city) throws JSONException {
        synchronized (LOCK) { JSONArray a = cities(c); if (a.length() - (gps(c) != null ? 1 : 0) >= MAX) return false;
            for (int i = 0; i < a.length(); i++) if (same(a.getJSONObject(i), city)) return true;
            a.put(city); save(c, a); return true; }
    }
    static void remove(Context c, int i) { synchronized (LOCK) { JSONArray a = cities(c); a.remove(i); save(c, a); } }
    static void first(Context c, int i) throws JSONException {
        // "my location" stays in front: the chosen place moves right behind it
        synchronized (LOCK) { JSONArray a = cities(c), b = new JSONArray(); int g = a.optJSONObject(0) != null && a.getJSONObject(0).optBoolean("gps") ? 1 : 0; if (i < g) return;
            if (g == 1) b.put(a.get(0)); b.put(a.getJSONObject(i)); for (int k = g; k < a.length(); k++) if (k != i) b.put(a.get(k)); save(c, b); }
    }
    /** The "my location" place (see Loc), or null. It is always the first place and does not count towards MAX. */
    static JSONObject gps(Context c) { JSONArray a = cities(c); JSONObject f = a.optJSONObject(0); return f != null && f.optBoolean("gps") ? f : null; }
    static void setGps(Context c, JSONObject g) {
        synchronized (LOCK) { JSONArray a = cities(c), b = new JSONArray(); b.put(g); for (int k = 0; k < a.length(); k++) { JSONObject x = a.optJSONObject(k); if (x != null && !x.optBoolean("gps")) b.put(x); } save(c, b); }
    }
    static void removeGps(Context c) {
        synchronized (LOCK) { JSONArray a = cities(c), b = new JSONArray(); for (int k = 0; k < a.length(); k++) { JSONObject x = a.optJSONObject(k); if (x != null && !x.optBoolean("gps")) b.put(x); } save(c, b); }
    }
    private static boolean same(JSONObject a, JSONObject b) { return Math.abs(a.optDouble("lat") - b.optDouble("lat")) < 1e-4 && Math.abs(a.optDouble("lon") - b.optDouble("lon")) < 1e-4; }

    /** Reloads all places. true if every request worked. Network runs outside the lock. */
    static volatile boolean busy;
    static boolean refresh(Context c) {
        busy = true; try { boolean ok = load(c); try { Official.refresh(c, false); } catch (RuntimeException e) { android.util.Log.w("WeatherSheep", "official", e); } Alerts.check(c); Alerts.remind(c); return ok; } finally { busy = false; }
    }
    private static boolean load(Context c) {
        JSONArray a = cities(c); boolean ok = true; JSONObject cfg = Cfg.get(c);
        for (int i = 0; i < a.length(); i++) {
            try {
                JSONObject x = a.getJSONObject(i), d = Weather.fetch(x.getDouble("lat"), x.getDouble("lon"), cfg.optInt("past", 1), cfg.optInt("fc", 7));
                synchronized (LOCK) { JSONArray b = cities(c); for (int k = 0; k < b.length(); k++) if (same(b.getJSONObject(k), x)) { JSONObject old = b.getJSONObject(k).optJSONObject("data");
                    // official warnings are loaded less often (see Official): keep the last list
                    if (old != null && old.has("ow")) d.put("ow", old.get("ow")); b.getJSONObject(k).put("data", d); } save(c, b); }
            } catch (Exception e) { ok = false; android.util.Log.w("WeatherSheep", "request failed", e); }
        }
        return ok;
    }
    /** Stores the official warnings per place (key = Official.key), or removes them all with null */
    static void putOfficial(Context c, java.util.Map<String, JSONArray> m) {
        synchronized (LOCK) { JSONArray b = cities(c);
            for (int k = 0; k < b.length(); k++) { JSONObject x = b.optJSONObject(k), d = x == null ? null : x.optJSONObject("data"); if (d == null) continue;
                JSONArray w = m == null ? null : m.get(Official.key(x)); if (w == null) d.remove("ow"); else try { d.put("ow", w); } catch (JSONException e) { /* skip */ } }
            save(c, b); }
    }
    /** Battery saver: 0 off, 1 while Android battery saver is on, 2 always. Older versions had a still-image switch. */
    static int eco(Context c) { return p(c).contains("eco") ? p(c).getInt("eco", 0) : p(c).getBoolean("still", false) ? 2 : 0; }
    static boolean saving(Context c) { int e = eco(c); return e == 2 || e == 1 && c.getSystemService(android.os.PowerManager.class).isPowerSaveMode(); }
    static String temp(Context c, double t) { return Math.round(p(c).getBoolean("f", false) ? t * 9 / 5 + 32 : t) + "°"; }
}
