package me.erikk.kracter.ui.canvas;

import java.util.Locale;

/** Components supported by the text/font Canvas compiler. */
public enum CanvasComponentType {
    TEXTURE,
    TEXT,
    PANEL,
    ICON,
    PROGRESS_BAR,
    SEPARATOR,
    GROUP,
    CONDITIONAL,
    REPEAT,
    SPACER,
    STAT;

    public static CanvasComponentType parse(String value) {
        if (value == null) return TEXT;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return TEXT;
        }
    }
}
