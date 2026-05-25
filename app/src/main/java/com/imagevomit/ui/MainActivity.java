package com.imagevomit.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.snackbar.Snackbar;
import com.imagevomit.databinding.ActivityMainBinding;
import com.imagevomit.ui.csv.CsvTableActivity;
import com.imagevomit.ui.html.HtmlRenderActivity;
import com.imagevomit.ui.pdf.PdfRenderActivity;
import com.imagevomit.util.FileUtils;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private static final int REQUEST_PICK = 100;
    private Class<?> pendingTarget;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.cardCsv.setOnClickListener(v -> pickFile(CsvTableActivity.class));
        binding.cardHtml.setOnClickListener(v -> pickFile(HtmlRenderActivity.class));
        binding.cardPdf.setOnClickListener(v -> pickFile(PdfRenderActivity.class));

        handleIncomingIntent(getIntent());
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        if (!Intent.ACTION_SEND.equals(intent.getAction())) return;
        Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri == null) {
            showSnack("No file attached in share");
            return;
        }

        String ext = FileUtils.getExtension(this, uri).toLowerCase();
        String type = intent.getType() != null ? intent.getType().toLowerCase() : "";

        if (ext.equals("csv") || type.contains("csv")) {
            openActivity(CsvTableActivity.class, uri);
        } else if (ext.equals("html") || ext.equals("htm") || type.contains("html")) {
            openActivity(HtmlRenderActivity.class, uri);
        } else if (ext.equals("pdf") || type.contains("pdf")) {
            openActivity(PdfRenderActivity.class, uri);
        } else {
            showSnack("Unsupported file type");
        }
    }

    private void pickFile(Class<?> target) {
        this.pendingTarget = target;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "Select File"), REQUEST_PICK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK && resultCode == RESULT_OK
                && data != null && pendingTarget != null) {
            openActivity(pendingTarget, data.getData());
        }
    }

    private void openActivity(Class<?> target, Uri uri) {
        Intent intent = new Intent(this, target);
        intent.setData(uri);
        startActivity(intent);
    }

    private void showSnack(String msg) {
        View root = binding.getRoot();
        Snackbar.make(root, msg, Snackbar.LENGTH_LONG).show();
    }
}
