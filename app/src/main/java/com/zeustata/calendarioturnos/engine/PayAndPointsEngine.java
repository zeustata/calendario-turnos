package com.zeustata.calendarioturnos.engine;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftStats;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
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
    public static final double LINEAR_PRODUCTIVITY_2027 = 766.75;
    public static final double LINEAR_PRODUCTIVITY_2028 = 785.50;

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
        public final List<String> festiveBreakdown = new ArrayList<>();
        // Productividad variable trimestral (desde 01/01/2027)
        public int currentQuarter;             // 1..4
        public double quarterAccumulatedPoints;
        public double quarterAccumulatedAmount;
        public boolean isPayoutMonth;          // Abr/Jul/Oct (>=2027) y Ene (>=2028)
        public String payoutQuarterLabel;      // ej. "T1 2027 (Ene–Mar)"
        public double payoutPoints;
        public double payoutAmount;
        // Productividad lineal fija trimestral (Ene, Abr, Jul, Oct desde 01/01/2027)
        public boolean isLinearPayoutMonth;
        public double linearPayoutAmount;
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
        PaySummary p = buildSummary(getRatesForMonth(year, month), ym.atDay(1), ym.atEndOfMonth(), group, stats, uncheckedDates, overrides);

        // Productividad variable trimestral (entra en vigor el 01/01/2027)
        if (year >= 2027) {
            int q = ((month - 1) / 3) + 1;
            p.currentQuarter = q;
            int qStartMonth = (q - 1) * 3 + 1;
            int qEndMonth = qStartMonth + 2;
            p.quarterAccumulatedPoints = sumActivePointsRange(
                    LocalDate.of(year, qStartMonth, 1),
                    YearMonth.of(year, qEndMonth).atEndOfMonth(),
                    group, uncheckedDates, overrides);
            p.quarterAccumulatedAmount = p.quarterAccumulatedPoints * RATE_PER_POINT;

            // Meses de cobro: Abril (T1), Julio (T2), Octubre (T3) desde 2027; Enero (T4 año anterior) desde 2028
            if (month == 4 || month == 7 || month == 10) {
                int prevQ = (month == 4) ? 1 : (month == 7 ? 2 : 3);
                int sM = (prevQ - 1) * 3 + 1;
                p.isPayoutMonth = true;
                p.payoutQuarterLabel = "T" + prevQ + " " + year;
                p.payoutPoints = sumActivePointsRange(
                        LocalDate.of(year, sM, 1),
                        YearMonth.of(year, sM + 2).atEndOfMonth(),
                        group, uncheckedDates, overrides);
                p.payoutAmount = p.payoutPoints * RATE_PER_POINT;
            } else if (month == 1 && year >= 2028) {
                int prevYear = year - 1;
                p.isPayoutMonth = true;
                p.payoutQuarterLabel = "T4 " + prevYear;
                p.payoutPoints = sumActivePointsRange(
                        LocalDate.of(prevYear, 10, 1),
                        LocalDate.of(prevYear, 12, 31),
                        group, uncheckedDates, overrides);
                p.payoutAmount = p.payoutPoints * RATE_PER_POINT;
            }
            // Productividad Lineal fija trimestral: 766,75 € en 2027 y 785,50 € desde 2028 (Ene, Abr, Jul, Oct)
            if (month == 1 || month == 4 || month == 7 || month == 10) {
                p.isLinearPayoutMonth = true;
                p.linearPayoutAmount = (year >= 2028) ? LINEAR_PRODUCTIVITY_2028 : LINEAR_PRODUCTIVITY_2027;
            }
            // En el total mensual cobrado entran la Productividad Lineal y la Variable cuando corresponde cobrarlas
            p.totalGross = p.holidaysAmount + p.shiftsAmount
                    + (p.isLinearPayoutMonth ? p.linearPayoutAmount : 0.0)
                    + (p.isPayoutMonth ? p.payoutAmount : 0.0);
        }
        return p;
    }

    private static double sumActivePointsRange(
            LocalDate start,
            LocalDate end,
            ShiftGroup group,
            Set<String> uncheckedDates,
            Map<String, ShiftType> overrides
    ) {
        double sum = 0.0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            ShiftType shift = ShiftCalendarEngine.getEffectiveShift(d, group, overrides);
            if (!shift.isWorkDay()) continue;
            double pts = getPointsForDate(d);
            if (pts > 0 && (uncheckedDates == null || !uncheckedDates.contains(d.toString()))) {
                sum += pts;
            }
        }
        return sum;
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

        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEE d", new Locale("es", "ES"));
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            ShiftType shift = ShiftCalendarEngine.getEffectiveShift(d, group, overrides);
            if (!shift.isWorkDay()) continue;

            String dStr = d.format(dayFmt);
            if (!dStr.isEmpty()) dStr = dStr.substring(0, 1).toUpperCase(new Locale("es", "ES")) + dStr.substring(1);

            if (rates.year >= 2027) {
                if (shift == ShiftType.N) {
                    LocalDate next = d.plusDays(1);
                    if (GijonHolidaysEngine.isDoubleHoliday(next)) {
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                        p.festiveBreakdown.add("• " + dStr + " (Noche víspera doble): 2,0 · " + formatEuros(rates.holidayRate * 2.0));
                    } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        p.holidaysAmount += rates.holidayRate;
                        p.effectiveHolidays += 1.0;
                        p.festiveBreakdown.add("• " + dStr + " (Noche saliente doble): 1,0 · " + formatEuros(rates.holidayRate));
                    } else {
                        boolean curFestive = isFestiveDay2027(d);
                        boolean nextFestive = isFestiveDay2027(next);
                        if (nextFestive) {
                            p.holidaysAmount += rates.holidayRate;
                            addEffectiveBucket(p, next, 1.0);
                            p.festiveBreakdown.add("• " + dStr + " (Noche → " + shortDayKind(next) + "): 1,0 · " + formatEuros(rates.holidayRate));
                        } else if (curFestive) {
                            p.holidaysAmount += rates.halfHolidayRate;
                            addEffectiveBucket(p, d, 0.5);
                            p.festiveBreakdown.add("• " + dStr + " (Noche saliente ½): 0,5 · " + formatEuros(rates.halfHolidayRate));
                        }
                    }
                } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                    p.holidaysAmount += rates.holidayRate * 2.0;
                    p.effectiveHolidays += 2.0;
                    p.festiveBreakdown.add("• " + dStr + " (" + shift.code + " · Doble festivo): 2,0 · " + formatEuros(rates.holidayRate * 2.0));
                } else if (isFestiveDay2027(d)) {
                    p.holidaysAmount += rates.holidayRate;
                    addEffectiveBucket(p, d, 1.0);
                    p.festiveBreakdown.add("• " + dStr + " (" + shift.code + " · " + shortDayKind(d) + "): 1,0 · " + formatEuros(rates.holidayRate));
                }
            } else {
                LocalDate next = d.plusDays(1);
                boolean curSunOrHol = d.getDayOfWeek() == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(d);
                boolean nextSunOrHol = next.getDayOfWeek() == DayOfWeek.SUNDAY || GijonHolidaysEngine.isHoliday(next);
                if (shift == ShiftType.N) {
                    if (GijonHolidaysEngine.isDoubleHoliday(next)) {
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                        p.festiveBreakdown.add("• " + dStr + " (Noche víspera doble): 2,0 · " + formatEuros(rates.holidayRate * 2.0));
                    } else if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        p.holidaysAmount += rates.holidayRate;
                        p.effectiveHolidays += 1.0;
                        p.festiveBreakdown.add("• " + dStr + " (Noche saliente doble): 1,0 · " + formatEuros(rates.holidayRate));
                    } else if (nextSunOrHol) {
                        p.holidaysAmount += rates.holidayRate;
                        addEffectiveBucket(p, next, 1.0);
                        p.festiveBreakdown.add("• " + dStr + " (Noche → " + shortDayKind(next) + "): 1,0 · " + formatEuros(rates.holidayRate));
                    } else if (next.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        p.holidaysAmount += rates.halfHolidayRate;
                        p.effectiveSaturdays += 1.0;
                        p.festiveBreakdown.add("• " + dStr + " (Noche → Sábado ½): 0,5 · " + formatEuros(rates.halfHolidayRate));
                    } else if (curSunOrHol) {
                        p.holidaysAmount += rates.halfHolidayRate;
                        addEffectiveBucket(p, d, 0.5);
                        p.festiveBreakdown.add("• " + dStr + " (Noche saliente ½): 0,5 · " + formatEuros(rates.halfHolidayRate));
                    }
                } else {
                    if (GijonHolidaysEngine.isDoubleHoliday(d)) {
                        p.holidaysAmount += rates.holidayRate * 2.0;
                        p.effectiveHolidays += 2.0;
                        p.festiveBreakdown.add("• " + dStr + " (" + shift.code + " · Doble festivo): 2,0 · " + formatEuros(rates.holidayRate * 2.0));
                    } else if (curSunOrHol) {
                        p.holidaysAmount += rates.holidayRate;
                        addEffectiveBucket(p, d, 1.0);
                        p.festiveBreakdown.add("• " + dStr + " (" + shift.code + " · " + shortDayKind(d) + "): 1,0 · " + formatEuros(rates.holidayRate));
                    } else if (d.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        p.holidaysAmount += rates.saturdayRate;
                        p.effectiveSaturdays += 1.0;
                        p.festiveBreakdown.add("• " + dStr + " (" + shift.code + " · Sábado ½): 0,5 · " + formatEuros(rates.saturdayRate));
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

    private static String shortDayKind(LocalDate date) {
        if (GijonHolidaysEngine.isPatronDay(date)) return "Patrón";
        if (GijonHolidaysEngine.isHoliday(date)) return "Festivo";
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) return "Domingo";
        return "Sábado";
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
