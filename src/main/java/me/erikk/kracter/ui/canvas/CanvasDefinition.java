package me.erikk.kracter.ui.canvas;

import java.util.List;
import java.util.Map;

/** A reusable visual definition compiled into a native Dialog body. */
public record CanvasDefinition(
        String id,
        int width,
        int height,
        CanvasLayoutType layout,
        int columns,
        int horizontalGap,
        int verticalGap,
        int padding,
        String strategy,
        String theme,
        List<CanvasLayer> layers,
        String template,
        String parent,
        Map<String, String> variables
) {
    public CanvasDefinition(
            String id,
            int width,
            int height,
            CanvasLayoutType layout,
            int columns,
            int horizontalGap,
            int verticalGap,
            int padding,
            String strategy,
            String theme,
            List<CanvasLayer> layers
    ) {
        this(id, width, height, layout, columns, horizontalGap, verticalGap, padding,
                strategy, theme, layers, "", "", Map.of());
    }

    public CanvasDefinition {
        id = id == null || id.isBlank() ? "canvas" : id;
        width = Math.max(1, width);
        height = Math.max(1, height);
        layout = layout == null ? CanvasLayoutType.ABSOLUTE : layout;
        columns = Math.max(1, columns);
        horizontalGap = Math.max(0, horizontalGap);
        verticalGap = Math.max(0, verticalGap);
        padding = Math.max(0, padding);
        strategy = strategy == null || strategy.isBlank() ? "DYNAMIC" : strategy.toUpperCase(java.util.Locale.ROOT);
        theme = theme == null ? "default" : theme;
        layers = layers == null ? List.of() : List.copyOf(layers);
        template = template == null ? "" : template.trim().toLowerCase(java.util.Locale.ROOT);
        parent = parent == null ? "" : parent.trim().toLowerCase(java.util.Locale.ROOT);
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
