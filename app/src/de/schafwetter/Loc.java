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
 * Only while the app is open (no background location). Weather requests are always rounded to 0.01° (see Weather.fetch).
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

    private static void use(Context c, Location l, Runnable done) {
        boolean fine = precise(c); double k = fine ? 1000 : 100, lat = Math.round(l.getLatitude() * k) / k, lon = Math.round(l.getLongitude() * k) / k;
        JSONObject g = Store.gps(c);
        // moved less than about 2 km (precise: about 300 m): keep the place as it is
        double dy = fine ? 0.003 : 0.02, dx = fine ? 0.0045 : 0.03;
        if (g != null && Math.abs(g.optDouble("lat") - lat) < dy && Math.abs(g.optDouble("lon") - lon) < dx) return;
        new Thread(() -> {
            String[] n = name(c, lat, lon);
            try { Store.setGps(c, new JSONObject().put("name", n[0]).put("sub", n[1]).put("lat", lat).put("lon", lon).put("gps", true)); } catch (JSONException e) { return; }
            done.run();
        }).start();
    }

    /** {town, region} from the phone's geocoder, or {"My location", ""} */
    @SuppressWarnings("deprecation")
    private static String[] name(Context c, double lat, double lon) {
        String def = c.getString(R.string.l_here);
        if (!Geocoder.isPresent()) return new String[]{def, ""};
        try {
            List<Address> r = new Geocoder(c, Locale.getDefault()).getFromLocation(lat, lon, 1);
            if (r == null || r.isEmpty()) return new String[]{def, ""};
            Address a = r.get(0); String t = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea() != null ? a.getSubAdminArea() : def;
            String s = a.getAdminArea() != null ? a.getAdminArea() : ""; if (a.getCountryName() != null) s = s.isEmpty() ? a.getCountryName() : s + ", " + a.getCountryName();
            return new String[]{t, s};
        } catch (Exception e) { return new String[]{def, ""}; }
    }
}
