package com.imagevomit.ui.csv;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import com.imagevomit.model.BackgroundStyle;
import com.imagevomit.model.TableTheme;
import java.util.List;

/**
 * Custom View that renders a styled CSV table directly on Canvas.
 * This makes pixel-perfect bitmap export trivial.
 */
public class TableView extends View {

    private List<String[]> data;
    private String title;
    private TableTheme theme;
    private BackgroundStyle background;
    private int titleTextSize = 32;
    private int titleStyle = 0; // 0=bold, 1=italic, 2=normal, 3=outlined

    private static final float CELL_PADDING_H = 28f;
    private static final float CELL_PADDING_V = 18f;
    private static final float CORNER_RADIUS = 16f;
    private static final float TABLE_PADDING = 32f;
    private static final float TITLE_MARGIN_BOTTOM = 24f;

    private float[] colWidths;
    private float rowHeight;
    private float totalWidth;
    private float totalHeight;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rowEvenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rowOddPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titleOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TableView(Context context) { super(context); init(); }
    public TableView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        theme = TableTheme.ALL[0];
        background = BackgroundStyle.ALL[0];
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f);
    }

    public void setData(List<String[]> data) {
        this.data = data;
        recalculate();
        requestLayout();
        invalidate();
    }

    public void setTitle(String title) { this.title = title; invalidate(); }
    public void setTheme(TableTheme theme) { this.theme = theme; invalidate(); }
    public void setBackground(BackgroundStyle bg) { this.background = bg; invalidate(); }
    public void setTitleTextSize(int sp) { this.titleTextSize = sp; invalidate(); }
    public void setTitleStyle(int style) { this.titleStyle = style; invalidate(); }

    private void recalculate() {
        if (data == null || data.isEmpty()) return;
        int cols = 0;
        for (String[] row : data) cols = Math.max(cols, row.length);

        // Measure text to calculate col widths
        textPaint.setTextSize(30f);
        colWidths = new float[cols];
        for (String[] row : data) {
            for (int c = 0; c < row.length; c++) {
                float w = textPaint.measureText(row[c]) + CELL_PADDING_H * 2;
                if (w > colWidths[c]) colWidths[c] = w;
            }
        }
        rowHeight = 30f + CELL_PADDING_V * 2;
        totalWidth = TABLE_PADDING * 2;
        for (float w : colWidths) totalWidth += w;

        float titleH = (title != null && !title.isEmpty()) ? titleTextSize * 1.5f + TITLE_MARGIN_BOTTOM : 0;
        totalHeight = TABLE_PADDING * 2 + titleH + rowHeight * data.size();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = (int) Math.max(totalWidth, 200);
        int h = (int) Math.max(totalHeight, 100);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data == null || data.isEmpty()) return;

        drawBackground(canvas);

        float x = TABLE_PADDING;
        float y = TABLE_PADDING;

        // Draw title
        if (title != null && !title.isEmpty()) {
            drawTitle(canvas, x, y);
            y += titleTextSize * 1.5f + TITLE_MARGIN_BOTTOM;
        }

        // Draw table
        drawTable(canvas, x, y);
    }

    private void drawBackground(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        switch (background.type) {
            case SOLID:
                canvas.drawColor(background.color1);
                break;
            case GRADIENT_LINEAR: {
                LinearGradient grad = new LinearGradient(0, 0, w, h,
                        background.color1, background.color2, Shader.TileMode.CLAMP);
                bgPaint.setShader(grad);
                canvas.drawRect(0, 0, w, h, bgPaint);
                bgPaint.setShader(null);
                break;
            }
            case GRADIENT_RADIAL: {
                RadialGradient grad = new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.6f,
                        background.color2, background.color1, Shader.TileMode.CLAMP);
                bgPaint.setShader(grad);
                canvas.drawRect(0, 0, w, h, bgPaint);
                bgPaint.setShader(null);
                break;
            }
            case PATTERN_GRID: {
                canvas.drawColor(background.color1);
                bgPaint.setColor(background.color2);
                bgPaint.setStyle(Paint.Style.STROKE);
                bgPaint.setStrokeWidth(1f);
                bgPaint.setAlpha(80);
                for (int px = 0; px < w; px += 30) canvas.drawLine(px, 0, px, h, bgPaint);
                for (int py = 0; py < h; py += 30) canvas.drawLine(0, py, w, py, bgPaint);
                bgPaint.setStyle(Paint.Style.FILL);
                bgPaint.setAlpha(255);
                break;
            }
            case PATTERN_DOTS: {
                canvas.drawColor(background.color1);
                bgPaint.setColor(background.color2);
                bgPaint.setAlpha(120);
                for (int px = 0; px < w; px += 24)
                    for (int py = 0; py < h; py += 24)
                        canvas.drawCircle(px, py, 1.5f, bgPaint);
                bgPaint.setAlpha(255);
                break;
            }
            case PATTERN_DIAGONAL: {
                canvas.drawColor(background.color1);
                bgPaint.setColor(background.color2);
                bgPaint.setStyle(Paint.Style.STROKE);
                bgPaint.setStrokeWidth(1.5f);
                bgPaint.setAlpha(60);
                for (int d = -h; d < w + h; d += 20) canvas.drawLine(d, 0, d + h, h, bgPaint);
                bgPaint.setStyle(Paint.Style.FILL);
                bgPaint.setAlpha(255);
                break;
            }
        }
    }

    private void drawTitle(Canvas canvas, float x, float y) {
        titlePaint.setTextSize(titleTextSize);
        titlePaint.setColor(theme.accentColor);
        titlePaint.setAntiAlias(true);

        switch (titleStyle) {
            case 0: titlePaint.setTypeface(Typeface.DEFAULT_BOLD); break;
            case 1: titlePaint.setTypeface(Typeface.defaultFromStyle(Typeface.ITALIC)); break;
            case 2: titlePaint.setTypeface(Typeface.DEFAULT); break;
            case 3: // Outlined
                titleOutlinePaint.setTextSize(titleTextSize);
                titleOutlinePaint.setTypeface(Typeface.DEFAULT_BOLD);
                titleOutlinePaint.setStyle(Paint.Style.STROKE);
                titleOutlinePaint.setStrokeWidth(3f);
                titleOutlinePaint.setColor(theme.accentColor);
                canvas.drawText(title, x, y + titleTextSize, titleOutlinePaint);
                titlePaint.setStyle(Paint.Style.FILL);
                titlePaint.setColor(theme.headerBg);
                break;
        }
        canvas.drawText(title, x, y + titleTextSize, titlePaint);
        // Underline accent
        borderPaint.setColor(theme.accentColor);
        borderPaint.setStrokeWidth(3f);
        canvas.drawLine(x, y + titleTextSize + 6, x + titlePaint.measureText(title), y + titleTextSize + 6, borderPaint);
    }

    private void drawTable(Canvas canvas, float x, float y) {
        borderPaint.setColor(theme.borderColor);
        borderPaint.setStrokeWidth(1.5f);

        for (int r = 0; r < data.size(); r++) {
            String[] row = data.get(r);
            float cx = x;
            float ry = y + r * rowHeight;
            boolean isHeader = (r == 0);

            // Row background
            Paint rowBg = isHeader ? headerPaint : (r % 2 == 0 ? rowEvenPaint : rowOddPaint);
            rowBg.setColor(isHeader ? theme.headerBg : (r % 2 == 0 ? theme.rowEvenBg : theme.rowOddBg));

            // Draw each cell
            for (int c = 0; c < colWidths.length; c++) {
                float cw = colWidths[c];
                RectF cellRect = new RectF(cx, ry, cx + cw, ry + rowHeight);

                // Fill
                if (isHeader && c == 0) {
                    // Header with corner radius on first/last cells
                    canvas.drawRoundRect(cellRect, 0, 0, rowBg);
                } else {
                    canvas.drawRect(cellRect, rowBg);
                }

                // Border
                canvas.drawRect(cellRect, borderPaint);

                // Text
                String cellText = (c < row.length) ? row[c] : "";
                Paint tp = isHeader ? headerTextPaint : textPaint;
                tp.setTextSize(30f);
                tp.setColor(isHeader ? theme.headerText : theme.cellText);
                tp.setTypeface(isHeader ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                tp.setAntiAlias(true);
                float ty = ry + CELL_PADDING_V + 24f;
                canvas.drawText(cellText, cx + CELL_PADDING_H, ty, tp);

                cx += cw;
            }
        }

        // Outer border
        float tableW = 0;
        for (float w : colWidths) tableW += w;
        borderPaint.setColor(theme.accentColor);
        borderPaint.setStrokeWidth(3f);
        canvas.drawRoundRect(new RectF(x, y, x + tableW, y + rowHeight * data.size()),
                CORNER_RADIUS, CORNER_RADIUS, borderPaint);
    }

    /** Get a Bitmap of JUST the table (for export) */
    public Bitmap exportBitmap() {
        int w = Math.max(getWidth(), 1);
        int h = Math.max(getHeight(), 1);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        draw(canvas);
        return bmp;
    }
}
