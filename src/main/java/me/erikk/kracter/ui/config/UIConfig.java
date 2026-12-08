package me.erikk.kracter.ui.config;

import java.util.EnumMap;
import java.util.Map;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.canvas.CanvasDefinition;

public final class UIConfig {

    private final Map<CreationStage, UIStageConfig> stages;
    private final Map<String, CanvasDefinition> canvases;

    public UIConfig(Map<CreationStage, UIStageConfig> stages) {
        this(stages, Map.of());
    }

    public UIConfig(Map<CreationStage, UIStageConfig> stages, Map<String, CanvasDefinition> canvases) {
        this.stages = Map.copyOf(new EnumMap<>(stages));
        this.canvases = Map.copyOf(canvases == null ? Map.of() : canvases);
    }

    public UIStageConfig stage(CreationStage stage) {
        return stages.get(stage);
    }

    public Map<CreationStage, UIStageConfig> stages() {
        return stages;
    }

    public CanvasDefinition canvas(String id) {
        return id == null ? null : canvases.get(id.toLowerCase(java.util.Locale.ROOT));
    }

    public Map<String, CanvasDefinition> canvases() {
        return canvases;
    }
}
