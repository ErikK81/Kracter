package me.erikk.kracter.ui.canvas;

import java.util.Locale;

public enum CanvasLayoutType {
    ABSOLUTE,
    GRID,
    VERTICAL,
    HORIZONTAL,
    ANCHOR,
    SPLIT_PANEL,
    CARD_GRID,
    TABBED,
    DETAIL_VIEW,
    COMPARISON,
    STAT_SLIDERS,
    COMPOSITE;

    public static CanvasLayoutType parse(String value) {
        if (value == null) return ABSOLUTE;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return ABSOLUTE;
        }
    }
}
