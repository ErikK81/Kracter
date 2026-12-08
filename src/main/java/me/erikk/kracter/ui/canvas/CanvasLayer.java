package me.erikk.kracter.ui.canvas;

import java.util.List;
import java.util.Map;

/** Immutable layer definition. Coordinates are relative to its Canvas. */
public record CanvasLayer(
        String id,
        CanvasComponentType type,
        int x,
        int y,
        int width,
        int height,
        int zIndex,
        boolean visible,
        String text,
        String texture,
        String color,
        String font,
        String align,
        List<String> conditions,
        Map<String, String> properties,
        List<CanvasLayer> children
) {
    public CanvasLayer {
        id = id == null || id.isBlank() ? "layer" : id;
        type = type == null ? CanvasComponentType.TEXT : type;
        width = Math.max(0, width);
        height = Math.max(0, height);
        text = text == null ? "" : text;
        texture = texture == null ? "" : texture;
        color = color == null ? "" : color;
        font = font == null ? "" : font;
        align = align == null || align.isBlank() ? "LEFT" : align;
        conditions = conditions == null ? List.of() : List.copyOf(conditions);
        properties = properties == null ? Map.of() : Map.copyOf(properties);
        children = children == null ? List.of() : List.copyOf(children);
    }

    public String property(String key, String fallback) {
        String value = properties.get(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    public int propertyInt(String key, int fallback) {
        try {
            return Integer.parseInt(property(key, Integer.toString(fallback)));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
