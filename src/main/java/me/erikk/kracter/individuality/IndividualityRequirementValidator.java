package me.erikk.kracter.individuality;

import java.util.Set;
import me.erikk.kracter.integration.luckperms.LuckPermsIntegration;
import org.bukkit.entity.Player;

public final class IndividualityRequirementValidator {

    private final IndividualityManager manager;
    private final LuckPermsIntegration luckPerms;

    public IndividualityRequirementValidator(IndividualityManager manager, LuckPermsIntegration luckPerms) {
        this.manager = manager;
        this.luckPerms = luckPerms;
    }

    public Validation validate(IndividualityDefinition definition, Player player, String race, Set<String> selected) {
        if (!definition.requiredRaces().isEmpty() && !definition.requiredRaces().contains(race.toLowerCase())) {
            return Validation.invalid("Requer a raça: " + String.join(", ", definition.requiredRaces()));
        }
        for (String permission : definition.requiredPermissions()) {
            if (!player.hasPermission(permission)) {
                return Validation.invalid("Permissão necessária: " + permission);
            }
        }
        for (String group : definition.requiredGroups()) {
            if (!luckPerms.hasGroup(player.getUniqueId(), group)) {
                return Validation.invalid("Grupo LuckPerms necessário: " + group);
            }
        }
        String incompatible = IndividualityRules.incompatibility(
                definition,
                selected,
                manager.all().stream().collect(java.util.stream.Collectors.toMap(
                        IndividualityDefinition::id,
                        value -> value
                ))
        );
        if (incompatible != null) {
            return Validation.invalid("Incompatível com " + incompatible + ".");
        }
        return Validation.ok();
    }

    public Validation validateAll(Player player, String race, Set<String> selected) {
        if (selected.size() < manager.guiSettings().minimum()) {
            return Validation.invalid("Selecione pelo menos " + manager.guiSettings().minimum() + " individualidade(s).");
        }
        if (selected.size() > manager.guiSettings().maximum()) {
            return Validation.invalid("O limite de individualidades foi excedido.");
        }
        for (String id : selected) {
            IndividualityDefinition definition = manager.get(id);
            if (definition == null || !definition.enabled()) {
                return Validation.invalid("Individualidade inválida: " + id);
            }
            Set<String> withoutCurrent = new java.util.HashSet<>(selected);
            withoutCurrent.remove(id);
            Validation validation = validate(definition, player, race, withoutCurrent);
            if (!validation.valid()) {
                return validation;
            }
        }
        return Validation.ok();
    }

    public record Validation(boolean valid, String message) {
        public static Validation ok() {
            return new Validation(true, "");
        }

        public static Validation invalid(String message) {
            return new Validation(false, message);
        }
    }
}
