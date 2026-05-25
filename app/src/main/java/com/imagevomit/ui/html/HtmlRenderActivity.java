package com.imagevomit.ui.html;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.imagevomit.databinding.ActivityHtmlRenderBinding;
import com.imagevomit.ui.CropOverlayView;
import com.imagevomit.ui.CutThumbnailAdapter;
import com.imagevomit.util.FileUtils;
import com.imagevomit.util.ImageExporter;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class HtmlRenderActivity extends AppCompatActivity {

    private ActivityHtmlRenderBinding b;
    private List<int[]> slides = new ArrayList<>();
    private int currentSlide = 0;
    private boolean isDesktop = false;
    private static final int MOBILE_WIDTH_DP = 390;
    private static final int DESKTOP_WIDTH_DP = 1280;
    private static final int REQUEST_PICK_FILE = 201;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Crop tool variables
    private CropOverlayView cropOverlayView;
    private List<Bitmap> cuts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityHtmlRenderBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        setupWebView();
        setupLanding();
        setupViewportButtons();
        setupSlideControls();
        setupExportButtons();
        setupCropOverlay();
        setupNudgeButtons();
        setupCutButton();
        setupFilmstrip();
        setupAutoCutButton();
        setupCutsCount();
        setupClearCutsButton();

        // If launched from MainActivity with a URI, skip landing and load directly
        Uri uri = getIntent().getData();
        if (uri != null) {
            showViewer();
            loadHtmlFromUri(uri);
        }
    }

    // -- Landing --------------------------------------------------------------

    private void setupLanding() {
        b.cardPickFile.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("text/html");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "Pick HTML file"), REQUEST_PICK_FILE);
        });

        b.cardPasteText.setOnClickListener(v -> showPasteEditor());

        b.btnRenderPaste.setOnClickListener(v -> {
            String html = b.etPasteHtml.getText() != null ? b.etPasteHtml.getText().toString() : "";
            if (!html.trim().isEmpty()) {
                showViewer();
                b.webView.loadDataWithBaseURL("about:blank", html, "text/html", "UTF-8", null);
            }
        });

        b.btnCancelPaste.setOnClickListener(v -> showLanding());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_FILE && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                showViewer();
                loadHtmlFromUri(uri);
            }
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

    // -- WebView --------------------------------------------------------------

    private void setupWebView() {
        WebSettings s = b.webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        // No LAYER_TYPE_SOFTWARE - keep hardware acceleration for stability.
        // Bitmap capture is done on the UI thread via draw() which works with HW accel.
        b.webView.addJavascriptInterface(new SlideInterface(), "SlideInterface");

        b.webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                applyViewportWidth();
                injectSlideDetection();
            }
        });
    }

    private void applyViewportWidth() {
        float density = getResources().getDisplayMetrics().density;
        int px = (int) ((isDesktop ? DESKTOP_WIDTH_DP : MOBILE_WIDTH_DP) * density);
        android.widget.LinearLayout.LayoutParams lp =
            new android.widget.LinearLayout.LayoutParams(px, android.widget.LinearLayout.LayoutParams.MATCH_PARENT);
        b.webView.setLayoutParams(lp);
    }

    private void setupViewportButtons() {
        b.btnViewMobile.setOnClickListener(v -> {
            isDesktop = false;
            b.btnViewMobile.setAlpha(1f);
            b.btnViewDesktop.setAlpha(0.6f);
            applyViewportWidth();
        });
        b.btnViewDesktop.setOnClickListener(v -> {
            isDesktop = true;
            b.btnViewDesktop.setAlpha(1f);
            b.btnViewMobile.setAlpha(0.6f);
            applyViewportWidth();
        });
    }

    // -- Slide detection ------------------------------------------------------

    private void injectSlideDetection() {
        String js = "(function(){" +
            "var selectors=['.slide','.card','.page','[data-slide]','section','article'];" +
            "var elements=null;" +
            "for(var i=0;i<selectors.length;i++){" +
            "  var found=document.querySelectorAll(selectors[i]);" +
            "  if(found&&found.length>0){elements=found;break;}" +
            "}" +
            "var result=[];" +
            "if(elements&&elements.length>0){" +
            "  for(var j=0;j<elements.length;j++){" +
            "    var el=elements[j];" +
            "    result.push({top:Math.round(el.offsetTop),height:Math.round(el.offsetHeight)});" +
            "  }" +
            "}else{" +
            "  var vh=window.innerHeight||document.documentElement.clientHeight||800;" +
            "  var totalH=Math.max(document.body.scrollHeight,document.documentElement.scrollHeight,vh);" +
            "  var n=Math.ceil(totalH/vh);" +
            "  for(var p=0;p<n;p++){result.push({top:p*vh,height:vh});}" +
            "}" +
            "SlideInterface.onSlidesDetected(JSON.stringify(result));" +
            "})();";
        b.webView.evaluateJavascript(js, null);
    }

    private class SlideInterface {
        @JavascriptInterface
        public void onSlidesDetected(String json) {
            try {
                JSONArray arr = new JSONArray(json);
                List<int[]> detected = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    detected.add(new int[]{obj.getInt("top"), obj.getInt("height")});
                }
                final List<int[]> finalSlides = detected;
                runOnUiThread(() -> {
                    slides = finalSlides;
                    currentSlide = 0;
                    if (slides.size() > 1) {
                        b.llSlideControls.setVisibility(View.VISIBLE);
                    } else {
                        b.llSlideControls.setVisibility(View.GONE);
                    }
                    updateSlideCounter();
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void updateSlideCounter() {
        b.tvSlideCounter.setText("Slide " + (currentSlide + 1) + " of " + Math.max(slides.size(), 1));
    }

    // -- Slide navigation -----------------------------------------------------

    private void setupSlideControls() {
        b.btnPrevSlide.setOnClickListener(v -> {
            if (currentSlide > 0) { currentSlide--; navigateToSlide(currentSlide); }
        });
        b.btnNextSlide.setOnClickListener(v -> {
            if (currentSlide < slides.size() - 1) { currentSlide++; navigateToSlide(currentSlide); }
        });
    }

    private void navigateToSlide(int index) {
        if (index < 0 || index >= slides.size()) return;
        b.webView.scrollTo(0, slides.get(index)[0]);
        updateSlideCounter();
    }

    // -- Crop Tool Setup -------------------------------------------------------

    private void setupCropOverlay() {
        if (b.frameLayoutOverlay != null) {
            b.frameLayoutOverlay.removeAllViews();
        }
        cropOverlayView = new CropOverlayView(this);
        b.frameLayoutOverlay.addView(cropOverlayView);
    }

    private void setupNudgeButtons() {
        b.btnStartUp.setOnClickListener(v -> {
            if (cropOverlayView != null) {
                cropOverlayView.nudgeStartUp();
                showSnack("Start line moved up");
            }
        });

        b.btnStartDown.setOnClickListener(v -> {
            if (cropOverlayView != null) {
                cropOverlayView.nudgeStartDown();
                showSnack("Start line moved down");
            }
        });

        b.btnEndUp.setOnClickListener(v -> {
            if (cropOverlayView != null) {
                cropOverlayView.nudgeEndUp();
                showSnack("End line moved up");
            }
        });

        b.btnEndDown.setOnClickListener(v -> {
            if (cropOverlayView != null) {
                cropOverlayView.nudgeEndDown();
                showSnack("End line moved down");
            }
        });
    }

    private void setupCutButton() {
        b.btnCut.setOnClickListener(v -> {
            if (cropOverlayView == null) return;

            int cropStartY = cropOverlayView.getStartY();
            int cropEndY = cropOverlayView.getEndY();
            int cropHeight = cropEndY - cropStartY;

            if (cropHeight <= 0) {
                showSnack("Invalid crop area");
                return;
            }

            // Capture on UI thread (safe for webView.draw)
            captureWebViewRegion(b.webView.getScrollY() + cropStartY, cropHeight, bmp -> {
                if (bmp != null) {
                    cuts.add(bmp);
                    updateFilmstrip();
                    updateCutsCount();
                    showSnack("Cut " + cuts.size() + " saved");
                } else {
                    showSnack("Capture failed");
                }
            });
        });
    }

    private void setupFilmstrip() {
        b.recyclerViewFilmstrip.setLayoutManager(
            new androidx.recyclerview.widget.LinearLayoutManager(this,
                androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL, false));
        b.recyclerViewFilmstrip.setAdapter(new CutThumbnailAdapter(cuts));
    }

    private void setupAutoCutButton() {
        b.btnAutoCut.setOnClickListener(v -> {
            if (slides.isEmpty()) {
                showSnack("No slides detected for auto-cut");
                return;
            }

            showSnack("Auto-cutting " + slides.size() + " slides...");
            autoCutSlides(0);
        });
    }

    /**
     * Recursively auto-cut slides one at a time on the UI thread.
     * Each step: scroll, wait for render, capture, then proceed to next.
     */
    private void autoCutSlides(int index) {
        if (index >= slides.size()) {
            showSnack("Auto-cut complete: " + cuts.size() + " cuts saved");
            return;
        }

        int top = slides.get(index)[0];
        int height = slides.get(index)[1];

        b.webView.scrollTo(0, top);

        // Delay to allow WebView to render after scroll
        mainHandler.postDelayed(() -> {
            captureWebViewRegion(top, height, bmp -> {
                if (bmp != null) {
                    cuts.add(bmp);
                    updateFilmstrip();
                    updateCutsCount();
                }
                // Proceed to next slide
                autoCutSlides(index + 1);
            });
        }, 350);
    }

    private void setupCutsCount() {
        updateCutsCount();
    }

    private void updateCutsCount() {
        b.tvCutsCount.setText(cuts.size() + " cuts");
    }

    private void setupClearCutsButton() {
        b.btnClearCuts.setOnClickListener(v -> {
            if (cuts.isEmpty()) {
                showSnack("No cuts to clear");
                return;
            }

            new MaterialAlertDialogBuilder(this)
                .setTitle("Clear Cuts")
                .setMessage("Delete all " + cuts.size() + " cuts?")
                .setPositiveButton("Delete", (dialog, which) -> clearCuts())
                .setNegativeButton("Cancel", null)
                .show();
        });
    }

    private void clearCuts() {
        cuts.clear();
        updateFilmstrip();
        updateCutsCount();
        showSnack("All cuts cleared");
    }

    private void updateFilmstrip() {
        CutThumbnailAdapter adapter = (CutThumbnailAdapter) b.recyclerViewFilmstrip.getAdapter();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        } else {
            b.recyclerViewFilmstrip.setAdapter(new CutThumbnailAdapter(cuts));
        }
    }

    // -- WebView Capture (UI-thread safe) -------------------------------------

    /**
     * Captures a region of the WebView content as a Bitmap.
     * MUST be called on the UI thread. The callback is also invoked on the UI thread.
     */
    private void captureWebViewRegion(int scrollTop, int captureHeight, BitmapCallback callback) {
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) ((isDesktop ? DESKTOP_WIDTH_DP : MOBILE_WIDTH_DP) * density);
        if (widthPx <= 0 || captureHeight <= 0) {
            callback.onBitmap(null);
            return;
        }
        try {
            Bitmap bmp = Bitmap.createBitmap(widthPx, captureHeight, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
            canvas.translate(0, -scrollTop);
            b.webView.draw(canvas); // Safe: called on UI thread
            callback.onBitmap(bmp);
        } catch (Exception e) {
            e.printStackTrace();
            callback.onBitmap(null);
        }
    }

    // -- Export ---------------------------------------------------------------

    private void setupExportButtons() {
        b.btnExportPng.setOnClickListener(v -> exportCurrentCut(ImageExporter.Format.PNG));
        b.btnExportJpg.setOnClickListener(v -> exportCurrentCut(ImageExporter.Format.JPG));
        b.btnShare.setOnClickListener(v -> shareCurrentCut());

        b.btnExportAll.setOnClickListener(v -> exportAllCutsAsImages());
        b.btnExportPdf.setOnClickListener(v -> exportAllCutsAsPdf());
    }

    private void exportCurrentCut(ImageExporter.Format format) {
        if (cuts.isEmpty()) {
            showSnack("No cuts to export");
            return;
        }

        Bitmap latestCut = cuts.get(cuts.size() - 1);
        try {
            Uri uri = ImageExporter.saveBitmapToGallery(this, latestCut, format);
            showSnack(format.toString() + " saved: " + uri.getPath());
        } catch (Exception e) {
            showSnack("Export failed: " + e.getMessage());
        }
    }

    private void shareCurrentCut() {
        if (cuts.isEmpty()) {
            showSnack("No cuts to share");
            return;
        }

        Bitmap latestCut = cuts.get(cuts.size() - 1);
        try {
            ImageExporter.shareImage(this, latestCut, ImageExporter.Format.PNG);
        } catch (Exception e) {
            showSnack("Share failed: " + e.getMessage());
        }
    }

    private void exportAllCutsAsImages() {
        if (cuts.isEmpty()) {
            showSnack("No cuts to export");
            return;
        }

        // Create immutable snapshot of cuts for thread-safe iteration
        final List<Bitmap> snapshot = new ArrayList<>(cuts);
        final AtomicInteger savedCount = new AtomicInteger(0);
        final int total = snapshot.size();

        executor.execute(() -> {
            for (int i = 0; i < total; i++) {
                final Bitmap bmp = snapshot.get(i);
                final int idx = i;
                try {
                    ImageExporter.saveBitmapWithName(
                        HtmlRenderActivity.this, bmp, ImageExporter.Format.PNG,
                        "cut_" + String.format("%02d", idx + 1));
                    savedCount.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            final int n = savedCount.get();
            mainHandler.post(() -> showSnack("Saved " + n + " cuts to Pictures/ImageVomit/"));
        });
    }

    private void exportAllCutsAsPdf() {
        if (cuts.isEmpty()) {
            showSnack("No cuts to export");
            return;
        }

        final List<Bitmap> snapshot = new ArrayList<>(cuts);
        executor.execute(() -> {
            ImageExporter.saveBitmapsAsPdf(HtmlRenderActivity.this, snapshot, "html_export",
                path -> mainHandler.post(() -> showSnack("PDF saved: " + path)),
                err -> mainHandler.post(() -> showSnack("PDF failed: " + err)));
        });
    }

    // -- Content URI Loading --------------------------------------------------

    private void loadHtmlFromUri(Uri uri) {
        String scheme = uri.getScheme();
        if ("content".equals(scheme)) {
            // Content URIs cannot be loaded via loadUrl; read stream directly
            try {
                String html = FileUtils.readTextFromUri(this, uri);
                b.webView.loadDataWithBaseURL("about:blank", html, "text/html", "UTF-8", null);
            } catch (Exception e) {
                showSnack("Error loading HTML: " + e.getMessage());
            }
        } else {
            // File or http/https URIs can be loaded directly
            b.webView.loadUrl(uri.toString());
        }
    }

    // -- Utility --------------------------------------------------------------

    private void showSnack(String msg) {
        Snackbar.make(b.getRoot(), msg, Snackbar.LENGTH_LONG).show();
    }

    interface BitmapCallback {
        void onBitmap(Bitmap bmp);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
