package com.imagevomit.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.List;

/**
 * Renders a CsvData into a Bitmap using Canvas drawing.
 * Supports title, subtitle, themes, and various style options.
 */
public class TableRenderer {

    public static class RenderConfig {
        public TableTheme theme = TableTheme.ALL[0];
        public String title = "";
        public String subtitle = "";
        public int titleColor = Color.WHITE;
        public int titleSizeSp = 28;
        public boolean titleBold = true;
        public boolean titleCenter = true;
        public int subtitleColor = Color.parseColor("#AAAAAA");
        public int padding = 48;
        public int cellPaddingH = 24;
        public int cellPaddingV = 18;
        public int minCellWidth = 120;
        public int headerFontSize = 32;
        public int cellFontSize = 28;
        public float cornerRadius = 20f;
        public boolean showRowNumbers = false;
        public boolean useJpeg = false;
    }

    public static Bitmap render(CsvParser.CsvData data, RenderConfig cfg) {
        int scaleFactor = 2; // hi-dpi
        float density = scaleFactor;

        TableTheme theme = cfg.theme;

        // Measure column widths
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setTextSize(cfg.cellFontSize * density);

        Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setTextSize(cfg.headerFontSize * density);
        headerPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        int colCount = data.getColumnCount();
        int rowCount = data.getRowCount();

        if (cfg.showRowNumbers) colCount++;

        int[] colWidths = new int[colCount];
        int baseColOffset = cfg.showRowNumbers ? 1 : 0;

        // Measure headers
        for (int c = 0; c < data.headers.size(); c++) {
            String h = data.headers.get(c);
            int measured = (int) headerPaint.measureText(h) + cfg.cellPaddingH * 2;
            colWidths[c + baseColOffset] = Math.max(measured, cfg.minCellWidth);
        }

        // Measure rows
        for (List<String> row : data.rows) {
            for (int c = 0; c < row.size() && c < data.headers.size(); c++) {
                String val = row.get(c);
                int measured = (int) textPaint.measureText(val) + cfg.cellPaddingH * 2;
                colWidths[c + baseColOffset] = Math.max(colWidths[c + baseColOffset], measured);
            }
        }

        // Row number column
        if (cfg.showRowNumbers) {
            colWidths[0] = (int) textPaint.measureText(String.valueOf(rowCount)) + cfg.cellPaddingH * 2;
            colWidths[0] = Math.max(colWidths[0], 80);
        }

        int cellH = (cfg.cellFontSize + cfg.cellPaddingV * 2);
        int headerH = (cfg.headerFontSize + cfg.cellPaddingV * 2 + 8);

        // Total size
        int tableW = 0;
        for (int w : colWidths) tableW += w;
        tableW = (int)(tableW * density);

        int tableH = (int)((headerH + cellH * rowCount) * density);

        // Title area
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setTextSize(cfg.titleSizeSp * density);
        titlePaint.setColor(cfg.titleColor);
        titlePaint.setTypeface(cfg.titleBold ? Typeface.create(Typeface.DEFAULT, Typeface.BOLD) : Typeface.DEFAULT);

        Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subtitlePaint.setTextSize((cfg.titleSizeSp * 0.65f) * density);
        subtitlePaint.setColor(cfg.subtitleColor);

        int titleAreaH = 0;
        if (!cfg.title.isEmpty()) {
            titleAreaH += (int)((cfg.titleSizeSp + cfg.padding) * density);
        }
        if (!cfg.subtitle.isEmpty()) {
            titleAreaH += (int)((cfg.titleSizeSp * 0.65f + 16) * density);
        }

        int totalPad = (int)(cfg.padding * density);
        int totalW = tableW + totalPad * 2;
        int totalH = tableH + titleAreaH + totalPad * 2;

        Bitmap bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        // Background
        Paint bgPaint = new Paint();
        bgPaint.setColor(theme.backgroundColor);
        canvas.drawRect(0, 0, totalW, totalH, bgPaint);

        // Subtle gradient overlay on background
        Paint gradPaint = new Paint();
        LinearGradient grad = new LinearGradient(0, 0, 0, totalH,
            adjustAlpha(theme.accentColor, 40),
            Color.TRANSPARENT, Shader.TileMode.CLAMP);
        gradPaint.setShader(grad);
        canvas.drawRect(0, 0, totalW, totalH, gradPaint);

        // Draw title
        int yOffset = totalPad;
        if (!cfg.title.isEmpty()) {
            float titleX = cfg.titleCenter ? totalW / 2f : totalPad;
            titlePaint.setTextAlign(cfg.titleCenter ? Paint.Align.CENTER : Paint.Align.LEFT);
            canvas.drawText(cfg.title, titleX, yOffset + cfg.titleSizeSp * density * 0.8f, titlePaint);
            yOffset += (int)((cfg.titleSizeSp + cfg.padding * 0.5f) * density);
        }
        if (!cfg.subtitle.isEmpty()) {
            float titleX = cfg.titleCenter ? totalW / 2f : totalPad;
            subtitlePaint.setTextAlign(cfg.titleCenter ? Paint.Align.CENTER : Paint.Align.LEFT);
            canvas.drawText(cfg.subtitle, titleX, yOffset + cfg.titleSizeSp * 0.65f * density * 0.8f, subtitlePaint);
            yOffset += (int)((cfg.titleSizeSp * 0.65f + 16) * density);
        }
        if (titleAreaH > 0) yOffset += (int)(cfg.padding * density * 0.5f);

        // Draw table background with rounded corners
        Paint tableBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tableBgPaint.setColor(theme.rowEvenBgColor);
        RectF tableRect = new RectF(totalPad, yOffset, totalW - totalPad, yOffset + tableH);
        canvas.drawRoundRect(tableRect, cfg.cornerRadius * density, cfg.cornerRadius * density, tableBgPaint);

        // Draw header
        Paint headerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerBgPaint.setColor(theme.headerBgColor);

        // Gradient header
        LinearGradient headerGrad = new LinearGradient(totalPad, yOffset,
            totalW - totalPad, yOffset + headerH * density,
            theme.headerBgColor, adjustAlpha(theme.accentColor, 200),
            Shader.TileMode.CLAMP);
        headerBgPaint.setShader(headerGrad);

        RectF headerRect = new RectF(totalPad, yOffset, totalW - totalPad, yOffset + headerH * density);
        // Clip top of header to table rounded corners but keep bottom sharp
        canvas.save();
        canvas.clipRect(totalPad, yOffset, totalW - totalPad, yOffset + headerH * density);
        canvas.drawRoundRect(new RectF(totalPad, yOffset, totalW - totalPad, yOffset + (cfg.cornerRadius * 2 + headerH) * density),
            cfg.cornerRadius * density, cfg.cornerRadius * density, headerBgPaint);
        canvas.restore();

        // Header text
        headerPaint.setColor(theme.headerTextColor);
        headerPaint.setTextAlign(Paint.Align.LEFT);
        float hTextY = yOffset + headerH * density * 0.72f;
        float x = totalPad;

        if (cfg.showRowNumbers) {
            canvas.drawText("#", x + cfg.cellPaddingH * density, hTextY, headerPaint);
            x += colWidths[0] * density;
        }
        for (int c = 0; c < data.headers.size(); c++) {
            canvas.drawText(data.headers.get(c), x + cfg.cellPaddingH * density, hTextY, headerPaint);
            x += colWidths[c + baseColOffset] * density;
        }

        // Draw borders after header
        Paint borderPaint = new Paint();
        borderPaint.setColor(theme.borderColor);
        borderPaint.setStrokeWidth(density);

        if (theme.hasBorder) {
            canvas.drawLine(totalPad, yOffset + headerH * density, totalW - totalPad, yOffset + headerH * density, borderPaint);
        }

        // Draw rows
        Paint rowPaint = new Paint();
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(theme.cellTextColor);

        float rowY = yOffset + headerH * density;
        for (int r = 0; r < rowCount; r++) {
            List<String> row = data.rows.get(r);
            boolean isEven = r % 2 == 0;
            rowPaint.setColor(isEven ? theme.rowEvenBgColor : theme.rowOddBgColor);

            float rowBottom = rowY + cellH * density;
            boolean isLast = r == rowCount - 1;

            canvas.save();
            if (isLast) {
                // Clip for rounded bottom corners
                canvas.clipRect(totalPad, rowY, totalW - totalPad, rowBottom);
                canvas.drawRoundRect(new RectF(totalPad, rowY - cfg.cornerRadius * density, totalW - totalPad, rowBottom),
                    cfg.cornerRadius * density, cfg.cornerRadius * density, rowPaint);
            } else {
                canvas.drawRect(totalPad, rowY, totalW - totalPad, rowBottom, rowPaint);
            }
            canvas.restore();

            float textY = rowY + cellH * density * 0.66f;
            x = totalPad;

            if (cfg.showRowNumbers) {
                Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                numPaint.setTextSize(cfg.cellFontSize * density * 0.85f);
                numPaint.setColor(adjustAlpha(theme.cellTextColor, 150));
                numPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(String.valueOf(r + 1), x + cfg.cellPaddingH * density, textY, numPaint);
                x += colWidths[0] * density;
            }

            for (int c = 0; c < data.headers.size(); c++) {
                String val = c < row.size() ? row.get(c) : "";
                canvas.drawText(val, x + cfg.cellPaddingH * density, textY, textPaint);
                x += colWidths[c + baseColOffset] * density;
            }

            // Row border
            if (theme.hasBorder && !isLast) {
                borderPaint.setAlpha(80);
                canvas.drawLine(totalPad, rowBottom, totalW - totalPad, rowBottom, borderPaint);
                borderPaint.setAlpha(255);
            }

            // Column borders
            if (theme.hasBorder) {
                float colX = totalPad;
                borderPaint.setAlpha(60);
                if (cfg.showRowNumbers) {
                    colX += colWidths[0] * density;
                    canvas.drawLine(colX, rowY, colX, rowBottom, borderPaint);
                }
                for (int c = 0; c < data.headers.size() - 1; c++) {
                    colX += colWidths[c + baseColOffset] * density;
                    canvas.drawLine(colX, rowY, colX, rowBottom, borderPaint);
                }
                borderPaint.setAlpha(255);
            }

            rowY = rowBottom;
        }

        // Outer border
        if (theme.hasBorder) {
            Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            outlinePaint.setColor(theme.accentColor);
            outlinePaint.setStyle(Paint.Style.STROKE);
            outlinePaint.setStrokeWidth(2 * density);
            outlinePaint.setAlpha(120);
            canvas.drawRoundRect(tableRect, cfg.cornerRadius * density, cfg.cornerRadius * density, outlinePaint);
        }

        return bmp;
    }

    private static int adjustAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
