package me.erikk.kracter.equipment;

import org.bukkit.inventory.ItemStack;

/** One selectable starter item and its optional external provider reference. */
public record EquipmentDefinition(
        String id,
        ItemStack item,
        String provider,
        String providerType,
        String providerId
) {

    public EquipmentDefinition {
        item = item == null ? null : item.clone();
        provider = provider == null ? "VANILLA" : provider.toUpperCase(java.util.Locale.ROOT);
    }
}
