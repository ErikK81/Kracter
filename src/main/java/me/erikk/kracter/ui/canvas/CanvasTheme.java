package me.erikk.kracter.ui.canvas;

import java.util.Map;

public record CanvasTheme(
        String id,
        Map<String, String> colors,
        Map<String, String> textures,
        Map<String, String> icons,
        String font,
        Map<String, Integer> spacing
) {
    public CanvasTheme {
        id = id == null || id.isBlank() ? "default" : id.toLowerCase(java.util.Locale.ROOT);
        colors = colors == null ? Map.of() : Map.copyOf(colors);
        textures = textures == null ? Map.of() : Map.copyOf(textures);
        icons = icons == null ? Map.of() : Map.copyOf(icons);
        font = font == null ? "" : font;
        spacing = spacing == null ? Map.of() : Map.copyOf(spacing);
    }

    public String color(String key, String fallback) { return colors.getOrDefault(key, fallback); }
    public String texture(String key, String fallback) { return textures.getOrDefault(key, fallback); }
    public String icon(String key, String fallback) { return icons.getOrDefault(key, fallback); }
    public int gap(String key, int fallback) { return spacing.getOrDefault(key, fallback); }
}
