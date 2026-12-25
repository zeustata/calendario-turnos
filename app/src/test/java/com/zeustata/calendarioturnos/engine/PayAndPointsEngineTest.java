package com.zeustata.calendarioturnos.engine;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Verificación exhaustiva del motor de puntos 2027 (Punto 3.1) para los 10 grupos (2T y 3T).
 */
public class PayAndPointsEngineTest {

    private static void putPts(Map<LocalDate, Double> map, int month, double pts, int... days) {
        for (int day : days) {
            map.put(LocalDate.of(2027, month, day), pts);
        }
    }

    @Test
    public void matchesOfficialQuadrants_AN2T_CN3T_AP3T_1095Days() {
        Map<LocalDate, Double> an2t = new HashMap<>();
        putPts(an2t, 1, 1.0, 4, 7, 16, 17, 30, 31);
        putPts(an2t, 1, 1.5, 2, 3, 5, 6);
        putPts(an2t, 2, 1.0, 20, 21);
        putPts(an2t, 2, 1.5, 7, 8, 9);
        putPts(an2t, 3, 1.0, 6, 7);
        putPts(an2t, 3, 1.5, 20, 27, 28);
        putPts(an2t, 4, 1.0, 10, 11, 24, 25);
        putPts(an2t, 5, 1.0, 2, 15, 16, 29, 30);
        putPts(an2t, 6, 1.0, 12, 19, 20);
        putPts(an2t, 7, 1.0, 1, 2, 5, 6, 13, 14, 15, 16, 26, 27, 28, 29, 30);
        putPts(an2t, 7, 2.0, 3, 4, 17, 18, 25);
        putPts(an2t, 8, 1.0, 6, 18, 19, 20, 23, 30, 31);
        putPts(an2t, 8, 2.0, 7, 8, 9, 10, 11, 21, 22);
        putPts(an2t, 9, 1.0, 1, 2, 3, 11, 12, 25, 26);
        putPts(an2t, 9, 1.5, 4);
        putPts(an2t, 10, 1.0, 17);
        putPts(an2t, 10, 1.5, 9, 10, 30, 31);
        putPts(an2t, 11, 1.0, 13, 14, 27);
        putPts(an2t, 11, 1.5, 1);
        putPts(an2t, 12, 1.0, 18, 19, 28, 29, 30);
        putPts(an2t, 12, 1.5, 4, 5, 6, 7, 8, 31);

        Map<LocalDate, Double> cn3t = new HashMap<>();
        putPts(cn3t, 1, 1.0, 3, 4, 6, 7, 16, 17, 30, 31);
        putPts(cn3t, 1, 1.5, 2, 5);
        putPts(cn3t, 2, 1.0, 12, 20, 21);
        putPts(cn3t, 2, 1.5, 7, 8);
        putPts(cn3t, 3, 1.0, 6, 7);
        putPts(cn3t, 3, 1.5, 19, 20, 27, 28);
        putPts(cn3t, 4, 1.0, 10, 11, 23, 24);
        putPts(cn3t, 5, 1.0, 2, 15, 16, 28, 29);
        putPts(cn3t, 6, 1.0, 12, 19, 20);
        putPts(cn3t, 7, 1.0, 1, 4, 5, 6, 13, 14, 15, 16, 26, 27, 28, 29, 30);
        putPts(cn3t, 7, 2.0, 2, 3, 17, 18, 25);
        putPts(cn3t, 8, 1.0, 18, 19, 20, 23, 30, 31);
        putPts(cn3t, 8, 2.0, 6, 7, 8, 9, 10, 11, 21, 22);
        putPts(cn3t, 9, 1.0, 1, 2, 3, 11, 25, 26);
        putPts(cn3t, 9, 1.5, 4);
        putPts(cn3t, 10, 1.0, 22);
        putPts(cn3t, 10, 1.5, 9, 10, 30, 31);
        putPts(cn3t, 11, 1.0, 13, 14, 26, 27);
        putPts(cn3t, 11, 1.5, 1);
        putPts(cn3t, 12, 1.0, 18, 19, 28, 29, 30);
        putPts(cn3t, 12, 1.5, 4, 5, 6, 7, 8);
        putPts(cn3t, 12, 2.0, 31);

        Map<LocalDate, Double> ap3t = new HashMap<>();
        putPts(ap3t, 1, 1.0, 8, 22, 23);
        putPts(ap3t, 1, 1.5, 1, 9, 10);
        putPts(ap3t, 2, 1.0, 13, 14, 26, 27);
        putPts(ap3t, 2, 1.5, 6);
        putPts(ap3t, 3, 1.0, 13, 14, 22, 23, 24);
        putPts(ap3t, 3, 1.5, 21, 25, 26);
        putPts(ap3t, 4, 1.0, 2, 3, 17, 18);
        putPts(ap3t, 5, 1.0, 1, 8, 22, 23);
        putPts(ap3t, 6, 1.0, 5, 6, 18, 30);
        putPts(ap3t, 6, 1.5, 26, 27, 28, 29);
        putPts(ap3t, 7, 1.0, 7, 8, 9, 12, 19, 20, 21, 22);
        putPts(ap3t, 7, 2.0, 10, 11, 23, 24, 31);
        putPts(ap3t, 8, 1.0, 2, 3, 4, 5, 17, 24, 25, 26, 29); // 29 ago (domingo noche previo a semana no lectiva)
        putPts(ap3t, 8, 2.0, 1, 12, 13, 14, 15, 16, 27, 28);
        putPts(ap3t, 9, 1.0, 8, 18, 19);
        putPts(ap3t, 9, 1.5, 5);
        putPts(ap3t, 10, 1.0, 1, 2, 16, 23, 24);
        putPts(ap3t, 10, 1.5, 11, 12);
        putPts(ap3t, 11, 1.0, 5, 6, 20, 21, 28);
        putPts(ap3t, 12, 1.0, 10, 11, 27);
        putPts(ap3t, 12, 1.5, 25, 26);
        putPts(ap3t, 12, 2.0, 24);

        assertQuadrant(ShiftGroup.AN_2TURNOS, an2t);
        assertQuadrant(ShiftGroup.CN_3TURNOS, cn3t);
        assertQuadrant(ShiftGroup.AP_3TURNOS, ap3t);
    }

    private void assertQuadrant(ShiftGroup group, Map<LocalDate, Double> expected) {
        LocalDate d = LocalDate.of(2027, 1, 1);
        while (d.getYear() == 2027) {
            double exp = expected.getOrDefault(d, 0.0);
            double got = PayAndPointsEngine.getPointsForDate(d, group);
            assertEquals(group.id + " " + d, exp, got, 0.001);
            d = d.plusDays(1);
        }
    }

    @Test
    public void verifiesSpecialNightsAndAllTenGroups2027() {
        // Cabalgata 5 ene: 2T ambos 1.5; 3T AN(M)=1.0, BN(T)=1.5, CN(N)=1.5
        assertEquals(ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 5), ShiftGroup.AN_3TURNOS));
        assertEquals(ShiftType.T, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 5), ShiftGroup.BN_3TURNOS));
        assertEquals(ShiftType.N, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 5), ShiftGroup.CN_3TURNOS));
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), ShiftGroup.AN_2TURNOS), 0.001);
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), ShiftGroup.BN_2TURNOS), 0.001);
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), ShiftGroup.AN_3TURNOS), 0.001);
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), ShiftGroup.BN_3TURNOS), 0.001);
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), ShiftGroup.CN_3TURNOS), 0.001);

        // Noches clave BP_3T: 1 ene (vie no lectivo) = 1.5, 23 dic = 0.0, 24 dic = 2.0, 25 dic (sáb) = 1.5, 26 dic (dom pre-no-lectiva) = 1.0
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 1), ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(0.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 23), ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 24), ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 25), ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 26), ShiftGroup.BP_3TURNOS), 0.001);

        // San Pedro 29 jun: última noche del puente entra en 30 jun (no lectivo verano) -> 1.0
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 6, 25), ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 6, 29), ShiftGroup.BP_3TURNOS), 0.001);

        // San Miguel 29 sep = 0.0 en todos los grupos
        for (ShiftGroup g : ShiftGroup.values()) {
            assertEquals(0.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 9, 29), g), 0.001);
        }

        // Totales anuales 2027 exactos para los 10 grupos
        assertEquals(115.0, sumYear(ShiftGroup.AN_2TURNOS), 0.001);
        assertEquals(115.5, sumYear(ShiftGroup.BN_2TURNOS), 0.001);
        assertEquals(109.5, sumYear(ShiftGroup.AP_2TURNOS), 0.001);
        assertEquals(109.0, sumYear(ShiftGroup.BP_2TURNOS), 0.001);
        assertEquals(112.5, sumYear(ShiftGroup.AN_3TURNOS), 0.001);
        assertEquals(109.0, sumYear(ShiftGroup.AP_3TURNOS), 0.001);
        assertEquals(116.5, sumYear(ShiftGroup.BN_3TURNOS), 0.001);
        assertEquals(109.0, sumYear(ShiftGroup.BP_3TURNOS), 0.001);
        assertEquals(116.5, sumYear(ShiftGroup.CN_3TURNOS), 0.001);
        assertEquals(108.0, sumYear(ShiftGroup.CP_3TURNOS), 0.001);

        // Días de descanso nunca suman
        assertEquals(0.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 8, 15), ShiftGroup.AN_3TURNOS, ShiftType.L), 0.001);
    }

    private double sumYear(ShiftGroup group) {
        double sum = 0.0;
        LocalDate d = LocalDate.of(2027, 1, 1);
        while (d.getYear() == 2027) {
            sum += PayAndPointsEngine.getPointsForDate(d, group);
            d = d.plusDays(1);
        }
        return sum;
    }
}
