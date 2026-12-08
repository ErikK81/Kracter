package me.erikk.kracter.ui.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.component.AttributeComponent;
import me.erikk.kracter.ui.component.ButtonComponent;
import me.erikk.kracter.ui.component.ItemComponent;
import me.erikk.kracter.ui.component.ProgressBarComponent;
import me.erikk.kracter.ui.component.SelectorComponent;
import me.erikk.kracter.ui.component.TextComponent;
import me.erikk.kracter.ui.component.UIOption;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.input.UIInputAction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Data and controlled variables exposed to a UI without evaluating arbitrary YAML code. */
public final class UIContext {

    private final Player player;
    private final CreationStage stage;
    private final CreationProgress progress;
    private final UIStageConfig configuration;
    private final Location anchor;
    private final List<UIOption> options = new ArrayList<>();
    private final List<UIComponent> components = new ArrayList<>();
    private final Map<String, Object> values = new HashMap<>();
    private Consumer<UIInputAction> actionHandler = action -> { };
    private Runnable closeHandler = () -> { };
    private int inventorySize = 54;

    public UIContext(
            Player player,
            CreationStage stage,
            CreationProgress progress,
            UIStageConfig configuration,
            Location anchor
    ) {
        this.player = player;
        this.stage = stage;
        this.progress = progress;
        this.configuration = configuration;
        this.anchor = anchor.clone();
        loadConfiguredComponents();
    }

    public Player player() { return player; }
    public CreationStage stage() { return stage; }
    public CreationProgress progress() { return progress; }
    public UIStageConfig configuration() { return configuration; }
    public Location anchor() { return anchor.clone(); }
    public List<UIOption> options() { return options; }
    public List<UIComponent> components() { return components; }
    public int inventorySize() { return inventorySize; }
    public void inventorySize(int inventorySize) { this.inventorySize = Math.max(9, Math.min(54, inventorySize)); }
    public void actionHandler(Consumer<UIInputAction> actionHandler) { this.actionHandler = actionHandler == null ? action -> { } : actionHandler; }
    public void closeHandler(Runnable closeHandler) { this.closeHandler = closeHandler == null ? () -> { } : closeHandler; }
    public void action(UIInputAction action) { actionHandler.accept(action); }
    public void closeRequested() { closeHandler.run(); }
    public void value(String key, Object value) { values.put(key, value); }
    public Object value(String key) { return values.get(key); }

    private void loadConfiguredComponents() {
        for (UIStageConfig.ComponentDefinition definition : configuration.components().values()) {
            Material material = Material.matchMaterial(definition.material());
            if (material == null) material = Material.PAPER;
            UIComponent component = switch (definition.type().toUpperCase(java.util.Locale.ROOT)) {
                case "BUTTON" -> new ButtonComponent(
                        definition.id(), definition.slot(), material, definition.text(), definition.action());
                case "ITEM" -> new ItemComponent(
                        definition.id(), definition.slot(), new ItemStack(material));
                case "PROGRESS_BAR" -> new ProgressBarComponent(
                        definition.id(), definition.slot(), definition.source(),
                        definition.maxSource(), definition.max());
                case "ATTRIBUTE" -> new AttributeComponent(
                        definition.id(), definition.slot(), definition.source(), definition.max());
                case "SELECTOR" -> new SelectorComponent(
                        definition.id(), definition.slot(), options, definition.action());
                default -> new TextComponent(definition.id(), definition.slot(), definition.text());
            };
            components.add(component);
        }
    }

    public int number(String key) {
        Object value = value(key);
        if (value instanceof Number number) return number.intValue();
        if (key.startsWith("attribute.")) {
            String id = key.substring("attribute.".length());
            if ("selected".equals(id)) {
                Object selected = value("selected-option");
                if (selected != null) id = String.valueOf(selected).replaceFirst("^[^:]+:", "");
            }
            return progress.attributes().getOrDefault(id, 0);
        }
        if ("remaining_points".equals(key) || "remaining-points".equals(key)) {
            Object remaining = value("remaining-points");
            return remaining instanceof Number number ? number.intValue() : 0;
        }
        return 0;
    }

    public String resolve(String text) {
        if (text == null) return "";
        Map<String, String> variables = Map.of(
                "player", player.getName(),
                "uuid", player.getUniqueId().toString(),
                "stage", stage.name(),
                "race", String.valueOf(progress.raceId()),
                "name", String.valueOf(progress.characterName()),
                "remaining_points", String.valueOf(number("remaining_points")),
                "selected_race", String.valueOf(progress.raceId()),
                "available_points", String.valueOf(number("remaining_points"))
        );
        String result = text;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        result = result.replace("%karacter_character_name%", String.valueOf(progress.characterName()));
        result = result.replace("%karacter_selected_race%", String.valueOf(progress.raceId()));
        result = result.replace("%karacter_available_points%", Integer.toString(number("remaining_points")));
        result = result.replace("%karacter_selected_individualities%",
                Integer.toString(progress.individualities().size()));
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("%karacter_attribute_([a-zA-Z0-9_-]+)%").matcher(result);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String replacement = Integer.toString(number("attribute." + matcher.group(1)));
            matcher.appendReplacement(buffer, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);
        result = buffer.toString();
        return result;
    }
}
