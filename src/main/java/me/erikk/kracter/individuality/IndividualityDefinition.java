package me.erikk.kracter.individuality;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

public record IndividualityDefinition(
        String id,
        String name,
        Material material,
        int slot,
        List<String> description,
        boolean enabled,
        Set<String> requiredRaces,
        Set<String> requiredPermissions,
        Set<String> requiredGroups,
        Set<String> incompatibleWith,
        Map<String, Integer> mmocoreAttributeBonuses,
        Set<String> luckPermsPermissions,
        Set<String> luckPermsGroups
) {
    public IndividualityDefinition {
        description = List.copyOf(description);
        requiredRaces = Set.copyOf(requiredRaces);
        requiredPermissions = Set.copyOf(requiredPermissions);
        requiredGroups = Set.copyOf(requiredGroups);
        incompatibleWith = Set.copyOf(incompatibleWith);
        mmocoreAttributeBonuses = Map.copyOf(mmocoreAttributeBonuses);
        luckPermsPermissions = Set.copyOf(luckPermsPermissions);
        luckPermsGroups = Set.copyOf(luckPermsGroups);
    }
}
