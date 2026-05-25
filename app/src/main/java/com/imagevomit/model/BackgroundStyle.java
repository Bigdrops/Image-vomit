package com.imagevomit.model;

public class BackgroundStyle {
    public enum Type { SOLID, GRADIENT_LINEAR, GRADIENT_RADIAL, PATTERN_GRID, PATTERN_DOTS, PATTERN_DIAGONAL }

    public final String name;
    public final Type type;
    public final int color1;
    public final int color2;

    public BackgroundStyle(String name, Type type, int color1, int color2) {
        this.name = name;
        this.type = type;
        this.color1 = color1;
        this.color2 = color2;
    }

    public static BackgroundStyle[] ALL = {
        new BackgroundStyle("Deep Space", Type.GRADIENT_LINEAR, 0xFF0D0D0D, 0xFF1A1A2E),
        new BackgroundStyle("Neon Night", Type.GRADIENT_RADIAL, 0xFF0A0020, 0xFF1A0040),
        new BackgroundStyle("Sunset", Type.GRADIENT_LINEAR, 0xFFFF6B35, 0xFFFF006E),
        new BackgroundStyle("Ocean", Type.GRADIENT_LINEAR, 0xFF0077B6, 0xFF023E8A),
        new BackgroundStyle("Forest", Type.GRADIENT_LINEAR, 0xFF1B4332, 0xFF081C15),
        new BackgroundStyle("Pure Black", Type.SOLID, 0xFF000000, 0xFF000000),
        new BackgroundStyle("Pure White", Type.SOLID, 0xFFFFFFFF, 0xFFFFFFFF),
        new BackgroundStyle("Grid Dark", Type.PATTERN_GRID, 0xFF0D0D0D, 0xFF1A1A1A),
        new BackgroundStyle("Dots Dark", Type.PATTERN_DOTS, 0xFF0A0A0A, 0xFF1E1E2E),
        new BackgroundStyle("Diagonal", Type.PATTERN_DIAGONAL, 0xFF111122, 0xFF0D0D1A),
        new BackgroundStyle("Aurora", Type.GRADIENT_LINEAR, 0xFF023E8A, 0xFF7B2FBE),
        new BackgroundStyle("Gold", Type.GRADIENT_LINEAR, 0xFF4A3000, 0xFF8B6914),
    };
}
