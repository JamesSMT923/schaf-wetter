package de.schafwetter;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.content.res.Resources;
import android.widget.RemoteViews;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** The large 4x4 widget. The nested classes are the small variants (2x2, 1x2, 1x1); they share all the logic here. */
public class SheepWidget extends AppWidgetProvider {
    static final String NEXT = "de.schafwetter.NEXT", PREV = "de.schafwetter.PREV", REFRESH = "de.schafwetter.REFRESH", HUT = "de.schafwetter.HUT", BUBBLE = "de.schafwetter.BUBBLE";
    /** Scenes in which the sheep sits in its hut in the second scenario (same as HUT in scene.js) */
    static final Set<String> HUTS = new HashSet<>(Arrays.asList("rain", "heavyrain", "thunder", "sleet", "glaze"));
    private static final int[] DAY = {R.id.day0, R.id.day1, R.id.day2}, IC = {R.id.ic0, R.id.ic1, R.id.ic2}, T = {R.id.t0, R.id.t1, R.id.t2};
    @SuppressWarnings("rawtypes") static final Class[] ALL = {SheepWidget.class, Small.class, Tall.class, Tiny.class};

    public static class Small extends SheepWidget {}
    public static class Tall extends SheepWidget {}
    public static class Tiny extends SheepWidget {}

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RefreshJob.schedule(c);
        for (int id : ids) m.updateAppWidget(id, views(c, id, false));
        if (Store.cities(c).length() > 0) RefreshJob.now(c);
    }
    @Override public void onDeleted(Context c, int[] ids) { SharedPreferences.Editor e = Store.p(c).edit(); for (int id : ids) e.remove("w" + id); e.apply(); }
    @Override public void onDisabled(Context c) { if (count(c) == 0) c.getSystemService(android.app.job.JobScheduler.class).cancelAll(); }

    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction(); int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (NEXT.equals(a) || PREV.equals(a)) {
            int n = Store.cities(c).length(); if (n == 0) return;
            Store.p(c).edit().putInt("w" + id, Math.floorMod(Store.p(c).getInt("w" + id, 0) + (NEXT.equals(a) ? 1 : -1), n)).commit();
            flip(c, id, NEXT.equals(a) ? "_f1" : "_f2", false);
        } else if (HUT.equals(a)) {
            // tap on the sheep: somersault and switch between the normal scenario and the one with the hut
            Store.p(c).edit().putBoolean("hut", !Store.p(c).getBoolean("hut", false)).commit();
            flip(c, id, "_f2", false);
        } else if (BUBBLE.equals(a)) {
            // tap on the speech bubble: hide this warning for today (in app and widgets)
            Alerts.dismiss(c, String.valueOf(i.getStringExtra("w")), String.valueOf(i.getStringExtra("place"))); updateAll(c, false);
        } else if (REFRESH.equals(a)) { flip(c, id, "_f1", true); RefreshJob.schedule(c); RefreshJob.now(c); }
        else super.onReceive(c, i);
    }

    /** Like the original, the island somersaults: first the clip that plays once, then the loop */
    private void flip(Context c, int id, String clip, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (Store.saving(c)) { m.updateAppWidget(id, views(c, id, loading)); return; }
        m.updateAppWidget(id, views(c, id, loading, clip));
        PendingResult r = goAsync();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { m.updateAppWidget(id, views(c, id, loading && Store.busy)); r.finish(); }, 1100);
    }

    @SuppressWarnings("unchecked") static int count(Context c) { int n = 0; AppWidgetManager m = AppWidgetManager.getInstance(c); for (Class k : ALL) n += m.getAppWidgetIds(new ComponentName(c, k)).length; return n; }
    @SuppressWarnings("unchecked") static void updateAll(Context c, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class k : ALL) for (int id : m.getAppWidgetIds(new ComponentName(c, k))) m.updateAppWidget(id, views(c, id, loading));
    }

    private static PendingIntent send(Context c, String a, int id) {
        return PendingIntent.getBroadcast(c, id, new Intent(c, SheepWidget.class).setAction(a).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent open(Context c, String page) {
        return PendingIntent.getActivity(c, page.hashCode(), new Intent(c, MainActivity.class).setAction("open." + page).putExtra("page", page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static int res(Context c, String type, String name) { Resources r = c.getResources(); return r.getIdentifier(name, type, "de.schafwetter"); }

    /** Which variant a widget id belongs to: "big", "small", "tall" or "tiny" */
    static String kind(Context c, int id) {
        AppWidgetProviderInfo w = AppWidgetManager.getInstance(c).getAppWidgetInfo(id); String n = w == null ? "" : w.provider.getClassName();
        return n.endsWith("$Small") ? "small" : n.endsWith("$Tall") ? "tall" : n.endsWith("$Tiny") ? "tiny" : "big";
    }

    static RemoteViews views(Context c, int id, boolean loading) { return views(c, id, loading, ""); }
    static RemoteViews views(Context c, int id, boolean loading, String flip) { return views(c, id, loading, flip, kind(c, id)); }
    static RemoteViews views(Context c, int id, boolean loading, String flip, String kind) {
        boolean big = kind.equals("big");
        RemoteViews v = new RemoteViews(c.getPackageName(), big ? R.layout.widget : kind.equals("small") ? R.layout.w_small : kind.equals("tall") ? R.layout.w_tall : R.layout.w_tiny);
        JSONArray a = Store.cities(c); int n = a.length(), i = n == 0 ? 0 : Math.floorMod(Store.p(c).getInt("w" + id, 0), n);
        JSONObject city = a.optJSONObject(i), d = city == null ? null : city.optJSONObject("data");
        long now = System.currentTimeMillis();
        v.setTextViewText(R.id.city, city == null ? c.getString(R.string.w_add) : city.optString("name"));
        String scene = "sunny"; boolean night = false;
        if (d != null) { scene = d.optString("scene", "sunny"); night = Weather.night(d, now); }
        v.setTextViewText(R.id.temp, d == null ? "" : Store.temp(c, d.optDouble("temp")) + (Store.p(c).getBoolean("f", false) ? "F" : "C"));

        if (!kind.equals("tiny") && !kind.equals("tall")) bubble(c, v, id, d, city == null ? "" : city.optString("name"));
        if (!big) {
            // small variants: tap anywhere opens the app; the 1x1 only shows today's icon
            v.setOnClickPendingIntent(R.id.root, open(c, kind.equals("tiny") ? "details" : "live"));
            if (kind.equals("tiny")) { int ni = night ? res(c, "drawable", "i_" + scene + "_n") : 0; v.setImageViewResource(R.id.icon, ni != 0 ? ni : res(c, "drawable", "i_" + scene)); return v; }
            scene(c, v, scene, night, "");
            return v;
        }

        v.setTextViewText(R.id.idx, n > 1 ? (i + 1) + "/" + n : "");
        int many = n > 1 ? android.view.View.VISIBLE : android.view.View.GONE; v.setViewVisibility(R.id.prev, many); v.setViewVisibility(R.id.next, many);
        v.setOnClickPendingIntent(R.id.prev, send(c, PREV, id)); v.setOnClickPendingIntent(R.id.next, send(c, NEXT, id)); v.setOnClickPendingIntent(R.id.refresh, send(c, REFRESH, id));
        v.setOnClickPendingIntent(R.id.gear, open(c, "orte")); v.setOnClickPendingIntent(R.id.city, open(c, "orte")); v.setOnClickPendingIntent(R.id.scene, send(c, HUT, id));
        v.setOnClickPendingIntent(R.id.temp, open(c, "details")); v.setOnClickPendingIntent(R.id.hilo, open(c, "details")); v.setOnClickPendingIntent(R.id.det, open(c, "details")); v.setOnClickPendingIntent(R.id.stand, open(c, "live"));
        v.setViewVisibility(R.id.det, d == null ? android.view.View.GONE : android.view.View.VISIBLE);
        if (d != null) {
            Locale loc = Locale.getDefault();
            TimeZone tz = new SimpleTimeZone((int) (d.optLong("off") * 1000), "place"); SimpleDateFormat f = new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc, "EEEdM"), loc); f.setTimeZone(tz);
            Calendar k = Calendar.getInstance(tz); k.setTimeInMillis(now); k.set(Calendar.HOUR_OF_DAY, 0); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
            long today = k.getTimeInMillis() / 1000; JSONArray days = d.optJSONArray("days"); int s = 0;
            v.setTextViewText(R.id.hilo, "");
            for (int x = 0; days != null && x < days.length(); x++) { JSONObject q = days.optJSONObject(x); long t = q.optLong("t"); String hl = Store.temp(c, q.optDouble("lo")) + "/" + Store.temp(c, q.optDouble("hi"));
                if (t < today + 43200 && t > today - 43200) v.setTextViewText(R.id.hilo, hl);
                else if (t > today && s < 3) { v.setTextViewText(DAY[s], f.format(new Date(t * 1000 + 43200_000L)).replace(",", "")); v.setTextViewText(T[s], hl); v.setImageViewResource(IC[s], res(c, "drawable", "i_" + q.optString("scene"))); s++; } }
            for (; s < 3; s++) { v.setTextViewText(DAY[s], ""); v.setTextViewText(T[s], ""); v.setImageViewResource(IC[s], android.R.color.transparent); }
        }
        v.setTextViewText(R.id.stand, loading ? c.getString(R.string.w_loading) : d != null ? c.getString(R.string.w_at, android.text.format.DateFormat.getTimeFormat(c).format(new Date(d.optLong("at")))) : city == null ? c.getString(R.string.w_gear) : c.getString(R.string.w_nodata));
        scene(c, v, scene, night, flip);
        return v;
    }

    /** Severe weather warning as a speech bubble next to the sheep; a tap closes it for today */
    private static void bubble(Context c, RemoteViews v, int id, JSONObject d, String place) {
        String[] w = Alerts.bubble(c, d, place);
        if (w == null) { v.setViewVisibility(R.id.bubble, android.view.View.GONE); return; }
        v.setViewVisibility(R.id.bubble, android.view.View.VISIBLE);
        v.setTextViewText(R.id.bubble, w[1].substring(0, 1).toUpperCase(Locale.getDefault()) + w[1].substring(1) + "  ✕\n" + w[2]);
        Intent x = new Intent(c, SheepWidget.class).setAction(BUBBLE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("w", w[0]).putExtra("place", place);
        v.setOnClickPendingIntent(R.id.bubble, PendingIntent.getBroadcast(c, 9000 + id, x, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    /** Puts the animated scene (or a still image with battery saver) into the container R.id.scene */
    private static void scene(Context c, RemoteViews v, String scene, boolean night, String flip) {
        String key = scene + (night ? "_n" : "_d") + (Store.p(c).getBoolean("hut", false) && HUTS.contains(scene) ? "_h" : ""); v.removeAllViews(R.id.scene);
        if (Store.saving(c)) { RemoteViews s = new RemoteViews(c.getPackageName(), R.layout.s_still); s.setImageViewResource(R.id.still, res(c, "drawable", "s_" + key)); v.addView(R.id.scene, s); }
        else v.addView(R.id.scene, new RemoteViews(c.getPackageName(), res(c, "layout", "s_" + key + flip)));
    }
}
