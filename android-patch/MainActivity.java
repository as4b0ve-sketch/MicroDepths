package com.microdepths.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import com.getcapacitor.BridgeActivity;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

/** The game, plus a check for a newer APK in this project's latest GitHub release. */
public class MainActivity extends BridgeActivity {
    private static final String REPO = "__REPO__";
    private File pending; // downloaded, waiting for install permission

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        new Thread(this::checkForUpdate).start();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (pending != null && canInstall()) install(pending);
    }

    private void checkForUpdate() {
        try {
            JSONObject release = new JSONObject(new String(read("https://api.github.com/repos/" + REPO + "/releases/latest", null)));
            String latest = release.getString("tag_name").replaceFirst("^v", "");
            String current = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (!isNewer(latest, current)) return;
            JSONArray assets = release.getJSONArray("assets");
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                if (!asset.getString("name").endsWith(".apk")) continue;
                toast("Downloading MicroDepths " + latest + "…");
                File apk = new File(getCacheDir(), "update.apk");
                try (OutputStream out = new FileOutputStream(apk)) {
                    read(asset.getString("browser_download_url"), out);
                }
                runOnUiThread(() -> offer(apk, latest));
                return;
            }
        } catch (Exception ignored) {
            // Offline or no release yet: just play.
        }
    }

    private byte[] read(String address, OutputStream sink) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "MicroDepths");
        if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
        ByteArrayOutputStream memory = new ByteArrayOutputStream();
        OutputStream out = sink != null ? sink : memory;
        try (InputStream in = c.getInputStream()) {
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        }
        return memory.toByteArray();
    }

    private static boolean isNewer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0, q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private void offer(File apk, String version) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
            .setTitle("Update ready")
            .setMessage("Install MicroDepths " + version + " now?")
            .setPositiveButton("Install", (d, w) -> install(apk))
            .setNegativeButton("Later", null)
            .show();
    }

    private boolean canInstall() {
        return Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls();
    }

    private void install(File apk) {
        if (!canInstall()) {
            pending = apk;
            toast("Allow MicroDepths to install updates, then go back.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        pending = null;
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", apk);
        startActivity(new Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void toast(String text) {
        runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_LONG).show());
    }
}
