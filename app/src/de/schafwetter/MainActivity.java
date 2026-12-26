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

/** Live-3D-Ansicht und Ortsverwaltung. Die WebView lädt ausschließlich Dateien aus der App. */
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
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); page(i); if (ready) js("show(" + JSONObject.quote(page) + ")"); }
    private void page(Intent i) { String p = i.getStringExtra("page"); page = p == null ? "live" : p; }
    @Override protected void onResume() { super.onResume(); w.onResume(); if (ready) load(); }
    @Override protected void onPause() { w.onPause(); super.onPause(); }
    @Override protected void onDestroy() { w.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() { w.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); }); }

    private void js(String s) { runOnUiThread(() -> { if (!isDestroyed()) w.evaluateJavascript(s, null); }); }
    private void insets() { if (ready) js("insets(" + top + "," + bottom + ")"); }
    private void push() { js("state(" + state() + ")"); }
    private void load() { new Thread(() -> { js("busy(true)"); boolean ok = Store.refresh(this); push(); js("busy(false," + ok + ")"); SheepWidget.updateAll(this, false); }).start(); }

    private String state() {
        try { JSONArray a = Store.cities(this); for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i).optJSONObject("data"); if (d != null) d.put("night", Weather.night(d, System.currentTimeMillis())); }
            return new JSONObject().put("cities", a).put("f", Store.p(this).getBoolean("f", false)).put("still", Store.p(this).getBoolean("still", false)).put("hut", Store.p(this).getBoolean("hut", false)).put("ver", Updater.installed(this)).toString(); }
        catch (JSONException e) { return "{\"cities\":[]}"; }
    }

    private final class Bridge {
        @JavascriptInterface public void ready() { ready = true; runOnUiThread(MainActivity.this::insets); push(); js("show(" + JSONObject.quote(page) + ")"); load(); }
        @JavascriptInterface public void refresh() { load(); }
        @JavascriptInterface public void search(String q) { new Thread(() -> { try { js("found(" + JSONObject.quote(q) + "," + Weather.search(q) + ")"); } catch (Exception e) { js("found(" + JSONObject.quote(q) + ",null)"); } }).start(); }
        @JavascriptInterface public void add(String city) { try { if (Store.add(MainActivity.this, new JSONObject(city))) { push(); load(); } } catch (JSONException e) { /* ungültige Eingabe ignorieren */ } }
        @JavascriptInterface public void remove(int i) { Store.remove(MainActivity.this, i); push(); SheepWidget.updateAll(MainActivity.this, false); }
        @JavascriptInterface public void first(int i) { try { Store.first(MainActivity.this, i); } catch (JSONException e) { return; } push(); SheepWidget.updateAll(MainActivity.this, false); }
        @JavascriptInterface public void set(String k, boolean v) { if (!k.equals("f") && !k.equals("still") && !k.equals("hut")) return; Store.p(MainActivity.this).edit().putBoolean(k, v).commit(); push(); SheepWidget.updateAll(MainActivity.this, false); }
        @JavascriptInterface public void update(boolean go) { new Thread(() -> {
            Updater.Cb cb = (k, m, p) -> js("upd(" + JSONObject.quote(k) + "," + JSONObject.quote(m) + "," + p + ")");
            try {
                if (go && !getPackageManager().canRequestPackageInstalls()) { cb.on("perm", "Erlaube in den Einstellungen „Apps aus dieser Quelle“ für Schaf-Wetter, komm zurück und tipp erneut auf Installieren.", 0);
                    startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); return; }
                cb.on("load", "Suche auf GitHub …", 0); JSONObject r = Updater.check(MainActivity.this);
                if (r == null) { cb.on("none", "Du hast die neueste Version.", 0); return; }
                if (!go) { cb.on("new", "Version " + r.getString("tag").replaceAll("^v", "") + " ist da (" + Math.round(r.optLong("size") / 1e6) + " MB).", 0); return; }
                Updater.install(MainActivity.this, r, cb);
            } catch (Exception e) { cb.on("err", "Update fehlgeschlagen: " + e.getMessage(), 0); }
        }).start(); }
        @JavascriptInterface public boolean pin() { AppWidgetManager m = getSystemService(AppWidgetManager.class); return m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(MainActivity.this, SheepWidget.class), null, null); }
    }
}
