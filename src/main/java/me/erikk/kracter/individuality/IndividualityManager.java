package me.erikk.kracter.individuality;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import me.erikk.kracter.integration.luckperms.LuckPermsIntegration;
import org.bukkit.entity.Player;

public final class IndividualityManager {

    private final Map<String, IndividualityDefinition> definitions = new LinkedHashMap<>();
    private IndividualityConfigLoader.GUISettings guiSettings;
    private final IndividualityRequirementValidator validator;

    public IndividualityManager(LuckPermsIntegration luckPerms) {
        this.validator = new IndividualityRequirementValidator(this, luckPerms);
    }

    public void reload(IndividualityConfigLoader.LoadedIndividualities loaded) {
        definitions.clear();
        definitions.putAll(loaded.definitions());
        guiSettings = loaded.gui();
    }

    public IndividualityDefinition get(String id) {
        return definitions.get(id);
    }

    public Collection<IndividualityDefinition> all() {
        return definitions.values();
    }

    public IndividualityConfigLoader.GUISettings guiSettings() {
        return guiSettings;
    }

    public IndividualityRequirementValidator validator() {
        return validator;
    }

    public SelectionResult toggle(
            Player player,
            String race,
            java.util.Set<String> selected,
            String id
    ) {
        IndividualityDefinition definition = get(id);
        if (definition == null || !definition.enabled()) {
            return SelectionResult.invalid("Essa individualidade está desabilitada.");
        }
        if (selected.contains(id)) {
            selected.remove(id);
            return SelectionResult.success(false, "Individualidade removida.");
        }
        if (selected.size() >= guiSettings.maximum()) {
            return SelectionResult.invalid("Você já atingiu o limite de individualidades.");
        }
        IndividualityRequirementValidator.Validation validation = validator.validate(definition, player, race, selected);
        if (!validation.valid()) {
            return SelectionResult.invalid(validation.message());
        }
        selected.add(id);
        return SelectionResult.success(true, "Individualidade selecionada.");
    }

    public record SelectionResult(boolean valid, boolean selected, String message) {
        public static SelectionResult success(boolean selected, String message) {
            return new SelectionResult(true, selected, message);
        }

        public static SelectionResult invalid(String message) {
            return new SelectionResult(false, false, message);
        }
    }
}
