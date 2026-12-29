package com.zeustata.calendarioturnos.engine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Motor oficial de festivos nacionales, de Asturias y locales de Gijón.
 * Portado fielmente desde Portal_Policia_Gijon (algoritmo de Pascua + traslados de domingo a lunes).
 */
public final class GijonHolidaysEngine {

    private static final Map<String, String> FIXED_HOLIDAYS = new HashMap<>();

    static {
        FIXED_HOLIDAYS.put("1-1", "Año Nuevo");
        FIXED_HOLIDAYS.put("6-1", "Epifanía del Señor");
        FIXED_HOLIDAYS.put("1-5", "Día del Trabajador");
        FIXED_HOLIDAYS.put("29-6", "San Pedro (Gijón)");
        FIXED_HOLIDAYS.put("15-8", "Asunción de la Virgen");
        FIXED_HOLIDAYS.put("8-9", "Día de Asturias");
        FIXED_HOLIDAYS.put("12-10", "Fiesta Nacional de España");
        FIXED_HOLIDAYS.put("1-11", "Todos los Santos");
        FIXED_HOLIDAYS.put("6-12", "Día de la Constitución");
        FIXED_HOLIDAYS.put("8-12", "Inmaculada Concepción");
        FIXED_HOLIDAYS.put("25-12", "Navidad");
    }

    private GijonHolidaysEngine() {}

    /** Algoritmo gregoriano exacto para calcular el Domingo de Pascua. */
    public static LocalDate calculateEaster(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(year, month, day);
    }

    public static boolean isPatronDay(LocalDate date) {
        return date != null && date.getMonthValue() == 9 && date.getDayOfMonth() == 29;
    }

    public static boolean isDoubleHoliday(LocalDate date) {
        if (date == null) return false;
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        return (m == 12 && d == 25) || (m == 1 && d == 1);
    }

    /** Devuelve el nombre del festivo si la fecha es festivo en Gijón, o null si no lo es. */
    public static String getHolidayName(LocalDate date) {
        if (date == null) return null;
        if (isPatronDay(date)) return "San Miguel (Patrón Policía Local)";
        if (date.getMonthValue() == 12 && date.getDayOfMonth() == 24) return "Nochebuena";
        if (date.getMonthValue() == 12 && date.getDayOfMonth() == 31) return "Nochevieja";
        if (isDoubleHoliday(date)) {
            return date.getMonthValue() == 12 ? "Navidad (Doble festivo)" : "Año Nuevo (Doble festivo)";
        }
        String key = date.getDayOfMonth() + "-" + date.getMonthValue();
        if (FIXED_HOLIDAYS.containsKey(key)) {
            // Si un festivo fijo cae en domingo, el festivo oficial se traslada al lunes siguiente;
            // el domingo cuenta y se muestra como Domingo (evitando contar 2 domingos cuando son 3).
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                return null;
            }
            return FIXED_HOLIDAYS.get(key);
        }

        // Traslado legal de domingo festivo fijo al lunes siguiente (excluyendo dobles festivos 1 ene / 25 dic)
        if (date.getDayOfWeek() == DayOfWeek.MONDAY) {
            LocalDate prevSunday = date.minusDays(1);
            String sunKey = prevSunday.getDayOfMonth() + "-" + prevSunday.getMonthValue();
            if (!isDoubleHoliday(prevSunday) && FIXED_HOLIDAYS.containsKey(sunKey)) {
                return FIXED_HOLIDAYS.get(sunKey) + " (traslado)";
            }
        }

        // Festivos variables basados en Pascua
        LocalDate easter = calculateEaster(date.getYear());
        if (date.equals(easter.minusDays(3))) return "Jueves Santo";
        if (date.equals(easter.minusDays(2))) return "Viernes Santo";
        if (date.equals(easter.minusDays(47))) return "Martes de Carnaval (Antroxu)";

        return null;
    }

    public static boolean isHoliday(LocalDate date) {
        return getHolidayName(date) != null;
    }
}
