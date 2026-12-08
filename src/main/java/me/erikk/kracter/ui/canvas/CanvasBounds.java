package me.erikk.kracter.ui.canvas;

/** Calculated relative bounds. Dialogs can consume the result as text rows; they cannot consume arbitrary pixels. */
public record CanvasBounds(int x, int y, int width, int height) {
    public CanvasBounds {
        width = Math.max(0, width);
        height = Math.max(0, height);
    }
}
