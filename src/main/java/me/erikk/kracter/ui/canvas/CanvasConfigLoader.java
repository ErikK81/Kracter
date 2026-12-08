package me.erikk.kracter.ui.canvas;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/** Reads Canvas definitions without changing the existing stage data files. */
public final class CanvasConfigLoader {

    private final Logger logger;

    public CanvasConfigLoader(Logger logger) {
        this.logger = logger;
    }

    public Map<String, CanvasDefinition> load(File file) {
        if (file == null || !file.isFile()) return Map.of();
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection canvases = yaml.getConfigurationSection("canvases");
        if (canvases == null) return Map.of();
        Map<String, CanvasDefinition> result = new LinkedHashMap<>();
        for (String id : canvases.getKeys(false)) {
            ConfigurationSection section = canvases.getConfigurationSection(id);
            if (section == null) {
                logger.warning("canvas.yml: canvas " + id + " não é um objeto; ignorado.");
                continue;
            }
            CanvasDefinition definition = readCanvas(id, section);
            result.put(id.toLowerCase(java.util.Locale.ROOT), definition);
        }
        CanvasTemplateResolver resolver = new CanvasTemplateResolver(result);
        List<String> templateErrors = resolver.validate();
        for (String error : templateErrors) logger.warning("canvas.yml: " + error);
        try {
            return resolver.resolveAll();
        } catch (IllegalArgumentException exception) {
            logger.warning("canvas.yml: templates invalidos; mantendo definições sem herança: " + exception.getMessage());
            return Map.copyOf(result);
        }
    }

    private CanvasDefinition readCanvas(String id, ConfigurationSection section) {
        ConfigurationSection layoutSection = section.getConfigurationSection("layout");
        CanvasLayoutType layout = CanvasLayoutType.parse(
                layoutSection == null ? section.getString("layout", "ABSOLUTE")
                        : layoutSection.getString("type", "ABSOLUTE"));
        int columns = layoutSection == null ? section.getInt("columns", 1)
                : layoutSection.getInt("columns", 1);
        int horizontalGap = layoutSection == null ? section.getInt("horizontal-gap", 0)
                : layoutSection.getInt("horizontal-gap", 0);
        int verticalGap = layoutSection == null ? section.getInt("vertical-gap", 0)
                : layoutSection.getInt("vertical-gap", 0);
        int padding = layoutSection == null ? section.getInt("padding", 0)
                : layoutSection.getInt("padding", 0);
        List<CanvasLayer> layers = layers(section);
        return new CanvasDefinition(
                id,
                section.getInt("width", 320),
                section.getInt("height", 180),
                layout,
                columns,
                horizontalGap,
                verticalGap,
                padding,
                section.getString("strategy", "DYNAMIC"),
                section.getString("theme", "default"),
                layers,
                section.getString("template", ""),
                section.getString("extends", ""),
                stringsMap(section.getConfigurationSection("variables"))
        );
    }

    private Map<String, String> stringsMap(ConfigurationSection section) {
        if (section == null) return Map.of();
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) result.put(key, section.getString(key, ""));
        return result;
    }

    private List<CanvasLayer> layers(ConfigurationSection section) {
        List<CanvasLayer> result = new ArrayList<>();
        List<Map<?, ?>> maps = section.getMapList("layers");
        for (Map<?, ?> map : maps) {
            CanvasLayer layer = readLayer(map, null);
            if (layer != null) result.add(layer);
        }
        ConfigurationSection keyed = section.getConfigurationSection("layer-definitions");
        if (keyed != null) {
            for (String id : keyed.getKeys(false)) {
                ConfigurationSection layer = keyed.getConfigurationSection(id);
                if (layer != null) result.add(readLayer(id, layer));
            }
        }
        return result;
    }

    private CanvasLayer readLayer(String id, ConfigurationSection section) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            if (!List.of("id", "type", "x", "y", "width", "height", "z-index", "visible",
                    "text", "texture", "color", "font", "align", "conditions", "children").contains(key)) {
                values.put(key, String.valueOf(section.get(key)));
            }
        }
        List<CanvasLayer> children = new ArrayList<>();
        for (Map<?, ?> child : section.getMapList("children")) {
            CanvasLayer parsed = readLayer(child, null);
            if (parsed != null) children.add(parsed);
        }
        return new CanvasLayer(
                id == null ? section.getString("id", "layer") : id,
                CanvasComponentType.parse(section.getString("type", "TEXT")),
                section.getInt("x", 0),
                section.getInt("y", 0),
                section.getInt("width", 0),
                section.getInt("height", 0),
                section.getInt("z-index", 0),
                section.getBoolean("visible", true),
                section.getString("text", ""),
                section.getString("texture", ""),
                section.getString("color", ""),
                section.getString("font", ""),
                section.getString("align", "LEFT"),
                section.getStringList("conditions"),
                values,
                children
        );
    }

    private CanvasLayer readLayer(Map<?, ?> map, String forcedId) {
        if (map == null) return null;
        Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (!List.of("id", "type", "x", "y", "width", "height", "z-index", "visible",
                    "text", "texture", "color", "font", "align", "conditions", "children").contains(key)) {
                values.put(key, String.valueOf(entry.getValue()));
            }
        }
        List<String> conditions = strings(map.get("conditions"));
        List<CanvasLayer> children = new ArrayList<>();
        Object rawChildren = map.get("children");
        if (rawChildren instanceof List<?> list) {
            for (Object raw : list) {
                if (raw instanceof Map<?, ?> child) {
                    CanvasLayer parsed = readLayer(child, null);
                    if (parsed != null) children.add(parsed);
                }
            }
        }
        return new CanvasLayer(
                forcedId == null ? string(map, "id", "layer") : forcedId,
                CanvasComponentType.parse(string(map, "type", "TEXT")),
                integer(map, "x", 0), integer(map, "y", 0), integer(map, "width", 0),
                integer(map, "height", 0), integer(map, "z-index", 0),
                bool(map, "visible", true), string(map, "text", ""), string(map, "texture", ""),
                string(map, "color", ""), string(map, "font", ""), string(map, "align", "LEFT"),
                conditions, values, children
        );
    }

    private String string(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    private int integer(Map<?, ?> map, String key, int fallback) {
        Object value = map.get(key);
        if (value instanceof Number number) return number.intValue();
        try {
            return value == null ? fallback : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private boolean bool(Map<?, ?> map, String key, boolean fallback) {
        Object value = map.get(key);
        return value == null ? fallback : Boolean.parseBoolean(String.valueOf(value));
    }

    private List<String> strings(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return value == null ? List.of() : List.of(String.valueOf(value));
    }
}
