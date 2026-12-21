package com.zeustata.calendarioturnos.engine;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.zeustata.calendarioturnos.BuildConfig;
import com.zeustata.calendarioturnos.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Comprueba nuevas versiones en GitHub Releases (zeustata/calendario-turnos),
 * descarga el APK en caché interna y lanza el instalador nativo de Android.
 */
public final class AppUpdateManager {

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/zeustata/calendario-turnos/releases/latest";
    private static final String PREFS_NAME = "calendario_turnos_updates";
    private static final String KEY_DISMISSED_VERSION = "dismissed_version";
    private static final String KEY_DISMISSED_AT = "dismissed_at";
    private static final long DISMISS_COOLDOWN_MS = 24L * 60L * 60L * 1000L; // 24 h

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AppUpdateManager() {}

    public static final class ReleaseInfo {
        public final String versionName;
        public final String releaseNotes;
        public final String apkDownloadUrl;

        public ReleaseInfo(String versionName, String releaseNotes, String apkDownloadUrl) {
            this.versionName = versionName;
            this.releaseNotes = releaseNotes;
            this.apkDownloadUrl = apkDownloadUrl;
        }
    }

    public interface UpdateAvailableListener {
        void onUpdateAvailable(ReleaseInfo info);
    }

    /**
     * Comprueba si hay una versión superior en GitHub Releases.
     * @param manualCheck true si el usuario pulsó manualmente sobre la versión (muestra Toast si ya está al día).
     */
    public static void checkForUpdates(Activity activity, boolean manualCheck) {
        checkForUpdates(activity, manualCheck, null);
    }

    public static void checkForUpdates(Activity activity, boolean manualCheck, UpdateAvailableListener listener) {
        if (activity == null || activity.isFinishing()) return;

        EXECUTOR.execute(() -> {
            ReleaseInfo info = fetchLatestRelease();
            MAIN.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;

                if (info == null) {
                    if (manualCheck) {
                        Toast.makeText(activity,
                                "No se pudo comprobar actualizaciones (sin conexión o sin releases).",
                                Toast.LENGTH_SHORT).show();
                    }
                    return;
                }

                if (!isNewerVersion(info.versionName, BuildConfig.VERSION_NAME)) {
                    if (manualCheck) {
                        Toast.makeText(activity,
                                "Ya tienes la última versión (v" + BuildConfig.VERSION_NAME + ").",
                                Toast.LENGTH_SHORT).show();
                    }
                    return;
                }

                if (listener != null) {
                    listener.onUpdateAvailable(info);
                }

                if (!manualCheck && isRecentlyDismissed(activity, info.versionName)) {
                    return;
                }

                showUpdateSheet(activity, info);
            });
        });
    }

    private static ReleaseInfo fetchLatestRelease() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(LATEST_RELEASE_API);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "CalendarioTurnos-Android/" + BuildConfig.VERSION_NAME);

            if (conn.getResponseCode() != 200) {
                return null;
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }

            JSONObject json = new JSONObject(sb.toString());
            String tagName = json.optString("tag_name", "").trim();
            String body = json.optString("body", "").trim();
            if (body.isEmpty()) {
                body = "Mejoras generales y correcciones en Calendario de Turnos.";
            }

            JSONArray assets = json.optJSONArray("assets");
            String apkUrl = null;
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) continue;
                    String name = asset.optString("name", "").toLowerCase();
                    if (name.endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url", "");
                        if (!apkUrl.isEmpty()) break;
                    }
                }
            }

            if (tagName.isEmpty() || apkUrl == null || apkUrl.isEmpty()) {
                return null;
            }

            String cleanVersion = tagName.startsWith("v") || tagName.startsWith("V")
                    ? tagName.substring(1)
                    : tagName;
            return new ReleaseInfo(cleanVersion, body, apkUrl);
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean isRecentlyDismissed(Context ctx, String versionName) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String dismissedVer = prefs.getString(KEY_DISMISSED_VERSION, "");
        long dismissedAt = prefs.getLong(KEY_DISMISSED_AT, 0L);
        return versionName.equals(dismissedVer)
                && (System.currentTimeMillis() - dismissedAt) < DISMISS_COOLDOWN_MS;
    }

    private static void markDismissed(Context ctx, String versionName) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DISMISSED_VERSION, versionName)
                .putLong(KEY_DISMISSED_AT, System.currentTimeMillis())
                .apply();
    }

    /**
     * Comparación semántica: devuelve true si remoteVersion > localVersion.
     */
    public static boolean isNewerVersion(String remoteVersion, String localVersion) {
        int[] r = parseVersion(remoteVersion);
        int[] l = parseVersion(localVersion);
        int len = Math.max(r.length, l.length);
        for (int i = 0; i < len; i++) {
            int rv = i < r.length ? r[i] : 0;
            int lv = i < l.length ? l[i] : 0;
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    private static int[] parseVersion(String v) {
        if (v == null || v.trim().isEmpty()) return new int[]{0};
        String clean = v.trim();
        if (clean.startsWith("v") || clean.startsWith("V")) {
            clean = clean.substring(1);
        }
        String[] parts = clean.split("[^0-9]+");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = parts[i].isEmpty() ? 0 : Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                nums[i] = 0;
            }
        }
        return nums;
    }

    private static void showUpdateSheet(Activity activity, ReleaseInfo info) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.bottom_sheet_update, null);
        dialog.setContentView(view);

        float d = activity.getResources().getDisplayMetrics().density;

        TextView tvVersion = view.findViewById(R.id.tv_update_version);
        TextView tvNotes = view.findViewById(R.id.tv_update_notes);
        LinearLayout llProgress = view.findViewById(R.id.ll_update_progress);
        ProgressBar pbDownload = view.findViewById(R.id.pb_update_download);
        TextView tvStatus = view.findViewById(R.id.tv_update_status);
        TextView btnLater = view.findViewById(R.id.btn_update_later);
        TextView btnNow = view.findViewById(R.id.btn_update_now);

        tvVersion.setText("v" + BuildConfig.VERSION_NAME + "  →  v" + info.versionName);
        tvNotes.setText(info.releaseNotes);

        GradientDrawable laterBg = new GradientDrawable();
        laterBg.setCornerRadius(12 * d);
        laterBg.setColor(Color.parseColor("#1FFFFFFF"));
        laterBg.setStroke((int) (1 * d), Color.parseColor("#33FFFFFF"));
        btnLater.setBackground(laterBg);

        GradientDrawable nowBg = new GradientDrawable();
        nowBg.setCornerRadius(12 * d);
        nowBg.setColor(Color.parseColor("#10B981"));
        btnNow.setBackground(nowBg);

        final File[] downloadedApk = {null};

        btnLater.setOnClickListener(v -> {
            markDismissed(activity, info.versionName);
            dialog.dismiss();
        });

        btnNow.setOnClickListener(v -> {
            if (downloadedApk[0] != null && downloadedApk[0].exists()) {
                launchInstaller(activity, downloadedApk[0], dialog);
                return;
            }

            btnNow.setEnabled(false);
            btnNow.setAlpha(0.6f);
            btnNow.setText("Descargando…");
            btnLater.setEnabled(false);
            btnLater.setAlpha(0.5f);
            llProgress.setVisibility(View.VISIBLE);
            pbDownload.setProgress(0);
            tvStatus.setText("Conectando con GitHub…");
            dialog.setCancelable(false);

            downloadApk(activity, info.apkDownloadUrl, new DownloadCallback() {
                @Override
                public void onProgress(int percent) {
                    if (percent >= 0) {
                        pbDownload.setIndeterminate(false);
                        pbDownload.setProgress(percent);
                        tvStatus.setText("Descargando actualización… " + percent + " %");
                    } else {
                        pbDownload.setIndeterminate(true);
                        tvStatus.setText("Descargando actualización…");
                    }
                }

                @Override
                public void onSuccess(File apkFile) {
                    downloadedApk[0] = apkFile;
                    pbDownload.setIndeterminate(false);
                    pbDownload.setProgress(100);
                    tvStatus.setText("Descarga completada. Abriendo instalador…");
                    dialog.setCancelable(true);
                    btnLater.setEnabled(true);
                    btnLater.setAlpha(1f);
                    btnNow.setEnabled(true);
                    btnNow.setAlpha(1f);
                    btnNow.setText("Instalar ahora");
                    launchInstaller(activity, apkFile, dialog);
                }

                @Override
                public void onError(String message) {
                    dialog.setCancelable(true);
                    btnLater.setEnabled(true);
                    btnLater.setAlpha(1f);
                    btnNow.setEnabled(true);
                    btnNow.setAlpha(1f);
                    btnNow.setText("Reintentar");
                    pbDownload.setIndeterminate(false);
                    tvStatus.setText("Error: " + message);
                }
            });
        });

        dialog.show();
    }

    private interface DownloadCallback {
        void onProgress(int percent);
        void onSuccess(File apkFile);
        void onError(String message);
    }

    private static boolean isTrustedGithubApkUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty()) return false;
        try {
            URL u = new URL(rawUrl);
            if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
            String host = u.getHost() != null ? u.getHost().toLowerCase() : "";
            String path = u.getPath() != null ? u.getPath() : "";
            if ("github.com".equals(host) && path.startsWith("/zeustata/calendario-turnos/")) return true;
            return "objects.githubusercontent.com".equals(host)
                    || "release-assets.githubusercontent.com".equals(host);
        } catch (Exception e) {
            return false;
        }
    }

    private static void downloadApk(Context context, String downloadUrl, DownloadCallback cb) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String currentUrl = downloadUrl;
                int redirects = 0;
                while (redirects < 5) {
                    if (!isTrustedGithubApkUrl(currentUrl)) {
                        MAIN.post(() -> cb.onError("URL de actualización bloqueada por seguridad."));
                        return;
                    }
                    URL url = new URL(currentUrl);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setInstanceFollowRedirects(false);
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", "CalendarioTurnos-Android/" + BuildConfig.VERSION_NAME);
                    int code = conn.getResponseCode();
                    if (code == HttpURLConnection.HTTP_MOVED_PERM
                            || code == HttpURLConnection.HTTP_MOVED_TEMP
                            || code == HttpURLConnection.HTTP_SEE_OTHER
                            || code == 307 || code == 308) {
                        String location = conn.getHeaderField("Location");
                        conn.disconnect();
                        if (location == null || location.isEmpty()) {
                            MAIN.post(() -> cb.onError("Redirección inválida."));
                            return;
                        }
                        currentUrl = location;
                        redirects++;
                    } else {
                        break;
                    }
                }

                if (conn == null || conn.getResponseCode() != 200) {
                    int code = conn != null ? conn.getResponseCode() : -1;
                    MAIN.post(() -> cb.onError("Respuesta del servidor (" + code + ")."));
                    return;
                }

                File updatesDir = new File(context.getCacheDir(), "updates");
                if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                    MAIN.post(() -> cb.onError("No se pudo crear caché temporal."));
                    return;
                }
                File outFile = new File(updatesDir, "calendario-turnos-update.apk");
                if (outFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    outFile.delete();
                }

                long totalBytes = conn.getContentLengthLong();
                long downloaded = 0L;
                int lastPercent = -1;

                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(outFile)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        downloaded += read;
                        if (totalBytes > 0) {
                            int pct = (int) ((downloaded * 100L) / totalBytes);
                            if (pct != lastPercent) {
                                lastPercent = pct;
                                int finalPct = pct;
                                MAIN.post(() -> cb.onProgress(finalPct));
                            }
                        } else if (lastPercent == -1) {
                            lastPercent = -2;
                            MAIN.post(() -> cb.onProgress(-1));
                        }
                    }
                    out.flush();
                }

                MAIN.post(() -> cb.onSuccess(outFile));
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Error de descarga.";
                MAIN.post(() -> cb.onError(msg));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void launchInstaller(Activity activity, File apkFile, BottomSheetDialog dialog) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity,
                    "Activa 'Permitir desde esta fuente' y vuelve a pulsar Instalar ahora.",
                    Toast.LENGTH_LONG).show();
            Intent settingsIntent = new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(settingsIntent);
            return;
        }

        Uri apkUri = FileProvider.getUriForFile(
                activity,
                activity.getPackageName() + ".fileprovider",
                apkFile);

        Intent installIntent = new Intent(Intent.ACTION_VIEW);
        installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(installIntent);
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }
}
