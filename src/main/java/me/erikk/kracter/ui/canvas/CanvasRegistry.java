package me.erikk.kracter.ui.canvas;

import java.util.LinkedHashMap;
import java.util.Map;
import java.nio.file.Path;

/** Reloadable registry shared by Canvas renderers and administrative tooling. */
public final class CanvasRegistry {

    private Map<String, CanvasDefinition> definitions = Map.of();

    public synchronized void replace(Map<String, CanvasDefinition> definitions) {
        Map<String, CanvasDefinition> normalized = new LinkedHashMap<>();
        if (definitions != null) {
            definitions.forEach((id, definition) -> {
                if (definition != null) normalized.put(id.toLowerCase(java.util.Locale.ROOT), definition);
            });
        }
        this.definitions = Map.copyOf(normalized);
    }

    public synchronized CanvasDefinition find(String id) {
        if (id == null) return null;
        return definitions.get(id.toLowerCase(java.util.Locale.ROOT));
    }

    public synchronized Map<String, CanvasDefinition> all() {
        return definitions;
    }

    public synchronized CanvasResourcePackValidator.Validation validateResourcePack(Path packRoot, String namespace) {
        return CanvasResourcePackValidator.validate(packRoot, namespace, definitions.values());
    }
}
