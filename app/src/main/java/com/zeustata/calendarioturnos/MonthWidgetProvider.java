package com.zeustata.calendarioturnos;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.widget.RemoteViews;

import com.zeustata.calendarioturnos.engine.GijonHolidaysEngine;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Widget mensual local 4x4 (redimensionable):
 * - Mes completo L-D con navegación ‹ / › entre meses (sin productividades ni puntos).
 * - Sincronizado con el grupo activo, cambios manuales de turno y ausencias (V, AP, BL, B, L).
 */
public class MonthWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_PREV_MONTH = "com.zeustata.calendarioturnos.WIDGET_PREV_MONTH";
    public static final String ACTION_NEXT_MONTH = "com.zeustata.calendarioturnos.WIDGET_NEXT_MONTH";
    public static final String ACTION_GO_TODAY = "com.zeustata.calendarioturnos.WIDGET_GO_TODAY";

    private static final String PREFS_NAME = "calendario_turnos_prefs";
    private static final String KEY_GROUP = "selected_group";
    private static final String KEY_ABSENCES = "day_absences_map";
    private static final String KEY_REFUERZOS = "day_refuerzos";
    private static final String KEY_JUICIOS = "day_juicios";
    private static final String KEY_SHIFT_OVERRIDES = "day_shift_overrides";
    private static final String KEY_WIDGET_MONTH_PREFIX = "widget_month_";
    private static final YearMonth MIN_MONTH = YearMonth.of(2026, 1);

    private static final String[] MONTH_NAMES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private static final int[] ROW_IDS = {
            R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2,
            R.id.widget_row_3, R.id.widget_row_4, R.id.widget_row_5
    };

    public static void refreshAll(Context context) {
        if (context == null) return;
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, MonthWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            for (int id : ids) {
                updateWidget(context, mgr, id);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateWidget(context, appWidgetManager, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (action == null) return;

        if (Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            refreshAll(context);
            return;
        }

        int appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return;

        if (ACTION_PREV_MONTH.equals(action) || ACTION_NEXT_MONTH.equals(action) || ACTION_GO_TODAY.equals(action)) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            YearMonth nowYm = YearMonth.now();
            YearMonth target;
            if (ACTION_GO_TODAY.equals(action)) {
                target = nowYm;
            } else {
                YearMonth current = getWidgetMonth(prefs, appWidgetId);
                target = ACTION_PREV_MONTH.equals(action) ? current.minusMonths(1) : current.plusMonths(1);
                if (target.isBefore(MIN_MONTH)) {
                    target = MIN_MONTH;
                }
            }
            // Si el usuario está en el mes en curso, eliminar la clave fija para que avance solo al cambiar de mes
            SharedPreferences.Editor ed = prefs.edit();
            if (target.equals(nowYm)) {
                ed.remove(KEY_WIDGET_MONTH_PREFIX + appWidgetId);
            } else {
                ed.putString(KEY_WIDGET_MONTH_PREFIX + appWidgetId, target.toString());
            }
            ed.apply();
            updateWidget(context, AppWidgetManager.getInstance(context), appWidgetId);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        SharedPreferences.Editor ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        for (int id : appWidgetIds) {
            ed.remove(KEY_WIDGET_MONTH_PREFIX + id);
        }
        ed.apply();
    }

    private static YearMonth getWidgetMonth(SharedPreferences prefs, int appWidgetId) {
        String raw = prefs.getString(KEY_WIDGET_MONTH_PREFIX + appWidgetId, null);
        if (raw != null) {
            try {
                YearMonth parsed = YearMonth.parse(raw);
                return parsed.isBefore(MIN_MONTH) ? MIN_MONTH : parsed;
            } catch (Exception ignored) {}
        }
        YearMonth now = YearMonth.now();
        return now.isBefore(MIN_MONTH) ? MIN_MONTH : now;
    }

    private static Map<String, String> loadStringMap(SharedPreferences prefs, String baseKey, ShiftGroup group) {
        Map<String, String> map = new HashMap<>();
        Set<String> saved = prefs.getStringSet(baseKey + "_" + group.id, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    map.put(entry.substring(0, sep), entry.substring(sep + 1));
                }
            }
        }
        return map;
    }

    private static Map<String, String> loadAbsences(SharedPreferences prefs, ShiftGroup group) {
        return loadStringMap(prefs, KEY_ABSENCES, group);
    }

    private static Map<String, ShiftType> loadShiftOverrides(SharedPreferences prefs, ShiftGroup group) {
        Map<String, ShiftType> map = new HashMap<>();
        Set<String> saved = prefs.getStringSet(KEY_SHIFT_OVERRIDES + "_" + group.id, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    try {
                        map.put(entry.substring(0, sep), ShiftType.valueOf(entry.substring(sep + 1)));
                    } catch (Exception ignored) {}
                }
            }
        }
        return map;
    }

    private static PendingIntent buildActionIntent(Context context, int appWidgetId, String action, int requestCode) {
        Intent intent = new Intent(context, MonthWidgetProvider.class);
        intent.setAction(action);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static void updateWidget(Context context, AppWidgetManager mgr, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ShiftGroup group = ShiftGroup.fromId(prefs.getString(KEY_GROUP, ShiftGroup.AN_3TURNOS.id));
        YearMonth ym = getWidgetMonth(prefs, appWidgetId);
        LocalDate today = LocalDate.now();
        Map<String, String> absences = loadAbsences(prefs, group);
        Map<String, String> refuerzos = loadStringMap(prefs, KEY_REFUERZOS, group);
        Map<String, String> juicios = loadStringMap(prefs, KEY_JUICIOS, group);
        Map<String, ShiftType> overrides = loadShiftOverrides(prefs, group);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_month);

        ShiftType todayShift = ShiftCalendarEngine.getEffectiveShift(today, group, overrides);
        views.setInt(R.id.widget_root, "setBackgroundResource", getRootBgRes(todayShift));

        String shortGroup = group.displayName
                .replace("2 Turnos · ", "2T · ")
                .replace("3 Turnos · ", "3T · ");
        views.setTextViewText(R.id.widget_month_title, MONTH_NAMES[ym.getMonthValue() - 1] + " " + ym.getYear());
        views.setTextViewText(R.id.widget_group_badge, shortGroup);

        int baseReq = appWidgetId * 10;
        views.setOnClickPendingIntent(R.id.widget_btn_prev, buildActionIntent(context, appWidgetId, ACTION_PREV_MONTH, baseReq + 1));
        views.setOnClickPendingIntent(R.id.widget_btn_next, buildActionIntent(context, appWidgetId, ACTION_NEXT_MONTH, baseReq + 2));
        views.setOnClickPendingIntent(R.id.widget_title_wrap, buildActionIntent(context, appWidgetId, ACTION_GO_TODAY, baseReq + 3));

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                context, baseReq + 4, openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_grid, openPi);

        int firstOffset = ym.atDay(1).getDayOfWeek().getValue() - 1; // Lunes = 0
        int daysInMonth = ym.lengthOfMonth();

        for (int row = 0; row < 6; row++) {
            views.removeAllViews(ROW_IDS[row]);
            for (int col = 0; col < 7; col++) {
                int idx = row * 7 + col;
                int dayNum = idx - firstOffset + 1;
                RemoteViews cell = new RemoteViews(context.getPackageName(), R.layout.widget_month_cell);

                if (dayNum < 1 || dayNum > daysInMonth) {
                    LocalDate adjDate = ym.atDay(1).plusDays(dayNum - 1);
                    ShiftType adjShift = ShiftCalendarEngine.getEffectiveShift(adjDate, group, overrides);
                    cell.setViewVisibility(R.id.wcell_bg, View.VISIBLE);
                    cell.setImageViewResource(R.id.wcell_bg, R.drawable.bg_wcell_adjacent);
                    cell.setViewVisibility(R.id.wcell_day, View.VISIBLE);
                    cell.setTextViewText(R.id.wcell_day, String.valueOf(adjDate.getDayOfMonth()));
                    cell.setTextColor(R.id.wcell_day, Color.parseColor("#80CBD5E1"));
                    cell.setViewVisibility(R.id.wcell_shift, View.VISIBLE);
                    cell.setTextViewText(R.id.wcell_shift, adjShift.code);
                    cell.setInt(R.id.wcell_shift, "setBackgroundResource", 0);
                    cell.setTextColor(R.id.wcell_shift, Color.parseColor("#66E2E8F0"));
                    cell.setViewVisibility(R.id.wcell_abs, View.GONE);
                    cell.setViewVisibility(R.id.wcell_border, View.GONE);
                } else {
                    LocalDate date = ym.atDay(dayNum);
                    ShiftType shift = ShiftCalendarEngine.getEffectiveShift(date, group, overrides);
                    String absCode = absences.get(date.toString());
                    String refCode = refuerzos.get(date.toString());
                    String juiCode = juicios.get(date.toString());
                    boolean isToday = date.equals(today);
                    boolean isPatron = GijonHolidaysEngine.isPatronDay(date);
                    String holidayName = GijonHolidaysEngine.getHolidayName(date);
                    boolean isHoliday = holidayName != null;
                    boolean isDoubleHol = isHoliday && GijonHolidaysEngine.isDoubleHoliday(date);
                    DayOfWeek dow = date.getDayOfWeek();

                    cell.setViewVisibility(R.id.wcell_bg, View.VISIBLE);
                    cell.setImageViewResource(R.id.wcell_bg, isPatron ? R.drawable.bg_wcell_patron : getShiftBgRes(shift));

                    String dayText = dayNum + (isPatron ? "★" : (isDoubleHol ? "★★" : (isHoliday ? "★" : "")));
                    cell.setTextViewText(R.id.wcell_day, dayText);
                    cell.setTextColor(R.id.wcell_day, isPatron
                            ? Color.parseColor("#FEF08A")
                            : getDayNumberColor(shift, dow, isHoliday));

                    cell.setViewVisibility(R.id.wcell_abs, View.GONE);
                    if (refCode != null && !"PR".equals(refCode)) {
                        String refLabel = ("RN".equals(refCode) || "RF".equals(refCode)) ? "R" : refCode;
                        cell.setTextViewText(R.id.wcell_shift, refLabel);
                        cell.setInt(R.id.wcell_shift, "setBackgroundResource", R.drawable.bg_wcell_ref);
                        cell.setTextColor(R.id.wcell_shift, Color.WHITE);
                    } else if (absCode != null) {
                        cell.setTextViewText(R.id.wcell_shift, absCode);
                        cell.setInt(R.id.wcell_shift, "setBackgroundResource", getAbsenceBgRes(absCode));
                        cell.setTextColor(R.id.wcell_shift, "V".equals(absCode) ? Color.parseColor("#0F172A") : Color.WHITE);
                    } else if ("PR".equals(refCode)) {
                        cell.setTextViewText(R.id.wcell_shift, shift.code + "+PR");
                        cell.setInt(R.id.wcell_shift, "setBackgroundResource", R.drawable.bg_wcell_ref);
                        cell.setTextColor(R.id.wcell_shift, Color.WHITE);
                    } else if (juiCode != null) {
                        cell.setTextViewText(R.id.wcell_shift, shift.code + "·" + juiCode);
                        cell.setInt(R.id.wcell_shift, "setBackgroundResource", R.drawable.bg_wcell_jui);
                        cell.setTextColor(R.id.wcell_shift, Color.WHITE);
                    } else {
                        cell.setTextViewText(R.id.wcell_shift, shift.code);
                        cell.setInt(R.id.wcell_shift, "setBackgroundResource", 0);
                        cell.setTextColor(R.id.wcell_shift, isPatron ? Color.WHITE : getShiftTextColor(shift));
                    }

                    if (isToday) {
                        cell.setViewVisibility(R.id.wcell_border, View.VISIBLE);
                        cell.setImageViewResource(R.id.wcell_border, R.drawable.bg_wcell_border_today);
                    } else if (isHoliday) {
                        cell.setViewVisibility(R.id.wcell_border, View.VISIBLE);
                        cell.setImageViewResource(R.id.wcell_border, R.drawable.bg_wcell_border_holiday);
                    } else {
                        cell.setViewVisibility(R.id.wcell_border, View.GONE);
                    }
                }
                views.addView(ROW_IDS[row], cell);
            }
        }

        mgr.updateAppWidget(appWidgetId, views);
    }

    private static int getRootBgRes(ShiftType shift) {
        switch (shift) {
            case M: return R.drawable.bg_widget_root_m;
            case T: return R.drawable.bg_widget_root_t;
            case N: return R.drawable.bg_widget_root_n;
            default: return R.drawable.bg_widget_root;
        }
    }

    private static int getShiftBgRes(ShiftType shift) {
        switch (shift) {
            case M: return R.drawable.bg_wcell_m;
            case T: return R.drawable.bg_wcell_t;
            case N: return R.drawable.bg_wcell_n;
            default: return R.drawable.bg_wcell_d;
        }
    }

    private static int getShiftTextColor(ShiftType shift) {
        if (!shift.isWorkDay()) {
            return Color.parseColor("#0F172A");
        }
        return Color.WHITE;
    }

    private static int getDayNumberColor(ShiftType shift, DayOfWeek dow, boolean isHoliday) {
        boolean isOff = !shift.isWorkDay();
        if (isHoliday) return isOff ? Color.parseColor("#B45309") : Color.parseColor("#FDE047");
        if (dow == DayOfWeek.SUNDAY) return Color.parseColor("#FF1744");
        if (dow == DayOfWeek.SATURDAY) return isOff ? Color.parseColor("#EA580C") : Color.parseColor("#FF9100");
        return isOff ? Color.parseColor("#1E293B") : Color.parseColor("#F8FAFC");
    }

    private static int getAbsenceBgRes(String code) {
        if ("V".equals(code)) return R.drawable.bg_wcell_abs_v;
        if ("AP".equals(code)) return R.drawable.bg_wcell_abs_ap;
        if ("BL".equals(code)) return R.drawable.bg_wcell_abs_bl;
        if ("B".equals(code)) return R.drawable.bg_wcell_abs_b;
        return R.drawable.bg_wcell_abs_l;
    }
}
