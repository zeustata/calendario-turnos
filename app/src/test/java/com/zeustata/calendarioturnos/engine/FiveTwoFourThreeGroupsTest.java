package com.zeustata.calendarioturnos.engine;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class FiveTwoFourThreeGroupsTest {

    @Test
    public void testShiftAlternationAndFridays2027() {
        // Hoy 31 dic 2026: GB está de Mañana, GA de Tarde
        LocalDate dec31_2026 = LocalDate.of(2026, 12, 31);
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(dec31_2026, ShiftCalendarEngine.ShiftGroup.GB_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.T, ShiftCalendarEngine.getShift(dec31_2026, ShiftCalendarEngine.ShiftGroup.GA_5243));

        // Semana 1 (4-8 ene 2027): GB/HB Tarde, GA/HA Mañana; H trabaja V 8 ene, G libra V 8 ene
        assertEquals(ShiftCalendarEngine.ShiftType.T, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 4), ShiftCalendarEngine.ShiftGroup.GB_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 4), ShiftCalendarEngine.ShiftGroup.GA_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.L, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 6), ShiftCalendarEngine.ShiftGroup.GA_5243)); // Reyes
        assertEquals(ShiftCalendarEngine.ShiftType.L, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 8), ShiftCalendarEngine.ShiftGroup.GB_5243)); // V8 libre G
        assertEquals(ShiftCalendarEngine.ShiftType.T, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 8), ShiftCalendarEngine.ShiftGroup.HB_5243)); // V8 trabaja H
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 8), ShiftCalendarEngine.ShiftGroup.HA_5243));

        // Semana 2 (11-15 ene 2027): sigue mismo turno; G trabaja V 15 ene, H libra V 15 ene
        assertEquals(ShiftCalendarEngine.ShiftType.T, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 15), ShiftCalendarEngine.ShiftGroup.GB_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 15), ShiftCalendarEngine.ShiftGroup.GA_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.L, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 15), ShiftCalendarEngine.ShiftGroup.HB_5243));

        // Semana 3 (18-22 ene 2027): cambian de turno (GB/HB Mañana, GA/HA Tarde)
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 18), ShiftCalendarEngine.ShiftGroup.GB_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.T, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 18), ShiftCalendarEngine.ShiftGroup.GA_5243));
        assertEquals(ShiftCalendarEngine.ShiftType.M, ShiftCalendarEngine.getShift(LocalDate.of(2027, 1, 22), ShiftCalendarEngine.ShiftGroup.HB_5243));

        // San Miguel (29 sep 2027, miércoles): laborable para ambos
        assertEquals(true, ShiftCalendarEngine.getShift(LocalDate.of(2027, 9, 29), ShiftCalendarEngine.ShiftGroup.GA_5243).isWorkDay());
        assertEquals(true, ShiftCalendarEngine.getShift(LocalDate.of(2027, 9, 29), ShiftCalendarEngine.ShiftGroup.HA_5243).isWorkDay());

        // Nochebuena (24 dic, V): trabaja H, libra G | Nochevieja (31 dic, V): trabaja G, libra H
        assertEquals(ShiftCalendarEngine.ShiftType.L, ShiftCalendarEngine.getShift(LocalDate.of(2027, 12, 24), ShiftCalendarEngine.ShiftGroup.GA_5243));
        assertEquals(true, ShiftCalendarEngine.getShift(LocalDate.of(2027, 12, 24), ShiftCalendarEngine.ShiftGroup.HA_5243).isWorkDay());
        assertEquals(true, ShiftCalendarEngine.getShift(LocalDate.of(2027, 12, 31), ShiftCalendarEngine.ShiftGroup.GA_5243).isWorkDay());
        assertEquals(ShiftCalendarEngine.ShiftType.L, ShiftCalendarEngine.getShift(LocalDate.of(2027, 12, 31), ShiftCalendarEngine.ShiftGroup.HA_5243));
    }

    @Test
    public void testOfficialPoints2027For5243() {
        ShiftCalendarEngine.ShiftGroup g = ShiftCalendarEngine.ShiftGroup.GA_5243;
        ShiftCalendarEngine.ShiftGroup h = ShiftCalendarEngine.ShiftGroup.HA_5243;

        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 4), g), 0.001);
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 5), g), 0.001);  // Cabalgata
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 7), g), 0.001);
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 8), h), 0.001);  // V8 azul
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 1, 15), g), 0.001); // V15 azul
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 2, 8), g), 0.001);  // Carnaval
        assertEquals(1.5, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 3, 22), g), 0.001); // Semana Santa
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 6, 24), g), 0.001); // Inicio verano
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 6, 25), h), 0.001); // Viernes verano
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 6, 28), g), 0.001); // Puente San Pedro
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 8, 10), g), 0.001); // Semana Grande
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 10, 11), g), 0.001); // Puente Pilar
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 7), g), 0.001);  // Puente Const.
        assertEquals(1.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 22), g), 0.001); // Navidad no lect.
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 24), h), 0.001); // Nochebuena H
        assertEquals(2.0, PayAndPointsEngine.getPointsForDate(LocalDate.of(2027, 12, 31), g), 0.001); // Nochevieja G
    }

    @Test
    public void testExtraShiftPoints2For5243And1For6x6() {
        LocalDate d = LocalDate.of(2027, 5, 10);
        RefuerzoCalculator.Result res5243 = RefuerzoCalculator.calculate(
                d, RefuerzoCalculator.CODE_AUTO, 23 * 60, 7 * 60, ShiftCalendarEngine.ShiftGroup.GA_5243);
        RefuerzoCalculator.Result res6x6 = RefuerzoCalculator.calculate(
                d, RefuerzoCalculator.CODE_AUTO, 23 * 60, 7 * 60, ShiftCalendarEngine.ShiftGroup.AN_3TURNOS);
        assertEquals(2.0, res5243.points, 0.001);
        assertEquals(1.0, res6x6.points, 0.001);
    }
}
