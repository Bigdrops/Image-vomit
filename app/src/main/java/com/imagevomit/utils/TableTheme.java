package com.imagevomit.utils;

import android.graphics.Color;

/**
 * Predefined table themes used for CSV → image rendering.
 */
public class TableTheme {

    public final String name;
    public final int backgroundColor;
    public final int headerBgColor;
    public final int headerTextColor;
    public final int rowEvenBgColor;
    public final int rowOddBgColor;
    public final int cellTextColor;
    public final int borderColor;
    public final int accentColor;
    public final boolean hasBorder;

    public TableTheme(String name,
                      int backgroundColor, int headerBgColor, int headerTextColor,
                      int rowEvenBgColor, int rowOddBgColor, int cellTextColor,
                      int borderColor, int accentColor, boolean hasBorder) {
        this.name = name;
        this.backgroundColor = backgroundColor;
        this.headerBgColor = headerBgColor;
        this.headerTextColor = headerTextColor;
        this.rowEvenBgColor = rowEvenBgColor;
        this.rowOddBgColor = rowOddBgColor;
        this.cellTextColor = cellTextColor;
        this.borderColor = borderColor;
        this.accentColor = accentColor;
        this.hasBorder = hasBorder;
    }

    public static final TableTheme[] ALL = {
        new TableTheme("Midnight Blue",
            Color.parseColor("#0D1B2A"), Color.parseColor("#1B3A5C"), Color.WHITE,
            Color.parseColor("#112233"), Color.parseColor("#0D1B2A"),
            Color.parseColor("#D0E8FF"), Color.parseColor("#1E5080"),
            Color.parseColor("#4FC3F7"), true),

        new TableTheme("Emerald Dark",
            Color.parseColor("#0A1F0A"), Color.parseColor("#1B4D1B"), Color.WHITE,
            Color.parseColor("#122012"), Color.parseColor("#0A1F0A"),
            Color.parseColor("#C8E6C9"), Color.parseColor("#2E7D32"),
            Color.parseColor("#66BB6A"), true),

        new TableTheme("Crimson Night",
            Color.parseColor("#1A0A0A"), Color.parseColor("#6D1A1A"), Color.WHITE,
            Color.parseColor("#1F1212"), Color.parseColor("#1A0A0A"),
            Color.parseColor("#FFCCCC"), Color.parseColor("#8B0000"),
            Color.parseColor("#EF5350"), true),

        new TableTheme("Soft White",
            Color.parseColor("#FAFAFA"), Color.parseColor("#F5F5F5"), Color.parseColor("#212121"),
            Color.WHITE, Color.parseColor("#F8F8F8"),
            Color.parseColor("#424242"), Color.parseColor("#E0E0E0"),
            Color.parseColor("#9E9E9E"), true),

        new TableTheme("Arctic Blue",
            Color.parseColor("#EEF4FB"), Color.parseColor("#1565C0"), Color.WHITE,
            Color.WHITE, Color.parseColor("#E3F2FD"),
            Color.parseColor("#1A237E"), Color.parseColor("#BBDEFB"),
            Color.parseColor("#1565C0"), true),

        new TableTheme("Purple Haze",
            Color.parseColor("#1A0E2E"), Color.parseColor("#4A1478"), Color.WHITE,
            Color.parseColor("#21113A"), Color.parseColor("#1A0E2E"),
            Color.parseColor("#E1BEE7"), Color.parseColor("#6A1B9A"),
            Color.parseColor("#CE93D8"), true),

        new TableTheme("Sunset Orange",
            Color.parseColor("#FFF3E0"), Color.parseColor("#E65100"), Color.WHITE,
            Color.WHITE, Color.parseColor("#FFF8F0"),
            Color.parseColor("#BF360C"), Color.parseColor("#FFCCBC"),
            Color.parseColor("#FF7043"), true),

        new TableTheme("Matrix Green",
            Color.parseColor("#001100"), Color.parseColor("#003300"), Color.parseColor("#00FF41"),
            Color.parseColor("#001800"), Color.parseColor("#001100"),
            Color.parseColor("#00CC33"), Color.parseColor("#005500"),
            Color.parseColor("#00FF41"), true),

        new TableTheme("Rose Gold",
            Color.parseColor("#FFF0F3"), Color.parseColor("#C2185B"), Color.WHITE,
            Color.WHITE, Color.parseColor("#FCE4EC"),
            Color.parseColor("#880E4F"), Color.parseColor("#F8BBD9"),
            Color.parseColor("#E91E63"), true),

        new TableTheme("Slate Pro",
            Color.parseColor("#263238"), Color.parseColor("#37474F"), Color.WHITE,
            Color.parseColor("#2C393F"), Color.parseColor("#263238"),
            Color.parseColor("#ECEFF1"), Color.parseColor("#455A64"),
            Color.parseColor("#78909C"), true),
    };

    public static TableTheme findByName(String name) {
        for (TableTheme t : ALL) {
            if (t.name.equals(name)) return t;
        }
        return ALL[0];
    }
}
