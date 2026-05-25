package com.imagevomit.utils;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class CsvParser {

    public static class CsvData {
        public List<String> headers;
        public List<List<String>> rows;

        public CsvData(List<String> headers, List<List<String>> rows) {
            this.headers = headers;
            this.rows = rows;
        }

        public int getColumnCount() {
            return headers != null ? headers.size() : 0;
        }

        public int getRowCount() {
            return rows != null ? rows.size() : 0;
        }
    }

    public static CsvData parse(Context ctx, Uri uri) throws Exception {
        List<String> headers = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        try (InputStream is = ctx.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

            String line;
            boolean isFirst = true;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                List<String> cols = splitCsvLine(line);
                if (isFirst) {
                    headers = cols;
                    isFirst = false;
                } else {
                    // Pad rows to match header count
                    while (cols.size() < headers.size()) cols.add("");
                    rows.add(cols);
                }
            }
        }

        return new CsvData(headers, rows);
    }

    public static CsvData parseString(String csvContent) throws Exception {
        List<String> headers = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        String[] lines = csvContent.split("\\r?\\n");
        boolean isFirst = true;
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            List<String> cols = splitCsvLine(line);
            if (isFirst) {
                headers = cols;
                isFirst = false;
            } else {
                while (cols.size() < headers.size()) cols.add("");
                rows.add(cols);
            }
        }

        return new CsvData(headers, rows);
    }

    /**
     * Proper CSV line splitter that handles quoted fields.
     */
    private static List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        char quoteChar = '"';

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == quoteChar) {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == quoteChar) {
                    current.append(quoteChar);
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString().trim());
        return result;
    }
}
