package me.erikk.kracter.ui.canvas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Resolves Canvas inheritance before rendering and rejects circular references. */
public final class CanvasTemplateResolver {
    private final Map<String, CanvasDefinition> definitions;

    public CanvasTemplateResolver(Map<String, CanvasDefinition> definitions) {
        this.definitions = definitions == null ? Map.of() : Map.copyOf(definitions);
    }

    public Map<String, CanvasDefinition> resolveAll() {
        Map<String, CanvasDefinition> result = new LinkedHashMap<>();
        for (String id : definitions.keySet()) result.put(id, resolve(id, new HashSet<>()));
        return Map.copyOf(result);
    }

    public CanvasDefinition resolve(String id) {
        return resolve(id, new HashSet<>());
    }

    private CanvasDefinition resolve(String id, Set<String> visiting) {
        String key = id == null ? "" : id.toLowerCase(java.util.Locale.ROOT);
        CanvasDefinition current = definitions.get(key);
        if (current == null) return null;
        if (!visiting.add(key)) throw new IllegalArgumentException("Herança circular de Canvas: " + visiting + " -> " + key);
        CanvasDefinition base = current.template().isBlank() ? null : resolve(current.template(), visiting);
        if (base == null && !current.parent().isBlank()) base = resolve(current.parent(), visiting);
        CanvasDefinition result = base == null ? current : merge(base, current);
        visiting.remove(key);
        return result;
    }

    private CanvasDefinition merge(CanvasDefinition base, CanvasDefinition override) {
        List<CanvasLayer> layers = override.layers().isEmpty() ? base.layers() : override.layers();
        Map<String, String> variables = new HashMap<>(base.variables());
        variables.putAll(override.variables());
        return new CanvasDefinition(
                override.id(), override.width() == 1 ? base.width() : override.width(),
                override.height() == 1 ? base.height() : override.height(),
                override.layout(), override.columns(), override.horizontalGap(), override.verticalGap(),
                override.padding(), override.strategy().isBlank() ? base.strategy() : override.strategy(),
                override.theme().equals("default") ? base.theme() : override.theme(), layers,
                override.template(), override.parent(), variables);
    }

    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        for (String id : definitions.keySet()) {
            try { resolve(id, new HashSet<>()); }
            catch (IllegalArgumentException exception) { errors.add(exception.getMessage()); }
        }
        return List.copyOf(errors);
    }
}
