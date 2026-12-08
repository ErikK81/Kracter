package me.erikk.kracter.ui.canvas;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.ui.resourcepack.GlyphRegistry;
import me.erikk.kracter.ui.resourcepack.GlyphRegistration;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * Compiles Canvas layers into Adventure text. The Dialog API has no arbitrary
 * pixel surface, so coordinates are intentionally mapped to relative text
 * rows/columns. Bitmap layers can provide a registered font and glyph; without
 * a pack the configured fallback is rendered instead.
 */
public final class CanvasCompiler implements CanvasGraphicCompiler {

    private static final int PIXELS_PER_COLUMN = 6;
    private static final int PIXELS_PER_ROW = 10;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final GlyphRegistry glyphs;

    public CanvasCompiler() { this(null); }

    public CanvasCompiler(GlyphRegistry glyphs) { this.glyphs = glyphs; }

    public Component compile(CanvasDefinition canvas, UIContext context) {
        if (canvas == null) return Component.empty();
        List<PlacedLayer> layers = new ArrayList<>();
        flatten(layoutLayers(canvas), 0, 0, layers, context);
        layers.sort(Comparator.comparingInt(PlacedLayer::y)
                .thenComparingInt(layer -> layer.layer().zIndex())
                .thenComparingInt(PlacedLayer::x));
        if (layers.isEmpty()) return Component.empty();

        Map<Integer, List<PlacedLayer>> byRow = new HashMap<>();
        for (PlacedLayer placed : layers) {
            byRow.computeIfAbsent(row(placed.y()), ignored -> new ArrayList<>()).add(placed);
        }
        int maxRow = Math.max(0, canvas.height() / PIXELS_PER_ROW);
        Component result = Component.empty();
        for (int currentRow = 0; currentRow <= maxRow; currentRow++) {
            List<PlacedLayer> row = byRow.getOrDefault(currentRow, List.of());
            if (!row.isEmpty()) {
                row = row.stream().sorted(Comparator.comparingInt(PlacedLayer::x)).toList();
                int cursor = 0;
                for (PlacedLayer placed : row) {
                    int column = Math.max(0, placed.x() / PIXELS_PER_COLUMN);
                    if (column > cursor) result = result.append(Component.text(" ".repeat(column - cursor)));
                    Component content = component(placed.layer(), context, canvas.variables());
                    result = result.append(content);
                    cursor = Math.max(cursor, column + visibleLength(content, placed.layer()));
                }
            }
            if (currentRow < maxRow) result = result.append(Component.newline());
        }
        return result;
    }

    private void flatten(
            List<CanvasLayer> source,
            int parentX,
            int parentY,
            List<PlacedLayer> output,
            UIContext context
    ) {
        for (CanvasLayer layer : source) {
            if (!layer.visible() || !conditionsPass(layer.conditions(), context)) continue;
            int x = parentX + layer.x();
            int y = parentY + layer.y();
            if (layer.type() == CanvasComponentType.GROUP) {
                flatten(layer.children(), x, y, output, context);
                continue;
            }
            output.add(new PlacedLayer(layer, x, y));
            if (!layer.children().isEmpty()) flatten(layer.children(), x, y, output, context);
        }
    }

    private List<CanvasLayer> layoutLayers(CanvasDefinition canvas) {
        List<CanvasLayer> result = new ArrayList<>();
        List<CanvasBounds> bounds = new CanvasLayoutEngine().calculate(canvas);
        for (int index = 0; index < canvas.layers().size(); index++) {
            CanvasLayer layer = canvas.layers().get(index);
            CanvasBounds bound = bounds.get(index);
            result.add(copyAt(layer, bound.x(), bound.y()));
        }
        return result;
    }

    private CanvasLayer copyAt(CanvasLayer layer, int x, int y) {
        return new CanvasLayer(layer.id(), layer.type(), x, y, layer.width(), layer.height(), layer.zIndex(),
                layer.visible(), layer.text(), layer.texture(), layer.color(), layer.font(), layer.align(),
                layer.conditions(), layer.properties(), layer.children());
    }

    private Component component(CanvasLayer layer, UIContext context, Map<String, String> variables) {
        GlyphRegistration registeredGlyph = glyphs == null ? null : glyphs.find(layer.property("glyph-id", ""));
        String content = switch (layer.type()) {
            case TEXT -> resolve(layer.text(), context, variables);
            case TEXTURE, ICON -> texture(layer, context);
            case PANEL -> panel(layer);
            case SEPARATOR -> repeat(layer.property("character", "─"), width(layer, 20));
            case SPACER -> " ".repeat(Math.max(1, width(layer, 1)));
            case PROGRESS_BAR -> progress(layer, context);
            case STAT -> stat(layer, context, variables);
            case REPEAT -> repeatValues(layer, context, variables);
            case CONDITIONAL -> conditionsPass(layer.conditions(), context)
                    ? resolve(layer.text(), context, variables) : "";
            case GROUP -> "";
        };
        Component parsed = miniMessage.deserialize(content == null ? "" : content);
        String font = layer.font().isBlank() && registeredGlyph != null ? registeredGlyph.font() : layer.font();
        if (!font.isBlank()) {
            try {
                parsed = parsed.font(Key.key(font));
            } catch (IllegalArgumentException ignored) {
                // Invalid font identifiers are rejected visually by falling back to the default font.
            }
        }
        if (!layer.color().isBlank()) {
            TextColor color = TextColor.fromHexString(layer.color());
            if (color != null) parsed = parsed.color(color);
        }
        return parsed;
    }

    private String texture(CanvasLayer layer, UIContext context) {
        if (glyphs != null) {
            GlyphRegistration glyph = glyphs.find(layer.property("glyph-id", ""));
            if (glyph != null) return glyph.character();
        }
        String glyph = layer.property("glyph", "");
        if (!glyph.isBlank()) return resolve(glyph, context);
        String fallback = layer.property("fallback", "");
        if (!fallback.isBlank()) return resolve(fallback, context);
        return layer.texture().isBlank() ? "◆" : "[" + layer.texture() + "]";
    }

    private String panel(CanvasLayer layer) {
        String character = layer.property("character", "▰");
        return repeat(character, width(layer, 20));
    }

    private String progress(CanvasLayer layer, UIContext context) {
        int value = context.number(layer.property("source", "remaining_points"));
        int maximum = Math.max(1, context.number(layer.property("max-source", "")));
        if (layer.property("max-source", "").isBlank()) maximum = Math.max(1, layer.propertyInt("max", 10));
        int length = Math.max(1, layer.propertyInt("length", width(layer, 10)));
        int filled = Math.max(0, Math.min(length, (int) Math.round((double) value / maximum * length)));
        return layer.property("filled", "| ").trim().repeat(filled)
                + layer.property("empty", ".").repeat(length - filled);
    }

    private String stat(CanvasLayer layer, UIContext context, Map<String, String> variables) {
        String source = layer.property("source", "");
        String label = resolve(layer.text().isBlank() ? source : layer.text(), context, variables);
        return label + (label.isBlank() ? "" : ": ") + context.number(source);
    }

    private String repeatValues(CanvasLayer layer, UIContext context, Map<String, String> variables) {
        String source = layer.property("source", "attributes");
        if (!"attributes".equalsIgnoreCase(source)) return resolve(layer.text(), context, variables);
        List<String> ids = context.value("attribute-ids") instanceof List<?> values
                ? values.stream().map(String::valueOf).toList() : List.of();
        String template = layer.text().isBlank() ? "{id}: {value}" : layer.text();
        return ids.stream().map(id -> resolve(template.replace("{id}", id)
                .replace("{value}", Integer.toString(context.number("attribute." + id))), context, variables))
                .reduce((left, right) -> left + "\n" + right).orElse("");
    }

    private boolean conditionsPass(List<String> conditions, UIContext context) {
        for (String condition : conditions) {
            if (!conditionPass(condition, context)) return false;
        }
        return true;
    }

    private boolean conditionPass(String raw, UIContext context) {
        if (raw == null || raw.isBlank() || "true".equalsIgnoreCase(raw)) return true;
        String condition = raw.trim();
        if (condition.regionMatches(true, 0, "permission:", 0, 11)) {
            return context.player().hasPermission(condition.substring(11).trim());
        }
        if (condition.regionMatches(true, 0, "attribute:", 0, 10)) {
            return compareAttribute(condition.substring(10), context);
        }
        if (condition.regionMatches(true, 0, "value:", 0, 6)) {
            String expression = condition.substring(6);
            int equals = expression.indexOf("==");
            if (equals < 0) return context.value(expression.trim()) != null;
            String key = expression.substring(0, equals).trim();
            String expected = expression.substring(equals + 2).trim();
            return expected.equalsIgnoreCase(String.valueOf(context.value(key)));
        }
        return false;
    }

    private boolean compareAttribute(String expression, UIContext context) {
        String[] operators = {">=", "<=", "==", ">", "<"};
        for (String operator : operators) {
            int index = expression.indexOf(operator);
            if (index < 0) continue;
            String id = expression.substring(0, index).trim();
            try {
                int expected = Integer.parseInt(expression.substring(index + operator.length()).trim());
                int actual = context.number("attribute." + id);
                return switch (operator) {
                    case ">=" -> actual >= expected;
                    case "<=" -> actual <= expected;
                    case "==" -> actual == expected;
                    case ">" -> actual > expected;
                    default -> actual < expected;
                };
            } catch (NumberFormatException exception) {
                return false;
            }
        }
        return context.number("attribute." + expression.trim()) != 0;
    }

    private String resolve(String value, UIContext context) {
        String result = context.resolve(value);
        result = result.replace("%karacter_selected_race%", String.valueOf(context.progress().raceId()));
        result = result.replace("%karacter_available_points%", Integer.toString(context.number("remaining_points")));
        result = result.replace("%karacter_selected_individualities%",
                Integer.toString(context.progress().individualities().size()));
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("%karacter_attribute_([a-zA-Z0-9_-]+)%").matcher(result);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String replacement = Integer.toString(context.number("attribute." + matcher.group(1)));
            matcher.appendReplacement(buffer, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private String resolve(String value, UIContext context, Map<String, String> variables) {
        String result = value == null ? "" : value;
        if (variables != null) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                result = result.replace("{" + entry.getKey() + "}", entry.getValue());
                result = result.replace("%" + entry.getKey() + "%", entry.getValue());
            }
        }
        return resolve(result, context);
    }

    private int row(int y) {
        return Math.max(0, y / PIXELS_PER_ROW);
    }

    private int width(CanvasLayer layer, int fallback) {
        return layer.width() > 0 ? Math.max(1, layer.width() / PIXELS_PER_COLUMN) : fallback;
    }

    private String repeat(String value, int amount) {
        String unit = value == null || value.isEmpty() ? " " : value;
        return unit.repeat(Math.max(1, amount));
    }

    private int visibleLength(Component ignored, CanvasLayer layer) {
        return Math.max(1, width(layer, Math.max(1, layer.text().length())));
    }

    private record PlacedLayer(CanvasLayer layer, int x, int y) {
    }
}
