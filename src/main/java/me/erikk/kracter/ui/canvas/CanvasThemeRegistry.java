package me.erikk.kracter.ui.canvas;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CanvasThemeRegistry {
    private Map<String, CanvasTheme> themes = Map.of();

    public synchronized void replace(Map<String, CanvasTheme> values) {
        Map<String, CanvasTheme> normalized = new LinkedHashMap<>();
        if (values != null) values.forEach((id, theme) -> {
            if (theme != null) normalized.put(id.toLowerCase(java.util.Locale.ROOT), theme);
        });
        themes = Map.copyOf(normalized);
    }

    public synchronized CanvasTheme find(String id) {
        return themes.getOrDefault(id == null ? "default" : id.toLowerCase(java.util.Locale.ROOT),
                themes.getOrDefault("default", new CanvasTheme("default", Map.of(), Map.of(), Map.of(), "", Map.of())));
    }

    public synchronized Map<String, CanvasTheme> all() { return themes; }
}
