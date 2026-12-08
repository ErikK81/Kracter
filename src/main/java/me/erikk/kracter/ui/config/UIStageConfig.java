package me.erikk.kracter.ui.config;

import java.util.List;
import java.util.Map;
import me.erikk.kracter.ui.animation.AnimationType;
import me.erikk.kracter.ui.input.UIInputAction;

public record UIStageConfig(
        UIInterfaceType type,
        UILayoutType layout,
        AnimationType animation,
        boolean showPreview,
        boolean presets,
        boolean pagination,
        Controls controls,
        HologramSettings hologram,
        DialogSettings dialog,
        CanvasSettings canvas,
        AttributeSettings attributes,
        Map<String, ComponentDefinition> components
) {
    public UIStageConfig {
        components = Map.copyOf(components);
    }

    public record Controls(Map<UIInputAction, String> keys) {
        public Controls {
            keys = Map.copyOf(keys);
        }

        public String key(UIInputAction action, String fallback) {
            return keys.getOrDefault(action, fallback);
        }
    }

    public record HologramSettings(
            String anchor,
            double offsetX,
            double offsetY,
            double offsetZ,
            int visibleItems,
            double spacing,
            double selectedScale,
            double unselectedScale,
            String selectedColor,
            String unselectedColor,
            int durationTicks
    ) {
    }

    public record DialogSettings(
            int width,
            int columns,
            int buttonWidth,
            String canvas,
            String mode
    ) {
        public DialogSettings {
            canvas = canvas == null || canvas.isBlank()
                    ? "DEFAULT" : canvas.trim().toUpperCase(java.util.Locale.ROOT);
            mode = mode == null || mode.isBlank()
                    ? "MULTI_ACTION" : mode.trim().toUpperCase(java.util.Locale.ROOT);
        }
    }

    public record CanvasSettings(
            String id,
            int width,
            int height,
            String strategy,
            String fallbackRenderer
    ) {
        public CanvasSettings {
            id = id == null || id.isBlank() ? "default" : id.trim().toLowerCase(java.util.Locale.ROOT);
            width = Math.max(1, width);
            height = Math.max(1, height);
            strategy = strategy == null || strategy.isBlank()
                    ? "DYNAMIC" : strategy.trim().toUpperCase(java.util.Locale.ROOT);
            fallbackRenderer = fallbackRenderer == null || fallbackRenderer.isBlank()
                    ? "DIALOG" : fallbackRenderer.trim().toUpperCase(java.util.Locale.ROOT);
        }
    }

    public record AttributeSettings(
            int rows,
            boolean showRemainingPoints,
            boolean showPreview,
            boolean showProgressBars,
            String progressCharacter,
            int progressLength,
            int shiftMultiplier,
            List<Preset> presets,
            boolean progressiveCosts,
            List<CostRange> costRanges
    ) {
        public AttributeSettings {
            presets = List.copyOf(presets);
            costRanges = List.copyOf(costRanges);
        }
    }

    public record Preset(String id, String name, Map<String, Integer> attributes) {
        public Preset {
            attributes = Map.copyOf(attributes);
        }
    }

    public record CostRange(int min, int max, int cost) {
    }

    public record ComponentDefinition(
            String id,
            String type,
            int slot,
            String text,
            String material,
            UIInputAction action,
            String source,
            String maxSource,
            int max
    ) {
    }
}
