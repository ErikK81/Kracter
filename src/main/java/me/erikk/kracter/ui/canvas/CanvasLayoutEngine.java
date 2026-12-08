package me.erikk.kracter.ui.canvas;

import java.util.ArrayList;
import java.util.List;

/** Pure layout calculator. It deliberately does not pretend that Dialogs expose an absolute pixel surface. */
public final class CanvasLayoutEngine {

    public List<CanvasBounds> calculate(CanvasDefinition canvas) {
        if (canvas == null) return List.of();
        List<CanvasBounds> result = new ArrayList<>();
        List<CanvasLayer> layers = canvas.layers();
        int count = layers.size();
        int fallbackWidth = Math.max(1, (canvas.width() - canvas.padding() * 2
                - Math.max(0, canvas.columns() - 1) * canvas.horizontalGap()) / canvas.columns());
        int fallbackHeight = 18;
        for (int index = 0; index < count; index++) {
            CanvasLayer layer = layers.get(index);
            int width = layer.width() > 0 ? layer.width() : fallbackWidth;
            int height = layer.height() > 0 ? layer.height() : fallbackHeight;
            int x = layer.x();
            int y = layer.y();
            switch (canvas.layout()) {
                case VERTICAL, DETAIL_VIEW, STAT_SLIDERS -> {
                    x = canvas.padding();
                    y = canvas.padding() + index * (height + canvas.verticalGap());
                }
                case HORIZONTAL -> {
                    x = canvas.padding() + index * (width + canvas.horizontalGap());
                    y = canvas.padding();
                }
                case GRID, CARD_GRID -> {
                    int columns = canvas.layout() == CanvasLayoutType.CARD_GRID
                            ? Math.max(1, canvas.columns()) : canvas.columns();
                    int column = index % columns;
                    int row = index / columns;
                    x = canvas.padding() + column * (width + canvas.horizontalGap());
                    y = canvas.padding() + row * (height + canvas.verticalGap());
                }
                case SPLIT_PANEL, COMPARISON -> {
                    int half = Math.max(1, (canvas.width() - canvas.padding() * 2 - canvas.horizontalGap()) / 2);
                    width = Math.min(width, half);
                    x = canvas.padding() + (index % 2) * (half + canvas.horizontalGap());
                    y = canvas.padding() + (index / 2) * (height + canvas.verticalGap());
                }
                case TABBED -> {
                    x = canvas.padding();
                    y = canvas.padding() + Math.max(0, index - 1) * (height + canvas.verticalGap());
                }
                case ANCHOR -> {
                    String anchor = layer.property("anchor", "CENTER").toUpperCase(java.util.Locale.ROOT);
                    x = anchor.contains("RIGHT") ? canvas.width() - width - canvas.padding()
                            : anchor.contains("CENTER") ? (canvas.width() - width) / 2 : canvas.padding();
                    y = anchor.contains("BOTTOM") ? canvas.height() - height - canvas.padding()
                            : anchor.contains("CENTER") ? (canvas.height() - height) / 2 : canvas.padding();
                }
                case ABSOLUTE, COMPOSITE -> { }
            }
            result.add(new CanvasBounds(Math.max(0, x), Math.max(0, y), width, height));
        }
        return List.copyOf(result);
    }
}
