package de.schafwetter;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import org.json.*;
import java.util.List;
import java.util.Locale;

/**
 * Optional "use my location". Off by default (loc 0). loc 1 uses the approximate location (ACCESS_COARSE_LOCATION, a few km)
 * and rounds it to 0.01° (about 1 km); loc 2 asks for the precise location (ACCESS_FINE_LOCATION, GPS) and keeps 0.001° (about 100 m).
 * Normally only while the app is open; optionally also in the background every few hours (cfg locbg, see background()). Weather requests are always rounded to 0.01° (see Weather.fetch).
 * The place name comes from the Android geocoder of the phone; if there is none, the place is called "My location".
 */
final class Loc {
    static final String PERM = "android.permission.ACCESS_COARSE_LOCATION", FINE = "android.permission.ACCESS_FINE_LOCATION";
    private Loc() {}

    static boolean on(Context c) { return Cfg.get(c).optInt("loc", 0) >= 1; }
    /** precise chosen in the app and allowed by Android (on Android 12+ the user can still grant only the approximate location) */
    static boolean precise(Context c) { return Cfg.get(c).optInt("loc", 0) == 2 && c.checkSelfPermission(FINE) == PackageManager.PERMISSION_GRANTED; }
    static boolean allowed(Context c) { return c.checkSelfPermission(PERM) == PackageManager.PERMISSION_GRANTED; }

    /** Looks up the location once and updates the "my location" place. done runs (on any thread) only if the place changed. */
    static void update(Activity a, Runnable done) {
        if (!on(a) || !allowed(a)) return;
        LocationManager m = a.getSystemService(LocationManager.class);
        if (m == null) return;
        Location best = null;
        for (String p : m.getProviders(true)) {
            try { Location l = m.getLastKnownLocation(p); if (l != null && (best == null || l.getTime() > best.getTime())) best = l; } catch (SecurityException e) { return; }
        }
        // fresh enough (last 30 minutes, for precise also no worse than 200 m): use it, else ask once for a current fix
        if (best != null && System.currentTimeMillis() - best.getTime() < 30 * 60_000L && (!precise(a) || best.hasAccuracy() && best.getAccuracy() < 200)) { use(a, best, done); return; }
        final Location old = best;
        boolean fine = precise(a);
        String prov = fine && m.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER
                : m.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : Build.VERSION.SDK_INT >= 31 && m.getAllProviders().contains(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER
                : m.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (prov == null) { if (old != null) use(a, old, done); return; }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                CancellationSignal cs = new CancellationSignal(); new Handler(Looper.getMainLooper()).postDelayed(cs::cancel, 20_000);
                m.getCurrentLocation(prov, cs, a.getMainExecutor(), l -> { Location u = l != null ? l : old; if (u != null) use(a, u, done); });
            } else {
                m.requestSingleUpdate(prov, new LocationListener() {
                    @Override public void onLocationChanged(Location l) { use(a, l, done); }
                    @Override public void onStatusChanged(String s, int i, Bundle b) {}
                    @Override public void onProviderEnabled(String s) {}
                    @Override public void onProviderDisabled(String s) { if (old != null) use(a, old, done); }
                }, Looper.getMainLooper());
            }
        } catch (SecurityException | IllegalArgumentException e) { if (old != null) use(a, old, done); }
    }

    private static void use(Context c, Location l, Runnable done) { new Thread(() -> { if (apply(c, l)) done.run(); }).start(); }

    /** Stores the location as the "my location" place (blocking: geocoder). true if the place changed. */
    static boolean apply(Context c, Location l) {
        boolean fine = precise(c); double k = fine ? 1000 : 100, lat = Math.round(l.getLatitude() * k) / k, lon = Math.round(l.getLongitude() * k) / k;
        JSONObject g = Store.gps(c);
        // moved less than about 2 km (precise: about 300 m): keep the place as it is
        double dy = fine ? 0.003 : 0.02, dx = fine ? 0.0045 : 0.03;
        if (g != null && Math.abs(g.optDouble("lat") - lat) < dy && Math.abs(g.optDouble("lon") - lon) < dx) return false;
        String[] n = name(c, lat, lon); String own = own(c, lat, lon);
        try { Store.setGps(c, new JSONObject().put("name", own != null ? own : n[0]).put("auto", n[0]).put("own", own != null).put("sub", n[1]).put("alts", new JSONArray(n[2]))
                .put("lat", lat).put("lon", lon).put("gps", true)); } catch (JSONException e) { return false; }
        return true;
    }

    /* Optional background update (cfg locbg = every 1/3/6/12 hours, 0 = off). Needs "Allow all the time" (ACCESS_BACKGROUND_LOCATION).
       Runs from RefreshJob before the weather is loaded, so the widget follows you. */
    static final String BG = "android.permission.ACCESS_BACKGROUND_LOCATION";
    static boolean bgAllowed(Context c) { return Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(BG) == PackageManager.PERMISSION_GRANTED; }
    /** Called on a worker thread. Looks up the location if the chosen interval has passed. true if the place changed. */
    static boolean background(Context c) {
        int h = Cfg.get(c).optInt("locbg", 0); if (h <= 0 || !on(c) || !allowed(c) || !bgAllowed(c)) return false;
        long last = Store.p(c).getLong("loc_bg_at", 0), now = System.currentTimeMillis();
        if (now - last < h * 3_600_000L - 5 * 60_000L) return false;
        LocationManager m = c.getSystemService(LocationManager.class); if (m == null) return false;
        Store.p(c).edit().putLong("loc_bg_at", now).apply();
        Location best = null;
        try {
            for (String p : m.getProviders(true)) { Location l = m.getLastKnownLocation(p); if (l != null && (best == null || l.getTime() > best.getTime())) best = l; }
            if ((best == null || now - best.getTime() > 15 * 60_000L) && Build.VERSION.SDK_INT >= 30) {
                String prov = precise(c) && m.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER
                        : m.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                        : Build.VERSION.SDK_INT >= 31 && m.getAllProviders().contains(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER : null;
                if (prov != null) {
                    java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1); final Location[] got = {null};
                    CancellationSignal cs = new CancellationSignal();
                    m.getCurrentLocation(prov, cs, Runnable::run, l -> { got[0] = l; done.countDown(); });
                    if (!done.await(30, java.util.concurrent.TimeUnit.SECONDS)) cs.cancel();
                    if (got[0] != null) best = got[0];
                }
            }
        } catch (SecurityException | IllegalArgumentException | InterruptedException e) { /* use what we have */ }
        return best != null && apply(c, best);
    }

    /** {town, region, JSON array of other names nearby (district, neighbouring towns, county)} from the phone's geocoder, or {"My location", "", "[]"} */
    @SuppressWarnings("deprecation")
    static String[] name(Context c, double lat, double lon) {
        String def = c.getString(R.string.l_here);
        if (!Geocoder.isPresent()) return new String[]{def, "", "[]"};
        try {
            List<Address> r = new Geocoder(c, Locale.getDefault()).getFromLocation(lat, lon, 5);
            if (r == null || r.isEmpty()) return new String[]{def, "", "[]"};
            Address a = r.get(0); String t = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea() != null ? a.getSubAdminArea() : def;
            String s = a.getAdminArea() != null ? a.getAdminArea() : ""; if (a.getCountryName() != null) s = s.isEmpty() ? a.getCountryName() : s + ", " + a.getCountryName();
            return new String[]{t, s, alts(r, t).toString()};
        } catch (Exception e) { return new String[]{def, "", "[]"}; }
    }

    /** Other names for the same spot, best first: district, other towns the geocoder found, county. At most 6, without the chosen name. */
    static JSONArray alts(List<Address> r, String chosen) {
        java.util.LinkedHashSet<String> o = new java.util.LinkedHashSet<>();
        for (Address a : r) if (a.getSubLocality() != null) o.add(a.getSubLocality());
        for (Address a : r) if (a.getLocality() != null) o.add(a.getLocality());
        for (Address a : r) if (a.getSubAdminArea() != null) o.add(a.getSubAdminArea());
        o.remove(chosen); JSONArray j = new JSONArray(); for (String x : o) { if (j.length() >= 6) break; String t = x.trim(); if (!t.isEmpty() && t.length() <= 40) j.put(t); } return j;
    }

    /* Names the user picked ("Stimmt nicht?"). Kept per area (about 2 km), at most 20, only on the phone (prefs "schaf"/"locnames"). */
    private static final double NY = 0.02, NX = 0.03;
    private static JSONArray names(Context c) { try { return new JSONArray(Store.p(c).getString("locnames", "[]")); } catch (JSONException e) { return new JSONArray(); } }
    private static boolean near(JSONObject x, double lat, double lon) { return Math.abs(x.optDouble("lat") - lat) < NY && Math.abs(x.optDouble("lon") - lon) < NX; }
    /** The name the user picked for this area, or null */
    static String own(Context c, double lat, double lon) {
        JSONArray a = names(c); for (int k = a.length() - 1; k >= 0; k--) { JSONObject x = a.optJSONObject(k); if (x != null && near(x, lat, lon)) return x.optString("name", null); } return null;
    }
    /** Sets the name of the "my location" place. An empty name goes back to the geocoder's name. */
    static boolean rename(Context c, String name) {
        JSONObject g = Store.gps(c); if (g == null || name == null) return false;
        String n = name.replaceAll("[\\p{Cntrl}<>]", "").trim(); if (n.length() > 40) n = n.substring(0, 40).trim();
        double lat = g.optDouble("lat"), lon = g.optDouble("lon");
        JSONArray a = names(c), b = new JSONArray();
        for (int k = 0; k < a.length(); k++) { JSONObject x = a.optJSONObject(k); if (x != null && !near(x, lat, lon)) b.put(x); }
        try {
            if (!n.isEmpty()) b.put(new JSONObject().put("lat", lat).put("lon", lon).put("name", n));
            while (b.length() > 20) b.remove(0);
            Store.p(c).edit().putString("locnames", b.toString()).commit();
            String auto = g.optString("auto", g.optString("name"));
            g.put("name", n.isEmpty() ? auto : n).put("own", !n.isEmpty()).put("auto", auto); Store.setGps(c, g);
        } catch (JSONException e) { return false; }
        return true;
    }
}
