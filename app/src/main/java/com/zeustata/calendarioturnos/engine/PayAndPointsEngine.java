package com.zeustata.calendarioturnos.engine;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftStats;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Motor económico de pluses brutos y productividad por puntos (parametrizado por año).
 * - Por sentencia judicial, desmarcar un día con puntos SOLO resta los puntos de ese día;
 *   los festivos, sábados, domingos, tardes y noches del cuadrante se mantienen íntegros.
 */
public final class PayAndPointsEngine {

    public static final double RATE_PER_POINT = 15.00;

    private PayAndPointsEngine() {}

    public static final class YearRates {
        public final int year;
        public final double holidayRate;
        public final double saturdayRate;
        public final double afternoonRate;
        public final double nightRate;
        public final double pointRate;
        public final boolean provisional;

        public YearRates(int year, double holidayRate, double saturdayRate,
                         double afternoonRate, double nightRate, double pointRate, boolean provisional) {
            this.year = year;
            this.holidayRate = holidayRate;
            this.saturdayRate = saturdayRate;
            this.afternoonRate = afternoonRate;
            this.nightRate = nightRate;
            this.pointRate = pointRate;
            this.provisional = provisional;
        }
    }

    /**
     * Tabla centralizada de tarifas por año.
     * Cuando se publiquen las tarifas oficiales de 2027, solo hay que actualizar el bloque >= 2027.
     */
    public static YearRates getRatesForYear(int year) {
        if (year >= 2027) {
            // Desde 01/01/2027 los sábados pasan a festivo completo.
            // Importes provisionales (base 2026) a la espera de la subida oficial de 2027.
            return new YearRates(year, 48.74, 48.74, 15.84, 31.68, RATE_PER_POINT, true);
        }
        return new YearRates(year, 48.74, 24.37, 15.84, 31.68, RATE_PER_POINT, false);
    }

    /**
     * Tarifas aplicadas al mes concreto: en la prueba de Diciembre 2026 (y desde 2027)
     * el sábado ya se muestra y calcula como festivo completo provisional.
     */
    public static YearRates getRatesForMonth(int year, int month) {
        if (year >= 2027 || (year == 2026 && month == 12)) {
            return new YearRates(year, 48.74, 48.74, 15.84, 31.68, RATE_PER_POINT, true);
        }
        return getRatesForYear(year);
    }

    public static class PaySummary {
        public double holidaysAmount;
        public double shiftsAmount;
        public double activePoints;
        public double totalPossiblePoints;
        public double pointsAmount;
        public double totalGross;
    }

    /**
     * Puntos ficticios para Diciembre 2026:
     * - 24, 25 y 31 dic: 2 puntos (30 €)
     * - Domingos y festivos de dic: 1.5 puntos (22,50 €)
     * - Sábados de dic: 1 punto (15 €)
     */
    public static double getPointsForDate(LocalDate date) {
        if (date.getYear() == 2026 && date.getMonthValue() == 12) {
            int day = date.getDayOfMonth();
            if (day == 24 || day == 25 || day == 31) {
                return 2.0;
            }
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(date)) {
                return 1.5;
            }
            if (date.getDayOfWeek() == DayOfWeek.SATURDAY) {
                return 1.0;
            }
        }
        return 0.0;
    }

    public static String formatPoints(double pts) {
        if (Math.abs(pts - Math.rint(pts)) < 0.001) {
            return ((int) Math.rint(pts)) + "p";
        }
        return String.format(Locale.US, "%.1fp", pts);
    }

    public static String formatEuros(double amount) {
        return String.format(new Locale("es", "ES"), "%,.2f €", amount);
    }

    public static PaySummary computeMonthPay(int year, int month, ShiftGroup group, Set<String> uncheckedDates) {
        return computeMonthPay(year, month, group, uncheckedDates, null);
    }

    public static PaySummary computeMonthPay(
            int year,
            int month,
            ShiftGroup group,
            Set<String> uncheckedDates,
            Map<String, ShiftType> overrides
    ) {
        ShiftStats stats = ShiftCalendarEngine.computeMonthStats(year, month, group, overrides);
        YearMonth ym = YearMonth.of(year, month);
        return buildSummary(getRatesForMonth(year, month), ym.atDay(1), ym.atEndOfMonth(), group, stats, uncheckedDates, overrides);
    }

    public static PaySummary computeYearPay(int year, ShiftGroup group, Set<String> uncheckedDates) {
        return computeYearPay(year, group, uncheckedDates, null);
    }

    public static PaySummary computeYearPay(
            int year,
            ShiftGroup group,
            Set<String> uncheckedDates,
            Map<String, ShiftType> overrides
    ) {
        ShiftStats stats = ShiftCalendarEngine.computeYearStats(year, group, overrides);
        return buildSummary(getRatesForYear(year), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), group, stats, uncheckedDates, overrides);
    }

    private static PaySummary buildSummary(
            YearRates rates,
            LocalDate start,
            LocalDate end,
            ShiftGroup group,
            ShiftStats stats,
            Set<String> uncheckedDates,
            Map<String, ShiftType> overrides
    ) {
        PaySummary p = new PaySummary();
        p.holidaysAmount = (stats.workedHolidaysOrSundays * rates.holidayRate)
                + (stats.workedSaturdays * rates.saturdayRate);
        p.shiftsAmount = (stats.afternoons * rates.afternoonRate)
                + (stats.nights * rates.nightRate);

        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            ShiftType shift = ShiftCalendarEngine.getEffectiveShift(d, group, overrides);
            if (!shift.isWorkDay()) continue;
            double pts = getPointsForDate(d);
            if (pts > 0) {
                p.totalPossiblePoints += pts;
                if (uncheckedDates == null || !uncheckedDates.contains(d.toString())) {
                    p.activePoints += pts;
                }
            }
        }
        p.pointsAmount = p.activePoints * rates.pointRate;
        p.totalGross = p.holidaysAmount + p.shiftsAmount + p.pointsAmount;
        return p;
    }
}
