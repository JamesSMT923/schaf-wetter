package de.schafwetter;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;

/** On a tap, looks for a newer version in the GitHub repo and installs it. Otherwise the app never talks to GitHub. */
final class Updater {
    private Updater() {}
    static final String API = "https://api.github.com/repos/JamesSMT923/weather-sheep-3d/releases/latest";
    interface Cb { void on(String kind, String msg, int pct); }

    static String installed(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "?"; } }

    /** "1.2.10" > "1.2.9": compare the parts as numbers, ignore a leading v */
    static boolean newer(String remote, String local) {
        String[] a = remote.replaceAll("^[vV]", "").split("\\."), b = local.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? num(a[i]) : 0, y = i < b.length ? num(b[i]) : 0; if (x != y) return x > y; }
        return false;
    }
    private static int num(String s) { try { return Integer.parseInt(s.replaceAll("\\D.*", "")); } catch (NumberFormatException e) { return 0; } }

    /** Only look. Returns the release data if there is a newer APK, otherwise null. */
    static JSONObject check(Context c) throws IOException, JSONException {
        JSONObject r = new JSONObject(Weather.get(API)); String tag = r.optString("tag_name");
        if (!newer(tag, installed(c))) return null;
        JSONArray as = r.optJSONArray("assets");
        for (int i = 0; as != null && i < as.length(); i++) { JSONObject a = as.getJSONObject(i);
            if (a.optString("name").endsWith(".apk")) return new JSONObject().put("tag", tag).put("url", a.getString("browser_download_url")).put("size", a.optLong("size")).put("digest", a.optString("digest", "")); }
        return null;
    }

    /** Download, verify the checksum (when GitHub provides one) and hand over to Android, which asks the user itself. */
    /** Automatic check (settings: off, daily, weekly): at most once per interval, a notification once per new version. Downloads nothing. */
    static void auto(Context c) {
        int days = Cfg.get(c).optInt("upd", 0); if (days <= 0) return;
        android.content.SharedPreferences p = Store.p(c); long now = System.currentTimeMillis();
        if (now - p.getLong("u_last", 0) < days * 86_400_000L - 1_800_000L) return;
        try {
            JSONObject r = check(c); p.edit().putLong("u_last", now).apply();
            if (r == null || r.getString("tag").equals(p.getString("u_told", ""))) return;
            p.edit().putString("u_told", r.getString("tag")).apply();
            if (android.os.Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            android.app.NotificationManager nm = c.getSystemService(android.app.NotificationManager.class);
            nm.createNotificationChannel(new android.app.NotificationChannel("upd", c.getString(R.string.u_channel), android.app.NotificationManager.IMPORTANCE_LOW));
            android.content.Intent open = new android.content.Intent(c, MainActivity.class).setAction("open.update").putExtra("page", "update").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            nm.notify(4712, new android.app.Notification.Builder(c, "upd").setSmallIcon(R.drawable.ic_stat).setContentTitle(c.getString(R.string.u_note, r.getString("tag").replaceAll("^v", ""))).setContentText(c.getString(R.string.u_note_t)).setAutoCancel(true)
                    .setContentIntent(android.app.PendingIntent.getActivity(c, 4712, open, android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE)).build());
        } catch (Exception e) { android.util.Log.w("WeatherSheep", "update check failed", e); }
    }

    static void install(Context c, JSONObject rel, Cb cb) throws Exception {
        if (!rel.getString("url").startsWith("https://github.com/JamesSMT923/weather-sheep-3d/releases/download/")) throw new IOException("unexpected download address");
        File f = new File(c.getCacheDir(), "update.apk"); long size = rel.optLong("size"), got = 0; MessageDigest md = MessageDigest.getInstance("SHA-256");
        HttpURLConnection h = (HttpURLConnection) new URL(rel.getString("url")).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(30000); h.setRequestProperty("User-Agent", "WeatherSheep"); h.setInstanceFollowRedirects(true);
        try (InputStream in = h.getInputStream(); OutputStream out = new FileOutputStream(f)) {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            byte[] b = new byte[65536]; int n, last = -1;
            while ((n = in.read(b)) > 0) { out.write(b, 0, n); md.update(b, 0, n); got += n; int p = size > 0 ? (int) (got * 100 / size) : 0; if (p != last) { last = p; cb.on("load", c.getString(R.string.u_load, rel.getString("tag")), p); } }
        } finally { h.disconnect(); }
        String want = rel.optString("digest"), have = hex(md.digest());
        if (want.startsWith("sha256:") && !want.substring(7).equalsIgnoreCase(have)) { f.delete(); throw new IOException(c.getString(R.string.u_sum)); }
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); sp.setAppPackageName(c.getPackageName()); sp.setSize(f.length());
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("schaf-wetter.apk", 0, f.length())) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n); s.fsync(out); }
            Intent i = new Intent(c, InstallReceiver.class);
            s.commit(PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE).getIntentSender());
        }
        f.delete(); cb.on("ready", c.getString(R.string.u_ready), 100);
    }
    private static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }
}
