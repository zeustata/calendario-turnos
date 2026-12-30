package com.zeustata.calendarioturnos;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.zeustata.calendarioturnos.engine.AnnualPdfExporter;
import com.zeustata.calendarioturnos.engine.AppUpdateManager;
import com.zeustata.calendarioturnos.engine.GijonHolidaysEngine;
import com.zeustata.calendarioturnos.engine.LocalBackupManager;
import com.zeustata.calendarioturnos.engine.LocalBackupManager.ParsedBackup;
import com.zeustata.calendarioturnos.engine.PayAndPointsEngine;
import com.zeustata.calendarioturnos.engine.PayAndPointsEngine.PaySummary;
import com.zeustata.calendarioturnos.engine.PayAndPointsEngine.YearRates;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.DayStreakInfo;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftStats;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;
import com.zeustata.calendarioturnos.ui.AmbientParticlesView;
import com.zeustata.calendarioturnos.ui.GyroGlassController;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "calendario_turnos_prefs";
    private static final String KEY_GROUP = "selected_group";
    private static final String KEY_UNCHECKED_POINTS = "unchecked_point_dates";
    private static final String KEY_LAST_CHANGELOG_VERSION = "last_changelog_prompt_version";
    private static final String CURRENT_CHANGELOG_PROMPT_VERSION = "0.7.24";
    private static final String MONEY_PIN_SHA256 = "1390be8dcd7a201c1d032cd0a4740e39f3cbd5216c54d0ea2c7f888685a06eec";
    private static final String KEY_ONBOARDING_SEEN = "has_seen_onboarding_v1";
    private static final String TUTORIAL_VIDEO_URL = "https://zeustata.github.io/calendario-turnos/tutorial.html";
    private static final String KEY_ABSENCES = "day_absences_map";
    private static final String KEY_REFUERZOS = "day_refuerzos";
    private static final String KEY_REFUERZO_TIMES = "day_refuerzo_times";
    private static final String KEY_JUICIOS = "day_juicios";
    private static final String KEY_SHIFT_OVERRIDES = "day_shift_overrides";
    private static final String REF_AUTO = "R";
    private static final String REF_NORMAL = "RN";
    private static final String REF_FESTIVO = "RF";
    private static final String REF_ESP = "RE";
    private static final String REF_PROLONG = "PR";
    private static final String JUI_COBRAR = "JC";
    private static final String JUI_HORAS = "JH";
    private static final double JUICIO_RATE_2026 = 46.51;
    private static final double JUICIO_RATE_2027 = 48.84;
    private static final int JUICIO_HOURS = 8;
    private static final String SHIFT_M = "SHIFT_M";
    private static final String SHIFT_T = "SHIFT_T";
    private static final String SHIFT_N = "SHIFT_N";
    private static final String SHIFT_D = "SHIFT_D";
    private static final String ABS_V = "V";
    private static final String ABS_AP = "AP";
    private static final String ABS_BL = "BL";
    private static final String ABS_B = "B";
    private static final String ABS_L = "L";
    private static final String ABS_CLEAR = "";
    private static final String[] MONTH_NAMES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };
    private static final String[] WEEKDAYS = {"L", "M", "X", "J", "V", "S", "D"};

    private ShiftGroup currentGroup;
    private YearMonth currentMonth;
    private LocalDate selectedDate;
    private LocalDate lastKnownToday;
    private boolean showYearStats = false;
    private boolean isEditingAbsences = false;
    private boolean hasPendingUpdate = false;
    private String selectedAbsenceCode = ABS_V;

    private TextView tvVersion;
    private TextView btnGroupSelector;
    private TextView btnEditAbsences;
    private LinearLayout llAbsenceEditor;
    private TextView btnAbsV;
    private TextView btnAbsAp;
    private TextView btnAbsBl;
    private TextView btnAbsB;
    private TextView btnAbsL;
    private TextView btnAbsClear;
    private TextView tvAbsenceModeHint;
    private View cardHeroToday;
    private View heroLiveDot;
    private GyroGlassController gyroGlassController;
    private TextView tvHeroKicker;
    private TextView tvHeroShift;
    private TextView tvHeroBadge;
    private TextView tvHeroStreak;
    private TextView tvMonthTitle;
    private TextView tvDayDetail;
    private TextView tvStatsTitle;
    private LinearLayout llWeekdays;
    private LinearLayout llCalendarGrid;
    private LinearLayout llKpiRow1;
    private LinearLayout llKpiRow2;
    private TextView tvPayTotal;
    private TextView btnToggleMoneyEye;
    private boolean moneyUnlocked = false;
    private TextView tvPayBreakdown;
    private LinearLayout llPayBar;
    private LinearLayout llPayRows;
    private View llPaySummary;
    private View rootContainer;
    private AmbientParticlesView ambientParticles;
    private ScrollView rootScroll;
    private View todayCellView;
    private final Map<String, String> dayAbsences = new HashMap<>();
    private final Map<String, String> dayRefuerzos = new HashMap<>();
    private final Map<String, String> dayRefuerzoTimes = new HashMap<>();
    private final Map<String, String> dayJuicios = new HashMap<>();
    private final Map<String, ShiftType> dayShiftOverrides = new HashMap<>();
    private TextView btnShiftM, btnShiftT, btnShiftN, btnShiftD;
    private final List<ValueAnimator> activePulseAnimators = new ArrayList<>();
    private final List<ValueAnimator> heroAnimators = new ArrayList<>();
    private ActivityResultLauncher<Intent> createBackupLauncher;
    private ActivityResultLauncher<Intent> openBackupLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(false);
            insetsController.setAppearanceLightNavigationBars(false);
        }

        rootContainer = findViewById(R.id.root_container);
        ambientParticles = findViewById(R.id.ambient_particles);
        rootScroll = findViewById(R.id.root_scroll);
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(rootScroll);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        currentGroup = ShiftGroup.fromId(prefs.getString(KEY_GROUP, ShiftGroup.AN_3TURNOS.id));
        loadAbsences(prefs);
        loadRefuerzos(prefs);
        loadRefuerzoTimes(prefs);
        loadJuicios(prefs);
        loadShiftOverrides(prefs);
        LocalDate today = LocalDate.now();
        lastKnownToday = today;
        currentMonth = YearMonth.from(today);
        selectedDate = today;

        TextView tvAppTitle = findViewById(R.id.tv_app_title);
        applyPoliceTitleGradient(tvAppTitle);

        tvVersion = findViewById(R.id.tv_version);
        tvVersion.setOnClickListener(v -> {
            hapticTick(v);
            if (hasPendingUpdate) {
                AppUpdateManager.checkForUpdates(this, true, info -> showUpdateBadge(tvVersion));
            } else {
                showChangelogBottomSheet();
                AppUpdateManager.checkForUpdates(this, false, info -> showUpdateBadge(tvVersion));
            }
        });
        tvVersion.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed()) {
                String seen = prefs.getString(KEY_LAST_CHANGELOG_VERSION, "");
                boolean seenOnboarding = prefs.getBoolean(KEY_ONBOARDING_SEEN, false);
                if (!seenOnboarding && seen.isEmpty()) {
                    launchOnboardingTour(true);
                } else if (!CURRENT_CHANGELOG_PROMPT_VERSION.equals(seen)) {
                    showChangelogBottomSheet();
                }
            }
        }, 800);

        btnGroupSelector = findViewById(R.id.btn_group_selector);
        btnEditAbsences = findViewById(R.id.btn_edit_absences);
        llAbsenceEditor = findViewById(R.id.ll_absence_editor);
        btnAbsV = findViewById(R.id.btn_abs_v);
        btnAbsAp = findViewById(R.id.btn_abs_ap);
        btnAbsBl = findViewById(R.id.btn_abs_bl);
        btnAbsB = findViewById(R.id.btn_abs_b);
        btnAbsL = findViewById(R.id.btn_abs_l);
        btnAbsClear = findViewById(R.id.btn_abs_clear);
        btnShiftM = findViewById(R.id.btn_shift_m);
        btnShiftT = findViewById(R.id.btn_shift_t);
        btnShiftN = findViewById(R.id.btn_shift_n);
        btnShiftD = findViewById(R.id.btn_shift_d);
        tvAbsenceModeHint = findViewById(R.id.tv_absence_mode_hint);
        cardHeroToday = findViewById(R.id.card_hero_today);
        heroLiveDot = findViewById(R.id.hero_live_dot);
        tvHeroKicker = findViewById(R.id.tv_hero_kicker);
        tvHeroShift = findViewById(R.id.tv_hero_shift);
        tvHeroBadge = findViewById(R.id.tv_hero_badge);
        tvHeroStreak = findViewById(R.id.tv_hero_streak);
        tvMonthTitle = findViewById(R.id.tv_month_title);
        tvDayDetail = findViewById(R.id.tv_day_detail);
        tvStatsTitle = findViewById(R.id.tv_stats_title);
        llWeekdays = findViewById(R.id.ll_weekdays);
        llCalendarGrid = findViewById(R.id.ll_calendar_grid);
        llKpiRow1 = findViewById(R.id.ll_kpi_row1);
        llKpiRow2 = findViewById(R.id.ll_kpi_row2);
        tvPayTotal = findViewById(R.id.tv_pay_total);
        btnToggleMoneyEye = findViewById(R.id.btn_toggle_money_eye);
        if (btnToggleMoneyEye != null) {
            updateMoneyEyeIcon();
            btnToggleMoneyEye.setOnClickListener(v -> {
                hapticTick(v);
                if (moneyUnlocked) {
                    moneyUnlocked = false;
                    updateMoneyEyeIcon();
                    renderStats();
                    if (selectedDate != null) renderDayDetail(selectedDate);
                } else {
                    promptMoneyPin(null);
                }
            });
        }
        tvPayBreakdown = findViewById(R.id.tv_pay_breakdown);
        llPayBar = findViewById(R.id.ll_pay_bar);
        llPayRows = findViewById(R.id.ll_pay_rows);

        llPaySummary = findViewById(R.id.ll_pay_summary);
        if (llPaySummary != null) {
            float d = getResources().getDisplayMetrics().density;
            GradientDrawable payBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#301E293B"), Color.parseColor("#200F172A")}
            );
            payBg.setCornerRadius(14 * d);
            payBg.setStroke((int) (1 * d), Color.parseColor("#4D94A3B8"));
            llPaySummary.setBackground(payBg);
        }
        View btnPayRatesDropdown = findViewById(R.id.btn_pay_rates_dropdown);
        if (btnPayRatesDropdown != null) {
            btnPayRatesDropdown.setOnClickListener(v -> {
                hapticTick(v);
                showRatesBottomSheet();
            });
        }

        buildWeekdayHeader();
        styleLegend();
        setupCalendarSwipe();
        setupAbsenceEditor();

        View btnAnnual = findViewById(R.id.btn_annual_view);
        if (btnAnnual != null) {
            btnAnnual.setOnClickListener(v -> {
                hapticTick(v);
                showAnnualCalendarDialog(currentMonth.getYear());
            });
        }

        setupBackupLaunchers();
        View btnExportBackup = findViewById(R.id.btn_export_backup);
        if (btnExportBackup != null) {
            btnExportBackup.setOnClickListener(v -> {
                hapticTick(v);
                showExportBackupSheet();
            });
        }
        View btnImportBackup = findViewById(R.id.btn_import_backup);
        if (btnImportBackup != null) {
            btnImportBackup.setOnClickListener(v -> {
                hapticTick(v);
                launchOpenBackupDocument();
            });
        }

        View btnQuickGuide = findViewById(R.id.btn_quick_guide);
        if (btnQuickGuide != null) {
            btnQuickGuide.setOnClickListener(v -> {
                hapticTick(v);
                launchOnboardingTour(false);
            });
        }
        View btnVideoTutorial = findViewById(R.id.btn_video_tutorial);
        if (btnVideoTutorial != null) {
            btnVideoTutorial.setOnClickListener(v -> {
                hapticTick(v);
                openVideoTutorial();
            });
        }

        btnGroupSelector.setOnClickListener(v -> {
            hapticTick(v);
            showGroupBottomSheet();
        });
        findViewById(R.id.btn_prev_month).setOnClickListener(v -> {
            hapticTick(v);
            changeMonth(-1);
        });
        findViewById(R.id.btn_next_month).setOnClickListener(v -> {
            hapticTick(v);
            changeMonth(1);
        });
        findViewById(R.id.btn_today).setOnClickListener(v -> {
            hapticTick(v);
            LocalDate now = LocalDate.now();
            currentMonth = YearMonth.from(now);
            selectedDate = now;
            renderAll();
            if (todayCellView != null) {
                ObjectAnimator pop = ObjectAnimator.ofPropertyValuesHolder(
                        todayCellView,
                        PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.16f, 1f),
                        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.16f, 1f)
                );
                pop.setDuration(420);
                pop.start();
            }
        });

        renderAll();
        startHeroLivingEffects();
        setupGyroGlass();
        lastResumeUpdateCheckMs = System.currentTimeMillis();
        AppUpdateManager.checkForUpdates(this, false, info -> showUpdateBadge(tvVersion));
    }

    private long lastResumeUpdateCheckMs = 0L;
    private static final long RESUME_UPDATE_CHECK_INTERVAL_MS = 2 * 60 * 1000L;

    @Override
    protected void onResume() {
        super.onResume();
        if (gyroGlassController != null) {
            gyroGlassController.onResume();
        }
        if (ambientParticles != null) {
            ambientParticles.start();
        }
        for (ValueAnimator anim : activePulseAnimators) {
            if (anim.isPaused()) anim.resume();
        }
        for (ValueAnimator anim : heroAnimators) {
            if (anim.isPaused()) anim.resume();
        }
        LocalDate nowToday = LocalDate.now();
        if (lastKnownToday != null && !nowToday.equals(lastKnownToday)) {
            if (lastKnownToday.equals(selectedDate)) {
                selectedDate = nowToday;
            }
            if (YearMonth.from(lastKnownToday).equals(currentMonth)) {
                currentMonth = YearMonth.from(nowToday);
            }
            lastKnownToday = nowToday;
            renderAll();
        }
        MonthWidgetProvider.refreshAll(this);
        long now = System.currentTimeMillis();
        if (now - lastResumeUpdateCheckMs >= RESUME_UPDATE_CHECK_INTERVAL_MS) {
            lastResumeUpdateCheckMs = now;
            TextView tvVersion = findViewById(R.id.tv_version);
            if (tvVersion != null) {
                AppUpdateManager.checkForUpdates(this, false, info -> showUpdateBadge(tvVersion));
            }
        }
    }

    @Override
    protected void onPause() {
        if (gyroGlassController != null) {
            gyroGlassController.onPause();
        }
        if (ambientParticles != null) {
            ambientParticles.stop();
        }
        for (ValueAnimator anim : activePulseAnimators) {
            if (anim.isRunning() && !anim.isPaused()) anim.pause();
        }
        for (ValueAnimator anim : heroAnimators) {
            if (anim.isRunning() && !anim.isPaused()) anim.pause();
        }
        super.onPause();
    }

    private void setupGyroGlass() {
        gyroGlassController = new GyroGlassController(this);
        gyroGlassController.attach(cardHeroToday, 18f, 1.0f);
        gyroGlassController.attach(btnGroupSelector, 999f, 0.85f);
        gyroGlassController.attach(findViewById(R.id.btn_today), 999f, 0.85f);
        gyroGlassController.attach(btnEditAbsences, 999f, 0.85f);
        gyroGlassController.attach(tvDayDetail, 12f, 0.9f);
        gyroGlassController.attach(llPaySummary, 14f, 0.85f);
    }

    private void triggerVibration(View v, long durationMs, int fallbackHapticCode) {
        try {
            android.os.Vibrator vib = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.os.VibratorManager vm = (android.os.VibratorManager) getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) vib = vm.getDefaultVibrator();
            } else {
                vib = (android.os.Vibrator) getSystemService(android.content.Context.VIBRATOR_SERVICE);
            }
            if (vib != null && vib.hasVibrator()) {
                vib.vibrate(android.os.VibrationEffect.createOneShot(durationMs, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                return;
            }
        } catch (Exception ignored) {}
        if (v != null) {
            v.performHapticFeedback(fallbackHapticCode, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        }
    }

    private void hapticTick(View v) {
        triggerVibration(v, 18L, HapticFeedbackConstants.VIRTUAL_KEY);
    }

    private void hapticTap(View v) {
        triggerVibration(v, 28L, HapticFeedbackConstants.KEYBOARD_TAP);
    }

    private void hapticConfirm(View v) {
        try {
            android.os.Vibrator vib = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.os.VibratorManager vm = (android.os.VibratorManager) getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) vib = vm.getDefaultVibrator();
            } else {
                vib = (android.os.Vibrator) getSystemService(android.content.Context.VIBRATOR_SERVICE);
            }
            if (vib != null && vib.hasVibrator()) {
                vib.vibrate(android.os.VibrationEffect.createWaveform(new long[]{0, 22, 45, 32}, -1));
                return;
            }
        } catch (Exception ignored) {}
        if (v != null) {
            int code = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                    ? HapticFeedbackConstants.CONFIRM
                    : HapticFeedbackConstants.KEYBOARD_TAP;
            v.performHapticFeedback(code, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        }
    }

    private void applyPoliceTitleGradient(TextView tv) {
        if (tv == null) return;
        tv.post(() -> {
            float w = tv.getPaint().measureText(tv.getText().toString());
            if (w <= 0) w = 600f;
            Shader shader = new LinearGradient(
                    0f, 0f, w, 0f,
                    new int[]{
                            Color.parseColor("#38BDF8"),
                            Color.parseColor("#F8FAFC"),
                            Color.parseColor("#FACC15"),
                            Color.parseColor("#FF1744"),
                            Color.parseColor("#FFFFFF")
                    },
                    new float[]{0f, 0.38f, 0.72f, 0.80f, 1f},
                    Shader.TileMode.CLAMP
            );
            tv.getPaint().setShader(shader);
            tv.invalidate();
        });
    }

    private void showChangelogBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_rates, null);

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        tvTitle.setText("Novedades · v" + BuildConfig.VERSION_NAME + " (Fase Beta)");
        StringBuilder sb = new StringBuilder();
        sb.append("v0.7.24 (build 115) · 30/12/2026\n");
        sb.append("• Añadido botón de ojo (👁) en «Pluses brutos estimados»: los importes en € arrancan ocultos (•••,•• €) y requieren código numérico de 4 cifras para desbloquearse en la sesión actual.\n\n");

        sb.append("v0.7.23 (build 114) · 30/12/2026\n");
        sb.append("• Actualización obligatoria: cuando haya internet y exista una versión nueva en GitHub, se requiere pulsar «Actualizar ahora» para continuar (sin conexión la app sigue funcionando con normalidad).\n");
        sb.append("• Selector de grupos: desglosados GA, GB, HA y HB en la sección «Próximamente» (5×2 · 4×3).\n\n");

        sb.append("v0.7.22 (build 113) · 30/12/2026\n");
        sb.append("• Añadido aviso visible de «App independiente y no oficial» e importes brutos orientativos (antes de IRPF) en el pie principal y en «Ver más».\n\n");

        sb.append("v0.7.21 (build 112) · 30/12/2026\n");
        sb.append("• Limpiados los últimos textos y el damero policial del anuario PDF, selector de grupos y leyenda de San Miguel; la cabecera del PDF luce ahora una franja tricolor (rojo / blanco / azul) a juego con el nuevo icono A3 y aclara que es una herramienta independiente de uso orientativo.\n\n");

        sb.append("v0.7.20 (build 111) · 30/12/2026\n");
        sb.append("• Nueva identidad visual 100 % propia inspirada en Gijón (bahía de San Lorenzo, silueta de San Pedro y Santa Catalina y colores blanco/rojo/azul), sustituyendo el escudo anterior en el icono de la app, cabecera, widget 4×4 y anuario PDF.\n\n");

        sb.append("v0.7.19 (build 110) · 30/12/2026\n");
        sb.append("• En Prolongación (PR), el reloj de inicio se sitúa en la salida real del turno (M: 15:10 · T: 23:10 · N: 07:00) y el de fin en +4 h (mínimo por convenio).\n");
        sb.append("• En el resto de refuerzos (R / RE), el reloj arranca por defecto en 23:00 y termina a las 07:00 (+8 h).\n");
        sb.append("• Corregido el horario del turno de Noche en la leyenda del anuario PDF: 23:00–07:00.\n\n");

        sb.append("v0.7.18 (build 109) · 30/12/2026\n");
        sb.append("• Los importes de Refuerzos y Prolongaciones (2027+, en pruebas) se suman ahora automáticamente al total de «Pluses brutos estimados» y añaden su segmento rojo (#DC2626) en la barra mensual.\n\n");

        sb.append("v0.7.17 (build 108) · 29/12/2026\n");
        sb.append("• Puntos de Refuerzos (>4 h = 1 p) y Prolongaciones (31–60 m = 0,5 p · >60 m = 1 p) conectados al KPI «Puntos ⓘ», al acumulado trimestral y al cobro de Productividad Variable, con desglose separado entre Cuadrante y Refuerzos/Prolong.\n\n");

        sb.append("v0.7.16 (build 107) · 29/12/2026\n");
        sb.append("• Nuevo Widget 4×4 estilo cristal transparente (hermano de MeteoAstur): borde exterior y separador tricolor luminoso (Blanco → Azul → Dorado), fondo cristal translúcido (~30 %) dinámico según tu turno de HOY y mini-escudo de Policía Local de Gijón en cabecera.\n");
        sb.append("• Cuadrícula 6×7 completa rellenando los huecos con los días reales del mes anterior y siguiente en tono tenue, celdas con degradado cristal y soporte en vivo para Refuerzos (R / RE / PR), Juicios (JC / JH) y Patrón 29-S dorado.\n\n");

        sb.append("v0.7.15 (build 106) · 29/12/2026\n");
        sb.append("• Refuerzos (2027+): eliminado el plus de festividad (ya va incluido en el 2×) y añadido el plus de tarde (15:00–22:00: 16,63 € / 8,32 € / 4,16 €) junto a la nocturnidad (se aplica la turnicidad mayor si pisa ambas franjas).\n\n");

        sb.append("v0.7.14 (build 105) · 29/12/2026\n");
        sb.append("• Corregido el bucle al marcar o quitar Juicios (JC / JH) y el contador «sin horario» en Refuerzos ⓘ.\n");
        sb.append("• Bloqueado horario de refuerzo inicio = fin (ya no computa 24 h) y añadido horario/importe o «⚠ Falta horario» al detalle del día.\n");
        sb.append("• Limpiado el panel «Editar Turno» (retirado el bloque antiguo «Refuerzos · Próximamente»), límite mínimo 2026 también en Widget y Anuario, refresco automático tras medianoche y mejoras de sincronización del widget y PDF.\n\n");

        sb.append("v0.7.13 (build 104) · 29/12/2026\n");
        sb.append("• Nuevo motor de Refuerzos 2027+ (en pruebas) con cálculo al minuto exacto (1× PR, 1,5× laborable, 2× S/D/F y RE), tramos de nocturnidad (22:00–07:00) y festivo/medio festivo.\n");
        sb.append("• Selector simplificado a 3 botones: R · Refuerzo (RN/RF auto), RE · Esp. Trasc. y PR · Prolongación, con reloj directo Inicio → Fin al pulsar.\n");
        sb.append("• Unificados los 4 desgloses KPI (Festivos, Puntos, Refuerzos y Juicios) con bloques ordenados, cabeceras y cifras en color.\n\n");

        sb.append("v0.7.12 (build 103) · 29/12/2026\n");
        sb.append("• Panel «Ver más» reestructurado en 4 bloques con colores: Turnos y festivos, Productividad por puntos, Refuerzos (2027) y Juicios fuera de turno.\n\n");

        sb.append("v0.7.11 (build 102) · 28/12/2026\n");
        sb.append("• Bloqueo de Juicios (JC / JH) en turno de Mañana (M) sin ausencia: los botones se deshabilitan y atenúan para evitar compensaciones que no corresponden.\n");
        sb.append("• Si quitas una ausencia (AP, V, BL, B, L) o cambias a mano un día a Mañana (M), cualquier juicio guardado ese día se borra automáticamente.\n");
        sb.append("• Añadido scroll vertical al menú de edición del día para evitar recortes en pantallas pequeñas u horizontales.\n\n");

        sb.append("v0.7.10 (build 101) · 28/12/2026\n");
        sb.append("• Tarifas oficiales de Juicios activas: JC (Juicio a cobrar) a 46,51 € en 2026 y 48,84 € desde 2027, y JH (Juicio horas) a +8 h de compensación.\n");
        sb.append("• Los importes de JC se suman automáticamente al total bruto y barra del mes, y tanto JC como JH aparecen desglosados en el detalle del día, el resumen inferior y la ventana «Juicios ⓘ».\n\n");

        sb.append("v0.7.9 (build 100) · 28/12/2026\n");
        sb.append("• Corregido el widget mensual 4×4: ahora las ausencias (V, AP, BL, B, L) sustituyen directamente la letra del turno con su color para evitar recortes y se guardan con escritura síncrona antes de refrescar el widget.\n\n");

        sb.append("v0.7.8 (build 99) · 28/12/2026\n");
        sb.append("• Añadidos los Juicios (fuera de turno) en azul (#0284C7): «JC · A cobrar» y «JH · Horas», manteniendo visible tu turno base con una pastilla compacta al lado.\n");
        sb.append("• Nuevo contador «Juicios ⓘ» en la fila de KPIs (Festivos | Puntos | Refuerzos | Juicios) con desglose al pulsar y fila «Juicios (N)» | «Próximamente» en el resumen inferior.\n\n");

        sb.append("v0.7.7 (build 98) · 28/12/2026\n");
        sb.append("• Bloque unificado «Festivos ⓘ | Puntos ⓘ | Refuerzos ⓘ» también en 2026 (con el sábado valiendo 0,5 en portada y manteniendo reglas y tarifas de 2026 al abrir el desglose).\n");
        sb.append("• Bloqueada la navegación anterior a enero de 2026 (flecha y gesto swipe) para conservar solo el histórico útil.\n\n");

        sb.append("v0.7.6 (build 97) · 28/12/2026\n");
        sb.append("• Nuevo contador «Refuerzos ⓘ» junto a Festivos y Puntos (en rojo #F87171) mostrando el total del mes; al pulsarlo se abre el desglose por tipo (RN, RF, RE, PR) y los días marcados.\n");
        sb.append("• En el resumen económico inferior, la fila de refuerzos queda limpia: «Refuerzos (N)» | «Próximamente».\n\n");

        sb.append("v0.7.5 (build 96) · 28/12/2026\n");
        sb.append("• Activados los 4 tipos de Refuerzos en rojo (#DC2626): RN (Normal), RF (Festivo), RE (Especial Trascendencia) y PR (Prolongación).\n");
        sb.append("• En el calendario, RN/RF/RE sustituyen la letra del turno; PR convive junto a tu turno (M/T/N) para no perderlo de vista. Incluidos en el detalle del día, en el resumen del mes y en la copia de seguridad local.\n\n");

        sb.append("v0.7.4 (build 95) · 27/12/2026\n");
        sb.append("• Nueva Guía rápida interactiva (Spotlight) en el primer arranque con botón «Saltar introducción», señalando tus botones reales sin añadir peso al APK.\n");
        sb.append("• Nueva fila discreta de ayuda al pie («🧭 Guía rápida» | «🎬 Videotutorial»): repite el tour offline cuando quieras o abre el videotutorial de 45 s en 720p sin engordar la app.\n\n");

        sb.append("v0.7.3 (build 94) · 26/12/2026\n");
        sb.append("• Nuevo día HOY en Magenta Neón con suspiro luminoso propio del marco (y marco Magenta a juego en el widget), dejando el rojo 100 % reservado para futuros Refuerzos.\n");
        sb.append("• Copia de seguridad 100 % local extensible al pie (Guardar / Restaurar copia .json): salva tu grupo, ausencias y cambios de turno (y preparada automáticamente para futuros refuerzos, prolongaciones y juicios).\n");
        sb.append("• El Anuario interactivo en pantalla ahora muestra también tus ausencias (V, AP, BL, B, L) con sus colores, igual que el PDF.\n\n");

        sb.append("v0.7.2 (build 93) · 26/12/2026\n");
        sb.append("• Tarjeta superior (Hero) sincronizada con cambios manuales de turno: si cambias un turno con un compañero, la tarjeta grande y el fondo reflejan el turno real trabajado.\n");
        sb.append("• Widget mensual pulido: ya no se queda bloqueado en un mes antiguo al volver al mes actual ni al cambiar de mes, añade sombra nítida para leerse sobre fondos claros y se refresca al abrir la app o cambiar de fecha.\n");
        sb.append("• Armonía visual: fondo dinámico turquesa en Baja Laboral (BL) y textos de tarifas/puntos actualizados para 2027.\n\n");

        sb.append("v0.7.1 (build 92) · 26/12/2026\n");
        sb.append("• Widget mensual con fondo 100 % transparente flotando directamente sobre tu fondo de pantalla.\n\n");

        sb.append("v0.7.0 (build 91) · 26/12/2026\n");
        sb.append("• Nuevo Widget mensual local 4×4 redimensionable (L–D): navegación ‹ / › entre meses, toque en el título para volver a hoy, toque en la cuadrícula para abrir la app y sincronizado con tu grupo, cambios de turno y ausencias.\n\n");

        sb.append("v0.6.11 (build 90) · 26/12/2026\n");
        sb.append("• Vibración táctil real al pulsar botones y días (18 ms), marcar ausencias/turnos (28 ms) y doble pulso al guardar.\n");
        sb.append("• Actualizaciones OTA: al tocar la versión ahora busca también en segundo plano en GitHub aunque la app estuviera abierta, y se reduce el intervalo de chequeo al volver de segundo plano a 2 min.\n\n");

        sb.append("v0.6.10 (build 89) · 26/12/2026\n");
        sb.append("• El grupo de turno activo se muestra ahora en el botón superior («3T · AN ▾», «2T · BN ▾», etc.) en blanco limpio para verlo al instante, y la línea de versión queda despejada.\n\n");

        sb.append("v0.6.9 (build 88) · 26/12/2026\n");
        sb.append("• Afinado el parpadeo provisional 2027 teniendo en cuenta las peculiaridades del turno de noche (3T): dejan de parpadear los días con puntuación fija segura (7–8 y 14–16 ago en M/T, noches 6/13 ago, 30 oct–1 nov y 4–6 dic en M/T) y se añaden el puente del Pilar (9–12 oct + noche 8 oct) y las noches límite (6 dic N, 26 dic N, 8 y 16 ago N).\n\n");

        sb.append("v0.6.8 (build 87) · 26/12/2026\n");
        sb.append("• Avisos provisionales 2027 más claros: línea propia en amarillo ámbar debajo de los puntos con «Pendiente de BOPA» (curso escolar 27/28) y «Pendiente de programa» (Semana Grande).\n\n");

        sb.append("v0.6.7 (build 86) · 25/12/2026\n");
        sb.append("• Puntos oficiales 2027 completos para los 10 grupos (2 Turnos: AN, BN, AP, BP · 3 Turnos: AN, AP, BN, BP, CN, CP) según el Punto 3.1.\n");
        sb.append("• Corregido domingo 29 ago 2027 (Noche) en AP (3T) a 1,0 punto (domingo anterior a semana no lectiva).\n");
        sb.append("• Los cambios de turno manuales ahora recalculan también los puntos del turno real trabajado.\n\n");

        sb.append("v0.6.6 (build 85) · 25/12/2026\n");
        sb.append("• Puntos provisionales 2027 (Semana Grande y curso escolar 27/28): la pastilla late de amarillo a transparente y al tocar el día muestra «Por determinar».\n\n");

        sb.append("v0.6.5 (build 84) · 22/12/2026\n");
        sb.append("• Preparado en el selector de turnos el apartado «Grupos G / H (M/T) · Próximamente».\n\n");

        sb.append("v0.6.4 (build 83) · 22/12/2026\n");
        sb.append("• Añadido ScrollView al Changelog para que nunca se corte y siempre sea visible el botón de buscar actualizaciones.\n\n");

        sb.append("v0.6.3 (build 82) · 22/12/2026\n");
        sb.append("• Si hay actualización disponible (●), tocar la versión lanza la actualización directamente.\n\n");

        sb.append("v0.6.2 (build 81) · 22/12/2026\n");
        sb.append("• Corregido Grupo AP (3T): 25 dic (Navidad tarde) pasa a +1.5 puntos (azul).\n\n");

        sb.append("v0.6.1 (build 80) · 22/12/2026\n");
        sb.append("• Corregido Grupo AP (3T): sábado 9 y domingo 10 de enero 2027 pasan a +1.5 puntos (fin de semana no lectivo).\n");
        sb.append("• Añadido este historial de novedades (toca la versión para abrirlo cuando quieras).\n\n");

        sb.append("v0.6.0 (build 79) · 22/12/2026\n");
        sb.append("• Cargados los puntos 2027 de Grupo AP (3T).\n");
        sb.append("• Añadida etiqueta «Fase Beta» en la cabecera.\n\n");

        sb.append("v0.5.9 (build 78) · 22/12/2026\n");
        sb.append("• Cargados los puntos 2027 de Grupo CN (3T).\n");
        sb.append("• Horarios reales en la leyenda del anuario PDF.\n\n");

        sb.append("v0.5.8 (build 77) · 22/12/2026\n");
        sb.append("• Etiquetas cortas bajo cada sigla en Marcar Ausencia (Vacac., A. Propio, B. Laboral, B. No Lab., Licencia).\n\n");

        sb.append("v0.5.7 (build 76) · 22/12/2026\n");
        sb.append("• Cargados los puntos 2027 de Grupo AN (2T) con formato +1 / +1.5 / +2.\n");
        sb.append("• Estrella de festivo junto al número del día para que quepan los puntos.");
        tvBody.setText(sb.toString());

        tvNote.setText("Toca aquí para buscar actualizaciones ahora");
        tvNote.setTextColor(Color.parseColor("#38BDF8"));
        tvNote.setOnClickListener(v -> {
            hapticTick(v);
            dialog.dismiss();
            AppUpdateManager.checkForUpdates(this, true, info -> showUpdateBadge(tvVersion));
        });

        dialog.setOnDismissListener(d ->
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                        .putString(KEY_LAST_CHANGELOG_VERSION, CURRENT_CHANGELOG_PROMPT_VERSION).apply()
        );
        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            View bs = dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private void showUpdateBadge(TextView tv) {
        hasPendingUpdate = true;
        updateVersionLine();
    }

    private void updateVersionLine() {
        if (tvVersion == null || currentGroup == null) return;
        String base = "v" + BuildConfig.VERSION_NAME + " · Fase Beta · Gijón";
        if (hasPendingUpdate) {
            String full = base + "  ● Actualización disponible";
            SpannableString ss = new SpannableString(full);
            ss.setSpan(new ForegroundColorSpan(Color.parseColor("#FF5252")),
                    base.length() + 2, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tvVersion.setText(ss);
        } else {
            tvVersion.setText(base);
        }
    }

    private String getAbsencesPrefKey() {
        return KEY_ABSENCES + "_" + currentGroup.id;
    }

    private String getRefuerzosPrefKey() {
        return KEY_REFUERZOS + "_" + currentGroup.id;
    }

    private void loadRefuerzos(SharedPreferences prefs) {
        dayRefuerzos.clear();
        String scopedKey = getRefuerzosPrefKey();
        Set<String> saved = prefs.getStringSet(scopedKey, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    dayRefuerzos.put(entry.substring(0, sep), entry.substring(sep + 1));
                }
            }
        }
    }

    private String getRefuerzoTimesPrefKey() {
        return KEY_REFUERZO_TIMES + "_" + currentGroup.id;
    }

    private void loadRefuerzoTimes(SharedPreferences prefs) {
        dayRefuerzoTimes.clear();
        String scopedKey = getRefuerzoTimesPrefKey();
        Set<String> saved = prefs.getStringSet(scopedKey, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    dayRefuerzoTimes.put(entry.substring(0, sep), entry.substring(sep + 1));
                }
            }
        }
    }

    private void saveRefuerzoTimes() {
        Set<String> serialized = new HashSet<>();
        for (Map.Entry<String, String> e : dayRefuerzoTimes.entrySet()) {
            serialized.add(e.getKey() + "|" + e.getValue());
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(getRefuerzoTimesPrefKey(), serialized)
                .apply();
    }

    private int[] getRefuerzoTimeRange(String dateKey) {
        return com.zeustata.calendarioturnos.engine.RefuerzoCalculator.parseTimeRange(dayRefuerzoTimes.get(dateKey));
    }

    private void saveRefuerzos() {
        Set<String> serialized = new HashSet<>();
        for (Map.Entry<String, String> e : dayRefuerzos.entrySet()) {
            serialized.add(e.getKey() + "|" + e.getValue());
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(getRefuerzosPrefKey(), serialized)
                .commit();
        MonthWidgetProvider.refreshAll(this);
    }

    private boolean isAutoRefuerzo(String code) {
        return REF_AUTO.equals(code) || REF_NORMAL.equals(code) || REF_FESTIVO.equals(code);
    }

    private String getRefuerzoLabel(String code) {
        if (isAutoRefuerzo(code)) return "Refuerzo (RN/RF auto)";
        if (REF_ESP.equals(code)) return "Especial Trascendencia";
        if (REF_PROLONG.equals(code)) return "Prolongación";
        return "Refuerzo";
    }

    private boolean isRefuerzoCode(String code) {
        return isAutoRefuerzo(code) || REF_ESP.equals(code) || REF_PROLONG.equals(code);
    }

    private String getJuiciosPrefKey() {
        return KEY_JUICIOS + "_" + currentGroup.id;
    }

    private void loadJuicios(SharedPreferences prefs) {
        dayJuicios.clear();
        String scopedKey = getJuiciosPrefKey();
        Set<String> saved = prefs.getStringSet(scopedKey, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    dayJuicios.put(entry.substring(0, sep), entry.substring(sep + 1));
                }
            }
        }
    }

    private void saveJuicios() {
        Set<String> serialized = new HashSet<>();
        for (Map.Entry<String, String> e : dayJuicios.entrySet()) {
            serialized.add(e.getKey() + "|" + e.getValue());
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(getJuiciosPrefKey(), serialized)
                .commit();
        MonthWidgetProvider.refreshAll(this);
    }

    private String getJuicioLabel(String code) {
        if (JUI_COBRAR.equals(code)) return "Juicio a cobrar";
        if (JUI_HORAS.equals(code)) return "Juicio horas";
        return "Juicio";
    }

    private boolean isJuicioCode(String code) {
        return JUI_COBRAR.equals(code) || JUI_HORAS.equals(code);
    }

    private double getJuicioRateForYear(int year) {
        return year >= 2027 ? JUICIO_RATE_2027 : JUICIO_RATE_2026;
    }

    private int countMonthJuiciosByCode(String targetCode) {
        int count = 0;
        String ymPrefix = currentMonth.toString() + "-";
        for (Map.Entry<String, String> e : dayJuicios.entrySet()) {
            if (e.getKey().startsWith(ymPrefix) && targetCode.equals(e.getValue())) count++;
        }
        return count;
    }

    private String getShiftOverridesPrefKey() {
        return KEY_SHIFT_OVERRIDES + "_" + currentGroup.id;
    }

    private void loadAbsences(SharedPreferences prefs) {
        dayAbsences.clear();
        String scopedKey = getAbsencesPrefKey();
        Set<String> saved = prefs.getStringSet(scopedKey, null);
        if (saved != null) {
            for (String entry : saved) {
                int sep = entry.indexOf('|');
                if (sep > 0 && sep < entry.length() - 1) {
                    dayAbsences.put(entry.substring(0, sep), entry.substring(sep + 1));
                }
            }
        }
        // Migración única desde la clave global antigua (<= v0.4.3) al turno activo
        if (prefs.contains(KEY_ABSENCES)) {
            Set<String> legacyGlobal = prefs.getStringSet(KEY_ABSENCES, null);
            if (legacyGlobal != null && !legacyGlobal.isEmpty()) {
                for (String entry : legacyGlobal) {
                    int sep = entry.indexOf('|');
                    if (sep > 0 && sep < entry.length() - 1) {
                        String dateKey = entry.substring(0, sep);
                        if (!dayAbsences.containsKey(dateKey)) {
                            dayAbsences.put(dateKey, entry.substring(sep + 1));
                        }
                    }
                }
                saveAbsences();
            }
            prefs.edit().remove(KEY_ABSENCES).apply();
        }
        Set<String> legacy = prefs.getStringSet(KEY_UNCHECKED_POINTS, null);
        if (legacy != null && !legacy.isEmpty()) {
            boolean migrated = false;
            for (String dateKey : legacy) {
                if (!dayAbsences.containsKey(dateKey)) {
                    dayAbsences.put(dateKey, ABS_AP);
                    migrated = true;
                }
            }
            if (migrated) {
                saveAbsences();
            }
            prefs.edit().remove(KEY_UNCHECKED_POINTS).apply();
        }
    }

    private void saveAbsences() {
        Set<String> serialized = new HashSet<>();
        for (Map.Entry<String, String> e : dayAbsences.entrySet()) {
            serialized.add(e.getKey() + "|" + e.getValue());
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(getAbsencesPrefKey(), serialized)
                .commit();
        MonthWidgetProvider.refreshAll(this);
    }

    private void loadShiftOverrides(SharedPreferences prefs) {
        dayShiftOverrides.clear();
        String scopedKey = getShiftOverridesPrefKey();
        Set<String> saved = prefs.getStringSet(scopedKey, null);
        if (saved != null) {
            for (String entry : saved) {
                int idx = entry.indexOf('|');
                if (idx > 0 && idx < entry.length() - 1) {
                    try {
                        dayShiftOverrides.put(entry.substring(0, idx), ShiftType.valueOf(entry.substring(idx + 1)));
                    } catch (Exception ignored) {}
                }
            }
        }
        // Migración única desde la clave global antigua (<= v0.4.3) al turno activo
        if (prefs.contains(KEY_SHIFT_OVERRIDES)) {
            Set<String> legacyGlobal = prefs.getStringSet(KEY_SHIFT_OVERRIDES, null);
            if (legacyGlobal != null && !legacyGlobal.isEmpty()) {
                for (String entry : legacyGlobal) {
                    int idx = entry.indexOf('|');
                    if (idx > 0 && idx < entry.length() - 1) {
                        try {
                            String dateKey = entry.substring(0, idx);
                            if (!dayShiftOverrides.containsKey(dateKey)) {
                                dayShiftOverrides.put(dateKey, ShiftType.valueOf(entry.substring(idx + 1)));
                            }
                        } catch (Exception ignored) {}
                    }
                }
                saveShiftOverrides();
            }
            prefs.edit().remove(KEY_SHIFT_OVERRIDES).apply();
        }
    }

    private void saveShiftOverrides() {
        Set<String> serialized = new HashSet<>();
        for (Map.Entry<String, ShiftType> e : dayShiftOverrides.entrySet()) {
            serialized.add(e.getKey() + "|" + e.getValue().name());
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(getShiftOverridesPrefKey(), serialized)
                .commit();
        MonthWidgetProvider.refreshAll(this);
    }

    private ShiftType getEffectiveShift(LocalDate date) {
        return ShiftCalendarEngine.getEffectiveShift(date, currentGroup, dayShiftOverrides);
    }

    private void applyDayEditTool(LocalDate date, String toolCode) {
        String key = date.toString();
        if (ABS_CLEAR.equals(toolCode)) {
            dayAbsences.remove(key);
            dayRefuerzos.remove(key);
            dayRefuerzoTimes.remove(key);
            dayJuicios.remove(key);
            dayShiftOverrides.remove(key);
        } else if (isJuicioCode(toolCode)) {
            if (getEffectiveShift(date) == ShiftType.M && dayAbsences.get(key) == null) {
                dayJuicios.remove(key);
            } else if (toolCode.equals(dayJuicios.get(key))) {
                dayJuicios.remove(key);
            } else {
                dayJuicios.put(key, toolCode);
            }
        } else if (isRefuerzoCode(toolCode)) {
            String currentRef = dayRefuerzos.get(key);
            boolean sameSelection = toolCode.equals(currentRef)
                    || (REF_AUTO.equals(toolCode) && isAutoRefuerzo(currentRef));
            if (sameSelection) {
                dayRefuerzos.remove(key);
                dayRefuerzoTimes.remove(key);
            } else {
                dayRefuerzos.put(key, toolCode);
            }
        } else if (toolCode.startsWith("SHIFT_")) {
            ShiftType targetShift = ShiftType.L;
            if (SHIFT_M.equals(toolCode)) {
                targetShift = ShiftType.M;
                dayJuicios.remove(key);
            } else if (SHIFT_T.equals(toolCode)) targetShift = ShiftType.T;
            else if (SHIFT_N.equals(toolCode)) targetShift = ShiftType.N;
            dayAbsences.remove(key);
            ShiftType base = ShiftCalendarEngine.getShift(date, currentGroup);
            if (targetShift == base) {
                dayShiftOverrides.remove(key);
            } else {
                dayShiftOverrides.put(key, targetShift);
            }
        } else {
            dayShiftOverrides.remove(key);
            if (toolCode.equals(dayAbsences.get(key))) {
                dayAbsences.remove(key);
            } else {
                dayAbsences.put(key, toolCode);
            }
            if (getEffectiveShift(date) == ShiftType.M && dayAbsences.get(key) == null) {
                dayJuicios.remove(key);
            }
        }
        saveAbsences();
        saveRefuerzos();
        saveRefuerzoTimes();
        saveJuicios();
        saveShiftOverrides();
        renderStats();
    }

    private int[] getDefaultRefuerzoStart(LocalDate date, String code) {
        if (REF_PROLONG.equals(code)) {
            ShiftType st = getEffectiveShift(date);
            if (st == ShiftType.M) return new int[]{15, 10};
            if (st == ShiftType.T) return new int[]{23, 10};
            if (st == ShiftType.N) return new int[]{7, 0};
        }
        return new int[]{23, 0};
    }

    private int getDefaultRefuerzoDurationHours(String code) {
        return REF_PROLONG.equals(code) ? 4 : 8;
    }

    private void promptRefuerzoTimePickers(LocalDate date) {
        final String key = date.toString();
        final String code = dayRefuerzos.get(key);
        int[] saved = getRefuerzoTimeRange(key);
        int[] defStart = getDefaultRefuerzoStart(date, code);
        int defStartH = saved != null ? saved[0] / 60 : defStart[0];
        int defStartM = saved != null ? saved[0] % 60 : defStart[1];
        int defDurH = getDefaultRefuerzoDurationHours(code);

        android.app.TimePickerDialog startDlg = new android.app.TimePickerDialog(this, (picker, sHour, sMin) -> {
            int startMin = sHour * 60 + sMin;
            int defEndH = saved != null ? saved[1] / 60 : ((sHour + defDurH) % 24);
            int defEndM = saved != null ? saved[1] % 60 : sMin;
            android.app.TimePickerDialog endDlg = new android.app.TimePickerDialog(this, (p2, eHour, eMin) -> {
                int endMin = eHour * 60 + eMin;
                if (endMin == startMin) {
                    Toast.makeText(this, "La hora de fin no puede ser igual a la de inicio.", Toast.LENGTH_SHORT).show();
                    return;
                }
                dayRefuerzoTimes.put(key,
                        com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(startMin)
                                + "-" + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(endMin));
                saveRefuerzoTimes();
                renderHeroToday();
                renderCalendarGrid();
                renderDayDetail(date);
                renderStats();
            }, defEndH, defEndM, true);
            endDlg.setTitle("Hora de fin del refuerzo");
            endDlg.show();
        }, defStartH, defStartM, true);
        startDlg.setTitle("Hora de inicio del refuerzo");
        startDlg.show();
    }

    private void showDayEditBottomSheet(LocalDate date) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_bottom_sheet);
        root.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (22 * d));

        String[] days = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};
        String dayName = days[date.getDayOfWeek().getValue() - 1];
        TextView tvTitle = new TextView(this);
        tvTitle.setText("Editar · " + dayName + " " + date.getDayOfMonth() + " " + MONTH_NAMES[date.getMonthValue() - 1]);
        tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        root.addView(tvTitle);

        TextView tvSub1 = new TextView(this);
        tvSub1.setText("CAMBIAR TURNO (COMPROMISO / COMPAÑERO)");
        tvSub1.setTextColor(Color.parseColor("#94A3B8"));
        tvSub1.setTextSize(10f);
        tvSub1.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams slp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp1.topMargin = (int) (14 * d);
        slp1.bottomMargin = (int) (6 * d);
        tvSub1.setLayoutParams(slp1);
        root.addView(tvSub1);

        LinearLayout rowShifts = new LinearLayout(this);
        rowShifts.setOrientation(LinearLayout.HORIZONTAL);
        String[] shiftCodes = {SHIFT_M, SHIFT_T, SHIFT_N, SHIFT_D};
        String[] shiftLabels = {"Mañana", "Tarde", "Noche", "Descanso"};
        for (int i = 0; i < shiftCodes.length; i++) {
            final String code = shiftCodes[i];
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < shiftCodes.length - 1) clp.setMarginEnd((int) (5 * d));
            chip.setLayoutParams(clp);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
            chip.setText(shiftLabels[i]);
            chip.setTextSize(11.5f);
            chip.setTypeface(null, Typeface.BOLD);
            styleAbsenceChip(chip, code, true);
            chip.setOnClickListener(v -> {
                hapticConfirm(v);
                applyDayEditTool(date, code);
                renderHeroToday();
                renderCalendarGrid();
                renderDayDetail(date);
                dialog.dismiss();
            });
            rowShifts.addView(chip);
        }
        root.addView(rowShifts);

        TextView tvSub2 = new TextView(this);
        tvSub2.setText("MARCAR AUSENCIA");
        tvSub2.setTextColor(Color.parseColor("#94A3B8"));
        tvSub2.setTextSize(10f);
        tvSub2.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp2.topMargin = (int) (14 * d);
        slp2.bottomMargin = (int) (6 * d);
        tvSub2.setLayoutParams(slp2);
        root.addView(tvSub2);

        LinearLayout rowAbs = new LinearLayout(this);
        rowAbs.setOrientation(LinearLayout.HORIZONTAL);
        String[] absCodes = {ABS_V, ABS_AP, ABS_BL, ABS_B, ABS_L};
        String[] absShortLabels = {"Vacac.", "A. Propio", "B. Laboral", "B. No Lab.", "Licencia"};
        for (int i = 0; i < absCodes.length; i++) {
            final String code = absCodes[i];
            final String subLabel = absShortLabels[i];
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i < absCodes.length - 1) clp.setMarginEnd((int) (5 * d));
            chip.setLayoutParams(clp);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding((int) (2 * d), (int) (7 * d), (int) (2 * d), (int) (7 * d));
            String fullText = code + "\n" + subLabel;
            android.text.SpannableString ss = new android.text.SpannableString(fullText);
            ss.setSpan(new android.text.style.RelativeSizeSpan(0.62f), code.length() + 1, fullText.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new android.text.style.StyleSpan(Typeface.NORMAL), code.length() + 1, fullText.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            chip.setText(ss);
            chip.setTextSize(12f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setLineSpacing(0f, 1.05f);
            chip.setMaxLines(2);
            styleAbsenceChip(chip, code, true);
            chip.setOnClickListener(v -> {
                hapticConfirm(v);
                applyDayEditTool(date, code);
                renderHeroToday();
                renderCalendarGrid();
                renderDayDetail(date);
                dialog.dismiss();
            });
            rowAbs.addView(chip);
        }
        root.addView(rowAbs);

        TextView tvSub3 = new TextView(this);
        tvSub3.setText("REFUERZOS");
        tvSub3.setTextColor(Color.parseColor("#FCA5A5"));
        tvSub3.setTextSize(10.5f);
        tvSub3.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams slp3 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp3.topMargin = (int) (12 * d);
        slp3.bottomMargin = (int) (6 * d);
        tvSub3.setLayoutParams(slp3);
        root.addView(tvSub3);

        String activeRef = dayRefuerzos.get(date.toString());
        String[][] refLabels = {
                {"R · Refuerzo (RN / RF auto)"},
                {"RE · Esp. Trasc.", "PR · Prolongación"}
        };
        String[][] refCodes = {
                {REF_AUTO},
                {REF_ESP, REF_PROLONG}
        };
        for (int rIdx = 0; rIdx < refLabels.length; rIdx++) {
            LinearLayout rowRef = new LinearLayout(this);
            rowRef.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rRowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (rIdx > 0) rRowLp.topMargin = (int) (6 * d);
            rowRef.setLayoutParams(rRowLp);
            for (int cIdx = 0; cIdx < refLabels[rIdx].length; cIdx++) {
                final String code = refCodes[rIdx][cIdx];
                boolean isSelected = code.equals(activeRef)
                        || (REF_AUTO.equals(code) && isAutoRefuerzo(activeRef));
                TextView chip = new TextView(this);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (cIdx == 0 && refLabels[rIdx].length > 1) clp.setMarginEnd((int) (6 * d));
                chip.setLayoutParams(clp);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
                chip.setText(refLabels[rIdx][cIdx]);
                chip.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#FECACA"));
                chip.setTextSize(11.5f);
                chip.setTypeface(null, Typeface.BOLD);
                chip.setMaxLines(1);
                GradientDrawable cbg = new GradientDrawable();
                cbg.setCornerRadius(10 * d);
                cbg.setColor(Color.parseColor(isSelected ? "#DC2626" : "#33DC2626"));
                cbg.setStroke((int) ((isSelected ? 1.5f : 1f) * d), Color.parseColor(isSelected ? "#FCA5A5" : "#80DC2626"));
                chip.setBackground(cbg);
                chip.setOnClickListener(v -> {
                    hapticConfirm(v);
                    String prev = dayRefuerzos.get(date.toString());
                    boolean wasSame = code.equals(prev) || (REF_AUTO.equals(code) && isAutoRefuerzo(prev));
                    applyDayEditTool(date, code);
                    renderHeroToday();
                    renderCalendarGrid();
                    renderDayDetail(date);
                    dialog.dismiss();
                    if (!wasSame) {
                        promptRefuerzoTimePickers(date);
                    }
                });
                rowRef.addView(chip);
            }
            root.addView(rowRef);
        }

        if (activeRef != null) {
            final String fKey = date.toString();
            final String fCode = activeRef;
            final int[] savedRange = getRefuerzoTimeRange(fKey);
            final int[] range = savedRange != null ? new int[]{savedRange[0], savedRange[1]} : new int[]{-1, -1};

            LinearLayout rowTime = new LinearLayout(this);
            rowTime.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams tRowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tRowLp.topMargin = (int) (8 * d);
            rowTime.setLayoutParams(tRowLp);

            TextView btnStart = new TextView(this);
            LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            bslp.setMarginEnd((int) (6 * d));
            btnStart.setLayoutParams(bslp);
            btnStart.setGravity(Gravity.CENTER);
            btnStart.setPadding(0, (int) (7 * d), 0, (int) (7 * d));
            btnStart.setTextColor(Color.parseColor("#FEE2E2"));
            btnStart.setTextSize(11.5f);
            btnStart.setTypeface(null, Typeface.BOLD);
            GradientDrawable bsBg = new GradientDrawable();
            bsBg.setCornerRadius(10 * d);
            bsBg.setColor(Color.parseColor("#26FFFFFF"));
            bsBg.setStroke((int) d, Color.parseColor("#80DC2626"));
            btnStart.setBackground(bsBg);

            TextView btnEnd = new TextView(this);
            LinearLayout.LayoutParams belp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            btnEnd.setLayoutParams(belp);
            btnEnd.setGravity(Gravity.CENTER);
            btnEnd.setPadding(0, (int) (7 * d), 0, (int) (7 * d));
            btnEnd.setTextColor(Color.parseColor("#FEE2E2"));
            btnEnd.setTextSize(11.5f);
            btnEnd.setTypeface(null, Typeface.BOLD);
            GradientDrawable beBg = new GradientDrawable();
            beBg.setCornerRadius(10 * d);
            beBg.setColor(Color.parseColor("#26FFFFFF"));
            beBg.setStroke((int) d, Color.parseColor("#80DC2626"));
            btnEnd.setBackground(beBg);

            TextView tvRefCalc = new TextView(this);
            tvRefCalc.setTextColor(Color.parseColor("#FCA5A5"));
            tvRefCalc.setTextSize(10.5f);
            LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rcLp.topMargin = (int) (4 * d);
            tvRefCalc.setLayoutParams(rcLp);

            Runnable updateRefPreview = () -> {
                btnStart.setText("Inicio: " + (range[0] >= 0 ? com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[0]) : "--:--"));
                btnEnd.setText("Fin: " + (range[1] >= 0 ? com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[1]) : "--:--"));
                if (range[0] < 0 || range[1] < 0) {
                    tvRefCalc.setText("Indica hora de inicio y fin para calcular importe y puntos.");
                    return;
                }
                com.zeustata.calendarioturnos.engine.RefuerzoCalculator.Result calc =
                        com.zeustata.calendarioturnos.engine.RefuerzoCalculator.calculate(date, fCode, range[0], range[1]);
                if (!calc.active) {
                    tvRefCalc.setText("2026: sin cálculo económico (activo desde 2027).");
                } else {
                    StringBuilder extras = new StringBuilder();
                    if (calc.nightVariableAmount > 0) extras.append(" + ").append(calc.nightVariableLabel);
                    if (calc.afternoonVariableAmount > 0) extras.append(" + ").append(calc.afternoonVariableLabel);
                    if (calc.festiveVariableAmount > 0) extras.append(" + ").append(calc.festiveVariableLabel);
                    tvRefCalc.setText(String.format(java.util.Locale.getDefault(),
                            "%s · %s%s · %.1f p",
                            com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(calc.totalMinutes),
                            fmtMoney(calc.totalAmount),
                            extras.toString(),
                            calc.points));
                }
            };
            updateRefPreview.run();

            Runnable openEndPicker = () -> {
                int defDurH = getDefaultRefuerzoDurationHours(fCode);
                int[] defStart = getDefaultRefuerzoStart(date, fCode);
                int defH = range[1] >= 0 ? range[1] / 60 : (range[0] >= 0 ? ((range[0] / 60 + defDurH) % 24) : ((defStart[0] + defDurH) % 24));
                int defM = range[1] >= 0 ? range[1] % 60 : (range[0] >= 0 ? range[0] % 60 : defStart[1]);
                new android.app.TimePickerDialog(this, (picker, hour, min) -> {
                    int chosenEnd = hour * 60 + min;
                    if (range[0] >= 0 && chosenEnd == range[0]) {
                        Toast.makeText(this, "La hora de fin no puede ser igual a la de inicio.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    range[1] = chosenEnd;
                    if (range[0] >= 0) {
                        dayRefuerzoTimes.put(fKey,
                                com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[0])
                                        + "-" + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[1]));
                        saveRefuerzoTimes();
                        renderCalendarGrid();
                        renderDayDetail(date);
                    }
                    updateRefPreview.run();
                    renderStats();
                }, defH, defM, true).show();
            };

            btnStart.setOnClickListener(v -> {
                int[] defStart = getDefaultRefuerzoStart(date, fCode);
                int defH = range[0] >= 0 ? range[0] / 60 : defStart[0];
                int defM = range[0] >= 0 ? range[0] % 60 : defStart[1];
                new android.app.TimePickerDialog(this, (picker, hour, min) -> {
                    int chosenStart = hour * 60 + min;
                    if (range[1] >= 0 && chosenStart == range[1]) {
                        Toast.makeText(this, "La hora de inicio no puede ser igual a la de fin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    range[0] = chosenStart;
                    if (range[1] >= 0) {
                        dayRefuerzoTimes.put(fKey,
                                com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[0])
                                        + "-" + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(range[1]));
                        saveRefuerzoTimes();
                        updateRefPreview.run();
                        renderCalendarGrid();
                        renderDayDetail(date);
                        renderStats();
                    } else {
                        updateRefPreview.run();
                        openEndPicker.run();
                    }
                }, defH, defM, true).show();
            });
            btnEnd.setOnClickListener(v -> openEndPicker.run());

            rowTime.addView(btnStart);
            rowTime.addView(btnEnd);
            root.addView(rowTime);
            root.addView(tvRefCalc);
        }

        boolean isMorningDuty = (getEffectiveShift(date) == ShiftType.M && dayAbsences.get(date.toString()) == null);
        TextView tvSub4 = new TextView(this);
        tvSub4.setText(isMorningDuty
                ? "JUICIOS · NO APLICABLE EN TURNO DE MAÑANA"
                : "JUICIOS (FUERA DE TURNO)");
        tvSub4.setTextColor(Color.parseColor(isMorningDuty ? "#94A3B8" : "#7DD3FC"));
        tvSub4.setTextSize(10.5f);
        tvSub4.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams slp4 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp4.topMargin = (int) (12 * d);
        slp4.bottomMargin = (int) (6 * d);
        tvSub4.setLayoutParams(slp4);
        root.addView(tvSub4);

        String activeJui = dayJuicios.get(date.toString());
        String[] juiLabels = {"JC · A cobrar", "JH · Horas"};
        String[] juiCodes = {JUI_COBRAR, JUI_HORAS};
        LinearLayout rowJui = new LinearLayout(this);
        rowJui.setOrientation(LinearLayout.HORIZONTAL);
        if (isMorningDuty) rowJui.setAlpha(0.42f);
        rowJui.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        for (int cIdx = 0; cIdx < juiLabels.length; cIdx++) {
            final String code = juiCodes[cIdx];
            boolean isSelected = !isMorningDuty && code.equals(activeJui);
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (cIdx == 0) clp.setMarginEnd((int) (6 * d));
            chip.setLayoutParams(clp);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
            chip.setText(juiLabels[cIdx]);
            chip.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#BAE6FD"));
            chip.setTextSize(11.5f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setMaxLines(1);
            GradientDrawable cbg = new GradientDrawable();
            cbg.setCornerRadius(10 * d);
            cbg.setColor(Color.parseColor(isSelected ? "#0284C7" : "#330284C7"));
            cbg.setStroke((int) ((isSelected ? 1.5f : 1f) * d), Color.parseColor(isSelected ? "#7DD3FC" : "#800284C7"));
            chip.setBackground(cbg);
            if (isMorningDuty) {
                chip.setEnabled(false);
            } else {
                chip.setOnClickListener(v -> {
                    hapticConfirm(v);
                    applyDayEditTool(date, code);
                    renderHeroToday();
                    renderCalendarGrid();
                    renderDayDetail(date);
                    dialog.dismiss();
                });
            }
            rowJui.addView(chip);
        }
        root.addView(rowJui);

        TextView btnRestore = new TextView(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = (int) (14 * d);
        btnRestore.setLayoutParams(rlp);
        btnRestore.setGravity(Gravity.CENTER);
        btnRestore.setPadding(0, (int) (10 * d), 0, (int) (10 * d));
        btnRestore.setText("↺ Restaurar cuadrante original");
        btnRestore.setTextColor(Color.parseColor("#E2E8F0"));
        btnRestore.setTextSize(12.5f);
        btnRestore.setTypeface(null, Typeface.BOLD);
        GradientDrawable rbg = new GradientDrawable();
        rbg.setCornerRadius(10 * d);
        rbg.setColor(Color.parseColor("#2694A3B8"));
        rbg.setStroke((int) (1 * d), Color.parseColor("#4D94A3B8"));
        btnRestore.setBackground(rbg);
        btnRestore.setOnClickListener(v -> {
            hapticTick(v);
            applyDayEditTool(date, ABS_CLEAR);
            renderHeroToday();
            renderCalendarGrid();
            renderDayDetail(date);
            dialog.dismiss();
        });
        root.addView(btnRestore);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        dialog.setContentView(scroll);
        dialog.show();
    }

    private void setupAbsenceEditor() {
        btnEditAbsences.setOnClickListener(v -> {
            if (!isEditingAbsences) {
                hapticTick(v);
                isEditingAbsences = true;
                if (selectedAbsenceCode == null) selectedAbsenceCode = ABS_V;
                updateAbsenceEditorUI();
                View calCard = findViewById(R.id.card_calendar);
                if (rootScroll != null && calCard != null) {
                    rootScroll.smoothScrollTo(0, Math.max(0, btnEditAbsences.getTop() - 16));
                }
            } else {
                hapticConfirm(v);
                saveAbsences();
                saveShiftOverrides();
                isEditingAbsences = false;
                updateAbsenceEditorUI();
                renderAll();
            }
        });

        btnShiftM.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(SHIFT_M); });
        btnShiftT.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(SHIFT_T); });
        btnShiftN.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(SHIFT_N); });
        btnShiftD.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(SHIFT_D); });
        btnAbsV.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_V); });
        btnAbsAp.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_AP); });
        btnAbsBl.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_BL); });
        btnAbsB.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_B); });
        btnAbsL.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_L); });
        btnAbsClear.setOnClickListener(v -> { hapticTick(v); selectAbsenceTool(ABS_CLEAR); });
        updateAbsenceEditorUI();
    }

    private void selectAbsenceTool(String code) {
        selectedAbsenceCode = code;
        updateAbsenceEditorUI();
    }

    private void updateAbsenceEditorUI() {
        float d = getResources().getDisplayMetrics().density;
        if (isEditingAbsences) {
            btnEditAbsences.setText("✓ Guardar Turno");
            GradientDrawable saveBg = new GradientDrawable();
            saveBg.setCornerRadius(999 * d);
            saveBg.setColor(Color.parseColor("#16A34A"));
            saveBg.setStroke((int) (1.2f * d), Color.parseColor("#4ADE80"));
            btnEditAbsences.setBackground(saveBg);
            btnEditAbsences.setTextColor(Color.parseColor("#FFFFFF"));
            llAbsenceEditor.setVisibility(View.VISIBLE);
        } else {
            btnEditAbsences.setText("Editar Turno");
            btnEditAbsences.setBackgroundResource(R.drawable.bg_pill);
            btnEditAbsences.setTextColor(Color.parseColor("#F8FAFC"));
            llAbsenceEditor.setVisibility(View.GONE);
        }

        styleAbsenceChip(btnShiftM, SHIFT_M, selectedAbsenceCode.equals(SHIFT_M));
        styleAbsenceChip(btnShiftT, SHIFT_T, selectedAbsenceCode.equals(SHIFT_T));
        styleAbsenceChip(btnShiftN, SHIFT_N, selectedAbsenceCode.equals(SHIFT_N));
        styleAbsenceChip(btnShiftD, SHIFT_D, selectedAbsenceCode.equals(SHIFT_D));
        styleAbsenceChip(btnAbsV, ABS_V, selectedAbsenceCode.equals(ABS_V));
        styleAbsenceChip(btnAbsAp, ABS_AP, selectedAbsenceCode.equals(ABS_AP));
        styleAbsenceChip(btnAbsBl, ABS_BL, selectedAbsenceCode.equals(ABS_BL));
        styleAbsenceChip(btnAbsB, ABS_B, selectedAbsenceCode.equals(ABS_B));
        styleAbsenceChip(btnAbsL, ABS_L, selectedAbsenceCode.equals(ABS_L));
        styleAbsenceChip(btnAbsClear, ABS_CLEAR, selectedAbsenceCode.equals(ABS_CLEAR));

        if (ABS_CLEAR.equals(selectedAbsenceCode)) {
            tvAbsenceModeHint.setText("Toca un día para restaurar su cuadrante original");
        } else if (selectedAbsenceCode.startsWith("SHIFT_")) {
            tvAbsenceModeHint.setText("Toca un día para cambiarlo a " + getAbsenceLabel(selectedAbsenceCode));
        } else {
            tvAbsenceModeHint.setText("Toca un día para marcar "
                    + selectedAbsenceCode + " (" + getAbsenceLabel(selectedAbsenceCode) + ")");
        }
    }

    private void styleAbsenceChip(TextView chip, String code, boolean active) {
        float d = getResources().getDisplayMetrics().density;
        int color = code.isEmpty() ? Color.parseColor("#64748B") : getAbsenceColor(code);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(10 * d);
        if (active) {
            bg.setColor(color);
            bg.setStroke((int) (1.6f * d), Color.parseColor("#FFFFFF"));
            chip.setTextColor(getAbsenceTextColor(code));
        } else {
            bg.setColor(Color.argb(46, Color.red(color), Color.green(color), Color.blue(color)));
            bg.setStroke((int) (1f * d), Color.argb(140, Color.red(color), Color.green(color), Color.blue(color)));
            chip.setTextColor(Color.parseColor("#E2E8F0"));
        }
        chip.setBackground(bg);
    }

    private String getAbsenceLabel(String code) {
        if (SHIFT_M.equals(code)) return "Mañana";
        if (SHIFT_T.equals(code)) return "Tarde";
        if (SHIFT_N.equals(code)) return "Noche";
        if (SHIFT_D.equals(code)) return "Descanso";
        if (ABS_V.equals(code)) return "Vacaciones";
        if (ABS_AP.equals(code)) return "Asunto Propio";
        if (ABS_BL.equals(code)) return "Baja Laboral";
        if (ABS_B.equals(code)) return "Baja No Laboral";
        if (ABS_L.equals(code)) return "Licencia";
        return "";
    }

    private int getAbsenceColor(String code) {
        if (SHIFT_M.equals(code)) return Color.parseColor("#0EA5E9");
        if (SHIFT_T.equals(code)) return Color.parseColor("#16A34A");
        if (SHIFT_N.equals(code)) return Color.parseColor("#1E3A8A");
        if (SHIFT_D.equals(code)) return Color.parseColor("#CBD5E1");
        if (ABS_V.equals(code)) return Color.parseColor("#F59E0B");
        if (ABS_AP.equals(code)) return Color.parseColor("#EA580C");
        if (ABS_BL.equals(code)) return Color.parseColor("#0D9488");
        if (ABS_B.equals(code)) return Color.parseColor("#DB2777");
        if (ABS_L.equals(code)) return Color.parseColor("#9333EA");
        return Color.parseColor("#64748B");
    }

    private int getAbsenceTextColor(String code) {
        if (ABS_V.equals(code) || SHIFT_D.equals(code)) return Color.parseColor("#0F172A");
        return Color.parseColor("#FFFFFF");
    }

    private static final YearMonth MIN_MONTH = YearMonth.of(2026, 1);

    private void changeMonth(int delta) {
        YearMonth next = currentMonth.plusMonths(delta);
        if (next.isBefore(MIN_MONTH)) {
            currentMonth = MIN_MONTH;
            return;
        }
        currentMonth = next;
        renderAll();
    }

    private void setupCalendarSwipe() {
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 90 && Math.abs(vx) > 150) {
                    changeMonth(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });
        View calCard = findViewById(R.id.card_calendar);
        calCard.setOnTouchListener((v, event) -> detector.onTouchEvent(event));
    }

    private void styleLegend() {
        TextView tvLegend = findViewById(R.id.tv_legend);
        if (tvLegend == null) return;
        String text = "● M Mañana  ● T Tarde  ● N Noche  ● D Descanso  ★\u00A0Festivo";
        SpannableString sp = new SpannableString(text);
        int idxM = text.indexOf("● M");
        int idxT = text.indexOf("● T");
        int idxN = text.indexOf("● N");
        int idxL = text.indexOf("● D");
        int idxStar = text.indexOf("★");
        if (idxM >= 0) sp.setSpan(new ForegroundColorSpan(Color.parseColor("#38BDF8")), idxM, idxM + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (idxT >= 0) sp.setSpan(new ForegroundColorSpan(Color.parseColor("#22C55E")), idxT, idxT + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (idxN >= 0) sp.setSpan(new ForegroundColorSpan(Color.parseColor("#2563EB")), idxN, idxN + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (idxL >= 0) sp.setSpan(new ForegroundColorSpan(Color.parseColor("#FFFFFF")), idxL, idxL + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (idxStar >= 0) sp.setSpan(new ForegroundColorSpan(Color.parseColor("#FDE047")), idxStar, idxStar + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvLegend.setText(sp);
    }

    private void buildWeekdayHeader() {
        llWeekdays.removeAllViews();
        for (int i = 0; i < WEEKDAYS.length; i++) {
            TextView tv = new TextView(this);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setGravity(Gravity.CENTER);
            tv.setText(WEEKDAYS[i]);
            tv.setTextSize(12f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(i == 6 ? Color.parseColor("#FF1744")
                    : (i == 5 ? Color.parseColor("#FF9100") : Color.parseColor("#94A3B8")));
            llWeekdays.addView(tv);
        }
    }

    private void updateMoneyEyeIcon() {
        if (btnToggleMoneyEye != null) {
            btnToggleMoneyEye.setText(moneyUnlocked ? "🙈" : "👁");
        }
    }

    private String fmtMoney(double amount) {
        return moneyUnlocked ? PayAndPointsEngine.formatEuros(amount) : "•••,•• €";
    }

    private static String sha256Hex(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format(java.util.Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void promptMoneyPin(Runnable onUnlocked) {
        float d = getResources().getDisplayMetrics().density;
        android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        input.setHint("Código de 4 cifras");
        input.setGravity(Gravity.CENTER);
        input.setTextSize(18f);
        input.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle("Mostrar importes")
                .setMessage("Introduce el código para visualizar los importes en €.")
                .setView(input)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Desbloquear", (dialog, which) -> {
                    String entered = input.getText() != null ? input.getText().toString().trim() : "";
                    if (MONEY_PIN_SHA256.equals(sha256Hex(entered))) {
                        moneyUnlocked = true;
                        updateMoneyEyeIcon();
                        renderStats();
                        if (selectedDate != null) renderDayDetail(selectedDate);
                        if (onUnlocked != null) onUnlocked.run();
                    } else {
                        Toast.makeText(this, "Código incorrecto.", Toast.LENGTH_SHORT).show();
                    }
                })
                .create();
        dlg.show();
    }

    private void showRatesBottomSheet() {
        if (!moneyUnlocked) {
            promptMoneyPin(this::showRatesBottomSheet);
            return;
        }
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_rates, null);
        YearRates r = PayAndPointsEngine.getRatesForMonth(currentMonth.getYear(), currentMonth.getMonthValue());

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        tvTitle.setText("Productividades brutas · " + r.year);
        String satLabel = r.saturdayRate >= r.holidayRate ? "festivo completo" : "medio festivo";
        int cLabel = Color.parseColor("#CBD5E1");
        int cMuted = Color.parseColor("#94A3B8");
        int cTurnos = Color.parseColor("#38BDF8");
        int cPuntos = Color.parseColor("#FACC15");
        int cRefuerzos = Color.parseColor("#F87171");
        int cJuicios = Color.parseColor("#60A5FA");

        SpannableStringBuilder sb = new SpannableStringBuilder();
        java.util.function.BiConsumer<String, Integer> addHeader = (text, color) -> {
            if (sb.length() > 0) sb.append("\n");
            int start = sb.length();
            sb.append(text).append("\n");
            sb.setSpan(new ForegroundColorSpan(color), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.RelativeSizeSpan(0.92f), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        };
        addHeader.accept("TURNOS Y FESTIVOS", cTurnos);
        appendRateRow(sb, "• Festivo / Domingo: ", fmtMoney(r.holidayRate), cLabel, cTurnos);
        appendRateRow(sb, "• Sábado (" + satLabel + "): ", fmtMoney(r.saturdayRate), cLabel, cTurnos);
        if (r.year >= 2027) {
            appendRateRow(sb, "• Medio festivo (1 h noct.): ", fmtMoney(r.halfHolidayRate), cLabel, cTurnos);
        }
        appendRateRow(sb, "• Plus de Tarde: ", fmtMoney(r.afternoonRate), cLabel, cTurnos);
        appendRateRow(sb, "• Plus de Noche: ", fmtMoney(r.nightRate), cLabel, cTurnos);

        addHeader.accept("PRODUCTIVIDAD POR PUNTOS", cPuntos);
        appendRateRow(sb, "• Valor del punto: ", fmtMoney(r.pointRate) + " / punto", cLabel, cPuntos);
        appendRateRow(sb, "• Prolong.: ", "30–60m 0,5 p · +60m 1 p", cMuted, cLabel);
        appendRateRow(sb, "• Jornada extra: ", "+4 h = 1 p", cMuted, cLabel);

        addHeader.accept("REFUERZOS (2027)", cRefuerzos);
        appendRateRow(sb, "• Normales (RN): ", "25,75 €/h (1,5×)", cLabel, cRefuerzos);
        appendRateRow(sb, "• Festivos (RF): ", "34,34 €/h (2×)", cLabel, cRefuerzos);
        appendRateRow(sb, "• Esp. trascendencia (RE): ", "34,34 €/h (2×)", cLabel, cRefuerzos);
        appendRateRow(sb, "• Prolongación (PR): ", "17,17 €/h (1×)", cLabel, cRefuerzos);

        addHeader.accept("JUICIOS FUERA DE TURNO", cJuicios);
        appendRateRow(sb, "• A cobrar (JC): ", r.year >= 2027 ? "48,84 €" : "46,51 €", cLabel, cJuicios);
        appendRateRow(sb, "• Horas (JH): ", "+8 h", cLabel, cJuicios);

        tvBody.setText(sb);

        if (r.year >= 2027) {
            tvNote.setText("Nota: Desde el 01/01/2027 sábados, domingos y festivos cuentan como festivo completo. En 3 turnos, las noches con solo 1 hora festiva (23h–00h) computan como medio festivo. Puntos oficiales 2027 cargados para los 10 grupos (tramos provisionales marcados en ámbar hasta BOPA/programa).\n\nApp independiente y no oficial · Importes brutos orientativos (antes de IRPF). Prevalecen siempre la nómina y el cuadrante oficiales.");
        } else {
            tvNote.setText("Nota: Por sentencia judicial, desmarcar un día con puntos solo resta el importe de puntos; festivos, sábados, domingos, tardes y noches se mantienen íntegros.\n\nApp independiente y no oficial · Importes brutos orientativos (antes de IRPF). Prevalecen siempre la nómina y el cuadrante oficiales.");
        }

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private static void appendSectionHeader(SpannableStringBuilder sb, String text, int color) {
        if (sb.length() > 0) sb.append("\n");
        int start = sb.length();
        sb.append(text).append("\n");
        sb.setSpan(new ForegroundColorSpan(color), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.RelativeSizeSpan(0.92f), start, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static void appendRateRow(SpannableStringBuilder sb, String label, String value, int labelColor, int valueColor) {
        int lStart = sb.length();
        sb.append(label);
        sb.setSpan(new ForegroundColorSpan(labelColor), lStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int vStart = sb.length();
        sb.append(value).append("\n");
        sb.setSpan(new ForegroundColorSpan(valueColor), vStart, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), vStart, sb.length() - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void showGroupBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_groups, null);
        ChipGroup cgTwo = sheet.findViewById(R.id.cg_two_shifts);
        ChipGroup cgThree = sheet.findViewById(R.id.cg_three_shifts);

        for (ShiftGroup group : ShiftGroup.values()) {
            Chip chip = new Chip(this);
            chip.setText(group.displayName.replace("2 Turnos · ", "").replace("3 Turnos · ", ""));
            chip.setCheckable(true);
            boolean isSelected = (group == currentGroup);
            chip.setChecked(isSelected);
            chip.setTextColor(isSelected ? Color.parseColor("#070D19") : Color.parseColor("#F8FAFC"));
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    isSelected ? Color.parseColor("#38BDF8") : Color.parseColor("#2638BDF8")));
            chip.setChipStrokeWidth(2f);
            chip.setChipStrokeColor(ColorStateList.valueOf(
                    isSelected ? Color.parseColor("#7DD3FC") : Color.parseColor("#4D94A3B8")));
            chip.setOnClickListener(v -> {
                currentGroup = group;
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                prefs.edit()
                        .putString(KEY_GROUP, currentGroup.id)
                        .commit();
                loadAbsences(prefs);
                loadRefuerzos(prefs);
                loadRefuerzoTimes(prefs);
                loadJuicios(prefs);
                loadShiftOverrides(prefs);
                MonthWidgetProvider.refreshAll(this);
                renderAll();
                dialog.dismiss();
            });
            if (group.isThreeShifts) {
                cgThree.addView(chip);
            } else {
                cgTwo.addView(chip);
            }
        }

        if (sheet instanceof LinearLayout) {
            LinearLayout rootGroups = (LinearLayout) sheet;
            float d = getResources().getDisplayMetrics().density;
            TextView tvSoon = new TextView(this);
            tvSoon.setText("GRUPOS G / H (5×2 · 4×3) · PRÓXIMAMENTE");
            tvSoon.setTextColor(Color.parseColor("#94A3B8"));
            tvSoon.setTextSize(11f);
            tvSoon.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            sLp.topMargin = (int) (14 * d);
            sLp.bottomMargin = (int) (6 * d);
            tvSoon.setLayoutParams(sLp);
            rootGroups.addView(tvSoon);

            ChipGroup cgSoon = new ChipGroup(this);
            String[] soonGroups = {"GA", "GB", "HA", "HB"};
            for (String sg : soonGroups) {
                Chip chip = new Chip(this);
                chip.setText(sg);
                chip.setEnabled(false);
                chip.setAlpha(0.55f);
                chip.setTextColor(Color.parseColor("#CBD5E1"));
                chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#1A94A3B8")));
                chip.setChipStrokeWidth(1.5f);
                chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#4D94A3B8")));
                cgSoon.addView(chip);
            }
            rootGroups.addView(cgSoon);
        }

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private void renderAll() {
        String shortGroup = currentGroup.displayName
                .replace("2 Turnos · ", "2T · ")
                .replace("3 Turnos · ", "3T · ");
        btnGroupSelector.setText(shortGroup + " ▾");
        updateVersionLine();
        tvMonthTitle.setText(MONTH_NAMES[currentMonth.getMonthValue() - 1] + " " + currentMonth.getYear());
        View btnPrev = findViewById(R.id.btn_prev_month);
        if (btnPrev != null) {
            boolean canGoPrev = currentMonth.isAfter(MIN_MONTH);
            btnPrev.setEnabled(canGoPrev);
            btnPrev.setAlpha(canGoPrev ? 1f : 0.3f);
        }

        renderHeroToday();
        renderCalendarGrid();
        renderDayDetail(selectedDate);
        renderStats();
    }

    private void renderHeroToday() {
        LocalDate today = LocalDate.now();
        LocalDate targetDate = (selectedDate != null) ? selectedDate : today;
        boolean isToday = targetDate.equals(today);
        ShiftType effectiveShift = getEffectiveShift(targetDate);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE d MMM", new Locale("es", "ES"));
        String holiday = GijonHolidaysEngine.getHolidayName(targetDate);

        String kicker = (isToday ? "HOY · " : "") + targetDate.format(fmt).toUpperCase(new Locale("es", "ES"));
        if (holiday != null) kicker += " · ★ " + holiday.toUpperCase(new Locale("es", "ES"));
        tvHeroKicker.setText(kicker);

        String dayAbsence = dayAbsences.get(targetDate.toString());
        String heroPhrase = getHeroShiftPhrase(effectiveShift);
        if (dayAbsence != null) {
            tvHeroShift.setText(heroPhrase + " · " + getAbsenceLabel(dayAbsence));
            tvHeroBadge.setText(dayAbsence);
        } else {
            tvHeroShift.setText(heroPhrase);
            tvHeroBadge.setText(effectiveShift.code);
        }

        int heroBgRes;
        int accentColor;
        switch (effectiveShift) {
            case M:
                heroBgRes = R.drawable.bg_hero_sky;
                accentColor = Color.parseColor("#38BDF8");
                break;
            case T:
                heroBgRes = R.drawable.bg_hero_emerald;
                accentColor = Color.parseColor("#22C55E");
                break;
            case N:
                heroBgRes = R.drawable.bg_hero_navy;
                accentColor = Color.parseColor("#60A5FA");
                break;
            default:
                heroBgRes = R.drawable.bg_hero_white;
                accentColor = Color.parseColor("#0F172A");
                break;
        }
        boolean isLightHero = (effectiveShift == ShiftType.L && dayAbsence == null);
        if (dayAbsence != null) {
            int absColor = getAbsenceColor(dayAbsence);
            float d = getResources().getDisplayMetrics().density;
            GradientDrawable absHeroBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{
                            Color.argb(195, Color.red(absColor), Color.green(absColor), Color.blue(absColor)),
                            Color.argb(110, Color.red(absColor) / 2, Color.green(absColor) / 2, Color.blue(absColor) / 2)
                    }
            );
            absHeroBg.setCornerRadius(18 * d);
            absHeroBg.setStroke((int) (1.2f * d), Color.argb(140, 255, 255, 255));
            cardHeroToday.setBackground(absHeroBg);
        } else {
            cardHeroToday.setBackgroundResource(heroBgRes);
        }
        applyDynamicScreenBackground(effectiveShift, dayAbsence);

        tvHeroKicker.setTextColor(Color.parseColor(isLightHero ? "#475569" : "#E2E8F0"));
        tvHeroShift.setTextColor(Color.parseColor(isLightHero ? "#0F172A" : "#FFFFFF"));
        tvHeroStreak.setTextColor(Color.parseColor(isLightHero ? "#1E293B" : "#F1F5F9"));

        if (heroLiveDot != null) {
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            if (isToday) {
                dotBg.setColor(isLightHero ? Color.parseColor("#16A34A") : Color.parseColor("#4ADE80"));
            } else {
                dotBg.setColor(Color.parseColor("#FF1744"));
            }
            heroLiveDot.setBackground(dotBg);
        }

        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        if (dayAbsence != null) {
            int absColor = getAbsenceColor(dayAbsence);
            badgeBg.setColor(absColor);
            badgeBg.setStroke((int) (1.8f * getResources().getDisplayMetrics().density), Color.parseColor("#FFFFFF"));
            tvHeroBadge.setBackground(badgeBg);
            tvHeroBadge.setTextColor(getAbsenceTextColor(dayAbsence));
        } else {
            badgeBg.setColor(isLightHero
                    ? Color.parseColor("#1A0F172A")
                    : Color.argb(60, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
            badgeBg.setStroke((int) (2 * getResources().getDisplayMetrics().density), accentColor);
            tvHeroBadge.setBackground(badgeBg);
            tvHeroBadge.setTextColor(accentColor);
        }

        tvHeroStreak.setText(computeEffectiveStreakText(targetDate));
    }

    private boolean isEffectiveOffDay(LocalDate date) {
        ShiftType s = getEffectiveShift(date);
        return !s.isWorkDay() || dayAbsences.containsKey(date.toString());
    }

    private String computeEffectiveStreakText(LocalDate targetDate) {
        boolean currentlyOff = isEffectiveOffDay(targetDate);

        int daysBack = 0;
        LocalDate cursor = targetDate.minusDays(1);
        while (daysBack < 180 && isEffectiveOffDay(cursor) == currentlyOff) {
            daysBack++;
            cursor = cursor.minusDays(1);
        }

        int daysForward = 1;
        LocalDate nextChangeDate = targetDate.plusDays(1);
        while (daysForward < 365 && isEffectiveOffDay(nextChangeDate) == currentlyOff) {
            daysForward++;
            nextChangeDate = nextChangeDate.plusDays(1);
        }

        int dayInStreak = daysBack + 1;
        int totalStreakDays = daysBack + daysForward;
        String plural = (daysForward == 1) ? "día" : "días";

        String nextLabel;
        if (currentlyOff) {
            ShiftType nextWorkShift = getEffectiveShift(nextChangeDate);
            nextLabel = nextWorkShift.label;
        } else {
            String nextAbs = dayAbsences.get(nextChangeDate.toString());
            nextLabel = (nextAbs != null) ? getAbsenceLabel(nextAbs) : "Descanso";
        }

        return "Día " + dayInStreak + "/" + totalStreakDays
                + " · " + nextLabel + " en " + daysForward + " " + plural;
    }

    private void startHeroLivingEffects() {
        for (ValueAnimator anim : heroAnimators) {
            anim.cancel();
        }
        heroAnimators.clear();
        if (heroLiveDot != null) {
            ObjectAnimator dotPulse = ObjectAnimator.ofPropertyValuesHolder(
                    heroLiveDot,
                    PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.25f),
                    PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.25f),
                    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.25f)
            );
            dotPulse.setDuration(950);
            dotPulse.setRepeatMode(ValueAnimator.REVERSE);
            dotPulse.setRepeatCount(ValueAnimator.INFINITE);
            dotPulse.start();
            heroAnimators.add(dotPulse);
        }

        if (tvHeroBadge != null) {
            ObjectAnimator badgeBreath = ObjectAnimator.ofPropertyValuesHolder(
                    tvHeroBadge,
                    PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
                    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f)
            );
            badgeBreath.setDuration(1650);
            badgeBreath.setRepeatMode(ValueAnimator.REVERSE);
            badgeBreath.setRepeatCount(ValueAnimator.INFINITE);
            badgeBreath.start();
            heroAnimators.add(badgeBreath);
        }
    }

    private String getHeroShiftPhrase(ShiftType shift) {
        if (shift == null) return "";
        switch (shift) {
            case M: return "De mañanas";
            case T: return "De tardes";
            case N: return "De noches";
            default: return "De descanso";
        }
    }

    private void applyDynamicScreenBackground(ShiftType todayShift, String absenceCode) {
        if (rootContainer == null || todayShift == null) return;
        int topColor;
        int midColor;
        int bottomColor;
        int auroraPrimary;
        int auroraSecondary;
        if (ABS_V.equals(absenceCode)) {
            topColor = Color.parseColor("#78350F");
            midColor = Color.parseColor("#451A03");
            bottomColor = Color.parseColor("#0F172A");
            auroraPrimary = Color.parseColor("#F59E0B");
            auroraSecondary = Color.parseColor("#FDE047");
        } else if (ABS_AP.equals(absenceCode)) {
            topColor = Color.parseColor("#7C2D12");
            midColor = Color.parseColor("#431407");
            bottomColor = Color.parseColor("#0F172A");
            auroraPrimary = Color.parseColor("#F97316");
            auroraSecondary = Color.parseColor("#FB923C");
        } else if (ABS_BL.equals(absenceCode)) {
            topColor = Color.parseColor("#115E59");
            midColor = Color.parseColor("#042F2E");
            bottomColor = Color.parseColor("#0F172A");
            auroraPrimary = Color.parseColor("#0D9488");
            auroraSecondary = Color.parseColor("#2DD4BF");
        } else if (ABS_B.equals(absenceCode)) {
            topColor = Color.parseColor("#831843");
            midColor = Color.parseColor("#500724");
            bottomColor = Color.parseColor("#0F172A");
            auroraPrimary = Color.parseColor("#EC4899");
            auroraSecondary = Color.parseColor("#F472B6");
        } else if (ABS_L.equals(absenceCode)) {
            topColor = Color.parseColor("#581C87");
            midColor = Color.parseColor("#3B0764");
            bottomColor = Color.parseColor("#0F172A");
            auroraPrimary = Color.parseColor("#A855F7");
            auroraSecondary = Color.parseColor("#C084FC");
        } else {
            switch (todayShift) {
                case M:
                    topColor = Color.parseColor("#082F49");
                    midColor = Color.parseColor("#0B1D33");
                    bottomColor = Color.parseColor("#070D19");
                    auroraPrimary = Color.parseColor("#38BDF8");
                    auroraSecondary = Color.parseColor("#22D3EE");
                    break;
                case T:
                    topColor = Color.parseColor("#064E3B");
                    midColor = Color.parseColor("#0B2420");
                    bottomColor = Color.parseColor("#070D19");
                    auroraPrimary = Color.parseColor("#22C55E");
                    auroraSecondary = Color.parseColor("#14B8A6");
                    break;
                case N:
                    topColor = Color.parseColor("#0F172A");
                    midColor = Color.parseColor("#070D1F");
                    bottomColor = Color.parseColor("#020617");
                    auroraPrimary = Color.parseColor("#3B82F6");
                    auroraSecondary = Color.parseColor("#818CF8");
                    break;
                default:
                    topColor = Color.parseColor("#64748B");
                    midColor = Color.parseColor("#334155");
                    bottomColor = Color.parseColor("#1E293B");
                    auroraPrimary = Color.parseColor("#E2E8F0");
                    auroraSecondary = Color.parseColor("#93C5FD");
                    break;
            }
        }
        GradientDrawable screenBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, midColor, bottomColor}
        );
        rootContainer.setBackground(screenBg);
        if (ambientParticles != null) {
            ambientParticles.setTintColors(auroraPrimary, auroraSecondary);
        }
    }

    private void renderCalendarGrid() {
        for (ValueAnimator anim : activePulseAnimators) {
            anim.cancel();
        }
        activePulseAnimators.clear();
        todayCellView = null;
        llCalendarGrid.removeAllViews();
        LocalDate firstDay = currentMonth.atDay(1);
        int startOffset = firstDay.getDayOfWeek().getValue() - 1;
        int daysInMonth = currentMonth.lengthOfMonth();
        LocalDate today = LocalDate.now();
        float density = getResources().getDisplayMetrics().density;
        int dp3 = (int) (3 * density);
        int cellHeight = (int) (54 * density);

        int rows = (int) Math.ceil((startOffset + daysInMonth) / 7.0);
        boolean monthHasPoints = false;

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            for (int c = 0; c < 7; c++) {
                int dayNum = r * 7 + c - startOffset + 1;

                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, cellHeight, 1f);
                lp.setMargins(dp3, dp3, dp3, dp3);
                cell.setLayoutParams(lp);

                if (dayNum >= 1 && dayNum <= daysInMonth) {
                    LocalDate date = currentMonth.atDay(dayNum);
                    ShiftType shift = getEffectiveShift(date);
                    boolean isHoliday = GijonHolidaysEngine.isHoliday(date);
                    boolean isSaturday = date.getDayOfWeek() == DayOfWeek.SATURDAY;
                    boolean isSunday = date.getDayOfWeek() == DayOfWeek.SUNDAY;
                    boolean isToday = date.equals(today);
                    boolean isSelected = date.equals(selectedDate);
                    double dayPoints = shift.isWorkDay() ? PayAndPointsEngine.getPointsForDate(date, currentGroup, shift) : 0.0;
                    boolean hasPoints = dayPoints > 0;
                    String absenceCode = dayAbsences.get(date.toString());
                    boolean hasAbsence = absenceCode != null;
                    boolean isPointActive = hasPoints && !hasAbsence;

                    boolean isPatron = GijonHolidaysEngine.isPatronDay(date);
                    LocalDate nextDay = date.plusDays(1);
                    boolean nextIsFestive = nextDay.getDayOfWeek() == DayOfWeek.SATURDAY
                            || nextDay.getDayOfWeek() == DayOfWeek.SUNDAY
                            || GijonHolidaysEngine.isHoliday(nextDay);
                    boolean isDoubleHolCell = GijonHolidaysEngine.isDoubleHoliday(date)
                            || (shift == ShiftType.N && GijonHolidaysEngine.isDoubleHoliday(nextDay));
                    boolean isNightEveFestive = (shift == ShiftType.N) && !isDoubleHolCell
                            && !isHoliday && !isSunday && !isSaturday && nextIsFestive;
                    boolean isNightHalfFestive = (shift == ShiftType.N) && !isDoubleHolCell
                            && !GijonHolidaysEngine.isDoubleHoliday(date)
                            && (isSunday || isHoliday) && !nextIsFestive;

                    GradientDrawable bg = new GradientDrawable();
                    bg.setCornerRadius(12 * density);
                    if (isPatron) {
                        int baseC = getShiftBgColor(shift, true);
                        bg.setOrientation(GradientDrawable.Orientation.TL_BR);
                        bg.setColors(new int[]{Color.parseColor("#B45309"), baseC});
                    } else {
                        bg.setColor(getShiftBgColor(shift, isHoliday));
                    }

                    if (isToday) {
                        bg.setStroke((int) (3 * density), Color.parseColor("#D946EF"));
                    } else if (isSelected) {
                        bg.setStroke((int) (2 * density), Color.parseColor("#38BDF8"));
                    } else if (isPatron) {
                        bg.setStroke((int) (2.8f * density), Color.parseColor("#FACC15"));
                    } else if (isPointActive) {
                        bg.setStroke((int) (2.2f * density), Color.parseColor("#FACC15"));
                    } else if (isDoubleHolCell) {
                        bg.setStroke((int) (1.8f * density), Color.parseColor("#FDE047"));
                    } else if (isNightEveFestive) {
                        bg.setStroke((int) (1.4f * density), Color.parseColor("#FF9100"));
                    } else if (isNightHalfFestive) {
                        bg.setStroke((int) (1.2f * density), Color.parseColor("#FB7185"));
                    } else if (isHoliday) {
                        bg.setStroke((int) (1.2f * density), Color.parseColor("#FACC15"));
                    } else if (hasPoints) {
                        bg.setStroke((int) (1f * density), Color.parseColor("#6694A3B8"));
                    }
                    cell.setBackground(bg);
                    if (isToday) {
                        cell.setElevation(6f * density);
                    } else if (isPointActive || isPatron) {
                        cell.setElevation(5f * density);
                    }

                    TextView tvDay = new TextView(this);
                    tvDay.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                    tvDay.setGravity(Gravity.CENTER);
                    tvDay.setIncludeFontPadding(false);
                    tvDay.setText(String.valueOf(dayNum));
                    tvDay.setTextSize((isSunday || isSaturday || isHoliday || isNightEveFestive || isPatron) ? 12f : 11f);
                    tvDay.setTypeface(null, (isToday || isSunday || isSaturday || isHoliday || isNightEveFestive || isPatron) ? Typeface.BOLD : Typeface.NORMAL);
                    boolean isLightCell = (shift == ShiftType.L) && !isPatron;
                    tvDay.setTextColor((isHoliday || isDoubleHolCell || isPatron) ? Color.parseColor("#FDE047")
                            : (isNightHalfFestive ? Color.parseColor("#FB7185")
                                    : (isSunday ? Color.parseColor("#FF1744")
                                            : ((isSaturday || isNightEveFestive) ? Color.parseColor("#FF9100")
                                                    : (isLightCell ? Color.parseColor("#0F172A") : Color.parseColor("#E2E8F0"))))));
                    if ((!isLightCell && (isSunday || isSaturday || isHoliday || isNightEveFestive || isDoubleHolCell || isPatron)) || (isLightCell && (isHoliday || isDoubleHolCell))) {
                        tvDay.setShadowLayer(3f, 0f, 1.5f, Color.parseColor("#E6000000"));
                    }

                    String badgeSymbol = isPatron ? "🛡️"
                            : (isDoubleHolCell ? "★★"
                                    : ((isHoliday && isNightHalfFestive) ? "★½"
                                            : (isNightHalfFestive ? "½"
                                                    : (isHoliday ? "★" : null))));
                    TextView tvBadge = null;
                    if (badgeSymbol != null) {
                        tvBadge = new TextView(this);
                        tvBadge.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        tvBadge.setGravity(Gravity.CENTER);
                        tvBadge.setIncludeFontPadding(false);
                        tvBadge.setText(badgeSymbol);
                        tvBadge.setTextSize(isDoubleHolCell ? 6.5f : 8.5f);
                        tvBadge.setTypeface(null, Typeface.BOLD);
                        tvBadge.setTextColor((isNightHalfFestive && !isHoliday) ? Color.parseColor("#FB7185") : Color.parseColor("#FDE047"));
                        tvBadge.setShadowLayer(2f, 0f, 1f, Color.parseColor("#E6000000"));
                    }

                    TextView tvShift = new TextView(this);
                    tvShift.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                    tvShift.setGravity(Gravity.CENTER);
                    String refuerzoCode = dayRefuerzos.get(date.toString());
                    View shiftView;
                    if (refuerzoCode != null && !REF_PROLONG.equals(refuerzoCode)) {
                        tvShift.setText(isAutoRefuerzo(refuerzoCode) ? REF_AUTO : refuerzoCode);
                        tvShift.setTextSize(10f);
                        tvShift.setTypeface(null, Typeface.BOLD);
                        tvShift.setTextColor(Color.WHITE);
                        tvShift.setPadding((int) (4 * density), (int) (0.5f * density), (int) (4 * density), (int) (0.5f * density));
                        GradientDrawable refBg = new GradientDrawable();
                        refBg.setCornerRadius(6 * density);
                        refBg.setColor(Color.parseColor("#DC2626"));
                        tvShift.setBackground(refBg);
                        shiftView = tvShift;
                    } else if (refuerzoCode != null && REF_PROLONG.equals(refuerzoCode)) {
                        LinearLayout prRow = new LinearLayout(this);
                        prRow.setOrientation(LinearLayout.HORIZONTAL);
                        prRow.setGravity(Gravity.CENTER);
                        prRow.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        tvShift.setText(shift.code);
                        tvShift.setTextSize(11.5f);
                        tvShift.setTypeface(null, Typeface.BOLD);
                        tvShift.setTextColor(getShiftTextColor(shift));
                        prRow.addView(tvShift);

                        TextView tvPr = new TextView(this);
                        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        prLp.leftMargin = (int) (2 * density);
                        tvPr.setLayoutParams(prLp);
                        tvPr.setGravity(Gravity.CENTER);
                        tvPr.setText(REF_PROLONG);
                        tvPr.setTextSize(7.5f);
                        tvPr.setTypeface(null, Typeface.BOLD);
                        tvPr.setTextColor(Color.WHITE);
                        tvPr.setPadding((int) (2.5f * density), (int) (0.5f * density), (int) (2.5f * density), (int) (0.5f * density));
                        GradientDrawable prBg = new GradientDrawable();
                        prBg.setCornerRadius(4 * density);
                        prBg.setColor(Color.parseColor("#DC2626"));
                        tvPr.setBackground(prBg);
                        prRow.addView(tvPr);
                        shiftView = prRow;
                    } else if (hasAbsence) {
                        tvShift.setText(absenceCode);
                        tvShift.setTextSize(10f);
                        tvShift.setTypeface(null, Typeface.BOLD);
                        tvShift.setTextColor(getAbsenceTextColor(absenceCode));
                        tvShift.setPadding((int) (4 * density), (int) (0.5f * density), (int) (4 * density), (int) (0.5f * density));
                        GradientDrawable absBg = new GradientDrawable();
                        absBg.setCornerRadius(6 * density);
                        absBg.setColor(getAbsenceColor(absenceCode));
                        tvShift.setBackground(absBg);
                        shiftView = tvShift;
                    } else {
                        tvShift.setText(shift.code);
                        tvShift.setTextSize(13f);
                        tvShift.setTypeface(null, Typeface.BOLD);
                        tvShift.setTextColor(getShiftTextColor(shift));
                        shiftView = tvShift;
                    }

                    if (tvBadge != null) {
                        LinearLayout topRow = new LinearLayout(this);
                        topRow.setOrientation(LinearLayout.HORIZONTAL);
                        topRow.setGravity(Gravity.CENTER);
                        topRow.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        topRow.addView(tvDay);
                        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        badgeLp.leftMargin = (int) ((isDoubleHolCell ? 0.5f : 1.5f) * density);
                        tvBadge.setLayoutParams(badgeLp);
                        topRow.addView(tvBadge);
                        cell.addView(topRow);
                    } else {
                        cell.addView(tvDay);
                    }
                    String juicioCode = dayJuicios.get(date.toString());
                    if (juicioCode != null) {
                        LinearLayout juiRow = new LinearLayout(this);
                        juiRow.setOrientation(LinearLayout.HORIZONTAL);
                        juiRow.setGravity(Gravity.CENTER);
                        juiRow.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        juiRow.addView(shiftView);

                        TextView tvJui = new TextView(this);
                        LinearLayout.LayoutParams jLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        jLp.leftMargin = (int) (2 * density);
                        tvJui.setLayoutParams(jLp);
                        tvJui.setGravity(Gravity.CENTER);
                        tvJui.setText(juicioCode);
                        tvJui.setTextSize(7.5f);
                        tvJui.setTypeface(null, Typeface.BOLD);
                        tvJui.setTextColor(Color.WHITE);
                        tvJui.setPadding((int) (2.5f * density), (int) (0.5f * density), (int) (2.5f * density), (int) (0.5f * density));
                        GradientDrawable jBg = new GradientDrawable();
                        jBg.setCornerRadius(4 * density);
                        jBg.setColor(Color.parseColor("#0284C7"));
                        tvJui.setBackground(jBg);
                        juiRow.addView(tvJui);
                        shiftView = juiRow;
                    }
                    cell.addView(shiftView);

                    if (isToday) {
                        todayCellView = cell;
                    }

                    TextView tvHoyRef = null;
                    if (hasPoints) {
                        monthHasPoints = true;
                        final boolean drawRedStrike = !isPointActive;
                        final Paint redStrikePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                        redStrikePaint.setColor(Color.parseColor("#FF1744"));
                        redStrikePaint.setStrokeWidth(1.6f * density);
                        redStrikePaint.setStrokeCap(Paint.Cap.ROUND);

                        TextView tvPts = new TextView(this) {
                            @Override
                            protected void onDraw(Canvas canvas) {
                                super.onDraw(canvas);
                                if (drawRedStrike) {
                                    float y = getHeight() / 2f;
                                    canvas.drawLine(2f * density, y, getWidth() - 2f * density, y, redStrikePaint);
                                }
                            }
                        };
                        LinearLayout.LayoutParams ptsLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        ptsLp.topMargin = (int) (1 * density);
                        tvPts.setLayoutParams(ptsLp);
                        tvPts.setGravity(Gravity.CENTER);
                        tvPts.setMaxLines(1);
                        tvPts.setPadding((int) (4.5f * density), (int) (0.5f * density), (int) (4.5f * density), (int) (0.5f * density));
                        tvPts.setText(PayAndPointsEngine.formatPointPill(dayPoints));
                        tvPts.setTextSize(8.5f);
                        tvPts.setTypeface(null, Typeface.BOLD);

                        GradientDrawable pillBg = new GradientDrawable();
                        pillBg.setCornerRadius(6f * density);
                        if (isPointActive) {
                            boolean isProvisionalPts = PayAndPointsEngine.isProvisionalPointDate(date, shift);
                            pillBg.setColor(Color.parseColor("#FACC15"));
                            tvPts.setTextColor(Color.parseColor("#0F172A"));
                            tvPts.setBackground(pillBg);
                            ObjectAnimator pulse = ObjectAnimator.ofPropertyValuesHolder(
                                    cell,
                                    PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.035f),
                                    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.035f),
                                    PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.86f)
                            );
                            pulse.setDuration(1250);
                            pulse.setRepeatMode(ValueAnimator.REVERSE);
                            pulse.setRepeatCount(ValueAnimator.INFINITE);
                            pulse.start();
                            activePulseAnimators.add(pulse);
                            if (isProvisionalPts) {
                                ObjectAnimator pillFade = ObjectAnimator.ofFloat(tvPts, View.ALPHA, 1f, 0.12f);
                                pillFade.setDuration(1250);
                                pillFade.setRepeatMode(ValueAnimator.REVERSE);
                                pillFade.setRepeatCount(ValueAnimator.INFINITE);
                                pillFade.start();
                                activePulseAnimators.add(pillFade);
                            }
                        } else {
                            pillBg.setColor(Color.parseColor("#660F172A"));
                            pillBg.setStroke((int) (0.8f * density), Color.parseColor("#8094A3B8"));
                            tvPts.setTextColor(Color.parseColor("#CBD5E1"));
                            tvPts.setBackground(pillBg);
                        }
                        cell.addView(tvPts);
                    } else if (isToday) {
                        TextView tvHoy = new TextView(this);
                        tvHoy.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        tvHoy.setGravity(Gravity.CENTER);
                        tvHoy.setText("HOY");
                        tvHoy.setTextSize(7.5f);
                        tvHoy.setTypeface(null, Typeface.BOLD);
                        tvHoy.setTextColor(shift == ShiftType.L
                                ? Color.parseColor("#C026D3")
                                : Color.parseColor("#F5D0FE"));
                        if (shift != ShiftType.L) {
                            tvHoy.setShadowLayer(2.5f, 0f, 1f, Color.parseColor("#CC000000"));
                        }
                        cell.addView(tvHoy);
                        tvHoyRef = tvHoy;
                    }

                    if (isToday) {
                        final GradientDrawable todayBgRef = bg;
                        final View todayCellRef = cell;
                        final TextView todayLblRef = tvHoyRef;
                        final int todayStrokePx = (int) (3 * density);
                        final ArgbEvaluator argbEval = new ArgbEvaluator();
                        final int magentaDeep = Color.parseColor("#D946EF");
                        final int magentaGlow = Color.parseColor("#F5D0FE");
                        ValueAnimator todayBreath = ValueAnimator.ofFloat(0f, 1f);
                        todayBreath.setDuration(1750);
                        todayBreath.setRepeatMode(ValueAnimator.REVERSE);
                        todayBreath.setRepeatCount(ValueAnimator.INFINITE);
                        todayBreath.setInterpolator(new AccelerateDecelerateInterpolator());
                        todayBreath.addUpdateListener(anim -> {
                            float f = (float) anim.getAnimatedValue();
                            int cStroke = (int) argbEval.evaluate(f, magentaDeep, magentaGlow);
                            todayBgRef.setStroke(todayStrokePx, cStroke);
                            todayCellRef.setElevation((4.5f + 4.5f * f) * density);
                            if (todayLblRef != null) {
                                todayLblRef.setAlpha(0.75f + 0.25f * f);
                            }
                        });
                        todayBreath.start();
                        activePulseAnimators.add(todayBreath);
                    }

                    cell.setOnClickListener(v -> {
                        selectedDate = date;
                        if (isEditingAbsences) {
                            hapticTap(v);
                            applyDayEditTool(date, selectedAbsenceCode);
                        } else {
                            hapticTick(v);
                        }
                        renderHeroToday();
                        renderCalendarGrid();
                        renderDayDetail(date);
                    });
                    cell.setOnLongClickListener(v -> {
                        hapticConfirm(v);
                        selectedDate = date;
                        showDayEditBottomSheet(date);
                        return true;
                    });
                }
                row.addView(cell);
            }
            llCalendarGrid.addView(row);
        }
    }

    private int getShiftBgColor(ShiftType shift, boolean isHoliday) {
        switch (shift) {
            case M: return Color.parseColor("#B30EA5E9");
            case T: return Color.parseColor("#B316A34A");
            case N: return Color.parseColor("#991E3A8A");
            default: return Color.parseColor("#F1F5F9");
        }
    }

    private int getShiftTextColor(ShiftType shift) {
        switch (shift) {
            case M: return Color.parseColor("#FFFFFF");
            case T: return Color.parseColor("#FFFFFF");
            case N: return Color.parseColor("#60A5FA");
            default: return Color.parseColor("#0F172A");
        }
    }

    private void renderDayDetail(LocalDate date) {
        if (date == null) return;
        ShiftType shift = getEffectiveShift(date);
        String holidayName = GijonHolidaysEngine.getHolidayName(date);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", new Locale("es", "ES"));
        String dateStr = date.format(fmt);
        if (!dateStr.isEmpty()) {
            dateStr = dateStr.substring(0, 1).toUpperCase(new Locale("es", "ES")) + dateStr.substring(1);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(dateStr).append(" · ").append(shift.label);
        String absenceCode = dayAbsences.get(date.toString());
        if (absenceCode != null) {
            sb.append("\n● Ausencia: ").append(getAbsenceLabel(absenceCode)).append(" (").append(absenceCode).append(")");
        }
        String refuerzoCode = dayRefuerzos.get(date.toString());
        if (refuerzoCode != null) {
            String refDisp = isAutoRefuerzo(refuerzoCode) ? REF_AUTO : refuerzoCode;
            sb.append("\n● Refuerzo: ").append(getRefuerzoLabel(refuerzoCode)).append(" (").append(refDisp).append(")");
            int[] rng = getRefuerzoTimeRange(date.toString());
            if (rng == null) {
                sb.append(" · ⚠ Falta horario");
            } else {
                String rangeStr = com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(rng[0])
                        + "–" + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(rng[1]);
                com.zeustata.calendarioturnos.engine.RefuerzoCalculator.Result rc =
                        com.zeustata.calendarioturnos.engine.RefuerzoCalculator.calculate(date, refuerzoCode, rng[0], rng[1]);
                if (rc.active) {
                    sb.append(" · ").append(rangeStr)
                            .append(" (").append(com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.totalMinutes))
                            .append(" · ").append(fmtMoney(rc.totalAmount))
                            .append(rc.points > 0 ? " · " + PayAndPointsEngine.formatPoints(rc.points) : "")
                            .append(")");
                } else {
                    sb.append(" · ").append(rangeStr);
                }
            }
        }
        String juicioCode = dayJuicios.get(date.toString());
        if (juicioCode != null) {
            if (JUI_COBRAR.equals(juicioCode)) {
                double jRate = getJuicioRateForYear(date.getYear());
                sb.append("\n● Juicio: Juicio a cobrar (JC · +")
                        .append(fmtMoney(jRate)).append(")");
            } else if (JUI_HORAS.equals(juicioCode)) {
                sb.append("\n● Juicio: Juicio horas (JH · +").append(JUICIO_HOURS).append(" h)");
            } else {
                sb.append("\n● Juicio: ").append(getJuicioLabel(juicioCode)).append(" (").append(juicioCode).append(")");
            }
        }
        if (holidayName != null) {
            sb.append("\n★ Festivo: ").append(holidayName);
        }
        double pts = shift.isWorkDay() ? PayAndPointsEngine.getPointsForDate(date, currentGroup, shift) : 0.0;
        String provisionalReason = null;
        if (pts > 0) {
            boolean active = (absenceCode == null);
            if (active) {
                provisionalReason = PayAndPointsEngine.getProvisionalPointReason(date, shift);
                sb.append("\n✦ Puntos: ").append(PayAndPointsEngine.formatPoints(pts))
                        .append(" (+").append(fmtMoney(pts * PayAndPointsEngine.RATE_PER_POINT))
                        .append(provisionalReason != null ? ")" : ") · Activo");
            } else {
                sb.append("\n✦ Puntos: ").append(PayAndPointsEngine.formatPoints(pts))
                        .append(" · No suma (0,00 € · ").append(getAbsenceLabel(absenceCode)).append(")");
            }
        }
        if (provisionalReason != null) {
            String warnLine = "\n⚠ " + provisionalReason;
            int start = sb.length();
            sb.append(warnLine);
            android.text.SpannableString spannable = new android.text.SpannableString(sb.toString());
            spannable.setSpan(new android.text.style.ForegroundColorSpan(Color.parseColor("#FACC15")),
                    start + 1, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                    start + 1, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tvDayDetail.setText(spannable);
        } else {
            tvDayDetail.setText(sb.toString());
        }
    }

    private double sumRefuerzoPointsRange(LocalDate start, LocalDate end) {
        if (end.getYear() < com.zeustata.calendarioturnos.engine.RefuerzoCalculator.MIN_ACTIVE_YEAR) {
            return 0.0;
        }
        double sum = 0.0;
        for (Map.Entry<String, String> e : dayRefuerzos.entrySet()) {
            try {
                LocalDate rd = LocalDate.parse(e.getKey());
                if (rd.isBefore(start) || rd.isAfter(end)) continue;
                int[] rng = getRefuerzoTimeRange(e.getKey());
                if (rng == null) continue;
                com.zeustata.calendarioturnos.engine.RefuerzoCalculator.Result rc =
                        com.zeustata.calendarioturnos.engine.RefuerzoCalculator.calculate(rd, e.getValue(), rng[0], rng[1]);
                if (rc.active && rc.points > 0) {
                    sum += rc.points;
                }
            } catch (Exception ignored) {}
        }
        return sum;
    }

    private void renderStats() {
        tvStatsTitle.setText("Resumen de " + MONTH_NAMES[currentMonth.getMonthValue() - 1]);
        ShiftStats s = ShiftCalendarEngine.computeMonthStats(
                currentMonth.getYear(), currentMonth.getMonthValue(), currentGroup, dayShiftOverrides);

        PaySummary pay = PayAndPointsEngine.computeMonthPay(
                currentMonth.getYear(), currentMonth.getMonthValue(), currentGroup, dayAbsences.keySet(), dayShiftOverrides);

        if (currentMonth.getYear() >= com.zeustata.calendarioturnos.engine.RefuerzoCalculator.MIN_ACTIVE_YEAR) {
            int year = currentMonth.getYear();
            int month = currentMonth.getMonthValue();
            double monthRefPts = sumRefuerzoPointsRange(currentMonth.atDay(1), currentMonth.atEndOfMonth());
            if (monthRefPts > 0) {
                pay.activePoints += monthRefPts;
                pay.totalPossiblePoints += monthRefPts;
                pay.pointsAmount = pay.activePoints * PayAndPointsEngine.RATE_PER_POINT;
            }
            int qStartMonth = (pay.currentQuarter - 1) * 3 + 1;
            double qRefPts = sumRefuerzoPointsRange(
                    LocalDate.of(year, qStartMonth, 1),
                    YearMonth.of(year, qStartMonth + 2).atEndOfMonth());
            if (qRefPts > 0) {
                pay.quarterAccumulatedPoints += qRefPts;
                pay.quarterAccumulatedAmount = pay.quarterAccumulatedPoints * PayAndPointsEngine.RATE_PER_POINT;
            }
            if (pay.isPayoutMonth) {
                double payoutRefPts = 0.0;
                if (month == 4 || month == 7 || month == 10) {
                    int prevQ = (month == 4) ? 1 : (month == 7 ? 2 : 3);
                    int sM = (prevQ - 1) * 3 + 1;
                    payoutRefPts = sumRefuerzoPointsRange(
                            LocalDate.of(year, sM, 1),
                            YearMonth.of(year, sM + 2).atEndOfMonth());
                } else if (month == 1 && year >= 2028) {
                    int prevYear = year - 1;
                    payoutRefPts = sumRefuerzoPointsRange(
                            LocalDate.of(prevYear, 10, 1),
                            LocalDate.of(prevYear, 12, 31));
                }
                if (payoutRefPts > 0) {
                    pay.payoutPoints += payoutRefPts;
                    pay.payoutAmount = pay.payoutPoints * PayAndPointsEngine.RATE_PER_POINT;
                    pay.totalGross += payoutRefPts * PayAndPointsEngine.RATE_PER_POINT;
                }
            }
        }

        llKpiRow1.removeAllViews();
        llKpiRow2.removeAllViews();
        llKpiRow2.setVisibility(View.VISIBLE);

        llKpiRow1.addView(buildMultiColorShiftsTile(s.mornings, s.afternoons, s.nights, s.offDays, currentGroup.isThreeShifts));
        llKpiRow2.addView(buildTriColorHolidayTile(pay, currentMonth.getYear() >= 2027));

        int cJc = countMonthJuiciosByCode(JUI_COBRAR);
        int cJh = countMonthJuiciosByCode(JUI_HORAS);
        double juiciosAmount = cJc * getJuicioRateForYear(currentMonth.getYear());
        int juiciosHours = cJh * JUICIO_HOURS;

        int totalRef = getMonthRefuerzosTotal();
        double refEuros = 0.0;
        int refWithTime = 0;
        int refMissingTime = 0;
        boolean is2027PlusRef = currentMonth.getYear() >= com.zeustata.calendarioturnos.engine.RefuerzoCalculator.MIN_ACTIVE_YEAR;
        if (totalRef > 0 && is2027PlusRef) {
            String ymP = currentMonth.toString() + "-";
            for (Map.Entry<String, String> e : dayRefuerzos.entrySet()) {
                if (!e.getKey().startsWith(ymP)) continue;
                int[] rng = getRefuerzoTimeRange(e.getKey());
                if (rng == null) {
                    refMissingTime++;
                    continue;
                }
                try {
                    LocalDate rd = LocalDate.parse(e.getKey());
                    com.zeustata.calendarioturnos.engine.RefuerzoCalculator.Result rc =
                            com.zeustata.calendarioturnos.engine.RefuerzoCalculator.calculate(rd, e.getValue(), rng[0], rng[1]);
                    if (rc.active) {
                        refWithTime++;
                        refEuros += rc.totalAmount;
                    }
                } catch (Exception ignored) {}
            }
        }

        double grandTotalGross = pay.totalGross + juiciosAmount + refEuros;

        tvPayTotal.setText(moneyUnlocked ? ("+" + fmtMoney(grandTotalGross)) : "+•••,•• €");

        if (llPayBar != null) {
            llPayBar.removeAllViews();
            llPayBar.setVisibility(moneyUnlocked ? View.VISIBLE : View.GONE);
            double total = Math.max(0.01, grandTotalGross);
            addPayBarSegment(llPayBar, (float) (pay.holidaysAmount / total), "#FB923C");
            addPayBarSegment(llPayBar, (float) (pay.shiftsAmount / total), "#4ADE80");
            if (refEuros > 0) {
                addPayBarSegment(llPayBar, (float) (refEuros / total), "#DC2626");
            }
            if (juiciosAmount > 0) {
                addPayBarSegment(llPayBar, (float) (juiciosAmount / total), "#0284C7");
            }
            if (currentMonth.getYear() >= 2027 && pay.isLinearPayoutMonth) {
                addPayBarSegment(llPayBar, (float) (pay.linearPayoutAmount / total), "#38BDF8");
            }
            double barPointsAmt = (currentMonth.getYear() >= 2027)
                    ? (pay.isPayoutMonth ? pay.payoutAmount : 0.0)
                    : pay.pointsAmount;
            addPayBarSegment(llPayBar, (float) (barPointsAmt / total), "#FDE047");
        }

        boolean isDimmedHistoric = currentMonth.getYear() < 2026
                || (currentMonth.getYear() == 2026 && currentMonth.getMonthValue() < 12);
        if (llPayRows != null && llPayRows.getParent() instanceof View) {
            ((View) llPayRows.getParent()).setAlpha(isDimmedHistoric ? 0.45f : 1.0f);
        }

        if (llPayRows != null) {
            llPayRows.removeAllViews();
            addPayRow(llPayRows, "#FB923C", "Festivos, Dom. y Sáb.", fmtMoney(pay.holidaysAmount), "#F1F5F9");
            addPayRow(llPayRows, "#4ADE80", "Tardes y Noches", fmtMoney(pay.shiftsAmount), "#F1F5F9");
            if (currentMonth.getYear() >= 2027) {
                if (pay.isLinearPayoutMonth) {
                    addPayRow(llPayRows, "#38BDF8", "Productividad Lineal", fmtMoney(pay.linearPayoutAmount), "#38BDF8");
                }
                if (pay.isPayoutMonth) {
                    addPayRow(llPayRows, "#FDE047", "Productividad Variable", fmtMoney(pay.payoutAmount), "#FDE047");
                }
            } else if (isDimmedHistoric) {
                addPayRow(llPayRows, "#94A3B8", "ℹ️ Estimación orientativa · Histórico anterior", "", "#94A3B8");
            }
            if (totalRef > 0) {
                if (!is2027PlusRef) {
                    addPayRow(llPayRows, "#DC2626", "Refuerzos (" + totalRef + ") (en pruebas)", "Sin cálculo (2026)", "#FCA5A5");
                } else if (refWithTime == 0) {
                    addPayRow(llPayRows, "#DC2626", "Refuerzos (" + totalRef + ") (en pruebas)", "Falta horario", "#FCA5A5");
                } else {
                    String val = fmtMoney(refEuros)
                            + (refMissingTime > 0 ? " (+" + refMissingTime + " sin hora)" : "");
                    addPayRow(llPayRows, "#DC2626", "Refuerzos (" + totalRef + ") (en pruebas)", val, "#FCA5A5");
                }
            }
            if (cJc > 0) {
                addPayRow(llPayRows, "#0284C7", "Juicios a cobrar (" + cJc + ")", fmtMoney(juiciosAmount), "#7DD3FC");
            }
            if (cJh > 0) {
                addPayRow(llPayRows, "#38BDF8", "Juicios en horas (" + cJh + ")", "+" + juiciosHours + " h", "#7DD3FC");
            }
        }
    }

    private void addPayBarSegment(LinearLayout bar, float weight, String hex) {
        if (weight <= 0.005f) return;
        float d = getResources().getDisplayMetrics().density;
        View seg = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight);
        lp.setMargins((int) (1 * d), 0, (int) (1 * d), 0);
        seg.setLayoutParams(lp);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(3 * d);
        bg.setColor(Color.parseColor(hex));
        seg.setBackground(bg);
        bar.addView(seg);
    }

    private void addPayRow(LinearLayout container, String dotHex, String label, String amount, String amountHex) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = (int) (4 * d);
        row.setLayoutParams(rlp);

        View dot = new View(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (7 * d), (int) (7 * d));
        dlp.setMarginEnd((int) (7 * d));
        dot.setLayoutParams(dlp);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.parseColor(dotHex));
        dot.setBackground(dotBg);

        TextView tvLbl = new TextView(this);
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvLbl.setText(label);
        tvLbl.setTextColor(Color.parseColor("#CBD5E1"));
        tvLbl.setTextSize(11.5f);

        TextView tvAmt = new TextView(this);
        tvAmt.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvAmt.setText(amount);
        tvAmt.setTextColor(Color.parseColor(amountHex));
        tvAmt.setTextSize(12.5f);
        tvAmt.setTypeface(null, Typeface.BOLD);

        row.addView(dot);
        row.addView(tvLbl);
        row.addView(tvAmt);
        container.addView(row);
    }

    private View buildMultiColorShiftsTile(int mornings, int afternoons, int nights, int offDays, boolean isThreeShifts) {
        if (isThreeShifts || nights > 0) {
            return buildSegmentedKpiRow(
                    new String[]{String.valueOf(mornings), String.valueOf(afternoons), String.valueOf(nights), String.valueOf(offDays)},
                    new String[]{"Mañanas", "Tardes", "Noches", "Descanso"},
                    new String[]{"#38BDF8", "#4ADE80", "#60A5FA", "#F8FAFC"}
            );
        }
        return buildSegmentedKpiRow(
                new String[]{String.valueOf(mornings), String.valueOf(afternoons), String.valueOf(offDays)},
                new String[]{"Mañanas", "Tardes", "Descanso"},
                new String[]{"#38BDF8", "#4ADE80", "#F8FAFC"}
        );
    }

    private void showFestivesBreakdownSheet(PaySummary pay) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_rates, null);

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        String monthName = MONTH_NAMES[currentMonth.getMonthValue() - 1] + " " + currentMonth.getYear();
        tvTitle.setText("Desglose de Festivos · " + monthName);

        double totalFestives = pay.effectiveSaturdays + pay.effectiveSundays + pay.effectiveHolidays;
        int cLabel = Color.parseColor("#CBD5E1");
        int cMuted = Color.parseColor("#94A3B8");
        int cFest = Color.parseColor("#38BDF8");
        int cPts = Color.parseColor("#FACC15");

        SpannableStringBuilder sb = new SpannableStringBuilder();
        appendSectionHeader(sb, "RESUMEN DEL MES", cFest);
        appendRateRow(sb, "• Sábados (incl. viernes noche): ", PayAndPointsEngine.formatCount(pay.effectiveSaturdays), cLabel, cFest);
        appendRateRow(sb, "• Domingos (incl. sáb. / dom. ½): ", PayAndPointsEngine.formatCount(pay.effectiveSundays), cLabel, cFest);
        appendRateRow(sb, "• Festivos / Dobles / Patrón: ", PayAndPointsEngine.formatCount(pay.effectiveHolidays), cLabel, cFest);
        appendRateRow(sb, "• Total Festivos: ", PayAndPointsEngine.formatCount(totalFestives) + " (" + fmtMoney(pay.holidaysAmount) + ")", cLabel, cFest);
        appendRateRow(sb, "• Puntos activos: ", PayAndPointsEngine.formatPoints(pay.activePoints) + " (" + fmtMoney(pay.pointsAmount) + ")", cLabel, cPts);

        appendSectionHeader(sb, "DÍAS QUE SUMAN", cFest);
        if (pay.festiveBreakdown.isEmpty()) {
            appendRateRow(sb, "", "Ningún día festivo trabajado este mes.", cMuted, cMuted);
        } else {
            for (String line : pay.festiveBreakdown) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    appendRateRow(sb, line.substring(0, colon + 1) + " ", line.substring(colon + 1).trim(), cLabel, cFest);
                } else {
                    appendRateRow(sb, "• ", line, cMuted, cLabel);
                }
            }
        }
        tvBody.setText(sb);
        tvNote.setText("Incluye noches víspera (7 h festivas = 1,0), noches salientes (1 h = 0,5) y dobles festivos (25 dic / 1 ene = 2,0).");

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private void showAnnualCalendarDialog(int initialYear) {
        final int[] activeYear = {initialYear};
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B1120"));
        root.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (12 * d));

        // Barra superior: ◀ ANUARIO YYYY ▶ + ✕
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, 0, 0, (int) (8 * d));

        TextView btnPrevY = new TextView(this);
        btnPrevY.setText("◀");
        btnPrevY.setTextColor(Color.parseColor("#38BDF8"));
        btnPrevY.setTextSize(18f);
        btnPrevY.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));

        TextView tvTitle = new TextView(this);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setTextColor(Color.parseColor("#FACC15"));
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(null, Typeface.BOLD);

        TextView btnNextY = new TextView(this);
        btnNextY.setText("▶");
        btnNextY.setTextColor(Color.parseColor("#38BDF8"));
        btnNextY.setTextSize(18f);
        btnNextY.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));

        TextView btnClose = new TextView(this);
        btnClose.setText("✕");
        btnClose.setTextColor(Color.parseColor("#94A3B8"));
        btnClose.setTextSize(18f);
        btnClose.setTypeface(null, Typeface.BOLD);
        btnClose.setPadding((int) (12 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
        btnClose.setOnClickListener(v -> dialog.dismiss());

        topBar.addView(btnPrevY);
        topBar.addView(tvTitle);
        topBar.addView(btnNextY);
        topBar.addView(btnClose);
        root.addView(topBar);

        TextView tvSub = new TextView(this);
        tvSub.setGravity(Gravity.CENTER);
        tvSub.setTextColor(Color.parseColor("#CBD5E1"));
        tvSub.setTextSize(11.5f);
        tvSub.setPadding(0, 0, 0, (int) (10 * d));
        root.addView(tvSub);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout monthsContainer = new LinearLayout(this);
        monthsContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(monthsContainer);
        root.addView(scroll);

        // Botón Exportar PDF A4 para imprimir / compartir
        TextView btnExport = new TextView(this);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.topMargin = (int) (10 * d);
        btnExport.setLayoutParams(elp);
        btnExport.setGravity(Gravity.CENTER);
        btnExport.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        btnExport.setText("📄 Exportar Anuario PDF A4 (Imprimir / Compartir)");
        btnExport.setTextColor(Color.parseColor("#0F172A"));
        btnExport.setTextSize(13.5f);
        btnExport.setTypeface(null, Typeface.BOLD);
        GradientDrawable expBg = new GradientDrawable();
        expBg.setCornerRadius(12 * d);
        expBg.setColor(Color.parseColor("#FACC15"));
        btnExport.setBackground(expBg);
        btnExport.setOnClickListener(v -> {
            hapticTick(v);
            AnnualPdfExporter.exportAndShare(this, activeYear[0], currentGroup, dayShiftOverrides, dayAbsences);
        });
        root.addView(btnExport);

        Runnable renderYear = () -> {
            int y = Math.max(MIN_MONTH.getYear(), activeYear[0]);
            activeYear[0] = y;
            boolean canPrevYear = y > MIN_MONTH.getYear();
            btnPrevY.setEnabled(canPrevYear);
            btnPrevY.setAlpha(canPrevYear ? 1f : 0.3f);
            tvTitle.setText("ANUARIO " + y);
            ShiftStats ys = ShiftCalendarEngine.computeYearStats(y, currentGroup, dayShiftOverrides);
            tvSub.setText(currentGroup.displayName + "  ·  M: " + ys.mornings + " · T: " + ys.afternoons
                    + ((currentGroup.isThreeShifts || ys.nights > 0) ? (" · N: " + ys.nights) : "") + " · D: " + ys.offDays);

            monthsContainer.removeAllViews();
            String[] dows = {"L", "M", "X", "J", "V", "S", "D"};
            for (int row = 0; row < 6; row++) {
                LinearLayout pairRow = new LinearLayout(this);
                pairRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams prp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                prp.bottomMargin = (int) (8 * d);
                pairRow.setLayoutParams(prp);

                for (int col = 0; col < 2; col++) {
                    int m = row * 2 + col + 1;
                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(LinearLayout.VERTICAL);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (col == 0) clp.rightMargin = (int) (4 * d);
                    else clp.leftMargin = (int) (4 * d);
                    card.setLayoutParams(clp);
                    card.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
                    GradientDrawable cbg = new GradientDrawable();
                    cbg.setCornerRadius(10 * d);
                    cbg.setColor(Color.parseColor("#162033"));
                    cbg.setStroke((int) (1 * d), Color.parseColor("#334155"));
                    card.setBackground(cbg);

                    TextView mTitle = new TextView(this);
                    mTitle.setText(MONTH_NAMES[m - 1].toUpperCase(new Locale("es", "ES")));
                    mTitle.setTextColor(Color.parseColor("#38BDF8"));
                    mTitle.setTextSize(10.5f);
                    mTitle.setTypeface(null, Typeface.BOLD);
                    mTitle.setGravity(Gravity.CENTER);
                    mTitle.setPadding(0, 0, 0, (int) (4 * d));
                    card.addView(mTitle);

                    // Cabecera L M X J V S D
                    LinearLayout dowRow = new LinearLayout(this);
                    dowRow.setOrientation(LinearLayout.HORIZONTAL);
                    for (int k = 0; k < 7; k++) {
                        TextView dt = new TextView(this);
                        dt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        dt.setGravity(Gravity.CENTER);
                        dt.setText(dows[k]);
                        dt.setTextSize(8f);
                        dt.setTypeface(null, Typeface.BOLD);
                        dt.setTextColor(k == 5 ? Color.parseColor("#FF9100") : (k == 6 ? Color.parseColor("#FF5252") : Color.parseColor("#94A3B8")));
                        dowRow.addView(dt);
                    }
                    card.addView(dowRow);

                    YearMonth ym = YearMonth.of(y, m);
                    int firstDow = ym.atDay(1).getDayOfWeek().getValue();
                    int len = ym.lengthOfMonth();
                    int dayCursor = 1;
                    for (int w = 0; w < 6 && dayCursor <= len; w++) {
                        LinearLayout wRow = new LinearLayout(this);
                        wRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int k = 1; k <= 7; k++) {
                            TextView cell = new TextView(this);
                            LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, (int) (18 * d), 1f);
                            cellLp.setMargins((int) (0.7f * d), (int) (0.7f * d), (int) (0.7f * d), (int) (0.7f * d));
                            cell.setLayoutParams(cellLp);
                            cell.setGravity(Gravity.CENTER);
                            cell.setTextSize(8f);
                            cell.setIncludeFontPadding(false);
                            if ((w == 0 && k < firstDow) || dayCursor > len) {
                                cell.setText("");
                            } else {
                                LocalDate dt = ym.atDay(dayCursor);
                                ShiftType st = ShiftCalendarEngine.getEffectiveShift(dt, currentGroup, dayShiftOverrides);
                                String absCode = dayAbsences.get(dt.toString());
                                boolean isPat = GijonHolidaysEngine.isPatronDay(dt);
                                boolean isH = GijonHolidaysEngine.isHoliday(dt);
                                cell.setText(String.valueOf(dayCursor));
                                cell.setTypeface(null, (isPat || isH || absCode != null) ? Typeface.BOLD : Typeface.NORMAL);
                                GradientDrawable dbg = new GradientDrawable();
                                dbg.setCornerRadius(3 * d);
                                if (absCode != null) {
                                    dbg.setColor(getAbsenceColor(absCode));
                                    cell.setTextColor(getAbsenceTextColor(absCode));
                                } else if (isPat) {
                                    dbg.setColor(Color.parseColor("#CA8A04"));
                                    cell.setTextColor(Color.WHITE);
                                } else {
                                    dbg.setColor(getShiftBgColor(st, isH));
                                    cell.setTextColor(st == ShiftType.L ? Color.parseColor("#0F172A") : Color.WHITE);
                                }
                                if (isH || isPat) {
                                    dbg.setStroke((int) (1 * d), Color.parseColor("#FACC15"));
                                }
                                cell.setBackground(dbg);
                                dayCursor++;
                            }
                            wRow.addView(cell);
                        }
                        card.addView(wRow);
                    }
                    pairRow.addView(card);
                }
                monthsContainer.addView(pairRow);
            }
        };

        btnPrevY.setOnClickListener(v -> {
            if (activeYear[0] > MIN_MONTH.getYear()) {
                activeYear[0]--;
                renderYear.run();
            }
        });
        btnNextY.setOnClickListener(v -> { activeYear[0]++; renderYear.run(); });
        renderYear.run();

        dialog.setContentView(root);
        dialog.show();
    }

    private void showPointsBreakdownSheet(PaySummary pay) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_rates, null);

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        String monthName = MONTH_NAMES[currentMonth.getMonthValue() - 1] + " " + currentMonth.getYear();
        tvTitle.setText("Desglose de Puntos · " + monthName);

        int cLabel = Color.parseColor("#CBD5E1");
        int cMuted = Color.parseColor("#94A3B8");
        int cPts = Color.parseColor("#FACC15");
        int cSky = Color.parseColor("#38BDF8");
        int cRef = Color.parseColor("#F87171");

        double monthRefPts = (currentMonth.getYear() >= com.zeustata.calendarioturnos.engine.RefuerzoCalculator.MIN_ACTIVE_YEAR)
                ? sumRefuerzoPointsRange(currentMonth.atDay(1), currentMonth.atEndOfMonth())
                : 0.0;
        double monthQuadPts = Math.max(0.0, pay.activePoints - monthRefPts);

        SpannableStringBuilder sb = new SpannableStringBuilder();
        appendSectionHeader(sb, "RESUMEN DE PUNTOS", cPts);
        appendRateRow(sb, "• Generados este mes: ",
                PayAndPointsEngine.formatPoints(pay.activePoints) + " (" + fmtMoney(pay.pointsAmount) + ")", cLabel, cPts);
        if (monthRefPts > 0) {
            appendRateRow(sb, "   · Cuadrante: ",
                    PayAndPointsEngine.formatPoints(monthQuadPts) + " (" + fmtMoney(monthQuadPts * PayAndPointsEngine.RATE_PER_POINT) + ")", cMuted, cLabel);
            appendRateRow(sb, "   · Refuerzos / prolong.: ",
                    "+" + PayAndPointsEngine.formatPoints(monthRefPts) + " (" + fmtMoney(monthRefPts * PayAndPointsEngine.RATE_PER_POINT) + ")", cMuted, cRef);
        }
        if (currentMonth.getYear() >= 2027) {
            String[] qMonths = {"", "Ene–Mar · Abril", "Abr–Jun · Julio", "Jul–Sep · Octubre", "Oct–Dic · Enero"};
            appendRateRow(sb, "• Acumulado T" + pay.currentQuarter + " (" + qMonths[pay.currentQuarter] + "): ",
                    PayAndPointsEngine.formatPoints(pay.quarterAccumulatedPoints) + " (" + fmtMoney(pay.quarterAccumulatedAmount) + ")", cLabel, cSky);
            if (pay.isPayoutMonth) {
                appendRateRow(sb, "• Cobro este mes (" + pay.payoutQuarterLabel + "): ",
                        PayAndPointsEngine.formatPoints(pay.payoutPoints) + " (" + fmtMoney(pay.payoutAmount) + ")", cLabel, cPts);
            }
        }
        appendRateRow(sb, "• Valor por punto: ", fmtMoney(PayAndPointsEngine.RATE_PER_POINT), cLabel, cPts);
        if (pay.totalPossiblePoints <= 0) {
            appendSectionHeader(sb, "ESTADO", cMuted);
            if (currentMonth.getYear() < 2027) {
                appendRateRow(sb, "", "Entra en vigor el 01/01/2027 (navega a 2027 para ver los 10 grupos).", cMuted, cMuted);
            } else {
                appendRateRow(sb, "", "Calendario oficial de " + currentMonth.getYear() + " pendiente de publicación.", cMuted, cMuted);
            }
        }
        tvBody.setText(sb);
        tvNote.setText("Productividad trimestral desde 01/01/2027 (cobro en Abr, Jul, Oct y Ene desde 2028). El 29-S (Patrón) no puntúa.");

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private int getMonthRefuerzosTotal() {
        int count = 0;
        String ymPrefix = currentMonth.toString() + "-";
        for (String dateKey : dayRefuerzos.keySet()) {
            if (dateKey.startsWith(ymPrefix)) count++;
        }
        return count;
    }

    private void showRefuerzosBreakdownSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_rates, null);

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        tvTitle.setText("Refuerzos · " + MONTH_NAMES[currentMonth.getMonthValue() - 1] + " " + currentMonth.getYear());

        String ymPrefix = currentMonth.toString() + "-";
        List<String> keys = new ArrayList<>(dayRefuerzos.keySet());
        java.util.Collections.sort(keys);
        List<String> monthKeys = new ArrayList<>();
        for (String key : keys) {
            if (key.startsWith(ymPrefix)) monthKeys.add(key);
        }
        int total = monthKeys.size();
        boolean is2027Plus = currentMonth.getYear() >= com.zeustata.calendarioturnos.engine.RefuerzoCalculator.MIN_ACTIVE_YEAR;
        double totalEuros = 0.0;
        double totalPts = 0.0;
        int withTime = 0;
        int missingTime = 0;

        int cLabel = Color.parseColor("#CBD5E1");
        int cMuted = Color.parseColor("#94A3B8");
        int cRef = Color.parseColor("#F87171");
        int cNight = Color.parseColor("#A78BFA");
        int cFest = Color.parseColor("#38BDF8");
        int cPts = Color.parseColor("#FACC15");

        SpannableStringBuilder sb = new SpannableStringBuilder();
        if (total == 0) {
            appendSectionHeader(sb, "SIN REFUERZOS", cMuted);
            appendRateRow(sb, "", "No tienes refuerzos marcados en " + MONTH_NAMES[currentMonth.getMonthValue() - 1] + ".", cMuted, cMuted);
            appendRateRow(sb, "", "Toca cualquier día del calendario para añadir uno.", cMuted, cLabel);
        } else {
            appendSectionHeader(sb, "RESUMEN (" + total + (total == 1 ? " REFUERZO)" : " REFUERZOS)"), cRef);
            for (String key : monthKeys) {
                String code = dayRefuerzos.get(key);
                String displayCode = isAutoRefuerzo(code) ? REF_AUTO : code;
                String dayStr = key.substring(8);
                try { dayStr = String.valueOf(Integer.parseInt(dayStr)); } catch (Exception ignored) {}
                int[] rng = getRefuerzoTimeRange(key);

                if (rng == null) {
                    missingTime++;
                    appendSectionHeader(sb, "DÍA " + dayStr + " · " + displayCode, cRef);
                    appendRateRow(sb, "• Estado: ", "Falta horario", cLabel, cPts);
                    continue;
                }
                String rangeStr = com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(rng[0])
                        + "–" + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatTime(rng[1]);
                if (!is2027Plus) {
                    appendSectionHeader(sb, "DÍA " + dayStr + " · " + displayCode + " (" + rangeStr + ")", cRef);
                    appendRateRow(sb, "• Estado: ", "Sin cálculo en 2026", cLabel, cMuted);
                    continue;
                }
                try {
                    LocalDate rd = LocalDate.parse(key);
                    com.zeustata.calendarioturnos.engine.RefuerzoCalculator.Result rc =
                            com.zeustata.calendarioturnos.engine.RefuerzoCalculator.calculate(rd, code, rng[0], rng[1]);
                    withTime++;
                    totalEuros += rc.totalAmount;
                    totalPts += rc.points;

                    appendSectionHeader(sb, "DÍA " + dayStr + " · " + displayCode + " (" + rangeStr + " · "
                            + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.totalMinutes) + ")", cRef);

                    List<String> hourParts = new ArrayList<>();
                    if (rc.minutesAt10 > 0) hourParts.add(com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.minutesAt10) + " × 1");
                    if (rc.minutesAt15 > 0) hourParts.add(com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.minutesAt15) + " × 1,5");
                    if (rc.minutesAt20 > 0) hourParts.add(com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.minutesAt20) + " × 2");
                    appendRateRow(sb, "• Horas (" + String.join(" + ", hourParts) + "): ",
                            fmtMoney(rc.hoursAmount), cLabel, cRef);

                    if (rc.nightVariableAmount > 0) {
                        appendRateRow(sb, "• " + rc.nightVariableLabel + " ("
                                + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.nightMinutes) + "): ",
                                "+" + fmtMoney(rc.nightVariableAmount), cLabel, cNight);
                    }
                    if (rc.afternoonVariableAmount > 0) {
                        appendRateRow(sb, "• " + rc.afternoonVariableLabel + " ("
                                + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.afternoonMinutes) + "): ",
                                "+" + fmtMoney(rc.afternoonVariableAmount), cLabel, Color.parseColor("#4ADE80"));
                    }
                    if (rc.festiveVariableAmount > 0) {
                        appendRateRow(sb, "• " + rc.festiveVariableLabel + " ("
                                + com.zeustata.calendarioturnos.engine.RefuerzoCalculator.formatDuration(rc.festiveMinutes) + "): ",
                                "+" + fmtMoney(rc.festiveVariableAmount), cLabel, cFest);
                    }
                    appendRateRow(sb, "• Subtotal día: ",
                            fmtMoney(rc.totalAmount)
                                    + String.format(java.util.Locale.getDefault(), " · %.1f p", rc.points),
                            cLabel, cPts);
                } catch (Exception ignored) {
                    appendSectionHeader(sb, "DÍA " + dayStr + " · " + displayCode + " (" + rangeStr + ")", cRef);
                }
            }
        }
        tvBody.setText(sb);
        if (is2027Plus && total > 0) {
            if (withTime == 0) {
                tvNote.setText("Falta indicar horario en los refuerzos del mes para calcular importe y puntos.");
            } else {
                String tail = missingTime > 0 ? " · " + missingTime + " sin horario" : "";
                tvNote.setText(String.format(java.util.Locale.getDefault(),
                        "Total bruto 2027+ (en pruebas): %s · %.1f puntos%s.",
                        fmtMoney(totalEuros), totalPts, tail));
            }
        } else if (!is2027Plus) {
            tvNote.setText("Cálculo económico de refuerzos activo a partir de 2027.");
        } else {
            tvNote.setText("Pulsa cualquier día y selecciona un refuerzo para indicar su horario.");
        }

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private int getMonthJuiciosTotal() {
        int count = 0;
        String ymPrefix = currentMonth.toString() + "-";
        for (String dateKey : dayJuicios.keySet()) {
            if (dateKey.startsWith(ymPrefix)) count++;
        }
        return count;
    }

    private void showJuiciosBreakdownSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_rates, null);

        TextView tvTitle = sheet.findViewById(R.id.tv_rates_title);
        TextView tvBody = sheet.findViewById(R.id.tv_rates_body);
        TextView tvNote = sheet.findViewById(R.id.tv_rates_note);

        tvTitle.setText("Juicios · " + MONTH_NAMES[currentMonth.getMonthValue() - 1] + " " + currentMonth.getYear());

        int cJc = 0, cJh = 0;
        List<String> jcDays = new ArrayList<>();
        List<String> jhDays = new ArrayList<>();
        String ymPrefix = currentMonth.toString() + "-";
        List<String> keys = new ArrayList<>(dayJuicios.keySet());
        java.util.Collections.sort(keys);
        for (String key : keys) {
            if (!key.startsWith(ymPrefix)) continue;
            String code = dayJuicios.get(key);
            String dayStr = key.substring(8);
            try { dayStr = String.valueOf(Integer.parseInt(dayStr)); } catch (Exception ignored) {}
            if (JUI_COBRAR.equals(code)) { cJc++; jcDays.add(dayStr); }
            else if (JUI_HORAS.equals(code)) { cJh++; jhDays.add(dayStr); }
        }
        int total = cJc + cJh;
        double jRate = getJuicioRateForYear(currentMonth.getYear());
        int cLabel = Color.parseColor("#CBD5E1");
        int cMuted = Color.parseColor("#94A3B8");
        int cJui = Color.parseColor("#60A5FA");
        int cSky = Color.parseColor("#38BDF8");

        SpannableStringBuilder sb = new SpannableStringBuilder();
        if (total == 0) {
            appendSectionHeader(sb, "SIN JUICIOS", cMuted);
            appendRateRow(sb, "", "No tienes juicios marcados en " + MONTH_NAMES[currentMonth.getMonthValue() - 1] + ".", cMuted, cMuted);
            appendRateRow(sb, "", "Toca cualquier día del calendario para añadir uno.", cMuted, cLabel);
        } else {
            appendSectionHeader(sb, "RESUMEN (" + total + (total == 1 ? " JUICIO)" : " JUICIOS)"), cJui);
            if (cJc > 0) {
                appendRateRow(sb, "• JC · A cobrar (" + cJc + "): ",
                        "+" + fmtMoney(cJc * jRate), cLabel, cJui);
                appendRateRow(sb, "   Días: ", String.join(", ", jcDays), cMuted, cLabel);
            }
            if (cJh > 0) {
                appendRateRow(sb, "• JH · En horas (" + cJh + "): ",
                        "+" + (cJh * JUICIO_HOURS) + " h", cLabel, cSky);
                appendRateRow(sb, "   Días: ", String.join(", ", jhDays), cMuted, cLabel);
            }
        }
        tvBody.setText(sb);
        tvNote.setText("Tarifa " + currentMonth.getYear() + ": " + fmtMoney(jRate)
                + " por juicio o " + JUICIO_HOURS + " h de compensación (se cobra en la nómina del mes siguiente).");

        dialog.setContentView(sheet);
        if (dialog.getWindow() != null) {
            dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet)
                    .setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private View buildTriColorHolidayTile(PaySummary pay, boolean unified2027) {
        View.OnClickListener onFestives = v -> showFestivesBreakdownSheet(pay);
        View.OnClickListener onPoints = v -> showPointsBreakdownSheet(pay);
        View.OnClickListener onRefuerzos = v -> showRefuerzosBreakdownSheet();
        View.OnClickListener onJuicios = v -> showJuiciosBreakdownSheet();
        int totalRef = getMonthRefuerzosTotal();
        int totalJui = getMonthJuiciosTotal();
        double totalFestives = unified2027
                ? (pay.effectiveSaturdays + pay.effectiveSundays + pay.effectiveHolidays)
                : ((pay.effectiveSaturdays * 0.5) + pay.effectiveSundays + pay.effectiveHolidays);
        return buildSegmentedKpiRow(
                new String[]{
                        PayAndPointsEngine.formatCount(totalFestives),
                        PayAndPointsEngine.formatPoints(pay.activePoints),
                        String.valueOf(totalRef),
                        String.valueOf(totalJui)
                },
                new String[]{"Festivos ⓘ", "Puntos ⓘ", "Refuerzos ⓘ", "Juicios ⓘ"},
                new String[]{"#FB923C", "#FBBF24", "#F87171", "#38BDF8"},
                new View.OnClickListener[]{onFestives, onPoints, onRefuerzos, onJuicios}
        );
    }

    private View buildSegmentedKpiRow(String[] values, String[] labels, String[] colors) {
        return buildSegmentedKpiRow(values, labels, colors, null);
    }

    private View buildSegmentedKpiRow(String[] values, String[] labels, String[] colors, View.OnClickListener[] clicks) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        row.setLayoutParams(lp);
        row.setPadding((int) (4 * d), (int) (8 * d), (int) (4 * d), (int) (8 * d));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#301E293B"), Color.parseColor("#200F172A")}
        );
        bg.setCornerRadius(12 * d);
        bg.setStroke((int) (1 * d), Color.parseColor("#4D94A3B8"));
        row.setBackground(bg);

        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                View div = new View(this);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (1 * d), (int) (26 * d));
                div.setLayoutParams(dlp);
                div.setBackgroundColor(Color.parseColor("#2E94A3B8"));
                row.addView(div);
            }
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvVal = new TextView(this);
            tvVal.setText(values[i]);
            tvVal.setTextSize(values.length >= 4 ? 17f : 19f);
            tvVal.setTypeface(null, Typeface.BOLD);
            tvVal.setTextColor(Color.parseColor(colors[i]));
            tvVal.setGravity(Gravity.CENTER);

            TextView tvLbl = new TextView(this);
            tvLbl.setText(labels[i]);
            tvLbl.setTextSize(values.length >= 4 ? 9.5f : 10.5f);
            tvLbl.setTypeface(null, Typeface.BOLD);
            tvLbl.setTextColor(Color.parseColor(colors[i]));
            tvLbl.setAlpha(0.88f);
            tvLbl.setGravity(Gravity.CENTER);
            tvLbl.setMaxLines(1);

            col.addView(tvVal);
            col.addView(tvLbl);
            if (clicks != null && i < clicks.length && clicks[i] != null) {
                col.setClickable(true);
                col.setFocusable(true);
                col.setOnClickListener(clicks[i]);
            }
            row.addView(col);
        }
        return row;
    }

    private static void appendColored(SpannableStringBuilder sb, String text, String hex) {
        int start = sb.length();
        sb.append(text);
        sb.setSpan(new ForegroundColorSpan(Color.parseColor(hex)), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private View buildKpiTile(String value, String label, String textHex, String bgHex) {
        return buildKpiTile(value, label, textHex, bgHex, "#CBD5E1");
    }

    private View buildKpiTile(String value, String label, String textHex, String bgHex, String labelHex) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins((int) (3 * d), 0, (int) (3 * d), 0);
        tile.setLayoutParams(lp);
        tile.setPadding((int) (5 * d), (int) (6 * d), (int) (5 * d), (int) (6 * d));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(11 * d);
        bg.setColor(Color.parseColor(bgHex));
        tile.setBackground(bg);

        TextView tvVal = new TextView(this);
        tvVal.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvVal.setGravity(Gravity.CENTER);
        tvVal.setText(value);
        tvVal.setTextSize(16f);
        tvVal.setTypeface(null, Typeface.BOLD);
        tvVal.setTextColor(Color.parseColor(textHex));

        TextView tvLbl = new TextView(this);
        tvLbl.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvLbl.setGravity(Gravity.CENTER);
        tvLbl.setText(label);
        tvLbl.setTextSize(10f);
        tvLbl.setTextColor(Color.parseColor(labelHex));

        tile.addView(tvVal);
        tile.addView(tvLbl);
        return tile;
    }

    private void setupBackupLaunchers() {
        createBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                    Uri uri = result.getData().getData();
                    if (uri == null) return;
                    try {
                        String json = LocalBackupManager.exportFromPreferences(
                                getSharedPreferences(PREFS_NAME, MODE_PRIVATE), BuildConfig.VERSION_NAME);
                        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                            if (os == null) throw new IllegalStateException("No se pudo abrir el archivo.");
                            os.write(json.getBytes(StandardCharsets.UTF_8));
                            os.flush();
                        }
                        hapticConfirm(tvVersion);
                        Toast.makeText(this, "Copia local guardada correctamente.", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Error al guardar la copia local.", Toast.LENGTH_LONG).show();
                    }
                }
        );

        openBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                    Uri uri = result.getData().getData();
                    if (uri == null) return;
                    handleImportBackupUri(uri);
                }
        );
    }

    private String buildBackupFileName() {
        String dateStamp = LocalDate.now().toString();
        return "CalendarioTurnos_Backup_" + dateStamp + ".json";
    }

    private void showExportBackupSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_bottom_sheet);
        root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (22 * d));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Guardar copia local (.json)");
        tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
        tvTitle.setTextSize(16.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        root.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText("Guarda 100 % en local tu grupo activo, ausencias (V, AP, BL, B, L) y cambios manuales de turno, con formato extensible preparado para futuros refuerzos, prolongaciones y juicios.");
        tvSub.setTextColor(Color.parseColor("#CBD5E1"));
        tvSub.setTextSize(12.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = (int) (8 * d);
        slp.bottomMargin = (int) (16 * d);
        tvSub.setLayoutParams(slp);
        root.addView(tvSub);

        TextView btnSaveDevice = new TextView(this);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.bottomMargin = (int) (10 * d);
        btnSaveDevice.setLayoutParams(lp1);
        btnSaveDevice.setGravity(Gravity.CENTER);
        btnSaveDevice.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        btnSaveDevice.setText("💾 Guardar archivo en el teléfono");
        btnSaveDevice.setTextColor(Color.parseColor("#0F172A"));
        btnSaveDevice.setTextSize(13.5f);
        btnSaveDevice.setTypeface(null, Typeface.BOLD);
        GradientDrawable bg1 = new GradientDrawable();
        bg1.setCornerRadius(12 * d);
        bg1.setColor(Color.parseColor("#38BDF8"));
        btnSaveDevice.setBackground(bg1);
        btnSaveDevice.setOnClickListener(v -> {
            hapticTick(v);
            dialog.dismiss();
            launchCreateBackupDocument();
        });
        root.addView(btnSaveDevice);

        TextView btnShare = new TextView(this);
        btnShare.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnShare.setGravity(Gravity.CENTER);
        btnShare.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        btnShare.setText("📤 Compartir copia (Telegram / Correo / Drive)");
        btnShare.setTextColor(Color.parseColor("#F8FAFC"));
        btnShare.setTextSize(13f);
        btnShare.setTypeface(null, Typeface.BOLD);
        GradientDrawable bg2 = new GradientDrawable();
        bg2.setCornerRadius(12 * d);
        bg2.setColor(Color.parseColor("#2638BDF8"));
        bg2.setStroke((int) (1 * d), Color.parseColor("#6638BDF8"));
        btnShare.setBackground(bg2);
        btnShare.setOnClickListener(v -> {
            hapticTick(v);
            dialog.dismiss();
            shareBackupFile();
        });
        root.addView(btnShare);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            View bs = dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private void launchCreateBackupDocument() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, buildBackupFileName());
        try {
            createBackupLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el selector de archivos.", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareBackupFile() {
        try {
            String json = LocalBackupManager.exportFromPreferences(
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE), BuildConfig.VERSION_NAME);
            File backupsDir = new File(getCacheDir(), "backups");
            if (!backupsDir.exists()) backupsDir.mkdirs();
            File outFile = new File(backupsDir, buildBackupFileName());
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                fos.write(json.getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", outFile);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Copia CalendarioDeTurno Gijón");
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Enviar copia local"));
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo compartir la copia local.", Toast.LENGTH_SHORT).show();
        }
    }

    private void launchOpenBackupDocument() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "application/octet-stream"});
        try {
            openBackupLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el selector de archivos.", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleImportBackupUri(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            if (is == null) throw new IllegalArgumentException("No se pudo leer el archivo seleccionado.");
            byte[] buf = new byte[4096];
            int total = 0;
            int n;
            while ((n = is.read(buf)) != -1) {
                total += n;
                if (total > LocalBackupManager.MAX_BACKUP_BYTES) {
                    throw new IllegalArgumentException("El archivo supera el límite permitido (2 MB).");
                }
                bos.write(buf, 0, n);
            }
            String json = new String(bos.toByteArray(), StandardCharsets.UTF_8);
            ParsedBackup parsed = LocalBackupManager.parseAndValidate(json);
            showRestoreConfirmSheet(parsed);
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo leer la copia seleccionada.", Toast.LENGTH_LONG).show();
        }
    }

    private void showRestoreConfirmSheet(ParsedBackup backup) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_bottom_sheet);
        root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (22 * d));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Confirmar restauración de copia");
        tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
        tvTitle.setTextSize(16.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        root.addView(tvTitle);

        ShiftGroup targetGroup = ShiftGroup.fromId(backup.selectedGroupId);
        String dateLabel = backup.exportedAt > 0
                ? new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("es", "ES")).format(new Date(backup.exportedAt))
                : "Sin fecha";
        StringBuilder sb = new StringBuilder();
        sb.append("• Fecha de copia: ").append(dateLabel).append("\n");
        sb.append("• Grupo activo: ").append(targetGroup.displayName).append("\n");
        sb.append("• Ausencias (V/AP/BL/B/L): ").append(backup.absencesCount).append("\n");
        sb.append("• Cambios manuales de turno: ").append(backup.overridesCount);
        if (backup.extraRecordsCount > 0) {
            sb.append("\n• Otros registros (refuerzos/juicios): ").append(backup.extraRecordsCount);
        }
        sb.append("\n\nAl restaurar se sustituirán tus marcas actuales por las de esta copia.");

        TextView tvBody = new TextView(this);
        tvBody.setText(sb.toString());
        tvBody.setTextColor(Color.parseColor("#CBD5E1"));
        tvBody.setTextSize(13f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = (int) (10 * d);
        blp.bottomMargin = (int) (16 * d);
        tvBody.setLayoutParams(blp);
        root.addView(tvBody);

        LinearLayout rowBtns = new LinearLayout(this);
        rowBtns.setOrientation(LinearLayout.HORIZONTAL);

        TextView btnCancel = new TextView(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginEnd((int) (6 * d));
        btnCancel.setLayoutParams(clp);
        btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
        btnCancel.setText("Cancelar");
        btnCancel.setTextColor(Color.parseColor("#E2E8F0"));
        btnCancel.setTextSize(13f);
        btnCancel.setTypeface(null, Typeface.BOLD);
        GradientDrawable cbg = new GradientDrawable();
        cbg.setCornerRadius(12 * d);
        cbg.setColor(Color.parseColor("#2694A3B8"));
        cbg.setStroke((int) (1 * d), Color.parseColor("#4D94A3B8"));
        btnCancel.setBackground(cbg);
        btnCancel.setOnClickListener(v -> {
            hapticTick(v);
            dialog.dismiss();
        });

        TextView btnConfirm = new TextView(this);
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        okLp.setMarginStart((int) (6 * d));
        btnConfirm.setLayoutParams(okLp);
        btnConfirm.setGravity(Gravity.CENTER);
        btnConfirm.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
        btnConfirm.setText("✓ Restaurar");
        btnConfirm.setTextColor(Color.parseColor("#FFFFFF"));
        btnConfirm.setTextSize(13f);
        btnConfirm.setTypeface(null, Typeface.BOLD);
        GradientDrawable okBg = new GradientDrawable();
        okBg.setCornerRadius(12 * d);
        okBg.setColor(Color.parseColor("#16A34A"));
        btnConfirm.setBackground(okBg);
        btnConfirm.setOnClickListener(v -> {
            hapticConfirm(v);
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            LocalBackupManager.applyToPreferences(prefs, backup);
            currentGroup = ShiftGroup.fromId(prefs.getString(KEY_GROUP, ShiftGroup.AN_3TURNOS.id));
            loadAbsences(prefs);
        loadRefuerzos(prefs);
        loadRefuerzoTimes(prefs);
        loadJuicios(prefs);
            loadShiftOverrides(prefs);
            MonthWidgetProvider.refreshAll(this);
            renderAll();
            dialog.dismiss();
            Toast.makeText(this, "Copia local restaurada (" + backup.getTotalRecords() + " registros).", Toast.LENGTH_LONG).show();
        });

        rowBtns.addView(btnCancel);
        rowBtns.addView(btnConfirm);
        root.addView(rowBtns);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            View bs = dialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
        }
        dialog.show();
    }

    private void launchOnboardingTour(boolean markChangelogSeen) {
        android.view.ViewGroup host = findViewById(R.id.root_container);
        android.widget.ScrollView scroll = findViewById(R.id.root_scroll);
        if (host == null) return;

        java.util.List<OnboardingSpotlightOverlay.Step> steps = new java.util.ArrayList<>();
        steps.add(new OnboardingSpotlightOverlay.Step(
                btnGroupSelector,
                "Elige tu turno y letra",
                "Toca aquí arriba para cambiar entre 2 Turnos (24 días) y 3 Turnos (36 días) y seleccionar tu grupo.",
                Color.parseColor("#38BDF8")
        ));
        steps.add(new OnboardingSpotlightOverlay.Step(
                findViewById(R.id.card_calendar),
                "Tu cuadrante mensual",
                "Colores de Mañana, Tarde, Noche y Descanso, festivos con ★ y el día HOY resaltado en magenta. Desliza para cambiar de mes.",
                Color.parseColor("#E879F9")
        ));
        steps.add(new OnboardingSpotlightOverlay.Step(
                btnEditAbsences,
                "Cambios de turno y ausencias",
                "Toca cualquier día o pulsa Editar Turno para cambiar un turno con un compañero o marcar V, AP, BL, B o L (los puntos se tachan solos).",
                Color.parseColor("#FB923C")
        ));
        steps.add(new OnboardingSpotlightOverlay.Step(
                findViewById(R.id.btn_annual_view),
                "Anuario completo y PDF A4",
                "Consulta tu año entero de un vistazo con ausencias coloreadas y expórtalo a PDF A4 para imprimir o compartir.",
                Color.parseColor("#FACC15")
        ));
        steps.add(new OnboardingSpotlightOverlay.Step(
                findViewById(R.id.btn_export_backup),
                "Pluses, copia local y widget",
                "Aquí abajo tienes tu resumen de pluses, tu copia local en JSON y, justo debajo, el acceso al Videotutorial. ¡Y no olvides el widget 4×4!",
                Color.parseColor("#4ADE80")
        ));

        OnboardingSpotlightOverlay.show(host, scroll, steps, () -> {
            SharedPreferences.Editor ed = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                    .putBoolean(KEY_ONBOARDING_SEEN, true);
            if (markChangelogSeen) {
                ed.putString(KEY_LAST_CHANGELOG_VERSION, CURRENT_CHANGELOG_PROMPT_VERSION);
            }
            ed.apply();
            if (scroll != null) {
                scroll.smoothScrollTo(0, 0);
            }
        });
    }

    private void openVideoTutorial() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(TUTORIAL_VIDEO_URL));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el videotutorial. Comprueba tu navegador o conexión.", Toast.LENGTH_SHORT).show();
        }
    }
}
