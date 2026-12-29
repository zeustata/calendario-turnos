package com.zeustata.calendarioturnos.engine;

import android.content.SharedPreferences;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Gestor de copia de seguridad 100 % local y extensible (.json) para CalendarioDeTurno Gijón.
 *
 * Diseño preparado para el futuro (schemaVersion = 1):
 * - Respalda selected_group y TODAS las claves de datos del calendario con prefijo "day_"
 *   (actualmente day_absences_map_* y day_shift_overrides_*, y automáticamente futuros
 *   day_refuerzos_*, day_prolongaciones_*, day_juicios_*).
 * - Excluye claves temporales de UI/sesión (last_changelog_prompt_version, widget_month_*).
 */
public final class LocalBackupManager {

    public static final String APP_ID = "CalendarioDeTurno_Gijon";
    public static final int SCHEMA_VERSION = 1;
    public static final int MAX_BACKUP_BYTES = 2 * 1024 * 1024; // 2 MB

    public static final String KEY_GROUP = "selected_group";
    public static final String PREFIX_DAY_DATA = "day_";
    public static final String PREFIX_ABSENCES = "day_absences_map_";
    public static final String PREFIX_OVERRIDES = "day_shift_overrides_";

    private static final Pattern SAFE_KEY_PATTERN = Pattern.compile("^day_[A-Za-z0-9_]{1,80}$");
    private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private LocalBackupManager() {}

    public static final class ParsedBackup {
        public final int schemaVersion;
        public final String appVersion;
        public final long exportedAt;
        public final String selectedGroupId;
        public final Map<String, Object> dayEntries;
        public final int absencesCount;
        public final int overridesCount;
        public final int extraRecordsCount;
        public final int groupsWithData;

        public ParsedBackup(
                int schemaVersion,
                String appVersion,
                long exportedAt,
                String selectedGroupId,
                Map<String, Object> dayEntries,
                int absencesCount,
                int overridesCount,
                int extraRecordsCount,
                int groupsWithData
        ) {
            this.schemaVersion = schemaVersion;
            this.appVersion = appVersion;
            this.exportedAt = exportedAt;
            this.selectedGroupId = selectedGroupId;
            this.dayEntries = dayEntries;
            this.absencesCount = absencesCount;
            this.overridesCount = overridesCount;
            this.extraRecordsCount = extraRecordsCount;
            this.groupsWithData = groupsWithData;
        }

        public int getTotalRecords() {
            return absencesCount + overridesCount + extraRecordsCount;
        }
    }

    public static String exportFromPreferences(SharedPreferences prefs, String appVersion) throws JSONException {
        return exportFromMap(prefs.getAll(), appVersion, System.currentTimeMillis());
    }

    public static String exportFromMap(Map<String, ?> allPrefs, String appVersion, long exportedAtMs) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", APP_ID);
        root.put("schemaVersion", SCHEMA_VERSION);
        root.put("appVersion", appVersion != null ? appVersion : "");
        root.put("exportedAt", exportedAtMs);

        Object rawGroup = allPrefs.get(KEY_GROUP);
        String groupId = (rawGroup instanceof String) ? (String) rawGroup : ShiftGroup.AN_3TURNOS.id;
        root.put("selectedGroup", groupId);

        JSONObject entries = new JSONObject();
        List<String> keys = new ArrayList<>(allPrefs.keySet());
        Collections.sort(keys);
        for (String key : keys) {
            if (key == null || !SAFE_KEY_PATTERN.matcher(key).matches()) {
                continue;
            }
            Object val = allPrefs.get(key);
            if (val == null) continue;

            JSONObject item = new JSONObject();
            if (val instanceof Set<?>) {
                List<String> sortedVals = new ArrayList<>();
                for (Object elem : (Set<?>) val) {
                    if (elem instanceof String) {
                        sortedVals.add((String) elem);
                    }
                }
                if (sortedVals.isEmpty()) continue;
                Collections.sort(sortedVals);
                item.put("type", "string_set");
                JSONArray arr = new JSONArray();
                for (String s : sortedVals) arr.put(s);
                item.put("values", arr);
            } else if (val instanceof String) {
                item.put("type", "string");
                item.put("value", val);
            } else if (val instanceof Boolean) {
                item.put("type", "boolean");
                item.put("value", val);
            } else if (val instanceof Integer) {
                item.put("type", "int");
                item.put("value", val);
            } else if (val instanceof Long) {
                item.put("type", "long");
                item.put("value", val);
            } else {
                continue;
            }
            entries.put(key, item);
        }
        root.put("entries", entries);
        return root.toString(2);
    }

    public static ParsedBackup parseAndValidate(String jsonRaw) throws IllegalArgumentException {
        if (jsonRaw == null || jsonRaw.trim().isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío.");
        }
        if (jsonRaw.length() > MAX_BACKUP_BYTES) {
            throw new IllegalArgumentException("El archivo supera el tamaño máximo permitido (2 MB).");
        }
        try {
            JSONObject root = new JSONObject(jsonRaw);
            String app = root.optString("app", "");
            if (!APP_ID.equals(app)) {
                throw new IllegalArgumentException("Este archivo no corresponde a una copia de CalendarioDeTurno Gijón.");
            }
            int schema = root.optInt("schemaVersion", 0);
            if (schema < 1 || schema > SCHEMA_VERSION) {
                throw new IllegalArgumentException("Versión de copia no compatible (esquema " + schema + ").");
            }
            String appVersion = root.optString("appVersion", "");
            long exportedAt = root.optLong("exportedAt", 0L);
            String selectedGroupId = root.optString("selectedGroup", ShiftGroup.AN_3TURNOS.id);
            ShiftGroup validGroup = ShiftGroup.fromId(selectedGroupId);
            selectedGroupId = validGroup.id;

            JSONObject entriesObj = root.optJSONObject("entries");
            Map<String, Object> parsedEntries = new HashMap<>();
            int absencesCount = 0;
            int overridesCount = 0;
            int extraRecordsCount = 0;
            Set<String> groupsSeen = new HashSet<>();

            if (entriesObj != null) {
                Iterator<String> it = entriesObj.keys();
                while (it.hasNext()) {
                    String key = it.next();
                    if (!SAFE_KEY_PATTERN.matcher(key).matches()) {
                        continue;
                    }
                    JSONObject item = entriesObj.optJSONObject(key);
                    if (item == null) continue;
                    String type = item.optString("type", "");

                    if ("string_set".equals(type)) {
                        JSONArray arr = item.optJSONArray("values");
                        if (arr == null) continue;
                        Set<String> set = new HashSet<>();
                        for (int i = 0; i < arr.length(); i++) {
                            String entry = arr.optString(i, "");
                            if (entry.isEmpty()) continue;
                            if (key.startsWith(PREFIX_ABSENCES)) {
                                if (!isValidAbsenceEntry(entry)) continue;
                                set.add(entry);
                            } else if (key.startsWith(PREFIX_OVERRIDES)) {
                                if (!isValidOverrideEntry(entry)) continue;
                                set.add(entry);
                            } else {
                                // Claves futuras extensibles (day_refuerzos_*, day_prolongaciones_*, day_juicios_*)
                                set.add(entry);
                            }
                        }
                        if (!set.isEmpty()) {
                            parsedEntries.put(key, set);
                            if (key.startsWith(PREFIX_ABSENCES)) {
                                absencesCount += set.size();
                                groupsSeen.add(key.substring(PREFIX_ABSENCES.length()));
                            } else if (key.startsWith(PREFIX_OVERRIDES)) {
                                overridesCount += set.size();
                                groupsSeen.add(key.substring(PREFIX_OVERRIDES.length()));
                            } else {
                                extraRecordsCount += set.size();
                            }
                        }
                    } else if ("string".equals(type) && item.has("value")) {
                        parsedEntries.put(key, item.optString("value", ""));
                        extraRecordsCount++;
                    } else if ("boolean".equals(type) && item.has("value")) {
                        parsedEntries.put(key, item.optBoolean("value", false));
                        extraRecordsCount++;
                    } else if ("int".equals(type) && item.has("value")) {
                        parsedEntries.put(key, item.optInt("value", 0));
                        extraRecordsCount++;
                    } else if ("long".equals(type) && item.has("value")) {
                        parsedEntries.put(key, item.optLong("value", 0L));
                        extraRecordsCount++;
                    }
                }
            }

            return new ParsedBackup(
                    schema,
                    appVersion,
                    exportedAt,
                    selectedGroupId,
                    parsedEntries,
                    absencesCount,
                    overridesCount,
                    extraRecordsCount,
                    groupsSeen.size()
            );
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("El archivo JSON está dañado o no es válido.");
        }
    }

    @SuppressWarnings("unchecked")
    public static void applyToPreferences(SharedPreferences prefs, ParsedBackup backup) {
        SharedPreferences.Editor ed = prefs.edit();
        // Limpiar datos previos bajo prefijo day_ para evitar mezclas residuales
        for (String existingKey : new ArrayList<>(prefs.getAll().keySet())) {
            if (existingKey != null && existingKey.startsWith(PREFIX_DAY_DATA)) {
                ed.remove(existingKey);
            }
        }
        ed.putString(KEY_GROUP, backup.selectedGroupId);
        for (Map.Entry<String, Object> e : backup.dayEntries.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (v instanceof Set<?>) {
                ed.putStringSet(k, new HashSet<>((Set<String>) v));
            } else if (v instanceof String) {
                ed.putString(k, (String) v);
            } else if (v instanceof Boolean) {
                ed.putBoolean(k, (Boolean) v);
            } else if (v instanceof Integer) {
                ed.putInt(k, (Integer) v);
            } else if (v instanceof Long) {
                ed.putLong(k, (Long) v);
            }
        }
        ed.commit();
    }

    private static boolean isValidAbsenceEntry(String entry) {
        int sep = entry.indexOf('|');
        if (sep <= 0 || sep >= entry.length() - 1) return false;
        String datePart = entry.substring(0, sep);
        String code = entry.substring(sep + 1);
        if (!ISO_DATE_PATTERN.matcher(datePart).matches()) return false;
        try {
            LocalDate.parse(datePart);
        } catch (Exception e) {
            return false;
        }
        return "V".equals(code) || "AP".equals(code) || "BL".equals(code) || "B".equals(code) || "L".equals(code);
    }

    private static boolean isValidOverrideEntry(String entry) {
        int sep = entry.indexOf('|');
        if (sep <= 0 || sep >= entry.length() - 1) return false;
        String datePart = entry.substring(0, sep);
        String shiftPart = entry.substring(sep + 1);
        if (!ISO_DATE_PATTERN.matcher(datePart).matches()) return false;
        try {
            LocalDate.parse(datePart);
            ShiftCalendarEngine.ShiftType.valueOf(shiftPart);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
