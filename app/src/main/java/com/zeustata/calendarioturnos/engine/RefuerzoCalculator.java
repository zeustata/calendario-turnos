package com.zeustata.calendarioturnos.engine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Motor de cálculo de Refuerzos y Prolongaciones (2027+).
 * En 2026 y años anteriores no se calculan importes ni puntos.
 *
 * Protocolo de variables en refuerzos (R/RN/RF/RE, excluye PR):
 * - En servicios extraordinarios se cobra turnicidad (Noche o Tarde), NO festividad (ya incluida en el 2×).
 * - Nocturnidad (22:00-07:00): >= 5 h -> 33,27 € | 1 h a < 5 h -> 16,63 € | < 1 h -> 8,32 €
 * - Plus de tarde (15:00-22:00): >= 5 h -> 16,63 € | 1 h a < 5 h -> 8,32 € | < 1 h -> 4,16 €
 * - Si un refuerzo pisa ambas franjas, se aplica la turnicidad de mayor importe (en empate, la de más minutos).
 */
public final class RefuerzoCalculator {

    public static final String CODE_AUTO = "R";
    public static final String CODE_NORMAL = "RN";
    public static final String CODE_FESTIVO = "RF";
    public static final String CODE_ESP = "RE";
    public static final String CODE_PROLONG = "PR";

    public static final int MIN_ACTIVE_YEAR = 2027;

    public static final double BASE_HOURLY_RATE_2027 = 17.17;
    public static final double NIGHT_FULL_2027 = 33.27;
    public static final double NIGHT_HALF_2027 = 16.63;
    public static final double NIGHT_UNDER_1H_2027 = 8.32;
    public static final double AFTERNOON_FULL_2027 = 16.63;
    public static final double AFTERNOON_HALF_2027 = 8.32;
    public static final double AFTERNOON_UNDER_1H_2027 = 4.16;

    private RefuerzoCalculator() {
    }

    public static final class Result {
        public final boolean active;
        public final int totalMinutes;
        public final int minutesAt10;
        public final int minutesAt15;
        public final int minutesAt20;
        public final int nightMinutes;
        public final int afternoonMinutes;
        public final int festiveMinutes;
        public final double equivalentHours;
        public final double hoursAmount;
        public final double nightVariableAmount;
        public final String nightVariableLabel;
        public final double afternoonVariableAmount;
        public final String afternoonVariableLabel;
        public final double festiveVariableAmount;
        public final String festiveVariableLabel;
        public final double totalAmount;
        public final double points;

        Result(boolean active,
               int totalMinutes,
               int minutesAt10,
               int minutesAt15,
               int minutesAt20,
               int nightMinutes,
               int afternoonMinutes,
               int festiveMinutes,
               double equivalentHours,
               double hoursAmount,
               double nightVariableAmount,
               String nightVariableLabel,
               double afternoonVariableAmount,
               String afternoonVariableLabel,
               double festiveVariableAmount,
               String festiveVariableLabel,
               double points) {
            this.active = active;
            this.totalMinutes = totalMinutes;
            this.minutesAt10 = minutesAt10;
            this.minutesAt15 = minutesAt15;
            this.minutesAt20 = minutesAt20;
            this.nightMinutes = nightMinutes;
            this.afternoonMinutes = afternoonMinutes;
            this.festiveMinutes = festiveMinutes;
            this.equivalentHours = equivalentHours;
            this.hoursAmount = hoursAmount;
            this.nightVariableAmount = nightVariableAmount;
            this.nightVariableLabel = nightVariableLabel;
            this.afternoonVariableAmount = afternoonVariableAmount;
            this.afternoonVariableLabel = afternoonVariableLabel;
            this.festiveVariableAmount = festiveVariableAmount;
            this.festiveVariableLabel = festiveVariableLabel;
            this.totalAmount = hoursAmount + nightVariableAmount + afternoonVariableAmount + festiveVariableAmount;
            this.points = points;
        }
    }

    /**
     * Formatea una duración en minutos como "X h", "X h Y min" o "Y min".
     */
    public static String formatDuration(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        if (h > 0 && m > 0) return h + " h " + m + " min";
        if (h > 0) return h + " h";
        return m + " min";
    }

    /**
     * Parsea "HH:mm-HH:mm" en un array {startMinutes, endMinutes}, o null si no es válido.
     */
    public static int[] parseTimeRange(String range) {
        if (range == null) return null;
        String[] parts = range.split("-");
        if (parts.length != 2) return null;
        int start = parseMinutes(parts[0].trim());
        int end = parseMinutes(parts[1].trim());
        if (start < 0 || end < 0) return null;
        return new int[]{start, end};
    }

    public static String formatTime(int minutesOfDay) {
        int m = ((minutesOfDay % 1440) + 1440) % 1440;
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    private static int parseMinutes(String hhmm) {
        String[] p = hhmm.split(":");
        if (p.length != 2) return -1;
        try {
            int h = Integer.parseInt(p[0]);
            int m = Integer.parseInt(p[1]);
            if (h < 0 || h > 23 || m < 0 || m > 59) return -1;
            return h * 60 + m;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static boolean isSpecialDay(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY
                || dow == DayOfWeek.SUNDAY
                || GijonHolidaysEngine.isHoliday(date);
    }

    public static Result calculate(LocalDate date, String code, int startMinutes, int endMinutes) {
        return calculate(date, code, startMinutes, endMinutes, null);
    }

    public static Result calculate(LocalDate date, String code, int startMinutes, int endMinutes,
                                   ShiftCalendarEngine.ShiftGroup group) {
        if (date == null || code == null || date.getYear() < MIN_ACTIVE_YEAR) {
            return new Result(false, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, "", 0.0, "", 0.0, "", 0.0);
        }
        int start = Math.max(0, Math.min(1439, startMinutes));
        int end = Math.max(0, Math.min(1439, endMinutes));
        if (end == start) {
            return new Result(false, 0, 0, 0, 0, 0, 0, 0, 0.0, 0.0, 0.0, "", 0.0, "", 0.0, "", 0.0);
        }
        if (end < start) {
            end += 1440;
        }
        int totalMinutes = end - start;

        int min10 = 0;
        int min15 = 0;
        int min20 = 0;
        int nightMin = 0;
        int afternoonMin = 0;
        int festiveMin = 0;

        boolean isProlong = CODE_PROLONG.equals(code);
        boolean isEsp = CODE_ESP.equals(code);

        for (int i = 0; i < totalMinutes; i++) {
            int absMin = start + i;
            int dayOffset = absMin / 1440;
            int minOfDay = absMin % 1440;
            int hour = minOfDay / 60;
            LocalDate currentDate = date.plusDays(dayOffset);
            boolean specialDay = isSpecialDay(currentDate);

            if (isProlong) {
                min10++;
            } else if (isEsp || specialDay) {
                min20++;
            } else {
                min15++;
            }

            if (!isProlong) {
                if (hour >= 22 || hour < 7) {
                    nightMin++;
                } else if (hour >= 15) {
                    afternoonMin++;
                }
                if (specialDay) {
                    festiveMin++;
                }
            }
        }

        double equivHours = (min10 * 1.0 + min15 * 1.5 + min20 * 2.0) / 60.0;
        double hoursAmount = equivHours * BASE_HOURLY_RATE_2027;

        double nightVar = 0.0;
        String nightLabel = "";
        if (!isProlong && nightMin > 0) {
            if (nightMin >= 300) {
                nightVar = NIGHT_FULL_2027;
                nightLabel = "Nocturnidad";
            } else if (nightMin >= 60) {
                nightVar = NIGHT_HALF_2027;
                nightLabel = "Media nocturnidad";
            } else {
                nightVar = NIGHT_UNDER_1H_2027;
                nightLabel = "Nocturnidad <1 h";
            }
        }

        double afternoonVar = 0.0;
        String afternoonLabel = "";
        if (!isProlong && afternoonMin > 0) {
            if (afternoonMin >= 300) {
                afternoonVar = AFTERNOON_FULL_2027;
                afternoonLabel = "Plus de tarde";
            } else if (afternoonMin >= 60) {
                afternoonVar = AFTERNOON_HALF_2027;
                afternoonLabel = "Medio plus de tarde";
            } else {
                afternoonVar = AFTERNOON_UNDER_1H_2027;
                afternoonLabel = "Plus de tarde <1 h";
            }
        }

        // Si un refuerzo pisa tarde y noche, se cobra una sola turnicidad (la mayor; en empate, la de más minutos)
        if (nightVar > 0 && afternoonVar > 0) {
            if (afternoonVar > nightVar || (Math.abs(afternoonVar - nightVar) < 0.001 && afternoonMin > nightMin)) {
                nightVar = 0.0;
                nightLabel = "";
            } else {
                afternoonVar = 0.0;
                afternoonLabel = "";
            }
        }

        // En servicios extraordinarios NO se cobra variable de festivo (ya va incluida en el 2x)
        double festiveVar = 0.0;
        String festiveLabel = "";

        double points;
        if (isProlong) {
            if (totalMinutes <= 30) points = 0.0;
            else if (totalMinutes <= 60) points = 0.5;
            else points = 1.0;
        } else {
            // Punto 3.1: jornada extraordinaria estrictamente superior a 4 h (> 240 min):
            // 1,0 p en 6×6 y 2,0 p en 5×2-4×3 (Grupos G/H)
            double extraPts = (group != null && group.isFiveTwoFourThree) ? 2.0 : 1.0;
            points = (totalMinutes > 240) ? extraPts : 0.0;
        }

        return new Result(
                true, totalMinutes, min10, min15, min20, nightMin, afternoonMin, festiveMin,
                equivHours, hoursAmount, nightVar, nightLabel, afternoonVar, afternoonLabel, festiveVar, festiveLabel, points);
    }
}
