package com.imagevomit.ui.csv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.imagevomit.databinding.ActivityCsvTableBinding;
import com.imagevomit.model.BackgroundStyle;
import com.imagevomit.model.TableTheme;
import com.imagevomit.util.FileUtils;
import com.imagevomit.util.ImageExporter;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class CsvTableActivity extends AppCompatActivity {

    private ActivityCsvTableBinding b;
    private List<String[]> allCsvData = new ArrayList<>();
    private int currentPage = 0;
    private static final int ROWS_PER_PAGE = 20;
    private static final int REQUEST_PICK_FILE = 202;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private int selectedTheme = 0;
    private int selectedBackground = 0;
    private int selectedTitleStyle = 0;
    private static final String[] TITLE_STYLE_NAMES = {"Bold", "Italic", "Normal", "Outlined"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityCsvTableBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        setupLanding();

        Uri uri = getIntent().getData();
        if (uri != null) {
            loadCsvFromUri(uri);
        }
    }

    // -- Landing ---------------------------------------------------------------

    private void setupLanding() {
        b.cardPickFile.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("text/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "Pick CSV file"), REQUEST_PICK_FILE);
        });

        b.cardPasteText.setOnClickListener(v -> showPasteEditor());

        b.btnRenderCsv.setOnClickListener(v -> {
            String csv = b.etPasteCsv.getText() != null ? b.etPasteCsv.getText().toString() : "";
            if (!csv.trim().isEmpty()) {
                loadCsvData(CsvParser.parse(csv));
            }
        });

        b.btnCancelPaste.setOnClickListener(v -> showLanding());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_FILE && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) loadCsvFromUri(uri);
        }
    }

    private void showLanding() {
        b.llLanding.setVisibility(View.VISIBLE);
        b.llPasteEditor.setVisibility(View.GONE);
        b.llViewer.setVisibility(View.GONE);
    }

    private void showPasteEditor() {
        b.llLanding.setVisibility(View.GONE);
        b.llPasteEditor.setVisibility(View.VISIBLE);
        b.llViewer.setVisibility(View.GONE);
    }

    private void showViewer() {
        b.llLanding.setVisibility(View.GONE);
        b.llPasteEditor.setVisibility(View.GONE);
        b.llViewer.setVisibility(View.VISIBLE);
    }

    // -- Data loading ----------------------------------------------------------

    private void loadCsvFromUri(Uri uri) {
        try {
            String text = FileUtils.readTextFromUri(this, uri);
            loadCsvData(CsvParser.parse(text));
        } catch (Exception e) {
            showSnack("Error reading CSV: " + e.getMessage());
            showLanding();
        }
    }

    private void loadCsvData(List<String[]> data) {
        allCsvData = data;
        currentPage = 0;
        showViewer();
        setupViewerControls();
        refreshPage();
        updatePageCounter();
    }

    // -- Viewer controls (initialised once per load) ---------------------------

    private boolean viewerControlsSetup = false;

    private void setupViewerControls() {
        if (viewerControlsSetup) return;
        viewerControlsSetup = true;

        setupThemePicker();
        setupBackgroundPicker();
        setupTitleStylePicker();
        b.tableView.setTitleTextSize((int) b.sbTitleSize.getValue());
        setupListeners();
        setupPagination();
        setupExportButtons();
    }

    // -- Pagination ------------------------------------------------------------

    private int getTotalPages() {
        if (allCsvData.size() <= 1) return 1;
        return (int) Math.ceil((double)(allCsvData.size() - 1) / ROWS_PER_PAGE);
    }

    private List<String[]> getPageData(int page) {
        List<String[]> result = new ArrayList<>();
        if (allCsvData.isEmpty()) return result;
        result.add(allCsvData.get(0));
        int start = 1 + page * ROWS_PER_PAGE;
        int end = Math.min(start + ROWS_PER_PAGE, allCsvData.size());
        for (int i = start; i < end; i++) result.add(allCsvData.get(i));
        return result;
    }

    private void refreshPage() {
        b.tableView.setData(getPageData(currentPage));
    }

    private void updatePageCounter() {
        b.tvPageCounter.setText("Page " + (currentPage + 1) + " of " + Math.max(getTotalPages(), 1));
    }

    private void setupPagination() {
        b.btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 0) { currentPage--; refreshPage(); updatePageCounter(); }
        });
        b.btnNextPage.setOnClickListener(v -> {
            if (currentPage < getTotalPages() - 1) { currentPage++; refreshPage(); updatePageCounter(); }
        });
    }

    // -- Export ----------------------------------------------------------------

    private void setupExportButtons() {
        b.btnExportPng.setOnClickListener(v -> exportCurrentPage(ImageExporter.Format.PNG));
        b.btnExportJpg.setOnClickListener(v -> exportCurrentPage(ImageExporter.Format.JPG));
        b.btnShare.setOnClickListener(v -> {
            try { ImageExporter.shareImage(this, b.tableView.exportBitmap(), ImageExporter.Format.PNG); }
            catch (Exception e) { showSnack("Share failed: " + e.getMessage()); }
        });
        b.btnExportAllPngs.setOnClickListener(v -> exportAllPagesAsPngs());
        b.btnExportAllPdf.setOnClickListener(v -> exportAllPagesAsPdf());
    }

    private void exportCurrentPage(ImageExporter.Format format) {
        try {
            Uri uri = ImageExporter.saveBitmapToGallery(this, b.tableView.exportBitmap(), format);
            showSnack("Saved: " + uri.getPath());
        } catch (Exception e) { showSnack("Export failed: " + e.getMessage()); }
    }

    private void exportAllPagesAsPngs() {
        int total = getTotalPages();
        final AtomicInteger savedCount = new AtomicInteger(0);

        // Capture all page bitmaps on UI thread first, then save on background
        List<Bitmap> pageBitmaps = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            b.tableView.setData(getPageData(i));
            b.tableView.invalidate();
            pageBitmaps.add(b.tableView.exportBitmap());
        }
        refreshPage(); // Restore current page

        executor.execute(() -> {
            for (int i = 0; i < pageBitmaps.size(); i++) {
                try {
                    ImageExporter.saveBitmapWithName(CsvTableActivity.this, pageBitmaps.get(i),
                        ImageExporter.Format.PNG, "csv_page_" + String.format("%02d", i + 1));
                    savedCount.incrementAndGet();
                } catch (Exception e) { e.printStackTrace(); }
            }
            final int n = savedCount.get();
            mainHandler.post(() -> showSnack("Saved " + n + " pages to Pictures/ImageVomit/"));
        });
    }

    private void exportAllPagesAsPdf() {
        int total = getTotalPages();

        // Capture all page bitmaps on UI thread first
        List<Bitmap> bitmaps = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            b.tableView.setData(getPageData(i));
            b.tableView.invalidate();
            Bitmap bmp = b.tableView.exportBitmap();
            if (bmp != null) bitmaps.add(bmp);
        }
        refreshPage(); // Restore current page

        if (bitmaps.isEmpty()) {
            showSnack("No pages captured");
            return;
        }

        executor.execute(() -> {
            ImageExporter.saveBitmapsAsPdf(CsvTableActivity.this, bitmaps, "csv_export",
                path -> mainHandler.post(() -> showSnack("PDF saved: " + path)),
                err -> mainHandler.post(() -> showSnack("PDF failed: " + err)));
        });
    }

    // -- Theme / style pickers -------------------------------------------------

    private void setupTitleStylePicker() {
        b.llTitleStyles.removeAllViews();
        for (int i = 0; i < TITLE_STYLE_NAMES.length; i++) {
            final int idx = i;
            TextView chip = createChip(TITLE_STYLE_NAMES[i], i == 0);
            chip.setOnClickListener(v -> {
                selectedTitleStyle = idx;
                updateChipSelections(b.llTitleStyles, idx);
                b.tableView.setTitleStyle(idx);
            });
            b.llTitleStyles.addView(chip);
        }
    }

    private void setupThemePicker() {
        b.llThemes.removeAllViews();
        for (int i = 0; i < TableTheme.ALL.length; i++) {
            final int idx = i;
            TableTheme theme = TableTheme.ALL[i];
            TextView chip = createColorChip(theme.name, theme.accentColor, i == 0);
            chip.setOnClickListener(v -> {
                selectedTheme = idx;
                updateChipSelections(b.llThemes, idx);
                b.tableView.setTheme(TableTheme.ALL[idx]);
            });
            b.llThemes.addView(chip);
        }
        b.tableView.setTheme(TableTheme.ALL[0]);
    }

    private void setupBackgroundPicker() {
        b.llBackgrounds.removeAllViews();
        for (int i = 0; i < BackgroundStyle.ALL.length; i++) {
            final int idx = i;
            BackgroundStyle bg = BackgroundStyle.ALL[i];
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{bg.color1, bg.color2});
            gd.setCornerRadius(20f);
            gd.setStroke(2, Color.WHITE);
            TextView chip = new TextView(this);
            chip.setText(bg.name);
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(12f);
            chip.setPadding(20, 12, 20, 12);
            chip.setBackground(gd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> { selectedBackground = idx; b.tableView.setBackground(BackgroundStyle.ALL[idx]); });
            b.llBackgrounds.addView(chip);
        }
        b.tableView.setBackground(BackgroundStyle.ALL[0]);
    }

    private void setupListeners() {
        b.etTitle.addTextChangedListener(new android.text.TextWatcher() {
            public void afterTextChanged(android.text.Editable s) { b.tableView.setTitle(s.toString()); }
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int b2, int c) {}
        });
        b.sbTitleSize.addOnChangeListener((Slider slider, float value, boolean fromUser) -> {
            b.tableView.setTitleTextSize((int) value);
        });
    }

    private TextView createChip(String label, boolean selected) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setPadding(24, 12, 24, 12);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24f);
        bg.setColor(selected ? Color.parseColor("#00F5D4") : Color.parseColor("#1A1A2E"));
        bg.setStroke(1, Color.parseColor("#00F5D4"));
        tv.setBackground(bg);
        tv.setTextColor(selected ? Color.BLACK : Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView createColorChip(String label, int accentColor, boolean selected) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setPadding(24, 12, 24, 12);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24f);
        bg.setColor(selected ? accentColor : Color.parseColor("#1A1A2E"));
        bg.setStroke(2, accentColor);
        tv.setBackground(bg);
        tv.setTextColor(selected ? Color.BLACK : Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void updateChipSelections(LinearLayout container, int selectedIdx) {
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof TextView) {
                boolean sel = (i == selectedIdx);
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(24f);
                gd.setColor(sel ? Color.parseColor("#00F5D4") : Color.parseColor("#1A1A2E"));
                gd.setStroke(1, Color.parseColor("#00F5D4"));
                child.setBackground(gd);
                ((TextView) child).setTextColor(sel ? Color.BLACK : Color.WHITE);
            }
        }
    }

    private void showSnack(String msg) {
        Snackbar.make(b.getRoot(), msg, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
