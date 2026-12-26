package de.schafwetter;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.content.res.Resources;
import android.widget.RemoteViews;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class SheepWidget extends AppWidgetProvider {
    static final String NEXT = "de.schafwetter.NEXT", PREV = "de.schafwetter.PREV", REFRESH = "de.schafwetter.REFRESH", HUT = "de.schafwetter.HUT";
    /** Szenen, in denen das Schaf im zweiten Szenario in der Hütte sitzt (wie HUT in scene.js) */
    static final java.util.Set<String> HUTS = new java.util.HashSet<>(Arrays.asList("rain", "heavyrain", "thunder", "sleet", "glaze"));
    private static final int[] DAY = {R.id.day0, R.id.day1, R.id.day2}, IC = {R.id.ic0, R.id.ic1, R.id.ic2}, T = {R.id.t0, R.id.t1, R.id.t2};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RefreshJob.schedule(c);
        for (int id : ids) m.updateAppWidget(id, views(c, id, false));
        if (Store.cities(c).length() > 0) RefreshJob.now(c);
    }
    @Override public void onDeleted(Context c, int[] ids) { SharedPreferences.Editor e = Store.p(c).edit(); for (int id : ids) e.remove("w" + id); e.apply(); }
    @Override public void onDisabled(Context c) { c.getSystemService(android.app.job.JobScheduler.class).cancelAll(); }

    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction(); int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (NEXT.equals(a) || PREV.equals(a)) {
            int n = Store.cities(c).length(); if (n == 0) return;
            Store.p(c).edit().putInt("w" + id, Math.floorMod(Store.p(c).getInt("w" + id, 0) + (NEXT.equals(a) ? 1 : -1), n)).commit();
            flip(c, id, NEXT.equals(a) ? "_f1" : "_f2", false);
        } else if (HUT.equals(a)) {
            // Tipp auf die Insel: Purzelbaum und Wechsel zwischen normalem Szenario und Szenario mit Hütte
            Store.p(c).edit().putBoolean("hut", !Store.p(c).getBoolean("hut", false)).commit();
            flip(c, id, "_f2", false);
        } else if (REFRESH.equals(a)) { flip(c, id, "_f1", true); RefreshJob.schedule(c); RefreshJob.now(c); }
        else super.onReceive(c, i);
    }

    /** Wie im Original schlägt die Insel einen Purzelbaum: erst den einmal laufenden Clip zeigen, dann die Schleife */
    private void flip(Context c, int id, String clip, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (Store.p(c).getBoolean("still", false)) { m.updateAppWidget(id, views(c, id, loading)); return; }
        m.updateAppWidget(id, views(c, id, loading, clip));
        PendingResult r = goAsync();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { m.updateAppWidget(id, views(c, id, loading && Store.busy)); r.finish(); }, 1100);
    }

    static void updateAll(Context c, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, SheepWidget.class))) m.updateAppWidget(id, views(c, id, loading));
    }

    private static PendingIntent send(Context c, String a, int id) {
        return PendingIntent.getBroadcast(c, id, new Intent(c, SheepWidget.class).setAction(a).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent open(Context c, String page) {
        return PendingIntent.getActivity(c, page.hashCode(), new Intent(c, MainActivity.class).setAction("open." + page).putExtra("page", page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static int res(Context c, String type, String name) { Resources r = c.getResources(); return r.getIdentifier(name, type, "de.schafwetter"); }

    static RemoteViews views(Context c, int id, boolean loading) { return views(c, id, loading, ""); }
    static RemoteViews views(Context c, int id, boolean loading, String flip) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        JSONArray a = Store.cities(c); int n = a.length(), i = n == 0 ? 0 : Math.floorMod(Store.p(c).getInt("w" + id, 0), n);
        JSONObject city = a.optJSONObject(i), d = city == null ? null : city.optJSONObject("data");
        long now = System.currentTimeMillis();
        v.setTextViewText(R.id.city, city == null ? "Ort hinzufügen" : city.optString("name"));
        v.setTextViewText(R.id.idx, n > 1 ? (i + 1) + "/" + n : "");
        int many = n > 1 ? android.view.View.VISIBLE : android.view.View.GONE; v.setViewVisibility(R.id.prev, many); v.setViewVisibility(R.id.next, many);
        v.setOnClickPendingIntent(R.id.prev, send(c, PREV, id)); v.setOnClickPendingIntent(R.id.next, send(c, NEXT, id)); v.setOnClickPendingIntent(R.id.refresh, send(c, REFRESH, id));
        v.setOnClickPendingIntent(R.id.gear, open(c, "orte")); v.setOnClickPendingIntent(R.id.city, open(c, "orte")); v.setOnClickPendingIntent(R.id.scene, send(c, HUT, id)); v.setOnClickPendingIntent(R.id.temp, open(c, "details")); v.setOnClickPendingIntent(R.id.hilo, open(c, "details")); v.setOnClickPendingIntent(R.id.stand, open(c, "live"));

        String scene = "sunny"; boolean night = false;
        if (d != null) {
            scene = d.optString("scene", "sunny"); night = Weather.night(d, now);
            TimeZone tz = new SimpleTimeZone((int) (d.optLong("off") * 1000), "Ort"); SimpleDateFormat f = new SimpleDateFormat("EE d.M.", Locale.GERMAN); f.setTimeZone(tz);
            Calendar k = Calendar.getInstance(tz); k.setTimeInMillis(now); k.set(Calendar.HOUR_OF_DAY, 0); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
            long today = k.getTimeInMillis() / 1000; JSONArray days = d.optJSONArray("days"); int s = 0;
            v.setTextViewText(R.id.temp, Store.temp(c, d.optDouble("temp")) + (Store.p(c).getBoolean("f", false) ? "F" : "C"));
            v.setTextViewText(R.id.hilo, "");
            for (int x = 0; days != null && x < days.length(); x++) { JSONObject q = days.optJSONObject(x); long t = q.optLong("t"); String hl = Store.temp(c, q.optDouble("lo")) + "/" + Store.temp(c, q.optDouble("hi"));
                if (t < today + 43200 && t > today - 43200) v.setTextViewText(R.id.hilo, hl);
                else if (t > today && s < 3) { v.setTextViewText(DAY[s], f.format(new Date(t * 1000 + 43200_000L))); v.setTextViewText(T[s], hl); v.setImageViewResource(IC[s], res(c, "drawable", "i_" + q.optString("scene"))); s++; } }
            for (; s < 3; s++) { v.setTextViewText(DAY[s], ""); v.setTextViewText(T[s], ""); v.setImageViewResource(IC[s], android.R.color.transparent); }
        }
        v.setTextViewText(R.id.stand, loading ? "Lade …" : d != null ? "Stand " + android.text.format.DateFormat.getTimeFormat(c).format(new Date(d.optLong("at"))) : city == null ? "Zahnrad antippen, Ort suchen" : "Noch keine Daten");
        String key = scene + (night ? "_n" : "_d") + (Store.p(c).getBoolean("hut", false) && HUTS.contains(scene) ? "_h" : ""); v.removeAllViews(R.id.scene);
        if (Store.p(c).getBoolean("still", false)) { RemoteViews s = new RemoteViews(c.getPackageName(), R.layout.s_still); s.setImageViewResource(R.id.still, res(c, "drawable", "s_" + key)); v.addView(R.id.scene, s); }
        else v.addView(R.id.scene, new RemoteViews(c.getPackageName(), res(c, "layout", "s_" + key + flip)));
        return v;
    }
}
