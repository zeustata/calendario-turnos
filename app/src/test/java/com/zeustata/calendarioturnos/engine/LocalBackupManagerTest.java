package com.zeustata.calendarioturnos.engine;

import com.zeustata.calendarioturnos.engine.LocalBackupManager.ParsedBackup;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class LocalBackupManagerTest {

    @Test
    public void roundTripExportsDayDataAndFutureKeysWhileExcludingUiKeys() throws Exception {
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("selected_group", "CN_3TURNOS");
        prefs.put("last_changelog_prompt_version", "0.7.3");
        prefs.put("widget_month_42", "2027-01");
        prefs.put("day_absences_map_CN_3TURNOS", new HashSet<>(Arrays.asList("2027-07-05|V", "2027-08-10|AP")));
        prefs.put("day_shift_overrides_CN_3TURNOS", new HashSet<>(Arrays.asList("2027-02-14|M")));
        // Claves futuras extensibles (refuerzos, prolongaciones, juicios)
        prefs.put("day_refuerzos_CN_3TURNOS", new HashSet<>(Arrays.asList("2027-08-15|FESTIVO|8")));
        prefs.put("day_juicios_CN_3TURNOS", new HashSet<>(Arrays.asList("2027-03-11|09:30|Juzgado 2")));

        String json = LocalBackupManager.exportFromMap(prefs, "0.7.3", 1798320000000L);
        assertFalse(json.contains("last_changelog_prompt_version"));
        assertFalse(json.contains("widget_month_42"));
        assertTrue(json.contains("day_refuerzos_CN_3TURNOS"));
        assertTrue(json.contains("day_juicios_CN_3TURNOS"));

        ParsedBackup parsed = LocalBackupManager.parseAndValidate(json);
        assertEquals(1, parsed.schemaVersion);
        assertEquals("CN_3TURNOS", parsed.selectedGroupId);
        assertEquals(2, parsed.absencesCount);
        assertEquals(1, parsed.overridesCount);
        assertEquals(2, parsed.extraRecordsCount);
        assertEquals(5, parsed.getTotalRecords());
        assertEquals(1, parsed.groupsWithData);

        @SuppressWarnings("unchecked")
        Set<String> restoredRef = (Set<String>) parsed.dayEntries.get("day_refuerzos_CN_3TURNOS");
        assertTrue(restoredRef.contains("2027-08-15|FESTIVO|8"));
    }

    @Test
    public void rejectsForeignOrCorruptJsonAndFiltersInvalidEntries() throws Exception {
        try {
            LocalBackupManager.parseAndValidate("{\"app\":\"OtraApp\",\"schemaVersion\":1}");
            fail("Debió rechazar backup de otra app");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("CalendarioDeTurno"));
        }

        String withGarbage = "{\n"
                + "  \"app\": \"CalendarioDeTurno_Gijon\",\n"
                + "  \"schemaVersion\": 1,\n"
                + "  \"selectedGroup\": \"AN_2TURNOS\",\n"
                + "  \"entries\": {\n"
                + "    \"day_absences_map_AN_2TURNOS\": {\"type\": \"string_set\", \"values\": [\"2027-05-01|V\", \"fecha-mala|V\", \"2027-05-02|INVALID\"]},\n"
                + "    \"widget_month_1\": {\"type\": \"string\", \"value\": \"2026-01\"}\n"
                + "  }\n"
                + "}";
        ParsedBackup parsed = LocalBackupManager.parseAndValidate(withGarbage);
        assertEquals(1, parsed.absencesCount);
        assertFalse(parsed.dayEntries.containsKey("widget_month_1"));
    }
}
