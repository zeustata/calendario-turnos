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
        public final double halfHolidayRate;
        public final double saturdayRate;
        public final double afternoonRate;
        public final double nightRate;
        public final double pointRate;
        public final boolean provisional;

        public YearRates(int year, double holidayRate, double halfHolidayRate, double saturdayRate,
                         double afternoonRate, double nightRate, double pointRate, boolean provisional) {
            this.year = year;
            this.holidayRate = holidayRate;
            this.halfHolidayRate = halfHolidayRate;
            this.saturdayRate = saturdayRate;
            this.afternoonRate = afternoonRate;
            this.nightRate = nightRate;
            this.pointRate = pointRate;
            this.provisional = provisional;
        }
    }

    /**
     * Tabla centralizada de tarifas por año.
     * Desde 01/01/2027: nuevas tarifas brutas, sábados como festivo completo y
     * regla de medio festivo en noches con solo 1 hora festiva (23:00-00:00).
     */
    public static YearRates getRatesForYear(int year) {
        if (year >= 2027) {
            return new YearRates(year, 51.19, 25.59, 51.19, 16.63, 33.27, RATE_PER_POINT, false);
        }
        return new YearRates(year, 48.74, 24.37, 24.37, 15.84, 31.68, RATE_PER_POINT, false);
    }

    public static YearRates getRatesForMonth(int year, int month) {
        return getRatesForYear(year);
    }

    private static boolean isFestiveDay2027(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(date);
    }

    public static class PaySummary {
        public double holidaysAmount;
        public double shiftsAmount;
        public double activePoints;
        public double totalPossiblePoints;
        public double pointsAmount;
        public double totalGross;
        public double effectiveSaturdays;
        public double effectiveSundays;
        public double effectiveHolidays;
    }

    public static String formatCount(double val) {
        if (Math.abs(val - Math.rint(val)) < 0.001) {
            return String.valueOf((int) Math.rint(val));
        }
        return String.format(new Locale("es", "ES"), "%.1f", val);
    }

    /**
     * Puntos por fecha (pendiente de cargar el calendario oficial de puntos).
     */
    public static double getPointsForDate(LocalDate date) {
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
        p.shiftsAmount = (stats.afternoons * rates.afternoonRate)
                + (stats.nights * rates.nightRate);

        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            ShiftType shift = ShiftCalendarEngine.getEffectiveShift(d, group, overrides);
            if (!shift.isWorkDay()) continue;

            if (rates.year >= 2027) {
                if (shift == ShiftType.N) {
                    LocalDate next = d.plusDays(1);
                    if (GijonHolidaysEngine.isDoubleHoliday(next)) {
                        // Nochebuena (24 dic) y Nochevieja (31 dic): 7 h en doble festivo -> 2,0 festivos
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                    } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        // Noche saliente de Navidad (25 dic) y Año Nuevo (1 ene): mitad de doble festivo -> 1,0 festivo
                        p.holidaysAmount += rates.holidayRate;
                        p.effectiveHolidays += 1.0;
                    } else {
                        boolean curFestive = isFestiveDay2027(d);
                        boolean nextFestive = isFestiveDay2027(next);
                        if (nextFestive) {
                            p.holidaysAmount += rates.holidayRate;
                            addEffectiveBucket(p, next, 1.0);
                        } else if (curFestive) {
                            p.holidaysAmount += rates.halfHolidayRate;
                            addEffectiveBucket(p, d, 0.5);
                        }
                    }
                } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                    p.holidaysAmount += rates.holidayRate * 2.0;
                    p.effectiveHolidays += 2.0;
                } else if (isFestiveDay2027(d)) {
                    p.holidaysAmount += rates.holidayRate;
                    addEffectiveBucket(p, d, 1.0);
                }
            } else {
                LocalDate next = d.plusDays(1);
                boolean curSunOrHol = d.getDayOfWeek() == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(d);
                boolean nextSunOrHol = next.getDayOfWeek() == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(next);
                if (shift == ShiftType.N) {
                    if (GijonHolidaysEngine.isDoubleHoliday(next)) {
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                    } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        p.holidaysAmount += rates.holidayRate;
                        p.effectiveHolidays += 1.0;
                    } else if (nextSunOrHol) {
                        p.holidaysAmount += rates.holidayRate;
                        addEffectiveBucket(p, next, 1.0);
                    } else if (next.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        p.holidaysAmount += rates.halfHolidayRate;
                        p.effectiveSaturdays += 1.0;
                    } else if (curSunOrHol) {
                        p.holidaysAmount += rates.halfHolidayRate;
                        addEffectiveBucket(p, d, 0.5);
                    }
                } else {
                    if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                    } else if (curSunOrHol) {
                        p.holidaysAmount += rates.holidayRate;
                        addEffectiveBucket(p, d, 1.0);
                    } else if (d.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        p.holidaysAmount += rates.saturdayRate;
                        p.effectiveSaturdays += 1.0;
                    }
                }
            }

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

    private static void addEffectiveBucket(PaySummary p, LocalDate targetDate, double weight) {
        if (GijonHolidaysEngine.isHoliday(targetDate)) {
            p.effectiveHolidays += weight;
        } else if (targetDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
            p.effectiveSundays += weight;
        } else if (targetDate.getDayOfWeek() == DayOfWeek.SATURDAY) {
            p.effectiveSaturdays += weight;
        }
    }
}
