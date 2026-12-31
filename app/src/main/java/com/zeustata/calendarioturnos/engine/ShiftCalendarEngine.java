package com.zeustata.calendarioturnos.engine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Motor de cálculo de turnos policiales (2 turnos ciclo 24 días y 3 turnos ciclo 36 días).
 * Portado fielmente desde Portal_Policia_Gijon.
 */
public final class ShiftCalendarEngine {

    public enum ShiftType {
        M("M", "Mañana"),
        T("T", "Tarde"),
        N("N", "Noche"),
        L("D", "Descanso");

        public final String code;
        public final String label;

        ShiftType(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public boolean isWorkDay() {
            return this != L;
        }
    }

    public enum ShiftGroup {
        AN_2TURNOS("AN_2TURNOS", "2 Turnos · AN", false, LocalDate.of(2026, 5, 7)),
        BN_2TURNOS("BN_2TURNOS", "2 Turnos · BN", false, LocalDate.of(2026, 4, 25)),
        AP_2TURNOS("AP_2TURNOS", "2 Turnos · AP", false, LocalDate.of(2026, 5, 1)),
        BP_2TURNOS("BP_2TURNOS", "2 Turnos · BP", false, LocalDate.of(2026, 5, 13)),
        AN_3TURNOS("AN_3TURNOS", "3 Turnos · AN", true, LocalDate.of(2026, 4, 25)),
        AP_3TURNOS("AP_3TURNOS", "3 Turnos · AP", true, LocalDate.of(2026, 5, 1)),
        BN_3TURNOS("BN_3TURNOS", "3 Turnos · BN", true, LocalDate.of(2026, 5, 7)),
        BP_3TURNOS("BP_3TURNOS", "3 Turnos · BP", true, LocalDate.of(2026, 5, 13)),
        CN_3TURNOS("CN_3TURNOS", "3 Turnos · CN", true, LocalDate.of(2026, 5, 19), false),
        CP_3TURNOS("CP_3TURNOS", "3 Turnos · CP", true, LocalDate.of(2026, 5, 25), false),
        GA_5243("GA_5243", "5×2/4×3 · GA", false, LocalDate.of(2027, 1, 4), true),
        GB_5243("GB_5243", "5×2/4×3 · GB", false, LocalDate.of(2027, 1, 4), true),
        HA_5243("HA_5243", "5×2/4×3 · HA", false, LocalDate.of(2027, 1, 4), true),
        HB_5243("HB_5243", "5×2/4×3 · HB", false, LocalDate.of(2027, 1, 4), true);

        public final String id;
        public final String displayName;
        public final boolean isThreeShifts;
        public final LocalDate anchorDate;
        public final boolean isFiveTwoFourThree;

        ShiftGroup(String id, String displayName, boolean isThreeShifts, LocalDate anchorDate) {
            this(id, displayName, isThreeShifts, anchorDate, false);
        }

        ShiftGroup(String id, String displayName, boolean isThreeShifts, LocalDate anchorDate, boolean isFiveTwoFourThree) {
            this.id = id;
            this.displayName = displayName;
            this.isThreeShifts = isThreeShifts;
            this.anchorDate = anchorDate;
            this.isFiveTwoFourThree = isFiveTwoFourThree;
        }

        public static ShiftGroup fromId(String id) {
            for (ShiftGroup g : values()) {
                if (g.id.equals(id)) return g;
            }
            return AN_3TURNOS;
        }
    }

    public static final class ShiftStats {
        public int mornings;
        public int afternoons;
        public int nights;
        public int offDays;
        public int workedSaturdays;
        public int workedSundays;
        public int workedHolidays;
        public int workedHolidaysOrSundays;

        public int getTotalWorked() {
            return mornings + afternoons + nights;
        }
    }

    public static final class DayStreakInfo {
        public final ShiftType shift;
        public final int dayInStreak;
        public final int totalStreakDays;
        public final int daysUntilChange;
        public final ShiftType nextShift;
        public final LocalDate nextChangeDate;

        public DayStreakInfo(ShiftType shift, int dayInStreak, int totalStreakDays,
                             int daysUntilChange, ShiftType nextShift, LocalDate nextChangeDate) {
            this.shift = shift;
            this.dayInStreak = dayInStreak;
            this.totalStreakDays = totalStreakDays;
            this.daysUntilChange = daysUntilChange;
            this.nextShift = nextShift;
            this.nextChangeDate = nextChangeDate;
        }
    }

    public static DayStreakInfo getStreakInfo(LocalDate date, ShiftGroup group) {
        ShiftType current = getShift(date, group);
        int back = 0;
        while (back < 36 && getShift(date.minusDays(back + 1), group) == current) {
            back++;
        }
        int forward = 0;
        while (forward < 36 && getShift(date.plusDays(forward + 1), group) == current) {
            forward++;
        }
        int dayInStreak = back + 1;
        int total = back + 1 + forward;
        int daysUntilChange = forward + 1;
        LocalDate nextDate = date.plusDays(daysUntilChange);
        ShiftType nextShift = getShift(nextDate, group);
        return new DayStreakInfo(current, dayInStreak, total, daysUntilChange, nextShift, nextDate);
    }

    private ShiftCalendarEngine() {}

    private static boolean isOfficialDayOffFor5243(LocalDate date) {
        if (!GijonHolidaysEngine.isHoliday(date)) return false;
        if (GijonHolidaysEngine.isPatronDay(date)) return false;
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        if (m == 12 && (d == 24 || d == 31)) return false;
        return true;
    }

    public static ShiftType getShift(LocalDate date, ShiftGroup group) {
        if (date == null || group == null) return ShiftType.L;
        if (group.isFiveTwoFourThree) {
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY || isOfficialDayOffFor5243(date)) {
                return ShiftType.L;
            }
            long diffDays = ChronoUnit.DAYS.between(group.anchorDate, date);
            long weekIdx = Math.floorDiv(diffDays, 7L);
            int pos4 = (int) Math.floorMod(weekIdx, 4L);
            boolean isG = (group == ShiftGroup.GA_5243 || group == ShiftGroup.GB_5243);
            if (dow == DayOfWeek.FRIDAY) {
                boolean worksFriday = isG ? (pos4 % 2 == 1) : (pos4 % 2 == 0);
                if (!worksFriday) return ShiftType.L;
            }
            boolean isFirstHalf = (pos4 < 2);
            boolean isSubA = (group == ShiftGroup.GA_5243 || group == ShiftGroup.HA_5243);
            return isSubA
                    ? (isFirstHalf ? ShiftType.M : ShiftType.T)
                    : (isFirstHalf ? ShiftType.T : ShiftType.M);
        }
        long diffDays = ChronoUnit.DAYS.between(group.anchorDate, date);
        if (group.isThreeShifts) {
            int cycleDay = (int) (((diffDays % 36) + 36) % 36);
            if (cycleDay <= 5) return ShiftType.M;
            if (cycleDay <= 11) return ShiftType.L;
            if (cycleDay <= 17) return ShiftType.N;
            if (cycleDay <= 23) return ShiftType.L;
            if (cycleDay <= 29) return ShiftType.T;
            return ShiftType.L;
        } else {
            int cycleDay = (int) (((diffDays % 24) + 24) % 24);
            if (cycleDay <= 5) return ShiftType.M;
            if (cycleDay <= 11) return ShiftType.L;
            if (cycleDay <= 17) return ShiftType.T;
            return ShiftType.L;
        }
    }

    public static ShiftType getEffectiveShift(LocalDate date, ShiftGroup group, Map<String, ShiftType> overrides) {
        if (overrides != null && date != null) {
            ShiftType ov = overrides.get(date.toString());
            if (ov != null) return ov;
        }
        return getShift(date, group);
    }

    public static ShiftStats computeMonthStats(int year, int month, ShiftGroup group) {
        return computeMonthStats(year, month, group, null);
    }

    public static ShiftStats computeMonthStats(int year, int month, ShiftGroup group, Map<String, ShiftType> overrides) {
        ShiftStats stats = new ShiftStats();
        LocalDate start = LocalDate.of(year, month, 1);
        int days = start.lengthOfMonth();
        for (int d = 1; d <= days; d++) {
            accumulate(stats, LocalDate.of(year, month, d), group, overrides);
        }
        return stats;
    }

    public static ShiftStats computeYearStats(int year, ShiftGroup group) {
        return computeYearStats(year, group, null);
    }

    public static ShiftStats computeYearStats(int year, ShiftGroup group, Map<String, ShiftType> overrides) {
        ShiftStats stats = new ShiftStats();
        LocalDate d = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);
        while (!d.isAfter(end)) {
            accumulate(stats, d, group, overrides);
            d = d.plusDays(1);
        }
        return stats;
    }

    private static void accumulate(ShiftStats stats, LocalDate date, ShiftGroup group, Map<String, ShiftType> overrides) {
        ShiftType shift = getEffectiveShift(date, group, overrides);
        switch (shift) {
            case M: stats.mornings++; break;
            case T: stats.afternoons++; break;
            case N: stats.nights++; break;
            case L: stats.offDays++; break;
        }
        if (shift.isWorkDay()) {
            boolean isHoliday = GijonHolidaysEngine.isHoliday(date);
            DayOfWeek dow = date.getDayOfWeek();
            if (isHoliday) {
                stats.workedHolidays++;
                stats.workedHolidaysOrSundays++;
            } else if (dow == DayOfWeek.SUNDAY) {
                stats.workedSundays++;
                stats.workedHolidaysOrSundays++;
            } else if (dow == DayOfWeek.SATURDAY) {
                stats.workedSaturdays++;
            }
        }
    }
}
