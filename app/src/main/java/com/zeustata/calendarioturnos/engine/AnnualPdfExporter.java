package com.zeustata.calendarioturnos.engine;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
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
import java.util.Map;

/**
 * Generador nativo de Anuario PDF A4 (1 hoja, 3x4 meses) listo para imprimir o compartir.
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
        // A4 a 2x (1190 x 1684) para impresión vectorial ultra-nítida
        final int W = 1190;
        final int H = 1684;

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(W, H, 1).create();
        PdfDocument.Page page = doc.startPage(pageInfo);
        Canvas c = page.getCanvas();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Fondo blanco limpio de impresión
        c.drawColor(Color.WHITE);

        // Cabecera policial azul marino -> azul acero con acento dorado
        RectF headerRect = new RectF(36f, 32f, W - 36f, 152f);
        p.setShader(new LinearGradient(36f, 32f, W - 36f, 152f,
                Color.parseColor("#0F172A"), Color.parseColor("#1E3A5F"), Shader.TileMode.CLAMP));
        c.drawRoundRect(headerRect, 18f, 18f, p);
        p.setShader(null);

        // Línea dorada inferior en cabecera
        p.setColor(Color.parseColor("#FACC15"));
        c.drawRect(56f, 144f, W - 56f, 149f, p);

        // Títulos de cabecera
        p.setColor(Color.parseColor("#FACC15"));
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(38f);
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText("ANUARIO " + year + " · POLICÍA LOCAL DE GIJÓN", 64f, 88f, p);

        p.setColor(Color.parseColor("#E2E8F0"));
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(21f);
        c.drawText("Cuadrante · " + group.displayName + "   |   CalendarioDeTurno Gijón", 64f, 124f, p);

        // Rejilla 3 columnas x 4 filas de meses
        float marginX = 36f;
        float topY = 172f;
        float gapX = 22f;
        float gapY = 20f;
        float cardW = (W - marginX * 2f - gapX * 2f) / 3f;
        float cardH = 330f;

        Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderP.setStyle(Paint.Style.STROKE);

        for (int m = 1; m <= 12; m++) {
            int col = (m - 1) % 3;
            int row = (m - 1) / 3;
            float x0 = marginX + col * (cardW + gapX);
            float y0 = topY + row * (cardH + gapY);

            // Marco tarjeta mes
            RectF cardRect = new RectF(x0, y0, x0 + cardW, y0 + cardH);
            p.setColor(Color.parseColor("#F8FAFC"));
            c.drawRoundRect(cardRect, 12f, 12f, p);
            borderP.setColor(Color.parseColor("#CBD5E1"));
            borderP.setStrokeWidth(1.5f);
            c.drawRoundRect(cardRect, 12f, 12f, borderP);

            // Cabecera del mes
            RectF mHead = new RectF(x0, y0, x0 + cardW, y0 + 36f);
            p.setColor(Color.parseColor("#1E293B"));
            c.drawRoundRect(mHead, 12f, 12f, p);
            c.drawRect(x0, y0 + 20f, x0 + cardW, y0 + 36f, p);

            p.setColor(Color.WHITE);
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            p.setTextSize(18f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(MONTHS[m - 1], x0 + cardW / 2f, y0 + 25f, p);

            // Días de la semana L M X J V S D
            float innerPad = 10f;
            float cellW = (cardW - innerPad * 2f) / 7f;
            float dowY = y0 + 56f;
            p.setTextSize(13f);
            for (int d = 0; d < 7; d++) {
                p.setColor(d == 5 ? Color.parseColor("#EA580C")
                        : (d == 6 ? Color.parseColor("#DC2626") : Color.parseColor("#475569")));
                c.drawText(DAYS[d], x0 + innerPad + d * cellW + cellW / 2f, dowY, p);
            }

            // Celdas de días (hasta 6 filas)
            YearMonth ym = YearMonth.of(year, m);
            int firstDow = ym.atDay(1).getDayOfWeek().getValue(); // 1=Lun..7=Dom
            int daysInMonth = ym.lengthOfMonth();
            float gridTop = y0 + 64f;
            float cellH = (cardH - 72f) / 6f;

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

                // Color de fondo de celda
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

                // Número del día
                boolean isSun = date.getDayOfWeek() == DayOfWeek.SUNDAY;
                boolean isSat = date.getDayOfWeek() == DayOfWeek.SATURDAY;
                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, (isSun || isSat || isHol || isPatron) ? Typeface.BOLD : Typeface.NORMAL));
                p.setTextSize(13f);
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
                c.drawText(numTxt, cellR.centerX(), cellR.top + 16f, p);

                // Código de turno o ausencia
                p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                p.setTextSize(12.5f);
                p.setColor(abs != null ? Color.parseColor("#F59E0B") : txtColor);
                c.drawText(abs != null ? abs : shift.code, cellR.centerX(), cellR.bottom - 6f, p);
            }
        }

        // Pie de página: leyenda + totales anuales
        ShiftStats ys = ShiftCalendarEngine.computeYearStats(year, group, overrides);
        float footTop = H - 102f;
        RectF footRect = new RectF(36f, footTop, W - 36f, H - 32f);
        p.setColor(Color.parseColor("#F1F5F9"));
        c.drawRoundRect(footRect, 12f, 12f, p);
        borderP.setColor(Color.parseColor("#CBD5E1"));
        borderP.setStrokeWidth(1.5f);
        c.drawRoundRect(footRect, 12f, 12f, borderP);

        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(16f);
        p.setColor(Color.parseColor("#0F172A"));
        String summary = "TOTALES " + year + ":   Mañanas: " + ys.mornings
                + "   ·   Tardes: " + ys.afternoons
                + (group.isThreeShifts ? ("   ·   Noches: " + ys.nights) : "")
                + "   ·   Descansos: " + ys.offDays;
        c.drawText(summary, 58f, footTop + 30f, p);

        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(14f);
        p.setColor(Color.parseColor("#475569"));
        c.drawText("Leyenda:  [Azul] M = Mañana (07–15h)   ·   [Verde] T = Tarde (15–23h)   ·   [Índigo] N = Noche (23–07h)   ·   [Blanco] D = Descanso   ·   [Dorado] Festivos / 29-S Patrón",
                58f, footTop + 56f, p);

        doc.finishPage(page);

        try {
            File dir = new File(ctx.getCacheDir(), "updates");
            if (!dir.exists()) dir.mkdirs();
            String safeGroup = group.name().replaceAll("[^A-Za-z0-9_]", "");
            File outFile = new File(dir, "Anuario_" + year + "_" + safeGroup + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                doc.writeTo(fos);
            }
            doc.close();

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", outFile);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/pdf");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Anuario " + year + " · " + group.displayName);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Exportar o imprimir Anuario " + year));
        } catch (Exception e) {
            doc.close();
            Toast.makeText(ctx, "No se pudo generar el PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
