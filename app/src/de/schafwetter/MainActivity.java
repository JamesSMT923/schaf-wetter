package de.schafwetter;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.Insets;
import android.net.Uri;
import android.os.*;
import android.view.WindowInsets;
import android.webkit.*;
import org.json.*;
import java.io.*;

/** Live 3D view, places and settings. The WebView only loads files that ship inside the app. */
public class MainActivity extends Activity {
    private static final String BASE = "https://schaf.invalid/";
    private WebView w; private String page = "live"; private boolean ready; private float top, bottom;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        w = new WebView(this); setContentView(w);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        w.setOnApplyWindowInsetsListener((v, i) -> { float d = getResources().getDisplayMetrics().density;
            if (Build.VERSION.SDK_INT >= 30) { Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime()); top = s.top / d; bottom = s.bottom / d; }
            insets(); return i; });
        WebSettings s = w.getSettings(); s.setJavaScriptEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setTextZoom(100);
        w.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl(); String p = u.getPath() == null ? "" : u.getPath().substring(1);
                if ("schaf.invalid".equals(u.getHost()) && p.matches("[a-z0-9_.]+")) try {
                    return new WebResourceResponse(p.endsWith(".js") ? "text/javascript" : p.endsWith(".webp") ? "image/webp" : "text/html", "utf-8", getAssets().open(p));
                } catch (IOException e) { /* unten 404 */ }
                return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        w.addJavascriptInterface(new Bridge(), "Native");
        page(getIntent()); w.loadUrl(BASE + "app.html");
        RefreshJob.schedule(this);
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); page(i); if (ready) { if (city >= 0) js("pickCity(" + city + ")"); js("show(" + JSONObject.quote(page) + ")"); } }
    private int city = -1;
    private void page(Intent i) { String p = i.getStringExtra("page"); page = p == null ? "live" : p; city = i.getIntExtra("city", -1); }
    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (ready) push(); }
    @Override public void onRequestPermissionsResult(int rq, String[] p, int[] g) {
        if (rq == 8) { if (Loc.allowed(this)) locate(); else { setLoc(0); push(); } return; }
        if (rq == 9) { if (!Loc.bgAllowed(this)) setBg(0); push(); return; }
        if (!Alerts.allowed(this)) Store.p(this).edit().putBoolean("alerts", false).apply(); else new Thread(() -> Alerts.check(this)).start(); push(); }
    @Override protected void onResume() { super.onResume(); w.onResume(); if (ready) { push(); load(); locate(); } }
    /** "Use my location": asks Android for the approximate location while the app is open, then reloads if the place changed */
    private void locate() { if (Loc.on(this) && !Loc.allowed(this)) { setLoc(0); push(); return; } Loc.update(this, () -> { push(); load(); }); }
    private void setLoc(int v) { try { JSONObject c = Cfg.get(this); c.put("loc", v); Cfg.put(this, c.toString()); } catch (JSONException e) { /* keep */ } if (v == 0) { Store.removeGps(this); SheepWidget.updateAll(this, false); } }
    private void setBg(int h) { try { JSONObject c = Cfg.get(this); c.put("locbg", h); Cfg.put(this, c.toString()); } catch (JSONException e) { /* keep */ } }
    @Override protected void onPause() { w.onPause(); super.onPause(); }
    @Override protected void onDestroy() { w.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() { w.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); }); }

    private void js(String s) { runOnUiThread(() -> { if (!isDestroyed()) w.evaluateJavascript(s, null); }); }
    private void insets() { if (ready) js("insets(" + top + "," + bottom + ")"); }
    private void push() { js("state(" + state() + ")"); }
    private void load() { new Thread(() -> { js("busy(true)"); boolean ok = Store.refresh(this); push(); js("busy(false," + ok + ")"); SheepWidget.updateAll(this, false); }).start(); }

    private String state() {
        try { JSONArray a = Store.cities(this); for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i).optJSONObject("data"); if (d != null) { d.put("night", Weather.night(d, System.currentTimeMillis()));
                String[] w = Alerts.bubble(this, d, a.getJSONObject(i).optString("name")); if (w != null) d.put("warn", new JSONArray().put(w[0]).put(w[1]).put(w[2])); else d.remove("warn"); } }
            SharedPreferences p = Store.p(this); boolean dark = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            return new JSONObject().put("cities", a).put("f", p.getBoolean("f", false)).put("hut", p.getBoolean("hut", false)).put("ver", Updater.installed(this))
                    .put("theme", p.getString("theme", "auto")).put("eco", Store.eco(this)).put("saver", getSystemService(PowerManager.class).isPowerSaveMode()).put("sysDark", dark).put("alerts", Alerts.allowed(this)).put("bgok", Loc.bgAllowed(this)).put("cfg", Cfg.get(this)).toString(); }
        catch (JSONException e) { return "{\"cities\":[]}"; }
    }

    private final class Bridge {
        @JavascriptInterface public void ready() { ready = true; runOnUiThread(MainActivity.this::insets); push(); js("show(" + JSONObject.quote(page) + ")"); load(); runOnUiThread(MainActivity.this::locate); }
        @JavascriptInterface public void refresh() { load(); }
        @JavascriptInterface public void search(String q) { new Thread(() -> { try { js("found(" + JSONObject.quote(q) + "," + Weather.search(q) + ")"); } catch (Exception e) { js("found(" + JSONObject.quote(q) + ",null)"); } }).start(); }
        @JavascriptInterface public void add(String city) { try { if (Store.add(MainActivity.this, new JSONObject(city))) { push(); load(); } } catch (JSONException e) { /* ignore invalid input */ } }
        @JavascriptInterface public void remove(int i) { JSONObject x = Store.cities(MainActivity.this).optJSONObject(i); if (x != null && x.optBoolean("gps")) { setLoc(0); push(); return; } Store.remove(MainActivity.this, i); push(); SheepWidget.updateAll(MainActivity.this, false); }
        /** "Stimmt nicht?": own name for the "my location" place, "" = name from the phone again */
        @JavascriptInterface public void locName(String n) { if (Loc.rename(MainActivity.this, n)) { push(); SheepWidget.updateAll(MainActivity.this, false); } }
        @JavascriptInterface public void first(int i) { if (Store.gps(MainActivity.this) != null && i <= 1) return; try { Store.first(MainActivity.this, i); } catch (JSONException e) { return; } push(); SheepWidget.updateAll(MainActivity.this, false); }
        @JavascriptInterface public void set(String k, boolean v) { if (!k.equals("f") && !k.equals("hut") && !k.equals("alerts")) return; Store.p(MainActivity.this).edit().putBoolean(k, v).commit();
            if (k.equals("alerts") && v) { if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) { runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7)); return; } new Thread(() -> Alerts.check(MainActivity.this)).start(); }
            push(); SheepWidget.updateAll(MainActivity.this, false); }
        /** Choices with more than two values: theme (auto, light, dark) and battery saver eco (0 off, 1 with Android battery saver, 2 always) */
        @JavascriptInterface public void pick(String k, String v) { SharedPreferences.Editor e = Store.p(MainActivity.this).edit();
            if (k.equals("theme") && v.matches("auto|light|dark")) e.putString("theme", v); else if (k.equals("eco") && v.matches("[012]")) e.putInt("eco", Integer.parseInt(v)).remove("still"); else return;
            e.commit(); if (k.equals("eco")) RefreshJob.reschedule(MainActivity.this); push(); SheepWidget.updateAll(MainActivity.this, false); }
        /** All other settings as one JSON object (checked in Cfg). New ranges for history or forecast load the weather again. */
        @JavascriptInterface public void cfg(String json) { JSONObject old = Cfg.get(MainActivity.this);
            try { Cfg.put(MainActivity.this, json); } catch (JSONException e) { return; }
            JSONObject now = Cfg.get(MainActivity.this); push(); SheepWidget.updateAll(MainActivity.this, false);
            if (old.optInt("past") != now.optInt("past") || old.optInt("fc") != now.optInt("fc")) load();
            if (old.optInt("off") != now.optInt("off")) new Thread(() -> { try { Official.refresh(MainActivity.this, true); } catch (RuntimeException e) { /* shown as no warnings */ } push(); SheepWidget.updateAll(MainActivity.this, false); }).start();
            // background location: Android 11+ opens its settings page, there choose "Allow all the time"
            if (now.optInt("locbg") > 0 && old.optInt("locbg") != now.optInt("locbg")) runOnUiThread(() -> { Store.p(MainActivity.this).edit().remove("loc_bg_at").apply();
                if (!Loc.bgAllowed(MainActivity.this)) requestPermissions(new String[]{Loc.BG}, 9); });
            if (old.optInt("loc") != now.optInt("loc")) runOnUiThread(() -> { if (now.optInt("loc") == 0) { setLoc(0); push(); load(); }
                else { if (Store.gps(MainActivity.this) != null) Store.removeGps(MainActivity.this); // new accuracy: look up again
                    boolean fine = now.optInt("loc") == 2; String[] need = fine ? new String[]{Loc.FINE, Loc.PERM} : new String[]{Loc.PERM};
                    if (fine ? checkSelfPermission(Loc.FINE) == android.content.pm.PackageManager.PERMISSION_GRANTED : Loc.allowed(MainActivity.this)) locate(); else requestPermissions(need, 8); } }); }
        /** Closes the warning bubble of a place for today (also on the widget) */
        @JavascriptInterface public void dismiss(String id, int i) { JSONObject c = Store.cities(MainActivity.this).optJSONObject(i); if (c == null || !id.matches("[a-z0-9]{1,20}")) return;
            Alerts.dismiss(MainActivity.this, id, c.optString("name")); push(); SheepWidget.updateAll(MainActivity.this, false); }
        @JavascriptInterface public void update(boolean go) { new Thread(() -> {
            Updater.Cb cb = (k, m, p) -> js("upd(" + JSONObject.quote(k) + "," + JSONObject.quote(m) + "," + p + ")");
            try {
                if (go && !getPackageManager().canRequestPackageInstalls()) { cb.on("perm", getString(R.string.u_perm), 0);
                    startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); return; }
                cb.on("load", getString(R.string.u_search), 0); JSONObject r = Updater.check(MainActivity.this);
                if (r == null) { cb.on("none", getString(R.string.u_none), 0); return; }
                if (!go) { cb.on("new", getString(R.string.u_new, r.getString("tag").replaceAll("^v", ""), Math.round(r.optLong("size") / 1e6)), 0); return; }
                Updater.install(MainActivity.this, r, cb);
            } catch (Exception e) { cb.on("err", getString(R.string.u_err, e.getMessage()), 0); }
        }).start(); }
        @JavascriptInterface public boolean pin() { AppWidgetManager m = getSystemService(AppWidgetManager.class); return m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(MainActivity.this, SheepWidget.class), null, null); }
    }
}
