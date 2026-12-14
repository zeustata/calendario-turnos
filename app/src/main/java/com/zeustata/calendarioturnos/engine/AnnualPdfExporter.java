package com.zeustata.calendarioturnos.engine;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftGroup;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftStats;
import com.zeustata.calendarioturnos.engine.ShiftCalendarEngine.ShiftType;

import java.io.File;
import java.io.FileOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Generador nativo de Anuario PDF A4 (1 hoja, 3x4 meses) con identidad Policía Local de Gijón.
 */
public final class AnnualPdfExporter {

    private static final String[] MONTHS = {
            "ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO",
            "JULIO", "AGOSTO", "SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE"
    };
    private static final String[] DAYS = {"L", "M", "X", "J", "V", "S", "D"};

    private AnnualPdfExporter() {}

    public static void exportAndShare(
            Context ctx,
            int year,
            ShiftGroup group,
            Map<String, ShiftType> overrides,
            Map<String, String> absences
    ) {
        final int W = 1190;
        final int H = 1684;

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(W, H, 1).create();
        PdfDocument.Page page = doc.startPage(pageInfo);
        Canvas c = page.getCanvas();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderP.setStyle(Paint.Style.STROKE);

        // Fondo blanco imprenta con marco exterior elegante
        c.drawColor(Color.WHITE);
        borderP.setColor(Color.parseColor("#CBD5E1"));
        borderP.setStrokeWidth(2f);
        c.drawRoundRect(new RectF(20f, 18f, W - 20f, H - 18f), 16f, 16f, borderP);

        // Cabecera policial azul marino institucional
        float hx0 = 36f, hy0 = 30f, hx1 = W - 36f, hy1 = 164f;
        p.setShader(new LinearGradient(hx0, hy0, hx1, hy1,
                Color.parseColor("#0B192C"), Color.parseColor("#1B365D"), Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(hx0, hy0, hx1, hy1), 16f, 16f, p);
        p.setShader(null);

        // Franja de damero policial (azul / blanco) en el borde inferior de la cabecera
        float sq = 14f;
        float dameroY = hy1 - 18f;
        int cols = (int) ((hx1 - hx0 - 32f) / sq);
        for (int i = 0; i < cols; i++) {
            float sx = hx0 + 16f + i * sq;
            p.setColor((i % 2 == 0) ? Color.parseColor("#0284C7") : Color.WHITE);
            c.drawRect(sx, dameroY, sx + sq, dameroY + 7f, p);
            p.setColor((i % 2 == 0) ? Color.WHITE : Color.parseColor("#0284C7"));
            c.drawRect(sx, dameroY + 7f, sx + sq, dameroY + 14f, p);
        }

        // Escudo policial vectorial (izquierda)
        drawPoliceShield(c, hx0 + 54f, hy0 + 62f, 36f);

        // Títulos institucionales
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setColor(Color.parseColor("#FACC15"));
        p.setTextSize(34f);
        c.drawText("POLICÍA LOCAL DE GIJÓN", hx0 + 108f, hy0 + 54f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(23f);
        c.drawText("ANUARIO DE TURNOS " + year, hx0 + 108f, hy0 + 88f, p);

        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setColor(Color.parseColor("#94A3B8"));
        p.setTextSize(15f);
        c.drawText("CalendarioDeTurno Gijón · Cuadrante anual listo para imprimir", hx0 + 108f, hy0 + 114f, p);

        // Pastilla dorada protagonista con el Grupo a la derecha
        RectF badgeRect = new RectF(hx1 - 246f, hy0 + 26f, hx1 - 24f, hy0 + 104f);
        p.setColor(Color.parseColor("#FACC15"));
        c.drawRoundRect(badgeRect, 14f, 14f, p);
        borderP.setColor(Color.parseColor("#FEF08A"));
        borderP.setStrokeWidth(2f);
        c.drawRoundRect(badgeRect, 14f, 14f, borderP);

        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setColor(Color.parseColor("#0F172A"));
        p.setTextSize(13f);
        c.drawText("GRUPO DE TURNO", badgeRect.centerX(), badgeRect.top + 24f, p);
        p.setTextSize(26f);
        c.drawText(group.displayName, badgeRect.centerX(), badgeRect.bottom - 18f, p);

        // Rejilla 3 columnas x 4 filas de meses
        float marginX = 36f;
        float topY = 180f;
        float gapX = 22f;
        float gapY = 18f;
        float cardW = (W - marginX * 2f - gapX * 2f) / 3f;
        float cardH = 326f;

        for (int m = 1; m <= 12; m++) {
            int col = (m - 1) % 3;
            int row = (m - 1) / 3;
            float x0 = marginX + col * (cardW + gapX);
            float y0 = topY + row * (cardH + gapY);

            // Sombra sutil bajo tarjeta
            p.setColor(Color.argb(22, 15, 23, 42));
            c.drawRoundRect(new RectF(x0 + 3f, y0 + 4f, x0 + cardW + 3f, y0 + cardH + 4f), 12f, 12f, p);

            // Marco tarjeta mes
            RectF cardRect = new RectF(x0, y0, x0 + cardW, y0 + cardH);
            p.setColor(Color.parseColor("#F8FAFC"));
            c.drawRoundRect(cardRect, 12f, 12f, p);

            // Sombreado suave para columnas de Sábado (5) y Domingo (6)
            float innerPad = 10f;
            float cellW = (cardW - innerPad * 2f) / 7f;
            p.setColor(Color.parseColor("#FFF7ED"));
            c.drawRect(x0 + innerPad + 5 * cellW, y0 + 36f, x0 + innerPad + 6 * cellW, y0 + cardH - 6f, p);
            p.setColor(Color.parseColor("#FEF2F2"));
            c.drawRect(x0 + innerPad + 6 * cellW, y0 + 36f, x0 + innerPad + 7 * cellW, y0 + cardH - 6f, p);

            borderP.setColor(Color.parseColor("#CBD5E1"));
            borderP.setStrokeWidth(1.5f);
            c.drawRoundRect(cardRect, 12f, 12f, borderP);

            // Cabecera del mes
            RectF mHead = new RectF(x0, y0, x0 + cardW, y0 + 34f);
            p.setColor(Color.parseColor("#1E293B"));
            c.drawRoundRect(mHead, 12f, 12f, p);
            c.drawRect(x0, y0 + 18f, x0 + cardW, y0 + 34f, p);

            p.setColor(Color.WHITE);
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            p.setTextSize(17.5f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(MONTHS[m - 1], x0 + cardW / 2f, y0 + 24f, p);

            // Días de la semana L M X J V S D
            float dowY = y0 + 53f;
            p.setTextSize(12.5f);
            for (int d = 0; d < 7; d++) {
                p.setColor(d == 5 ? Color.parseColor("#EA580C")
                        : (d == 6 ? Color.parseColor("#DC2626") : Color.parseColor("#475569")));
                c.drawText(DAYS[d], x0 + innerPad + d * cellW + cellW / 2f, dowY, p);
            }

            // Celdas de días (hasta 6 filas)
            YearMonth ym = YearMonth.of(year, m);
            int firstDow = ym.atDay(1).getDayOfWeek().getValue();
            int daysInMonth = ym.lengthOfMonth();
            float gridTop = y0 + 60f;
            float cellH = (cardH - 68f) / 6f;

            for (int day = 1; day <= daysInMonth; day++) {
                int idx = (firstDow - 1) + (day - 1);
                int r = idx / 7;
                int cc = idx % 7;
                float cx = x0 + innerPad + cc * cellW;
                float cy = gridTop + r * cellH;
                RectF cellR = new RectF(cx + 2f, cy + 2f, cx + cellW - 2f, cy + cellH - 2f);

                LocalDate date = ym.atDay(day);
                ShiftType shift = ShiftCalendarEngine.getEffectiveShift(date, group, overrides);
                boolean isHol = GijonHolidaysEngine.isHoliday(date);
                boolean isPatron = GijonHolidaysEngine.isPatronDay(date);
                boolean isDouble = GijonHolidaysEngine.isDoubleHoliday(date);
                String abs = (absences != null) ? absences.get(date.toString()) : null;

                int bgColor;
                int txtColor;
                if (isPatron) {
                    bgColor = Color.parseColor("#FEF08A");
                    txtColor = Color.parseColor("#713F12");
                } else if (shift == ShiftType.M) {
                    bgColor = Color.parseColor("#0284C7");
                    txtColor = Color.WHITE;
                } else if (shift == ShiftType.T) {
                    bgColor = Color.parseColor("#16A34A");
                    txtColor = Color.WHITE;
                } else if (shift == ShiftType.N) {
                    bgColor = Color.parseColor("#312E81");
                    txtColor = Color.WHITE;
                } else {
                    bgColor = Color.WHITE;
                    txtColor = Color.parseColor("#0F172A");
                }
                p.setColor(bgColor);
                c.drawRoundRect(cellR, 6f, 6f, p);

                if (isPatron || isDouble) {
                    borderP.setColor(Color.parseColor("#CA8A04"));
                    borderP.setStrokeWidth(2.4f);
                    c.drawRoundRect(cellR, 6f, 6f, borderP);
                } else if (isHol) {
                    borderP.setColor(Color.parseColor("#EAB308"));
                    borderP.setStrokeWidth(1.6f);
                    c.drawRoundRect(cellR, 6f, 6f, borderP);
                } else if (shift == ShiftType.L) {
                    borderP.setColor(Color.parseColor("#E2E8F0"));
                    borderP.setStrokeWidth(1f);
                    c.drawRoundRect(cellR, 6f, 6f, borderP);
                }

                boolean isSun = date.getDayOfWeek() == DayOfWeek.SUNDAY;
                boolean isSat = date.getDayOfWeek() == DayOfWeek.SATURDAY;
                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, (isSun || isSat || isHol || isPatron) ? Typeface.BOLD : Typeface.NORMAL));
                p.setTextSize(12.5f);
                p.setTextAlign(Paint.Align.CENTER);
                if (isPatron) {
                    p.setColor(Color.parseColor("#713F12"));
                } else if (isHol && shift != ShiftType.L) {
                    p.setColor(Color.parseColor("#FEF08A"));
                } else if (isSun && shift == ShiftType.L) {
                    p.setColor(Color.parseColor("#DC2626"));
                } else if (isSat && shift == ShiftType.L) {
                    p.setColor(Color.parseColor("#EA580C"));
                } else {
                    p.setColor(txtColor);
                }
                String numTxt = isDouble ? (day + "★") : String.valueOf(day);
                c.drawText(numTxt, cellR.centerX(), cellR.top + 15.5f, p);

                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                p.setTextSize(12f);
                p.setColor(abs != null ? Color.parseColor("#F59E0B") : txtColor);
                c.drawText(abs != null ? abs : shift.code, cellR.centerX(), cellR.bottom - 5.5f, p);
            }
        }

        // Pie de página: totales + festivos clave de Gijón + leyenda con cuadritos de color
        ShiftStats ys = ShiftCalendarEngine.computeYearStats(year, group, overrides);
        LocalDate easter = GijonHolidaysEngine.calculateEaster(year);
        DateTimeFormatter dmFmt = DateTimeFormatter.ofPattern("d MMM", new Locale("es", "ES"));
        String antroxu = easter.minusDays(47).format(dmFmt);

        float footTop = H - 118f;
        RectF footRect = new RectF(36f, footTop, W - 36f, H - 30f);
        p.setColor(Color.parseColor("#F1F5F9"));
        c.drawRoundRect(footRect, 12f, 12f, p);
        borderP.setColor(Color.parseColor("#CBD5E1"));
        borderP.setStrokeWidth(1.5f);
        c.drawRoundRect(footRect, 12f, 12f, borderP);

        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(15.5f);
        p.setColor(Color.parseColor("#0F172A"));
        String summary = "TOTALES " + year + ":   Mañanas: " + ys.mornings
                + "   ·   Tardes: " + ys.afternoons
                + (group.isThreeShifts ? ("   ·   Noches: " + ys.nights) : "")
                + "   ·   Descansos: " + ys.offDays;
        c.drawText(summary, 56f, footTop + 26f, p);

        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(13.5f);
        p.setColor(Color.parseColor("#334155"));
        c.drawText("Festivos Gijón " + year + ":  Antroxu (" + antroxu
                + ")  ·  San Pedro (29 jun)  ·  Día de Asturias (8 sep)  ·  Patrón Policía Local (29 sep)  ·  Dobles (1 ene y 25 dic)",
                56f, footTop + 50f, p);

        // Leyenda visual con cuadritos de color reales
        float ly = footTop + 62f;
        drawLegendSwatch(c, 56f, ly, "#0284C7", "M = Mañana (07–15h)");
        drawLegendSwatch(c, 260f, ly, "#16A34A", "T = Tarde (15–23h)");
        drawLegendSwatch(c, 456f, ly, "#312E81", "N = Noche (23–07h)");
        drawLegendSwatch(c, 654f, ly, "#FFFFFF", "D = Descanso");
        drawLegendSwatch(c, 815f, ly, "#FEF08A", "29-S Patrón / Festivos");

        doc.finishPage(page);

        try {
            File dir = new File(ctx.getCacheDir(), "updates");
            if (!dir.exists()) dir.mkdirs();
            String safeGroup = group.name().replaceAll("[^A-Za-z0-9_]", "");
            File outFile = new File(dir, "Anuario_Policia_Gijon_" + year + "_" + safeGroup + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                doc.writeTo(fos);
            }
            doc.close();

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", outFile);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/pdf");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Anuario Policía Local Gijón " + year + " · " + group.displayName);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Exportar o imprimir Anuario " + year));
        } catch (Exception e) {
            doc.close();
            Toast.makeText(ctx, "No se pudo generar el PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void drawPoliceShield(Canvas c, float cx, float cy, float r) {
        Path shield = new Path();
        shield.moveTo(cx, cy - r);
        shield.lineTo(cx + r * 0.82f, cy - r * 0.68f);
        shield.lineTo(cx + r * 0.72f, cy + r * 0.22f);
        shield.quadTo(cx + r * 0.45f, cy + r * 0.78f, cx, cy + r);
        shield.quadTo(cx - r * 0.45f, cy + r * 0.78f, cx - r * 0.72f, cy + r * 0.22f);
        shield.lineTo(cx - r * 0.82f, cy - r * 0.68f);
        shield.close();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor("#0284C7"));
        c.drawPath(shield, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.5f);
        p.setColor(Color.parseColor("#FACC15"));
        c.drawPath(shield, p);

        // Estrella policial dorada de 8 puntas en el centro
        Path star = new Path();
        float ro = r * 0.48f, ri = r * 0.21f;
        for (int i = 0; i < 16; i++) {
            double ang = Math.toRadians(i * 22.5 - 90.0);
            float rad = (i % 2 == 0) ? ro : ri;
            float sx = cx + (float) (Math.cos(ang) * rad);
            float sy = cy + (float) (Math.sin(ang) * rad);
            if (i == 0) star.moveTo(sx, sy);
            else star.lineTo(sx, sy);
        }
        star.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.parseColor("#FACC15"));
        c.drawPath(star, p);
    }

    private static void drawLegendSwatch(Canvas c, float x, float y, String hex, String text) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor(hex));
        RectF r = new RectF(x, y, x + 16f, y + 16f);
        c.drawRoundRect(r, 3f, 3f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f);
        p.setColor(Color.parseColor("#64748B"));
        c.drawRoundRect(r, 3f, 3f, p);

        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.parseColor("#334155"));
        p.setTextSize(13f);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(text, x + 22f, y + 13f, p);
    }
}
