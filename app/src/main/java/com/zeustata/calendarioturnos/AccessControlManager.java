package com.zeustata.calendarioturnos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Control de acceso remoto para el ojo de euros y puntos usando Firestore REST API.
 * Sin dependencias externas ni SDKs pesados.
 */
public final class AccessControlManager {

    public enum Status {
        NONE,
        PENDIENTE,
        ACTIVO,
        BLOQUEADO
    }

    public static final class Result {
        public final Status status;
        public final String alias;
        public final String grupo;
        public final boolean fromCache;
        public final String errorMessage;

        Result(Status status, String alias, String grupo, boolean fromCache, String errorMessage) {
            this.status = status;
            this.alias = alias != null ? alias : "";
            this.grupo = grupo != null ? grupo : "";
            this.fromCache = fromCache;
            this.errorMessage = errorMessage;
        }
    }

    public interface Callback {
        void onResult(Result result);
    }

    private static final String PROJECT_ID = "calendario-turnos-gijon";
    private static final String API_KEY = BuildConfig.FIREBASE_API_KEY;
    private static final String DOC_BASE_URL =
            "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID
                    + "/databases/(default)/documents/solicitudes/";
    private static final String COMMIT_URL =
            "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID
                    + "/databases/(default)/documents:commit?key=" + API_KEY;
    private static final String DOC_PATH_PREFIX =
            "projects/" + PROJECT_ID + "/databases/(default)/documents/solicitudes/";

    private static final String PREFS_NAME = "access_control_prefs";
    private static final String KEY_FALLBACK_ID = "fallback_device_uuid";
    private static final String KEY_CACHED_STATUS = "cached_status";
    private static final String KEY_CACHED_ALIAS = "cached_alias";
    private static final String KEY_CACHED_GRUPO = "cached_grupo";
    private static final String KEY_LAST_VERIFIED_MS = "last_verified_ms";

    private static final long OFFLINE_GRACE_MS = 30L * 24L * 60L * 60L * 1000L; // 30 días
    private static final int TIMEOUT_MS = 8000;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AccessControlManager() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getDeviceId(Context ctx) {
        String raw = "";
        try {
            raw = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Exception ignored) {
        }
        if (raw == null || raw.trim().isEmpty()) {
            SharedPreferences p = prefs(ctx);
            raw = p.getString(KEY_FALLBACK_ID, "");
            if (raw == null || raw.isEmpty()) {
                raw = UUID.randomUUID().toString();
                p.edit().putString(KEY_FALLBACK_ID, raw).apply();
            }
        }
        String hashed = sha256Hex("ct_gijon_v1:" + raw.trim());
        return hashed.length() > 32 ? hashed.substring(0, 32) : hashed;
    }

    public static Status getCachedStatus(Context ctx) {
        return parseStatus(prefs(ctx).getString(KEY_CACHED_STATUS, "none"));
    }

    public static boolean hasValidOfflineApproval(Context ctx) {
        SharedPreferences p = prefs(ctx);
        Status st = parseStatus(p.getString(KEY_CACHED_STATUS, "none"));
        long lastMs = p.getLong(KEY_LAST_VERIFIED_MS, 0L);
        return st == Status.ACTIVO && lastMs > 0L && (System.currentTimeMillis() - lastMs) <= OFFLINE_GRACE_MS;
    }

    public static void checkStatus(Context ctx, Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        final String deviceId = getDeviceId(appCtx);

        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(DOC_BASE_URL + deviceId + "?key=" + API_KEY);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                if (code == 200) {
                    String body = readAll(conn.getInputStream());
                    JSONObject obj = new JSONObject(body);
                    JSONObject fields = obj.optJSONObject("fields");
                    String estadoStr = getStringField(fields, "estado", "none");
                    String alias = getStringField(fields, "alias", "");
                    String grupo = getStringField(fields, "grupo", "");
                    Status st = parseStatus(estadoStr);

                    saveCache(appCtx, st, alias, grupo, System.currentTimeMillis());
                    postResult(cb, new Result(st, alias, grupo, false, null));
                } else if (code == 404) {
                    saveCache(appCtx, Status.NONE, "", "", 0L);
                    postResult(cb, new Result(Status.NONE, "", "", false, null));
                } else {
                    String err = readAll(conn.getErrorStream());
                    handleOfflineOrError(appCtx, cb, "HTTP " + code + (err.isEmpty() ? "" : ": " + err));
                }
            } catch (Exception e) {
                handleOfflineOrError(appCtx, cb, e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void submitRequest(Context ctx, String aliasRaw, String grupoRaw, Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        final String deviceId = getDeviceId(appCtx);
        final String alias = sanitize(aliasRaw, 40);
        final String grupo = sanitize(grupoRaw, 12);

        if (alias.length() < 2) {
            postResult(cb, new Result(Status.NONE, alias, grupo, false, "Escribe un alias de al menos 2 letras."));
            return;
        }
        if (grupo.isEmpty()) {
            postResult(cb, new Result(Status.NONE, alias, grupo, false, "Indica tu grupo."));
            return;
        }

        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                JSONObject fields = new JSONObject();
                fields.put("alias", new JSONObject().put("stringValue", alias));
                fields.put("grupo", new JSONObject().put("stringValue", grupo));
                fields.put("estado", new JSONObject().put("stringValue", "pendiente"));

                JSONObject docObj = new JSONObject();
                docObj.put("name", DOC_PATH_PREFIX + deviceId);
                docObj.put("fields", fields);

                JSONObject transform = new JSONObject();
                transform.put("fieldPath", "createdAt");
                transform.put("setToServerValue", "REQUEST_TIME");

                JSONObject write = new JSONObject();
                write.put("update", docObj);
                write.put("currentDocument", new JSONObject().put("exists", false));
                write.put("updateTransforms", new JSONArray().put(transform));

                JSONObject payload = new JSONObject();
                payload.put("writes", new JSONArray().put(write));

                URL url = new URL(COMMIT_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                conn.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }

                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    saveCache(appCtx, Status.PENDIENTE, alias, grupo, System.currentTimeMillis());
                    postResult(cb, new Result(Status.PENDIENTE, alias, grupo, false, null));
                } else if (code == 400 || code == 409) {
                    // Posible solicitud ya existente: refrescar estado real
                    checkStatus(appCtx, cb);
                } else {
                    postResult(cb, new Result(Status.NONE, alias, grupo, false,
                            "No se pudo enviar la solicitud (HTTP " + code + ")."));
                }
            } catch (Exception e) {
                postResult(cb, new Result(Status.NONE, alias, grupo, false,
                        "Sin conexión. Inténtalo de nuevo con internet."));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void handleOfflineOrError(Context ctx, Callback cb, String err) {
        SharedPreferences p = prefs(ctx);
        Status cached = parseStatus(p.getString(KEY_CACHED_STATUS, "none"));
        String alias = p.getString(KEY_CACHED_ALIAS, "");
        String grupo = p.getString(KEY_CACHED_GRUPO, "");
        long lastMs = p.getLong(KEY_LAST_VERIFIED_MS, 0L);

        if (cached == Status.ACTIVO && lastMs > 0L && (System.currentTimeMillis() - lastMs) <= OFFLINE_GRACE_MS) {
            postResult(cb, new Result(Status.ACTIVO, alias, grupo, true, null));
        } else if (cached == Status.PENDIENTE) {
            postResult(cb, new Result(Status.PENDIENTE, alias, grupo, true, null));
        } else if (cached == Status.BLOQUEADO) {
            postResult(cb, new Result(Status.BLOQUEADO, alias, grupo, true, null));
        } else {
            postResult(cb, new Result(Status.NONE, alias, grupo, true,
                    "Se necesita conexión a internet para comprobar el permiso."));
        }
    }

    private static void saveCache(Context ctx, Status st, String alias, String grupo, long verifiedMs) {
        prefs(ctx).edit()
                .putString(KEY_CACHED_STATUS, statusToKey(st))
                .putString(KEY_CACHED_ALIAS, alias != null ? alias : "")
                .putString(KEY_CACHED_GRUPO, grupo != null ? grupo : "")
                .putLong(KEY_LAST_VERIFIED_MS, verifiedMs)
                .apply();
    }

    private static Status parseStatus(String s) {
        if (s == null) return Status.NONE;
        switch (s.trim().toLowerCase(Locale.ROOT)) {
            case "pendiente": return Status.PENDIENTE;
            case "activo": return Status.ACTIVO;
            case "bloqueado": return Status.BLOQUEADO;
            default: return Status.NONE;
        }
    }

    private static String statusToKey(Status st) {
        switch (st) {
            case PENDIENTE: return "pendiente";
            case ACTIVO: return "activo";
            case BLOQUEADO: return "bloqueado";
            default: return "none";
        }
    }

    private static String getStringField(JSONObject fields, String key, String defVal) {
        if (fields == null) return defVal;
        JSONObject f = fields.optJSONObject(key);
        if (f == null) return defVal;
        return f.optString("stringValue", defVal);
    }

    private static String sanitize(String s, int maxLen) {
        if (s == null) return "";
        String t = s.trim().replaceAll("\\s+", " ");
        return t.length() > maxLen ? t.substring(0, maxLen) : t;
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format(Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

    private static void postResult(Callback cb, Result res) {
        if (cb == null) return;
        MAIN.post(() -> cb.onResult(res));
    }
}
