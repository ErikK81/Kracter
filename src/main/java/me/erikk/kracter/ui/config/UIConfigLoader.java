package me.erikk.kracter.ui.config;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.canvas.CanvasConfigLoader;
import me.erikk.kracter.ui.canvas.CanvasDefinition;
import me.erikk.kracter.ui.animation.AnimationType;
import me.erikk.kracter.ui.input.UIInputAction;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.Material;

public final class UIConfigLoader {

    private final Logger logger;

    public UIConfigLoader(Logger logger) {
        this.logger = logger;
    }

    public UIConfig load(File file) {
        return load(file, null);
    }

    public UIConfig load(File file, File canvasFile) {
        FileConfiguration yaml = file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        ConfigurationSection stages = yaml.getConfigurationSection("stages");
        ConfigurationSection globalAttributes = yaml.getConfigurationSection("attribute-ui");
        Map<CreationStage, UIStageConfig> loaded = new EnumMap<>(CreationStage.class);
        for (CreationStage stage : CreationStage.values()) {
            String key = key(stage);
            ConfigurationSection section = stages == null ? null : stages.getConfigurationSection(key + ".interface");
            loaded.put(stage, readStage(stage, key, section, globalAttributes));
        }
        Map<String, CanvasDefinition> canvases = canvasFile == null
                ? new CanvasConfigLoader(logger).load(file)
                : new CanvasConfigLoader(logger).load(canvasFile);
        return new UIConfig(loaded, canvases);
    }

    private UIStageConfig readStage(
            CreationStage stage,
            String key,
            ConfigurationSection section,
            ConfigurationSection globalAttributes
    ) {
        UIStageConfig fallback = fallback(stage);
        if (section == null) {
            return fallback;
        }
        UIInterfaceType type = UIConfigValidator.interfaceType(
                logger, key, section.getString("type", fallback.type().name()), fallback.type());
        if (type == UIInterfaceType.ANVIL && stage != CreationStage.IDENTITY) {
            logger.warning("interfaces.yml: stages." + key + ".interface.type ANVIL so e suportado na etapa identity; usando "
                    + fallback.type() + ".");
            type = fallback.type();
        }
        if (type == UIInterfaceType.CANVAS && stage == CreationStage.IDENTITY) {
            logger.warning("interfaces.yml: CANVAS ainda não substitui a bigorna na etapa identity; usando "
                    + fallback.type() + ".");
            type = fallback.type();
        }
        if (type == UIInterfaceType.HOLOGRAM
                && (stage == CreationStage.ATTRIBUTES || stage == CreationStage.IDENTITY)) {
            logger.warning("interfaces.yml: HOLOGRAM ainda nao substitui a GUI de " + key
                    + "; usando " + fallback.type() + ".");
            type = fallback.type();
        }
        UILayoutType layout = UIConfigValidator.layout(
                logger, key, section.getString("layout", fallback.layout().name()), fallback.layout());
        AnimationType animation = animation(key, section.getString("animation", fallback.animation().name()), fallback.animation());
        UIStageConfig.Controls controls = controls(section.getConfigurationSection("controls"), fallback.controls());
        UIStageConfig.HologramSettings hologram = hologram(section.getConfigurationSection("hologram"), fallback.hologram());
        UIStageConfig.DialogSettings dialog = dialog(section.getConfigurationSection("dialog"), fallback.dialog(), key);
        UIStageConfig.CanvasSettings canvas = canvas(section.getConfigurationSection("canvas"), fallback.canvas(), key);
        ConfigurationSection attributeSection = section.getConfigurationSection("attribute-ui");
        if (attributeSection == null) {
            attributeSection = globalAttributes;
        }
        UIStageConfig.AttributeSettings attributes = attributes(attributeSection, fallback.attributes());
        Map<String, UIStageConfig.ComponentDefinition> components = components(
                section.getConfigurationSection("components"));
        return new UIStageConfig(
                type,
                layout,
                animation,
                section.getBoolean("show-preview", fallback.showPreview()),
                section.getBoolean("presets", fallback.presets()),
                section.getBoolean("pagination", fallback.pagination()),
                controls,
                hologram,
                dialog,
                canvas,
                attributes,
                components
        );
    }

    private UIStageConfig fallback(CreationStage stage) {
        UIInterfaceType type = stage == CreationStage.IDENTITY
                ? UIInterfaceType.ANVIL : UIInterfaceType.INVENTORY;
        UILayoutType layout = stage == CreationStage.ATTRIBUTES
                ? UILayoutType.GRID : UILayoutType.GRID;
        return new UIStageConfig(
                type,
                layout,
                AnimationType.NONE,
                false,
                false,
                true,
                defaultControls(),
                new UIStageConfig.HologramSettings(
                        "CAMERA", 0.0, 0.4, 2.5, 3, 0.8, 1.2, 0.75,
                        "#55FFFF", "#AAAAAA", 8),
                new UIStageConfig.DialogSettings(420, 2, 150, "DEFAULT", "MULTI_ACTION"),
                new UIStageConfig.CanvasSettings(key(stage) + "-selection", 320, 180, "DYNAMIC", "DIALOG"),
                new UIStageConfig.AttributeSettings(
                        6, true, true, true, "|", 10, 5, List.of(), false, List.of()),
                Map.of()
        );
    }

    private UIStageConfig.CanvasSettings canvas(
            ConfigurationSection section,
            UIStageConfig.CanvasSettings fallback,
            String key
    ) {
        if (section == null) return fallback;
        return new UIStageConfig.CanvasSettings(
                section.getString("id", key + "-selection"),
                UIConfigValidator.bounded(logger, "stages." + key + ".interface.canvas.width",
                        section.getInt("width", fallback.width()), 1, 2048, fallback.width()),
                UIConfigValidator.bounded(logger, "stages." + key + ".interface.canvas.height",
                        section.getInt("height", fallback.height()), 1, 2048, fallback.height()),
                section.getString("strategy", fallback.strategy()),
                section.getString("fallback-renderer", fallback.fallbackRenderer())
        );
    }

    private UIStageConfig.DialogSettings dialog(
            ConfigurationSection section,
            UIStageConfig.DialogSettings fallback,
            String key
    ) {
        if (section == null) {
            return fallback;
        }
        String canvas = section.getString("canvas", fallback.canvas());
        if (canvas == null || canvas.isBlank()) {
            canvas = fallback.canvas();
        }
        return new UIStageConfig.DialogSettings(
                UIConfigValidator.bounded(logger, "stages." + key + ".interface.dialog.width",
                        section.getInt("width", fallback.width()), 200, 1024, fallback.width()),
                UIConfigValidator.bounded(logger, "stages." + key + ".interface.dialog.columns",
                        section.getInt("columns", fallback.columns()), 1, 4, fallback.columns()),
                UIConfigValidator.bounded(logger, "stages." + key + ".interface.dialog.button-width",
                        section.getInt("button-width", fallback.buttonWidth()), 1, 1024, fallback.buttonWidth()),
                canvas,
                section.getString("mode", fallback.mode())
        );
    }

    private Map<String, UIStageConfig.ComponentDefinition> components(ConfigurationSection section) {
        if (section == null) {
            return Map.of();
        }
        Map<String, UIStageConfig.ComponentDefinition> result = new HashMap<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection component = section.getConfigurationSection(id);
            if (component == null) {
                logger.warning("interfaces.yml: componente " + id + " nao e um objeto; ignorado.");
                continue;
            }
            String type = component.getString("type", "TEXT").toUpperCase(Locale.ROOT);
            if (!List.of("BUTTON", "TEXT", "ITEM", "PROGRESS_BAR", "SELECTOR", "ATTRIBUTE").contains(type)) {
                logger.warning("interfaces.yml: componente " + id + " usa type invalido; usando TEXT.");
                type = "TEXT";
            }
            String material = component.getString("material", Material.PAPER.name()).toUpperCase(Locale.ROOT);
            if (Material.matchMaterial(material) == null) {
                logger.warning("interfaces.yml: componente " + id + " usa material invalido " + material + "; usando PAPER.");
                material = Material.PAPER.name();
            }
            UIInputAction action = null;
            String actionValue = component.getString("action");
            if (actionValue != null) {
                try {
                    action = UIInputAction.valueOf(actionValue.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    logger.warning("interfaces.yml: componente " + id + " usa action invalida; ignorando action.");
                }
            }
            if ("BUTTON".equals(type) && action == null) {
                action = UIInputAction.CONFIRM;
            }
            result.put(id, new UIStageConfig.ComponentDefinition(
                    id,
                    type,
                    component.getInt("slot", -1),
                    component.getString("text", id),
                    material,
                    action,
                    component.getString("source", ""),
                    component.getString("max-source", ""),
                    Math.max(1, component.getInt("max", 10))
            ));
        }
        return result;
    }

    private UIStageConfig.Controls controls(ConfigurationSection section, UIStageConfig.Controls fallback) {
        Map<UIInputAction, String> result = new EnumMap<>(UIInputAction.class);
        result.putAll(fallback.keys());
        if (section != null) {
            for (UIInputAction action : UIInputAction.values()) {
                String value = section.getString(action.configKey());
                if (value != null && !value.isBlank()) {
                    result.put(action, value.toUpperCase(Locale.ROOT));
                }
            }
        }
        return new UIStageConfig.Controls(result);
    }

    private UIStageConfig.Controls defaultControls() {
        Map<UIInputAction, String> values = new EnumMap<>(UIInputAction.class);
        values.put(UIInputAction.PREVIOUS, "W");
        values.put(UIInputAction.NEXT, "S");
        values.put(UIInputAction.LEFT, "A");
        values.put(UIInputAction.RIGHT, "D");
        values.put(UIInputAction.CONFIRM, "SPACE");
        values.put(UIInputAction.BACK, "SHIFT");
        return new UIStageConfig.Controls(values);
    }

    private UIStageConfig.HologramSettings hologram(
            ConfigurationSection section,
            UIStageConfig.HologramSettings fallback
    ) {
        if (section == null) {
            return fallback;
        }
        ConfigurationSection position = section.getConfigurationSection("position");
        ConfigurationSection carousel = section.getConfigurationSection("carousel");
        ConfigurationSection selected = section.getConfigurationSection("selected");
        ConfigurationSection unselected = section.getConfigurationSection("unselected");
        return new UIStageConfig.HologramSettings(
                position == null ? fallback.anchor() : position.getString("anchor", fallback.anchor()),
                position == null ? fallback.offsetX() : position.getDouble("offset-x", fallback.offsetX()),
                position == null ? fallback.offsetY() : position.getDouble("offset-y", fallback.offsetY()),
                position == null ? fallback.offsetZ() : position.getDouble("offset-z", fallback.offsetZ()),
                carousel == null ? fallback.visibleItems()
                        : Math.max(1, carousel.getInt("visible-items", fallback.visibleItems())),
                carousel == null ? fallback.spacing() : carousel.getDouble("spacing", fallback.spacing()),
                carousel == null ? fallback.selectedScale() : carousel.getDouble("selected-scale", fallback.selectedScale()),
                carousel == null ? fallback.unselectedScale() : carousel.getDouble("unselected-scale", fallback.unselectedScale()),
                selected == null ? fallback.selectedColor() : selected.getString("color", fallback.selectedColor()),
                unselected == null ? fallback.unselectedColor() : unselected.getString("color", fallback.unselectedColor()),
                Math.max(0, section.getInt("animation.duration-ticks", fallback.durationTicks()))
        );
    }

    private UIStageConfig.AttributeSettings attributes(
            ConfigurationSection section,
            UIStageConfig.AttributeSettings fallback
    ) {
        if (section == null) {
            return fallback;
        }
        ConfigurationSection progress = section.getConfigurationSection("progress");
        ConfigurationSection controls = section.getConfigurationSection("controls");
        ConfigurationSection presetsSection = section.getConfigurationSection("presets");
        ConfigurationSection costsSection = section.getConfigurationSection("progressive-costs");
        List<UIStageConfig.Preset> presets = new ArrayList<>();
        if (presetsSection != null) {
            ConfigurationSection options = presetsSection.getConfigurationSection("options");
            if (options != null) {
                for (String id : options.getKeys(false)) {
                    ConfigurationSection option = options.getConfigurationSection(id);
                    if (option == null) continue;
                    Map<String, Integer> values = new HashMap<>();
                    ConfigurationSection valuesSection = option.getConfigurationSection("attributes");
                    if (valuesSection != null) {
                        for (String attribute : valuesSection.getKeys(false)) {
                            values.put(attribute.toLowerCase(Locale.ROOT), Math.max(0, valuesSection.getInt(attribute)));
                        }
                    }
                    presets.add(new UIStageConfig.Preset(id, option.getString("name", id), values));
                }
            }
        }
        List<UIStageConfig.CostRange> costs = new ArrayList<>();
        if (costsSection != null) {
            for (Map<?, ?> raw : costsSection.getMapList("ranges")) {
                int min = number(raw.get("min"), 0);
                int max = number(raw.get("max"), min);
                int cost = Math.max(1, number(raw.get("cost"), 1));
                costs.add(new UIStageConfig.CostRange(min, max, cost));
            }
        }
        return new UIStageConfig.AttributeSettings(
                UIConfigValidator.bounded(logger, "attribute-ui.rows", section.getInt("rows", fallback.rows()), 1, 6, fallback.rows()),
                section.getBoolean("show-remaining-points", fallback.showRemainingPoints()),
                section.getBoolean("show-preview", fallback.showPreview()),
                section.getBoolean("show-progress-bars", fallback.showProgressBars()),
                progress == null ? fallback.progressCharacter() : progress.getString("character", fallback.progressCharacter()),
                progress == null ? fallback.progressLength() : Math.max(1, progress.getInt("length", fallback.progressLength())),
                controls == null ? fallback.shiftMultiplier() : Math.max(1, controls.getInt("shift-multiplier", fallback.shiftMultiplier())),
                presets.isEmpty() ? fallback.presets() : presets,
                costsSection != null && costsSection.getBoolean("enabled", fallback.progressiveCosts()),
                costs.isEmpty() ? fallback.costRanges() : costs
        );
    }

    private int number(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private AnimationType animation(String stage, String value, AnimationType fallback) {
        try {
            return AnimationType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            logger.warning("interfaces.yml: stages." + stage + ".interface.animation invalida; usando " + fallback + ".");
            return fallback;
        }
    }

    private String key(CreationStage stage) {
        return switch (stage) {
            case RACE -> "race";
            case HEIGHT -> "height";
            case ATTRIBUTES -> "attributes";
            case EQUIPMENT -> "equipment";
            case INDIVIDUALITIES -> "individualities";
            case IDENTITY -> "identity";
        };
    }
}
