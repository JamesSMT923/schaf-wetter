package de.schafwetter;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;

/** Sucht auf Knopfdruck im GitHub-Repo nach einer neueren Version und installiert sie. Sonst spricht die App nie mit GitHub. */
final class Updater {
    private Updater() {}
    static final String API = "https://api.github.com/repos/JamesSMT923/schaf-wetter/releases/latest";
    interface Cb { void on(String kind, String msg, int pct); }

    static String installed(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "?"; } }

    /** "1.2.10" > "1.2.9": Teile als Zahlen vergleichen, ein führendes v ignorieren */
    static boolean newer(String remote, String local) {
        String[] a = remote.replaceAll("^[vV]", "").split("\\."), b = local.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? num(a[i]) : 0, y = i < b.length ? num(b[i]) : 0; if (x != y) return x > y; }
        return false;
    }
    private static int num(String s) { try { return Integer.parseInt(s.replaceAll("\\D.*", "")); } catch (NumberFormatException e) { return 0; } }

    /** Nur nachsehen. Liefert die Release-Daten, wenn es eine neuere APK gibt, sonst null. */
    static JSONObject check(Context c) throws IOException, JSONException {
        JSONObject r = new JSONObject(Weather.get(API)); String tag = r.optString("tag_name");
        if (!newer(tag, installed(c))) return null;
        JSONArray as = r.optJSONArray("assets");
        for (int i = 0; as != null && i < as.length(); i++) { JSONObject a = as.getJSONObject(i);
            if (a.optString("name").endsWith(".apk")) return new JSONObject().put("tag", tag).put("url", a.getString("browser_download_url")).put("size", a.optLong("size")).put("digest", a.optString("digest", "")); }
        return null;
    }

    /** Laden, Prüfsumme prüfen (wenn GitHub eine liefert) und Android zur Installation übergeben. Android fragt dann selbst nach. */
    static void install(Context c, JSONObject rel, Cb cb) throws Exception {
        if (!rel.getString("url").startsWith("https://github.com/JamesSMT923/schaf-wetter/releases/download/")) throw new IOException("Unerwartete Download-Adresse");
        File f = new File(c.getCacheDir(), "update.apk"); long size = rel.optLong("size"), got = 0; MessageDigest md = MessageDigest.getInstance("SHA-256");
        HttpURLConnection h = (HttpURLConnection) new URL(rel.getString("url")).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(30000); h.setRequestProperty("User-Agent", "Schaf-Wetter"); h.setInstanceFollowRedirects(true);
        try (InputStream in = h.getInputStream(); OutputStream out = new FileOutputStream(f)) {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            byte[] b = new byte[65536]; int n, last = -1;
            while ((n = in.read(b)) > 0) { out.write(b, 0, n); md.update(b, 0, n); got += n; int p = size > 0 ? (int) (got * 100 / size) : 0; if (p != last) { last = p; cb.on("load", "Lade " + rel.getString("tag") + " …", p); } }
        } finally { h.disconnect(); }
        String want = rel.optString("digest"), have = hex(md.digest());
        if (want.startsWith("sha256:") && !want.substring(7).equalsIgnoreCase(have)) { f.delete(); throw new IOException("Prüfsumme stimmt nicht, Datei verworfen"); }
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); sp.setAppPackageName(c.getPackageName()); sp.setSize(f.length());
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("schaf-wetter.apk", 0, f.length())) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n); s.fsync(out); }
            Intent i = new Intent(c, InstallReceiver.class);
            s.commit(PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE).getIntentSender());
        }
        f.delete(); cb.on("ready", "Bitte die Installation bestätigen.", 100);
    }
    private static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }
}
