package com.zeustata.calendarioturnos.engine;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RefuerzoCalculatorTest {

    @Test
    public void testInactiveIn2026() {
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2026, 12, 29), RefuerzoCalculator.CODE_AUTO, 15 * 60, 23 * 60);
        assertFalse(r.active);
        assertEquals(0.0, r.totalAmount, 0.001);
        assertEquals(0.0, r.points, 0.001);
    }

    @Test
    public void testFridayNightCrossingMidnightNoFestiveVar() {
        // Viernes 2027-01-08 23:00-07:00 -> 1h*1.5 + 7h*2 = 15.5 h equiv + Nocturnidad (8h), sin festivo
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 8), RefuerzoCalculator.CODE_AUTO, 23 * 60, 7 * 60);
        assertTrue(r.active);
        assertEquals(60, r.minutesAt15);
        assertEquals(420, r.minutesAt20);
        assertEquals(15.5, r.equivalentHours, 0.001);
        assertEquals(33.27, r.nightVariableAmount, 0.001);
        assertEquals(0.0, r.afternoonVariableAmount, 0.001);
        assertEquals(0.0, r.festiveVariableAmount, 0.001);
        assertEquals(1.0, r.points, 0.001);
    }

    @Test
    public void testSaturdayNightNoFestiveVar() {
        // Sábado 2027-01-09 23:00-07:00 -> 8h*2 = 16.0 h equiv (274,72 €) + Nocturnidad (33,27 €) = 307,99 €
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 9), RefuerzoCalculator.CODE_AUTO, 23 * 60, 7 * 60);
        assertEquals(16.0, r.equivalentHours, 0.001);
        assertEquals(33.27, r.nightVariableAmount, 0.001);
        assertEquals(0.0, r.festiveVariableAmount, 0.001);
        assertEquals(307.99, r.totalAmount, 0.01);
    }

    @Test
    public void testSundayNightCrossingMidnightNoFestiveVar() {
        // Domingo 2027-01-10 23:00-07:00 -> 1h*2 + 7h*1.5 = 12.5 h equiv + Nocturnidad (8h), sin festivo
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 10), RefuerzoCalculator.CODE_AUTO, 23 * 60, 7 * 60);
        assertEquals(12.5, r.equivalentHours, 0.001);
        assertEquals(33.27, r.nightVariableAmount, 0.001);
        assertEquals(0.0, r.festiveVariableAmount, 0.001);
    }

    @Test
    public void testAfternoonTurnicidadTiers() {
        // 15:00-15:45 (45 min) -> Plus de tarde <1 h (4,16 €)
        RefuerzoCalculator.Result under1 = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 15 * 60 + 45);
        assertEquals(4.16, under1.afternoonVariableAmount, 0.001);
        assertEquals("Plus de tarde <1 h", under1.afternoonVariableLabel);

        // 15:00-18:00 (3 h) -> Medio plus de tarde (8,32 €)
        RefuerzoCalculator.Result half = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 18 * 60);
        assertEquals(8.32, half.afternoonVariableAmount, 0.001);
        assertEquals("Medio plus de tarde", half.afternoonVariableLabel);

        // 15:00-21:00 (6 h) -> Plus de tarde completo (16,63 €)
        RefuerzoCalculator.Result full = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 21 * 60);
        assertEquals(16.63, full.afternoonVariableAmount, 0.001);
        assertEquals("Plus de tarde", full.afternoonVariableLabel);
    }

    @Test
    public void testEspecialTrascendenciaLaborableNoFestiveVar() {
        // Lunes laborable 2027-01-11 08:00-14:00 -> 6h * 2 = 12.0 h equiv, sin nocturnidad ni festivo
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_ESP, 8 * 60, 14 * 60);
        assertEquals(12.0, r.equivalentHours, 0.001);
        assertEquals(0.0, r.nightVariableAmount, 0.001);
        assertEquals(0.0, r.festiveVariableAmount, 0.001);
        assertEquals(1.0, r.points, 0.001);
    }

    @Test
    public void testNocturnidadTiers() {
        // 22:00-22:45 (45 min) -> Nocturnidad <1 h (8,32 €)
        RefuerzoCalculator.Result under1 = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 22 * 60, 22 * 60 + 45);
        assertEquals(8.32, under1.nightVariableAmount, 0.001);
        assertEquals("Nocturnidad <1 h", under1.nightVariableLabel);

        // 15:00-23:10 (7h tarde + 1h 10m noche -> empate a 16,63 €, gana Plus de tarde por más minutos)
        RefuerzoCalculator.Result half = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 23 * 60 + 10);
        assertEquals(16.63, half.afternoonVariableAmount, 0.001);
        assertEquals(0.0, half.nightVariableAmount, 0.001);
        assertEquals("Plus de tarde", half.afternoonVariableLabel);

        // 21:00-23:30 (1h tarde = 8,32 € vs 1h 30m noche = 16,63 € -> gana Media nocturnidad)
        RefuerzoCalculator.Result nightWins = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 21 * 60, 23 * 60 + 30);
        assertEquals(16.63, nightWins.nightVariableAmount, 0.001);
        assertEquals(0.0, nightWins.afternoonVariableAmount, 0.001);
        assertEquals("Media nocturnidad", nightWins.nightVariableLabel);

        // 22:00-03:00 (5h exactas) -> Nocturnidad completa (33,27 €)
        RefuerzoCalculator.Result full = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 22 * 60, 3 * 60);
        assertEquals(33.27, full.nightVariableAmount, 0.001);
        assertEquals("Nocturnidad", full.nightVariableLabel);
    }

    @Test
    public void testFourHourPointsThresholdStrictlyGreater() {
        RefuerzoCalculator.Result exact = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 19 * 60);
        assertEquals(0.0, exact.points, 0.001);

        RefuerzoCalculator.Result over = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 19 * 60 + 1);
        assertEquals(1.0, over.points, 0.001);
    }

    @Test
    public void testProlongacionPointsAndRate() {
        RefuerzoCalculator.Result p30 = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_PROLONG, 15 * 60, 15 * 60 + 30);
        assertEquals(0.0, p30.points, 0.001);
        assertEquals(0.5, p30.equivalentHours, 0.001);
        assertEquals(0.0, p30.nightVariableAmount, 0.001);
        assertEquals(0.0, p30.festiveVariableAmount, 0.001);

        RefuerzoCalculator.Result p45 = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_PROLONG, 15 * 60, 15 * 60 + 45);
        assertEquals(0.5, p45.points, 0.001);

        RefuerzoCalculator.Result p75 = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_PROLONG, 15 * 60, 16 * 60 + 15);
        assertEquals(1.0, p75.points, 0.001);
    }

    @Test
    public void testEqualStartAndEndReturnsInactiveZero() {
        RefuerzoCalculator.Result r = RefuerzoCalculator.calculate(
                LocalDate.of(2027, 1, 11), RefuerzoCalculator.CODE_AUTO, 15 * 60, 15 * 60);
        assertFalse(r.active);
        assertEquals(0, r.totalMinutes);
        assertEquals(0.0, r.totalAmount, 0.001);
        assertEquals(0.0, r.points, 0.001);
    }
}
