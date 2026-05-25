package com.imagevomit.ui.pdf;

import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.snackbar.Snackbar;
import com.imagevomit.databinding.ActivityPdfRenderBinding;
import com.imagevomit.util.ImageExporter;

import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class PdfRenderActivity extends AppCompatActivity {

    private ActivityPdfRenderBinding b;
    private PdfRenderer pdfRenderer;
    private ParcelFileDescriptor parcelFileDescriptor;
    private int currentPage = 0;
    private int pageCount = 0;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityPdfRenderBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        Uri uri = getIntent().getData();
        if (uri == null) { finish(); return; }

        openPdf(uri);
        setupButtons();
    }

    private void openPdf(Uri uri) {
        try {
            // Copy to temp file (PdfRenderer needs a seekable fd)
            File tmp = File.createTempFile("pdf_", ".pdf", getCacheDir());
            tmp.deleteOnExit();
            try (InputStream is = getContentResolver().openInputStream(uri);
                 FileOutputStream fos = new FileOutputStream(tmp)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) fos.write(buf, 0, n);
            }
            parcelFileDescriptor = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY);
            pdfRenderer = new PdfRenderer(parcelFileDescriptor);
            pageCount = pdfRenderer.getPageCount();
            showPage(0);
        } catch (Exception e) {
            showSnack("Error opening PDF: " + e.getMessage());
            finish();
        }
    }

    private void showPage(int index) {
        if (pdfRenderer == null || index < 0 || index >= pageCount) return;
        currentPage = index;
        PdfRenderer.Page page = pdfRenderer.openPage(index);
        int w = page.getWidth() * 2; // 2x resolution
        int h = page.getHeight() * 2;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.WHITE);
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        page.close();
        b.pdfView.setImageBitmap(bmp);
        b.tvPageInfo.setText("Page " + (currentPage + 1) + " of " + pageCount);
    }

    private Bitmap renderPageToBitmap(int index) {
        if (pdfRenderer == null || index < 0 || index >= pageCount) return null;
        PdfRenderer.Page page = pdfRenderer.openPage(index);
        int w = page.getWidth() * 3; // 3x high-res export
        int h = page.getHeight() * 3;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.WHITE);
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
        page.close();
        return bmp;
    }

    private void setupButtons() {
        b.btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 0) {
                showPage(currentPage - 1);
            }
        });

        b.btnNextPage.setOnClickListener(v -> {
            if (currentPage < pageCount - 1) {
                showPage(currentPage + 1);
            }
        });

        b.btnExportPage.setOnClickListener(v -> {
            Bitmap bmp = renderPageToBitmap(currentPage);
            if (bmp != null) {
                try {
                    ImageExporter.saveBitmapToGallery(this, bmp, ImageExporter.Format.PNG);
                    showSnack("Page exported as PNG");
                } catch (IOException e) {
                    showSnack("Export failed: " + e.getMessage());
                }
            }
        });

        b.btnExportAll.setOnClickListener(v -> {
            final AtomicInteger savedCount = new AtomicInteger(0);
            final int total = pageCount;

            executor.execute(() -> {
                for (int i = 0; i < total; i++) {
                    Bitmap bmp = renderPageToBitmap(i);
                    if (bmp != null) {
                        try {
                            ImageExporter.saveBitmapToGallery(PdfRenderActivity.this, bmp, ImageExporter.Format.PNG);
                            savedCount.incrementAndGet();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
                final int s = savedCount.get();
                mainHandler.post(() -> showSnack(s + " pages exported"));
            });
        });
    }

    private void showSnack(String msg) {
        Snackbar.make(b.getRoot(), msg, Snackbar.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        try {
            if (pdfRenderer != null) pdfRenderer.close();
            if (parcelFileDescriptor != null) parcelFileDescriptor.close();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
