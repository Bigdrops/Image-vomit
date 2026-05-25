package com.imagevomit.util;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import androidx.core.content.FileProvider;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ImageExporter {

    public enum Format { PNG, JPG }

    public interface PdfSuccessCallback { void onSuccess(String filePath); }
    public interface PdfErrorCallback { void onError(String message); }

    /** Capture any View to a Bitmap */
    public static Bitmap viewToBitmap(View view) {
        view.setDrawingCacheEnabled(true);
        view.buildDrawingCache(true);
        Bitmap bmp = Bitmap.createBitmap(view.getDrawingCache());
        view.setDrawingCacheEnabled(false);
        return bmp;
    }

    /** Save bitmap to gallery with auto-generated timestamp name, returns Uri */
    public static Uri saveBitmapToGallery(Context context, Bitmap bitmap, Format format) throws IOException {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String baseName = "ImageVomit_" + timestamp;
        return saveBitmapWithNameInternal(context, bitmap, format, baseName);
    }

    /** Save bitmap to gallery with a specific base name (no extension needed), returns Uri */
    public static Uri saveBitmapWithName(Context context, Bitmap bitmap, Format format, String baseName) throws IOException {
        return saveBitmapWithNameInternal(context, bitmap, format, baseName);
    }

    private static Uri saveBitmapWithNameInternal(Context context, Bitmap bitmap, Format format, String baseName) throws IOException {
        String ext = format == Format.PNG ? ".png" : ".jpg";
        String filename = baseName + ext;
        Bitmap.CompressFormat compressFormat = format == Format.PNG
                ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG;
        int quality = format == Format.PNG ? 100 : 95;

        Uri imageUri;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
            values.put(MediaStore.Images.Media.MIME_TYPE, format == Format.PNG ? "image/png" : "image/jpeg");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ImageVomit");
            imageUri = context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (imageUri == null) throw new IOException("Failed to create media entry for: " + filename);
            try (OutputStream os = context.getContentResolver().openOutputStream(imageUri)) {
                bitmap.compress(compressFormat, quality, os);
            }
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES), "ImageVomit");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, filename);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                bitmap.compress(compressFormat, quality, fos);
            }
            imageUri = Uri.fromFile(file);
            context.sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, imageUri));
        }
        return imageUri;
    }

    /**
     * Save a list of Bitmaps as a single PDF file.
     * Each bitmap becomes one page sized to match the bitmap dimensions.
     * Saves to Pictures/ImageVomit/filename.pdf
     */
    public static void saveBitmapsAsPdf(Context context, List<Bitmap> pages, String filename,
                                         PdfSuccessCallback onSuccess, PdfErrorCallback onError) {
        if (pages == null || pages.isEmpty()) {
            if (onError != null) onError.onError("No pages to save");
            return;
        }
        String pdfFilename = filename.endsWith(".pdf") ? filename : filename + ".pdf";
        PdfDocument document = new PdfDocument();
        try {
            for (int i = 0; i < pages.size(); i++) {
                Bitmap bmp = pages.get(i);
                if (bmp == null) continue;
                PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                        bmp.getWidth(), bmp.getHeight(), i + 1).create();
                PdfDocument.Page page = document.startPage(pageInfo);
                Canvas canvas = page.getCanvas();
                canvas.drawBitmap(bmp, 0, 0, null);
                document.finishPage(page);
            }

            String savedPath;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, pdfFilename);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/ImageVomit");
                Uri pdfUri = context.getContentResolver().insert(
                        MediaStore.Files.getContentUri("external"), values);
                if (pdfUri == null) throw new IOException("Failed to create PDF media entry");
                try (OutputStream os = context.getContentResolver().openOutputStream(pdfUri)) {
                    document.writeTo(os);
                }
                savedPath = "Documents/ImageVomit/" + pdfFilename;
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOCUMENTS), "ImageVomit");
                if (!dir.exists()) dir.mkdirs();
                File file = new File(dir, pdfFilename);
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    document.writeTo(fos);
                }
                savedPath = file.getAbsolutePath();
                Uri fileUri = Uri.fromFile(file);
                context.sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, fileUri));
            }
            if (onSuccess != null) onSuccess.onSuccess(savedPath);
        } catch (Exception e) {
            if (onError != null) onError.onError(e.getMessage());
        } finally {
            document.close();
        }
    }

    /** Save to cache and share */
    public static void shareImage(Context context, Bitmap bitmap, Format format) throws IOException {
        String filename = "share_" + System.currentTimeMillis() + (format == Format.PNG ? ".png" : ".jpg");
        File cacheFile = new File(context.getCacheDir(), filename);
        try (FileOutputStream fos = new FileOutputStream(cacheFile)) {
            bitmap.compress(format == Format.PNG ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG,
                    95, fos);
        }
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", cacheFile);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(format == Format.PNG ? "image/png" : "image/jpeg");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(shareIntent, "Share Image"));
    }

    /** Legacy method - kept for backward compatibility. Uses Snackbar callers should use saveBitmapToGallery instead. */
    public static void exportAndNotify(Context context, Bitmap bitmap, Format format) {
        try {
            saveBitmapToGallery(context, bitmap, format);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
