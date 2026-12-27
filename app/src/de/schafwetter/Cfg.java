package de.schafwetter;

import android.content.Context;
import org.json.*;

/** User settings that the app page edits as one JSON object. Every value is checked here, unknown keys are dropped. */
final class Cfg {
    private Cfg() {}
    /** Warning types with default on/off and threshold; glaze has no threshold */
    static final String[] WARN = {"aqi", "uv", "storm", "rain", "heat", "cold", "glaze", "pollen"};
    private static final double[][] WDEF = {{1, 60}, {1, 6}, {1, 75}, {1, 10}, {1, 30}, {1, -10}, {1, 0}, {0, 0}};
    private static final double[][] WRANGE = {{20, 100}, {3, 11}, {40, 120}, {2, 50}, {20, 40}, {-30, 0}, {0, 0}, {0, 0}};
    static final String[] POL = {"erle", "birke", "gras", "beifuss", "ambrosia"};
    /** Grains per m³ from which a level starts: low, moderate, high (trees; grasses; weeds) */
    static final int[][] POL_LVL = {{10, 50, 100}, {10, 50, 100}, {5, 20, 50}, {5, 15, 30}, {5, 15, 30}};
    static final String[] OUTFIT = {"beanie", "scarf", "glasses", "rainhat", "party"};

    static JSONObject defaults() {
        try {
            JSONObject w = new JSONObject(); for (int i = 0; i < WARN.length; i++) w.put(WARN[i], new JSONArray().put((int) WDEF[i][0]).put(WDEF[i][1]));
            JSONObject p = new JSONObject(); for (int i = 0; i < POL.length; i++) p.put(POL[i], new JSONArray().put(i < 3 ? 1 : 0).put(2));
            return new JSONObject().put("past", 1).put("fc", 7).put("w", w).put("look", 24).put("freq", 24).put("quiet", 1).put("bubble", 1)
                    .put("pol", p).put("nose", 1).put("remind", -1).put("upd", 0).put("loc", 0).put("locbg", 0).put("off", 0).put("offl", 2).put("outfit", "auto").put("own", new JSONArray());
        } catch (JSONException e) { throw new RuntimeException(e); }
    }

    static JSONObject get(Context c) { try { return clean(new JSONObject(Store.p(c).getString("cfg", "{}"))); } catch (JSONException e) { return defaults(); } }

    static void put(Context c, String json) throws JSONException { Store.p(c).edit().putString("cfg", clean(new JSONObject(json)).toString()).commit(); }

    private static int pick(JSONObject o, String k, int def, int... ok) { int v = o.optInt(k, def); for (int x : ok) if (x == v) return v; return def; }
    private static double clamp(double v, double lo, double hi, double def) { return Double.isNaN(v) ? def : Math.max(lo, Math.min(hi, v)); }

    static JSONObject clean(JSONObject in) throws JSONException {
        JSONObject d = defaults(), o = new JSONObject();
        o.put("past", pick(in, "past", 1, 1, 3, 7)).put("fc", pick(in, "fc", 7, 3, 7, 14, 16)).put("look", pick(in, "look", 24, 6, 12, 24, 48)).put("freq", pick(in, "freq", 24, 3, 6, 12, 24))
         .put("quiet", pick(in, "quiet", 1, 0, 1)).put("bubble", pick(in, "bubble", 1, 0, 1)).put("nose", pick(in, "nose", 1, 0, 1))
         .put("remind", pick(in, "remind", -1, -1, 5, 6, 7, 8, 9, 10, 12, 18, 20)).put("upd", pick(in, "upd", 0, 0, 1, 7)).put("loc", pick(in, "loc", 0, 0, 1, 2)).put("locbg", pick(in, "locbg", 0, 0, 1, 3, 6, 12))
         .put("off", pick(in, "off", 0, 0, 1)).put("offl", pick(in, "offl", 2, 1, 2, 3));
        String of = in.optString("outfit", "auto"); o.put("outfit", of.matches("auto|off|own") ? of : "auto");
        JSONArray own = new JSONArray(), oi = in.optJSONArray("own"); if (oi != null) for (String k : OUTFIT) for (int i = 0; i < oi.length(); i++) if (k.equals(oi.optString(i))) { own.put(k); break; }
        o.put("own", own);
        JSONObject w = new JSONObject(), wi = in.optJSONObject("w"), wd = d.getJSONObject("w");
        for (int i = 0; i < WARN.length; i++) { JSONArray a = wi == null ? null : wi.optJSONArray(WARN[i]), def = wd.getJSONArray(WARN[i]);
            int on = a == null ? def.getInt(0) : a.optInt(0) == 1 ? 1 : 0; double v = a == null ? def.getDouble(1) : clamp(a.optDouble(1, def.getDouble(1)), WRANGE[i][0], WRANGE[i][1], def.getDouble(1));
            w.put(WARN[i], new JSONArray().put(on).put(v)); }
        o.put("w", w);
        JSONObject p = new JSONObject(), pi = in.optJSONObject("pol"), pd = d.getJSONObject("pol");
        for (String k : POL) { JSONArray a = pi == null ? null : pi.optJSONArray(k), def = pd.getJSONArray(k);
            p.put(k, new JSONArray().put(a == null ? def.getInt(0) : a.optInt(0) == 1 ? 1 : 0).put(a == null ? def.getInt(1) : Math.max(1, Math.min(3, a.optInt(1, 2))))); }
        return o.put("pol", p);
    }

    /** Pollen above the chosen level right now (or in the next hours): {key, level 1..3, grains} of the strongest, or null */
    static double[] pollen(JSONObject cfg, JSONObject d, int hours) {
        JSONObject p = cfg.optJSONObject("pol"); double[] best = null;
        for (int i = 0; i < POL.length; i++) { JSONArray a = p == null ? null : p.optJSONArray(POL[i]); if (a == null || a.optInt(0) != 1) continue;
            double g = hours <= 0 ? d.optJSONObject("det") == null ? Double.NaN : d.optJSONObject("det").optDouble("p_" + POL[i]) : Alerts.max(d, "p_" + POL[i], hours);
            if (Double.isNaN(g)) continue; int lvl = 0; for (int l = 0; l < 3; l++) if (g >= POL_LVL[i][l]) lvl = l + 1;
            if (lvl >= a.optInt(1, 2) && (best == null || lvl > best[1] || lvl == best[1] && g > best[2])) best = new double[]{i, lvl, g}; }
        return best;
    }
}
