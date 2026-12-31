package com.zeustata.calendarioturnos.engine;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftStats;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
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

    private static boolean inRange2027(LocalDate date, int m1, int d1, int m2, int d2) {
        LocalDate start = LocalDate.of(2027, m1, d1);
        LocalDate end = LocalDate.of(2027, m2, d2);
        return !date.isBefore(start) && !date.isAfter(end);
    }

    /**
     * Festivos oficiales de Gijón 2027 a efectos de productividad por puntos (Punto 3.1).
     * Excluye San Miguel (29 sep) y trata Nochebuena (24 dic) / Nochevieja (31 dic) con su regla propia.
     */
    private static boolean isPointHoliday2027(LocalDate date) {
        if (date == null || date.getYear() != 2027) return false;
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        return (m == 1 && (d == 1 || d == 6))
                || (m == 2 && d == 9)
                || (m == 3 && (d == 25 || d == 26))
                || (m == 5 && d == 1)
                || (m == 6 && d == 29)
                || (m == 8 && (d == 15 || d == 16))
                || (m == 9 && d == 8)
                || (m == 10 && d == 12)
                || (m == 11 && d == 1)
                || (m == 12 && (d == 6 || d == 8 || d == 25));
    }

    private static boolean isPuente2027(LocalDate date) {
        return inRange2027(date, 2, 6, 2, 9)        // Puente Carnaval (Antroxu)
                || inRange2027(date, 6, 26, 6, 29)  // Puente San Pedro
                || inRange2027(date, 10, 9, 10, 12) // Puente del Pilar
                || inRange2027(date, 10, 30, 11, 1) // Puente Todos los Santos
                || inRange2027(date, 12, 4, 12, 8); // Puente Constitución / Inmaculada
    }

    private static boolean isPuenteLastDay2027(LocalDate date) {
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        return (m == 2 && d == 9)
                || (m == 6 && d == 29)
                || (m == 10 && d == 12)
                || (m == 11 && d == 1)
                || (m == 12 && d == 8);
    }

    private static boolean isSemanaGrande2027(LocalDate date) {
        return inRange2027(date, 8, 7, 8, 16);
    }

    private static boolean isNonSchoolPeriod2027(LocalDate date) {
        return inRange2027(date, 1, 1, 1, 10)
                || inRange2027(date, 3, 20, 3, 28)
                || inRange2027(date, 6, 28, 9, 5)
                || inRange2027(date, 12, 24, 12, 31);
    }

    private static boolean isFullNonSchoolWeekWeekday2027(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) return false;
        return inRange2027(date, 1, 4, 1, 8)
                || inRange2027(date, 3, 22, 3, 26)
                || inRange2027(date, 6, 28, 9, 3)
                || inRange2027(date, 12, 27, 12, 31);
    }

    private static boolean isSundayBeforeNonSchoolWeek2027(LocalDate date) {
        if (date.getDayOfWeek() != DayOfWeek.SUNDAY) return false;
        LocalDate next = date.plusDays(1);
        return next.getYear() == 2027 && isFullNonSchoolWeekWeekday2027(next);
    }

    private static boolean isWeekendOrPointHoliday2027(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY || isPointHoliday2027(date);
    }

    private static double baseTier2027(LocalDate date) {
        if (date.getYear() != 2027) return 0.0;
        int m = date.getMonthValue();
        if (m == 7 || m == 8) return 2.0;
        if (isPuente2027(date) || isNonSchoolPeriod2027(date)) return 1.5;
        return 1.0;
    }

    /**
     * Puntos por fecha (compatibilidad).
     */
    public static double getPointsForDate(LocalDate date) {
        return getPointsForDate(date, null, null);
    }

    /**
     * Puntos oficiales por fecha y grupo (usa el turno base del cuadrante).
     */
    public static double getPointsForDate(LocalDate date, ShiftGroup group) {
        if (date == null || group == null) return 0.0;
        return getPointsForDate(date, group, ShiftCalendarEngine.getShift(date, group));
    }

    /**
     * Motor oficial de puntos 2027 según Punto 3.1 (Régimen 6×6: 2 Turnos y 3 Turnos)
     * para los 10 grupos (AN/BN/AP/BP 2T y AN/AP/BN/BP/CN/CP 3T).
     */
    public static double getPointsForDate(LocalDate date, ShiftGroup group, ShiftType effectiveShift) {
        if (date == null || group == null || effectiveShift == null || !effectiveShift.isWorkDay()) {
            return 0.0;
        }
        if (date.getYear() != 2027) {
            return 0.0;
        }
        if (group.isFiveTwoFourThree) {
            return getPointsForDate5243(date, effectiveShift);
        }

        int m = date.getMonthValue();
        int day = date.getDayOfMonth();

        // Nochebuena (24 dic) y Nochevieja (31 dic): M = 1,5 | T = 2,0 | N (3T) = 2,0
        if (m == 12 && (day == 24 || day == 31)) {
            return (effectiveShift == ShiftType.M) ? 1.5 : 2.0;
        }

        // Año Nuevo (1 ene) y Navidad (25 dic): M = 2,0 | T = 1,5 | N (3T: vie 1 ene y sáb 25 dic no lectivos) = 1,5
        if ((m == 1 && day == 1) || (m == 12 && day == 25)) {
            return (effectiveShift == ShiftType.M) ? 2.0 : 1.5;
        }

        // Semana Grande (todos los turnos: M, T y N)
        if (isSemanaGrande2027(date)) {
            return 2.0;
        }

        double pts = 0.0;

        if (!group.isThreeShifts) {
            // RÉGIMEN 6×6 (DOS TURNOS: M / T)
            if (isPuente2027(date)) {
                pts = Math.max(pts, 1.5);
            }
            // Cabalgata de Reyes (5 ene) y Desfile de Carnaval (9 feb)
            if ((m == 1 && day == 5) || (m == 2 && day == 9)) {
                pts = Math.max(pts, 1.5);
            }
            if (isWeekendOrPointHoliday2027(date)) {
                pts = Math.max(pts, baseTier2027(date));
            }
            if (isFullNonSchoolWeekWeekday2027(date)) {
                pts = Math.max(pts, 1.0);
            }
        } else {
            // RÉGIMEN 6×6 (TRES TURNOS: M / T / N)
            // Puentes festivos (todos los turnos, excepto la última noche)
            if (isPuente2027(date) && !(effectiveShift == ShiftType.N && isPuenteLastDay2027(date))) {
                pts = Math.max(pts, 1.5);
            }
            // Cabalgata de Reyes (5 ene) y Desfile de Carnaval (9 feb): tarde
            if (((m == 1 && day == 5) || (m == 2 && day == 9)) && effectiveShift == ShiftType.T) {
                pts = Math.max(pts, 1.5);
            }

            if (effectiveShift == ShiftType.M || effectiveShift == ShiftType.T) {
                if (isWeekendOrPointHoliday2027(date)) {
                    pts = Math.max(pts, baseTier2027(date));
                }
                if (isFullNonSchoolWeekWeekday2027(date)) {
                    pts = Math.max(pts, 1.0);
                }
            } else {
                // TURNO DE NOCHE (N)
                LocalDate next = date.plusDays(1);
                DayOfWeek dow = date.getDayOfWeek();
                // Viernes y víspera de festivo (noche) -> tramo del día siguiente
                if (dow == DayOfWeek.FRIDAY || isPointHoliday2027(next)) {
                    pts = Math.max(pts, baseTier2027(next));
                }
                // Sábados (todos los turnos)
                if (dow == DayOfWeek.SATURDAY) {
                    pts = Math.max(pts, baseTier2027(date));
                }
                // Laborables de semanas completas no lectivas + noche del domingo inmediatamente anterior
                if (isFullNonSchoolWeekWeekday2027(date) || isSundayBeforeNonSchoolWeek2027(date)) {
                    pts = Math.max(pts, 1.0);
                }
            }
        }

        return pts;
    }

    /**
     * Motor oficial de puntos 2027 para Régimen 5×2 - 4×3 (Grupos GA, GB, HA, HB):
     * - 2,0 p (amarillo): viernes en periodos no lectivos (verano y 24/31 dic), Cabalgata (5 ene),
     *   Desfile Carnaval (8 feb), puentes festivos (28 jun, 11 oct, 7 dic) y Semana Grande (9-13 ago).
     * - 1,5 p (azul): viernes lectivos (incl. 8 ene) y laborables de Semana Santa (22-24 mar).
     * - 1,0 p (verde): laborables lunes-jueves de periodos no lectivos (4-7 ene, 24 jun-7 sep, 22-30 dic).
     */
    private static double getPointsForDate5243(LocalDate date, ShiftType effectiveShift) {
        if (date == null || date.getYear() != 2027 || effectiveShift == null || !effectiveShift.isWorkDay()) {
            return 0.0;
        }
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        DayOfWeek dow = date.getDayOfWeek();

        // Extraordinaria actividad (2,0 p · amarillo)
        if ((m == 1 && d == 5)
                || (m == 2 && d == 8)
                || (m == 6 && d == 28)
                || (m == 10 && d == 11)
                || (m == 12 && (d == 7 || d == 24 || d == 31))
                || inRange2027(date, 8, 9, 8, 13)) {
            return 2.0;
        }

        // Semana Santa laborables (22-24 mar): 1,5 p · azul
        if (inRange2027(date, 3, 22, 3, 24)) {
            return 1.5;
        }

        boolean inSummerNonSchool = inRange2027(date, 6, 24, 9, 7);
        boolean inWinterNonSchool = inRange2027(date, 1, 4, 1, 7) || inRange2027(date, 12, 22, 12, 30);

        if (dow == DayOfWeek.FRIDAY) {
            return inSummerNonSchool ? 2.0 : 1.5;
        }

        if (inSummerNonSchool || inWinterNonSchool) {
            return 1.0;
        }

        return 0.0;
    }

    /**
     * Devuelve el motivo breve de provisionalidad de los puntos de una fecha y turno concretos
     * ("Pendiente de programa" para Semana Grande o "Pendiente de BOPA" para tramos escolares 2027–2028),
     * o null si la puntuación de esa fecha/turno ya es fija.
     */
    public static String getProvisionalPointReason(LocalDate date, ShiftType effectiveShift) {
        if (date == null || date.getYear() != 2027) return null;
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        boolean isNight = (effectiveShift == ShiftType.N);

        // Semana Grande 2027 ("Pendiente de programa"):
        // - 7 ago (M/T/N), 8 ago (M/T), 14-15 ago (M/T/N) y 16 ago (M/T) ya son 2,0 fijos en agosto.
        // - 6 ago (N) y 13 ago (N) ya son 2,0 fijos por víspera de sábado de agosto.
        // - 6 ago (M/T), 9-12 ago (M/T/N), 13 ago (M/T), 8 ago (N) y 16 ago (N) dependen del programa.
        if (m == 8) {
            if (d == 6 || d == 13) return isNight ? null : "Pendiente de programa";
            if (d >= 9 && d <= 12) return "Pendiente de programa";
            if (d == 8 || d == 16) return isNight ? "Pendiente de programa" : null;
            return null;
        }

        // Inicio de curso escolar 2027–2028 (1–12 sep)
        if (m == 9 && d >= 1 && d <= 12) return "Pendiente de BOPA";

        // Puente del Pilar (9–12 oct) + noche víspera vie 8 oct en 3T
        if (m == 10 && d == 8 && isNight) return "Pendiente de BOPA";
        if (m == 10 && d >= 9 && d <= 12) return "Pendiente de BOPA";

        // Puente Constitución (7–8 dic; 4–6 dic son fijos en M/T, pero la noche del lun 6 dic en 3T depende del puente)
        if (m == 12 && d == 6 && isNight) return "Pendiente de BOPA";
        if (m == 12 && (d == 7 || d == 8)) return "Pendiente de BOPA";

        // Semana laborable no lectiva de Navidad (27–30 dic) + noche dom 26 dic en 3T
        if (m == 12 && d == 26 && isNight) return "Pendiente de BOPA";
        if (m == 12 && d >= 27 && d <= 30) return "Pendiente de BOPA";

        return null;
    }

    public static String getProvisionalPointReason(LocalDate date) {
        return getProvisionalPointReason(date, null);
    }

    /**
     * Indica si los puntos de una fecha y turno concretos son provisionales.
     */
    public static boolean isProvisionalPointDate(LocalDate date, ShiftType effectiveShift) {
        return getProvisionalPointReason(date, effectiveShift) != null;
    }

    public static boolean isProvisionalPointDate(LocalDate date) {
        return getProvisionalPointReason(date, null) != null;
    }

    /**
     * Formato compacto para la pastilla bajo el turno en el calendario (+1, +1.5, +2).
     */
    public static String formatPointPill(double pts) {
        if (Math.abs(pts - Math.rint(pts)) < 0.001) {
            return "+" + ((int) Math.rint(pts));
        }
        return String.format(Locale.US, "+%.1f", pts);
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
            double pts = getPointsForDate(d, group, shift);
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

            double pts = getPointsForDate(d, group, shift);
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
