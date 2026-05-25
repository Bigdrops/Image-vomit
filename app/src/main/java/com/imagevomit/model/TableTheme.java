package com.imagevomit.model;

import android.graphics.Color;

public class TableTheme {
    public final String name;
    public final int headerBg;
    public final int headerText;
    public final int rowEvenBg;
    public final int rowOddBg;
    public final int cellText;
    public final int borderColor;
    public final int accentColor;

    public TableTheme(String name, int headerBg, int headerText,
                      int rowEvenBg, int rowOddBg, int cellText,
                      int borderColor, int accentColor) {
        this.name = name;
        this.headerBg = headerBg;
        this.headerText = headerText;
        this.rowEvenBg = rowEvenBg;
        this.rowOddBg = rowOddBg;
        this.cellText = cellText;
        this.borderColor = borderColor;
        this.accentColor = accentColor;
    }

    public static TableTheme[] ALL = {
        new TableTheme("Neon Dark",
            Color.parseColor("#0D0D0D"), Color.parseColor("#00F5D4"),
            Color.parseColor("#111122"), Color.parseColor("#0A0A18"),
            Color.parseColor("#E0E0E0"), Color.parseColor("#00F5D4"),
            Color.parseColor("#00F5D4")),

        new TableTheme("Hot Pink",
            Color.parseColor("#1A0011"), Color.parseColor("#FF69B4"),
            Color.parseColor("#200015"), Color.parseColor("#16000E"),
            Color.parseColor("#FFFFFF"), Color.parseColor("#F72585"),
            Color.parseColor("#F72585")),

        new TableTheme("Ocean Blue",
            Color.parseColor("#003366"), Color.parseColor("#FFFFFF"),
            Color.parseColor("#E8F4FD"), Color.parseColor("#D0E8FA"),
            Color.parseColor("#1A1A2E"), Color.parseColor("#0066CC"),
            Color.parseColor("#0066CC")),

        new TableTheme("Forest",
            Color.parseColor("#1B4332"), Color.parseColor("#D8F3DC"),
            Color.parseColor("#D8F3DC"), Color.parseColor("#B7E4C7"),
            Color.parseColor("#1B4332"), Color.parseColor("#40916C"),
            Color.parseColor("#52B788")),

        new TableTheme("Sunset",
            Color.parseColor("#FF6B35"), Color.parseColor("#FFFFFF"),
            Color.parseColor("#FFF3E0"), Color.parseColor("#FFE0B2"),
            Color.parseColor("#4A1A00"), Color.parseColor("#FF8C00"),
            Color.parseColor("#FF6B35")),

        new TableTheme("Royal Purple",
            Color.parseColor("#4A0E8F"), Color.parseColor("#E8DAFF"),
            Color.parseColor("#F3ECFF"), Color.parseColor("#E8D9FF"),
            Color.parseColor("#2D0A5E"), Color.parseColor("#7B2FBE"),
            Color.parseColor("#9B59B6")),

        new TableTheme("Clean White",
            Color.parseColor("#2C3E50"), Color.parseColor("#FFFFFF"),
            Color.parseColor("#FFFFFF"), Color.parseColor("#F8F9FA"),
            Color.parseColor("#2C3E50"), Color.parseColor("#BDC3C7"),
            Color.parseColor("#3498DB")),

        new TableTheme("Dracula",
            Color.parseColor("#282A36"), Color.parseColor("#FF79C6"),
            Color.parseColor("#44475A"), Color.parseColor("#383A4A"),
            Color.parseColor("#F8F8F2"), Color.parseColor("#6272A4"),
            Color.parseColor("#BD93F9")),
    };
}
