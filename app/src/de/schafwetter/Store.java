package de.schafwetter;

import android.content.*;
import org.json.*;

/** Orte samt letztem Wetterstand und Einstellungen, nur lokal auf dem Gerät. */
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
        synchronized (LOCK) { JSONArray a = cities(c); if (a.length() >= MAX) return false;
            for (int i = 0; i < a.length(); i++) if (same(a.getJSONObject(i), city)) return true;
            a.put(city); save(c, a); return true; }
    }
    static void remove(Context c, int i) { synchronized (LOCK) { JSONArray a = cities(c); a.remove(i); save(c, a); } }
    static void first(Context c, int i) throws JSONException {
        synchronized (LOCK) { JSONArray a = cities(c), b = new JSONArray(); b.put(a.getJSONObject(i)); for (int k = 0; k < a.length(); k++) if (k != i) b.put(a.get(k)); save(c, b); }
    }
    private static boolean same(JSONObject a, JSONObject b) { return Math.abs(a.optDouble("lat") - b.optDouble("lat")) < 1e-4 && Math.abs(a.optDouble("lon") - b.optDouble("lon")) < 1e-4; }

    /** Alle Orte neu laden. true, wenn jeder Abruf geklappt hat. Netz läuft außerhalb der Sperre. */
    static volatile boolean busy;
    static boolean refresh(Context c) {
        busy = true; try { return load(c); } finally { busy = false; }
    }
    private static boolean load(Context c) {
        JSONArray a = cities(c); boolean ok = true;
        for (int i = 0; i < a.length(); i++) {
            try {
                JSONObject x = a.getJSONObject(i), d = Weather.fetch(x.getDouble("lat"), x.getDouble("lon"));
                synchronized (LOCK) { JSONArray b = cities(c); for (int k = 0; k < b.length(); k++) if (same(b.getJSONObject(k), x)) b.getJSONObject(k).put("data", d); save(c, b); }
            } catch (Exception e) { ok = false; android.util.Log.w("SchafWetter", "Abruf fehlgeschlagen", e); }
        }
        return ok;
    }
    static String temp(Context c, double t) { return Math.round(p(c).getBoolean("f", false) ? t * 9 / 5 + 32 : t) + "°"; }
}
