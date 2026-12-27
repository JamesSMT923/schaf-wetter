package de.schafwetter;

import android.content.Context;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Official warnings (optional, off by default).
 *  - Europe: MeteoAlarm, the joint warning service of the European national weather services (about 38 countries).
 *  - Germany: NINA from the Federal Office of Civil Protection (BBK): MoWaS, KATWARN, BIWAPP, flood centres, police and DWD weather warnings.
 *  Privacy: the app downloads the complete list of current warnings for a whole country, the same file for everybody,
 *  and decides on the phone which warning covers which saved place. No coordinates, place names or region codes leave the device.
 *  The country of a place is looked up offline in assets/emma.txt (MeteoAlarm regions, built by tools/emma.py). */
final class Official {
    private Official() {}

    /** Country code (as in emma.txt) to MeteoAlarm feed name */
    static final String[][] FEEDS = {{"AD", "andorra"}, {"AT", "austria"}, {"BE", "belgium"}, {"BA", "bosnia-herzegovina"}, {"BG", "bulgaria"}, {"HR", "croatia"}, {"CY", "cyprus"},
            {"CZ", "czechia"}, {"DK", "denmark"}, {"EE", "estonia"}, {"FI", "finland"}, {"FR", "france"}, {"DE", "germany"}, {"GR", "greece"}, {"HU", "hungary"}, {"IS", "iceland"},
            {"IE", "ireland"}, {"IL", "israel"}, {"IT", "italy"}, {"LV", "latvia"}, {"LT", "lithuania"}, {"LU", "luxembourg"}, {"MT", "malta"}, {"MD", "moldova"}, {"ME", "montenegro"},
            {"NL", "netherlands"}, {"NO", "norway"}, {"PL", "poland"}, {"PT", "portugal"}, {"MK", "republic-of-north-macedonia"}, {"RO", "romania"}, {"RS", "serbia"}, {"SK", "slovakia"},
            {"SI", "slovenia"}, {"ES", "spain"}, {"SE", "sweden"}, {"CH", "switzerland"}, {"UK", "united-kingdom"}};
    static final String MA = "https://feeds.meteoalarm.org/feeds/meteoalarm-legacy-atom-", NINA = "https://warnung.bund.de/api31/";
    /** NINA sources. "dwd" are the weather warnings; in Germany they replace MeteoAlarm (same data, a fraction of the download). */
    static final String[] NINA_SRC = {"mowas", "katwarn", "biwapp", "lhp", "police", "dwd"};

    static boolean on(Context c) { return Cfg.get(c).optInt("off", 0) == 1; }

    // ---------- regions (offline) ----------
    static final class Reg { final String code, cc; final int[][] rings; int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        Reg(String code, String cc, int[][] rings) { this.code = code; this.cc = cc; this.rings = rings;
            for (int[] r : rings) for (int k = 0; k < r.length; k += 2) { x0 = Math.min(x0, r[k]); x1 = Math.max(x1, r[k]); y0 = Math.min(y0, r[k + 1]); y1 = Math.max(y1, r[k + 1]); } } }
    private static List<Reg> regs;

    static synchronized List<Reg> regions(Context c) {
        if (regs != null) return regs;
        List<Reg> l = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getAssets().open("emma.txt"), StandardCharsets.UTF_8))) { String s; while ((s = in.readLine()) != null) { Reg r = parseReg(s); if (r != null) l.add(r); } }
        catch (IOException e) { android.util.Log.w("WeatherSheep", "emma.txt missing", e); }
        return regs = l;
    }
    static Reg parseReg(String s) {
        String[] p = s.split(" ", 3); if (p.length < 3) return null;
        String[] rs = p[2].split("\\|"); int[][] rings = new int[rs.length][];
        for (int i = 0; i < rs.length; i++) { String[] pts = rs[i].trim().split(" "); int[] r = new int[pts.length * 2];
            for (int k = 0; k < pts.length; k++) { int m = pts[k].indexOf(','); r[2 * k] = Integer.parseInt(pts[k].substring(0, m)); r[2 * k + 1] = Integer.parseInt(pts[k].substring(m + 1)); } rings[i] = r; }
        return new Reg(p[0], p[1], rings);
    }
    /** Even-odd test of a point against a ring of x,y pairs */
    static boolean inside(double x, double y, int[] r) {
        boolean in = false; for (int i = 0, j = r.length - 2; i < r.length; j = i, i += 2) { double xi = r[i], yi = r[i + 1], xj = r[j], yj = r[j + 1];
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) in = !in; } return in;
    }
    static boolean inside(double x, double y, double[] r) {
        boolean in = false; for (int i = 0, j = r.length - 2; i < r.length; j = i, i += 2) { double xi = r[i], yi = r[i + 1], xj = r[j], yj = r[j + 1];
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) in = !in; } return in;
    }
    /** All MeteoAlarm regions that contain a point (some countries nest districts inside states). On the simplified borders
     *  it falls back to the nearest region within about 8 km. Empty outside the covered countries. */
    static List<Reg> regionsAt(Context c, double lat, double lon) {
        double x = lon * 100, y = lat * 100, cos = Math.cos(Math.toRadians(lat)); Reg best = null; double bd = 8 * 8; List<Reg> in = new ArrayList<>();
        for (Reg g : regions(c)) {
            if (x < g.x0 - 8 || x > g.x1 + 8 || y < g.y0 - 8 || y > g.y1 + 8) continue;
            boolean hit = false;
            for (int[] r : g.rings) { if (x >= g.x0 && x <= g.x1 && y >= g.y0 && y <= g.y1 && inside(x, y, r)) { hit = true; break; }
                if (in.isEmpty()) for (int k = 0; k < r.length; k += 2) { double dx = (r[k] - x) * cos, dy = r[k + 1] - y, dd = dx * dx + dy * dy; if (dd < bd) { bd = dd; best = g; } } }
            if (hit) in.add(g);
        }
        if (in.isEmpty() && best != null) in.add(best);
        return in;
    }
    /** The smallest region at a point (or null); its country decides which feed is loaded */
    static Reg region(Context c, double lat, double lon) { Reg b = null; long ba = Long.MAX_VALUE;
        for (Reg g : regionsAt(c, lat, lon)) { long a = (long) (g.x1 - g.x0) * (g.y1 - g.y0); if (a < ba) { ba = a; b = g; } } return b; }
    static String country(List<Reg> g) { return g.isEmpty() ? null : g.get(0).cc; }
    static boolean has(List<Reg> g, String code) { if (code == null) return false; for (Reg r : g) if (r.code.equals(code)) return true; return false; }
    static String feed(String cc) { for (String[] f : FEEDS) if (f[0].equals(cc)) return f[1]; return null; }

    // ---------- download and match ----------
    /** Loads the warnings for all saved places (at most every 55 min, 3 h with battery saver "always") and stores them as "ow" in each place's data. */
    static void refresh(Context c, boolean force) {
        JSONArray cities = Store.cities(c);
        if (!on(c)) { Store.putOfficial(c, null); return; }
        long now = System.currentTimeMillis(); android.content.SharedPreferences p = Store.p(c);
        String sig = sig(cities); long every = (Store.eco(c) == 2 ? 180 : 55) * 60_000L;
        if (!force && sig.equals(p.getString("o_sig", "")) && now - p.getLong("o_at", 0) < every) return;
        Map<String, JSONArray> out = new HashMap<>(); Map<String, List<Reg>> reg = new HashMap<>(); Set<String> cc = new TreeSet<>(); boolean ok = true;
        for (int i = 0; i < cities.length(); i++) { JSONObject x = cities.optJSONObject(i); if (x == null) continue;
            List<Reg> g = regionsAt(c, x.optDouble("lat"), x.optDouble("lon")); String k = key(x); reg.put(k, g); out.put(k, new JSONArray()); if (!g.isEmpty()) cc.add(country(g)); }
        for (String country : cc) {
            try { if (country.equals("DE")) nina(c, cities, reg, out); else meteoalarm(c, country, cities, reg, out); }
            catch (Exception e) { ok = false; android.util.Log.w("WeatherSheep", "official warnings " + country, e); }
        }
        for (JSONArray a : out.values()) sort(a);
        Store.putOfficial(c, out);
        if (ok) p.edit().putLong("o_at", now).putString("o_sig", sig).apply();
    }
    static String key(JSONObject x) { return String.format(Locale.ROOT, "%.3f,%.3f", x.optDouble("lat"), x.optDouble("lon")); }
    private static String sig(JSONArray a) { StringBuilder b = new StringBuilder(); for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (x != null) b.append(key(x)).append(';'); } return b.toString(); }

    /** MeteoAlarm Atom feed of one country. Entries name a region code (EMMA_ID) or carry a polygon. */
    static void meteoalarm(Context c, String country, JSONArray cities, Map<String, List<Reg>> reg, Map<String, JSONArray> out) throws Exception {
        String f = feed(country); if (f == null) return;
        List<Entry> l = parseAtom(Weather.get(MA + f, 6 << 20), System.currentTimeMillis());
        for (int i = 0; i < cities.length(); i++) { JSONObject x = cities.optJSONObject(i); if (x == null) continue; List<Reg> g = reg.get(key(x)); if (g == null || !country.equals(country(g))) continue;
            double lat = x.optDouble("lat"), lon = x.optDouble("lon"); Set<String> seen = new HashSet<>();
            for (Entry e : l) { boolean hit = has(g, e.emma);
                for (int k = 0; k < e.polys.size() && !hit; k++) hit = inside(lon, lat, e.polys.get(k));
                // the same warning is listed once per region; keep one per event and level
                if (hit && seen.add(e.w.optString("ev") + e.w.optInt("lvl") + e.w.optLong("to"))) out.get(key(x)).put(e.w); } }
    }
    static final class Entry { final JSONObject w; final String emma; final List<double[]> polys; Entry(JSONObject w, String emma, List<double[]> polys) { this.w = w; this.emma = emma; this.polys = polys; } }

    static final String[] COLORS = {"yellow", "orange", "red"};
    /** Parses the Atom feed into {id, src, lvl 1..3, type, ev, area, from, to} plus region code or polygons, and drops what has expired. */
    static List<Entry> parseAtom(String xml, long now) throws Exception {
        XmlPullParser x = android.util.Xml.newPullParser(); x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false); x.setInput(new StringReader(xml));
        List<Entry> r = new ArrayList<>(); Map<String, String> e = null; List<double[]> polys = null; String tag = null; StringBuilder txt = new StringBuilder();
        for (int t = x.getEventType(); t != XmlPullParser.END_DOCUMENT; t = x.next()) {
            if (t == XmlPullParser.START_TAG) { tag = x.getName(); txt.setLength(0); if (tag.equals("entry")) { e = new HashMap<>(); polys = new ArrayList<>(); } }
            else if (t == XmlPullParser.TEXT) txt.append(x.getText());
            else if (t == XmlPullParser.END_TAG && e != null) { String n = x.getName(), v = txt.toString().trim(); txt.setLength(0);
                if (n.equals("entry")) { Entry w = entry(e, polys, now); if (w != null) r.add(w); e = null; }
                else if (n.equals("cap:polygon")) { double[] p = poly(v); if (p != null) polys.add(p); }
                else if (n.equals("value") && "EMMA_ID".equals(e.get("valueName"))) e.put("emma", v);
                else if (!v.isEmpty() && !e.containsKey(n)) e.put(n, v); }
        }
        return r;
    }
    private static Entry entry(Map<String, String> e, List<double[]> polys, long now) throws JSONException {
        long to = time(e.get("cap:expires")), from = time(e.get("cap:onset")); if (to > 0 && to < now) return null;
        if ("Cancel".equalsIgnoreCase(e.get("cap:message_type")) || "Test".equalsIgnoreCase(e.get("cap:status"))) return null;
        String title = e.getOrDefault("title", ""), low = title.toLowerCase(Locale.ROOT); int lvl = 0;
        for (int i = 0; i < 3; i++) if (low.startsWith(COLORS[i])) lvl = i + 1;
        if (lvl == 0) lvl = sev(e.get("cap:severity")) - 1; if (lvl < 1) lvl = 1;
        // "Orange Wind Warning issued for Germany - Kreis X" -> type "wind"
        String type = low.replaceAll("^(yellow|orange|red) ", "").replaceAll(" warning.*$", "").trim();
        JSONObject w = new JSONObject().put("id", e.getOrDefault("cap:identifier", title)).put("src", "ma").put("lvl", Math.min(3, lvl)).put("type", type)
                .put("ev", e.getOrDefault("cap:event", type)).put("area", e.getOrDefault("cap:areaDesc", "")).put("from", from).put("to", to);
        return new Entry(w, e.get("emma"), polys);
    }
    /** "lat,lon lat,lon ..." to x=lon, y=lat pairs */
    static double[] poly(String s) {
        String[] p = s.trim().split("\\s+"); if (p.length < 3) return null; double[] r = new double[p.length * 2];
        try { for (int i = 0; i < p.length; i++) { String[] q = p[i].split(","); r[2 * i] = Double.parseDouble(q[1]); r[2 * i + 1] = Double.parseDouble(q[0]); } } catch (RuntimeException ex) { return null; }
        return r;
    }
    static int sev(String s) { return s == null ? 2 : s.equals("Extreme") ? 4 : s.equals("Severe") ? 3 : s.equals("Moderate") ? 2 : s.equals("Minor") ? 1 : 2; }
    static long time(String s) {
        if (s == null || s.isEmpty()) return 0;
        try { return java.time.OffsetDateTime.parse(s.replace("Z", "+00:00")).toInstant().toEpochMilli(); } catch (RuntimeException e) { return 0; }
    }

    /** NINA: one small list per source for all of Germany, then the outline of each warning (cached, a few kB). Texts are fetched only for warnings that hit a place. */
    static void nina(Context c, JSONArray cities, Map<String, List<Reg>> reg, Map<String, JSONArray> out) throws Exception {
        long now = System.currentTimeMillis(); File dir = new File(c.getCacheDir(), "nina"); dir.mkdirs(); Set<String> keep = new HashSet<>(); Exception fail = null;
        for (String src : NINA_SRC) {
            JSONArray l; try { l = new JSONArray(Weather.get(NINA + src + "/mapData.json", 2 << 20)); } catch (Exception e) { fail = e; continue; }
            for (int i = 0; i < l.length(); i++) { JSONObject m = l.optJSONObject(i); if (m == null) continue;
                String id = m.optString("id"); if (!id.matches("[A-Za-z0-9._-]{3,200}")) continue;
                if ("Cancel".equalsIgnoreCase(m.optString("type")) || "Past".equalsIgnoreCase(m.optString("urgency"))) continue;
                long to = time(m.optString("expiresDate")); if (to > 0 && to < now) continue;
                String base = id + "_" + m.optInt("version"); keep.add(base + ".geo"); keep.add(base + ".txt");
                List<double[]> geo = null;
                for (int k = 0; k < cities.length(); k++) { JSONObject x = cities.optJSONObject(k); if (x == null) continue; if (!"DE".equals(country(reg.get(key(x))))) continue;
                    if (geo == null) geo = geo(cached(dir, base + ".geo", NINA + "warnings/" + id + ".geojson"));
                    boolean hit = false; for (double[] r : geo) if (inside(x.optDouble("lon"), x.optDouble("lat"), r)) { hit = true; break; }
                    if (!hit) continue;
                    JSONObject t = text(cached(dir, base + ".txt", NINA + "warnings/" + id + ".json"));
                    int lvl = sev(m.optString("severity")); if (!src.equals("dwd")) lvl = Math.max(2, lvl); // civil protection always counts as important
                    JSONObject ti = m.optJSONObject("i18nTitle");
                    out.get(key(x)).put(new JSONObject().put("id", id).put("src", src).put("lvl", Math.min(4, lvl)).put("from", time(m.optString("startDate"))).put("to", to)
                            .put("title", ti == null ? t.optString("title") : ti.optString("de", t.optString("title"))).put("title_en", ti == null ? "" : ti.optString("en", ""))
                            .put("text", t.optString("text")).put("todo", t.optString("todo")).put("area", t.optString("area")).put("who", t.optString("who")));
                }
            }
        }
        File[] old = dir.listFiles(); if (old != null && fail == null) for (File f : old) if (!keep.contains(f.getName())) f.delete();
        if (fail != null) throw fail;
    }
    /** Reads a file from the cache or downloads it once. Warnings are versioned, so a cached copy never goes stale. */
    private static String cached(File dir, String name, String url) throws IOException {
        File f = new File(dir, name.replaceAll("[^A-Za-z0-9._-]", "_"));
        if (f.exists()) try (FileInputStream in = new FileInputStream(f)) { byte[] b = new byte[(int) f.length()]; int n = 0; while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } return new String(b, StandardCharsets.UTF_8); }
        String s = Weather.get(url, 4 << 20);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(s.getBytes(StandardCharsets.UTF_8)); }
        return s;
    }
    /** Outer rings of all polygons of a GeoJSON FeatureCollection, as lon,lat pairs */
    static List<double[]> geo(String json) throws JSONException {
        List<double[]> r = new ArrayList<>(); JSONArray fs = new JSONObject(json).optJSONArray("features"); if (fs == null) return r;
        for (int i = 0; i < fs.length(); i++) { JSONObject g = fs.getJSONObject(i).optJSONObject("geometry"); if (g == null) continue; JSONArray co = g.optJSONArray("coordinates"); if (co == null) continue;
            if (g.optString("type").equals("Polygon")) r.add(ring(co.getJSONArray(0)));
            else if (g.optString("type").equals("MultiPolygon")) for (int k = 0; k < co.length(); k++) r.add(ring(co.getJSONArray(k).getJSONArray(0))); }
        return r;
    }
    private static double[] ring(JSONArray a) throws JSONException { double[] r = new double[a.length() * 2]; for (int i = 0; i < a.length(); i++) { r[2 * i] = a.getJSONArray(i).getDouble(0); r[2 * i + 1] = a.getJSONArray(i).getDouble(1); } return r; }
    /** Headline, description, instruction, area and sender from a NINA warning (CAP as JSON), German if present, otherwise the first language */
    static JSONObject text(String json) throws JSONException {
        JSONArray info = new JSONObject(json).optJSONArray("info"); JSONObject o = new JSONObject(); if (info == null || info.length() == 0) return o;
        JSONObject in = info.getJSONObject(0); for (int i = 0; i < info.length(); i++) if (info.getJSONObject(i).optString("language").toLowerCase(Locale.ROOT).startsWith("de")) { in = info.getJSONObject(i); break; }
        StringBuilder area = new StringBuilder(); JSONArray ar = in.optJSONArray("area"); if (ar != null) for (int i = 0; i < ar.length() && i < 6; i++) { String a = ar.getJSONObject(i).optString("areaDesc"); if (!a.isEmpty()) area.append(area.length() > 0 ? ", " : "").append(a); }
        return o.put("title", clean(in.optString("headline"))).put("text", clean(in.optString("description"))).put("todo", clean(in.optString("instruction"))).put("area", clean(area.toString())).put("who", clean(in.optString("senderName")));
    }
    /** Warning texts contain HTML line breaks; the app shows plain text */
    static String clean(String s) { return s.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").trim(); }

    /** Most severe first, then the earliest */
    static void sort(JSONArray a) {
        List<JSONObject> l = new ArrayList<>(); for (int i = 0; i < a.length(); i++) l.add(a.optJSONObject(i));
        l.sort((p, q) -> p.optInt("lvl") != q.optInt("lvl") ? q.optInt("lvl") - p.optInt("lvl") : Long.compare(p.optLong("from"), q.optLong("from")));
        for (int i = 0; i < l.size(); i++) try { a.put(i, l.get(i)); } catch (JSONException e) { /* cannot happen */ }
    }

    /** Short title for notification and bubble, in the phone language */
    static String title(Context c, JSONObject w) {
        boolean de = Weather.lang().equals("de");
        if (!w.optString("src").equals("ma")) { String t = de ? w.optString("title") : w.optString("title_en"); return t.isEmpty() ? w.optString("title") : t; }
        int id = Alerts.res(c, "string", "o_" + w.optString("type").replaceAll("[^a-z]", "")); String type = id == 0 ? w.optString("ev") : c.getString(id);
        return c.getString(Alerts.res(c, "string", "o_l" + Math.max(1, Math.min(3, w.optInt("lvl")))), type);
    }
    /** Source name shown under a warning */
    static String source(String src) {
        switch (src) { case "ma": return "MeteoAlarm"; case "dwd": return "DWD (NINA)"; case "mowas": return "MoWaS (NINA)"; case "katwarn": return "KATWARN (NINA)";
            case "biwapp": return "BIWAPP (NINA)"; case "lhp": return "Hochwasserzentralen (NINA)"; case "police": return "Polizei (NINA)"; default: return src; }
    }
}
