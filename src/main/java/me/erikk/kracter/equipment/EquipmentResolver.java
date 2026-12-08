package me.erikk.kracter.equipment;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.logging.Level;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Resolves serialized, vanilla, ItemsAdder and MMOItems equipment through optional APIs. */
public final class EquipmentResolver {

    private final JavaPlugin plugin;

    public EquipmentResolver(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Optional<ItemStack> resolve(EquipmentDefinition definition, Player player) {
        if (definition.item() != null) {
            return Optional.of(definition.item().clone());
        }
        try {
            return switch (definition.provider()) {
                case "ITEMSADDER" -> resolveItemsAdder(definition.providerId());
                case "MMOITEMS" -> resolveMmoItems(definition.providerType(), definition.providerId());
                default -> resolveMaterial(definition.providerId());
            };
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Nao foi possivel resolver o equipamento '" + definition.id() + "' pelo provedor "
                            + definition.provider() + ".", exception);
            return Optional.empty();
        }
    }

    private Optional<ItemStack> resolveMaterial(String materialName) {
        if (materialName == null) {
            return Optional.empty();
        }
        Material material = Material.matchMaterial(materialName);
        return material == null ? Optional.empty() : Optional.of(new ItemStack(material));
    }

    private Optional<ItemStack> resolveItemsAdder(String id) throws ReflectiveOperationException {
        if (!isPluginEnabled("ItemsAdder")) {
            return Optional.empty();
        }
        Class<?> customStack = Class.forName("dev.lone.itemsadder.api.CustomStack");
        Object stack = customStack.getMethod("getInstance", String.class).invoke(null, id);
        if (stack == null) {
            return Optional.empty();
        }
        return Optional.ofNullable((ItemStack) stack.getClass().getMethod("getItemStack").invoke(stack));
    }

    private Optional<ItemStack> resolveMmoItems(String typeName, String id) throws ReflectiveOperationException {
        if (!isPluginEnabled("MMOItems")) {
            return Optional.empty();
        }
        Class<?> mmoItems = Class.forName("io.lumine.mmoitems.MMOItems");
        Class<?> typeClass = Class.forName("io.lumine.mmoitems.api.Type");
        Object type = typeClass.getMethod("valueOf", String.class).invoke(null, typeName.toUpperCase(java.util.Locale.ROOT));
        Object api = staticField(mmoItems, "plugin");
        Method getItem = api.getClass().getMethod("getItem", typeClass, String.class);
        return Optional.ofNullable((ItemStack) getItem.invoke(api, type, id));
    }

    private Object staticField(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getField(name);
        return field.get(null);
    }

    private boolean isPluginEnabled(String name) {
        return plugin.getServer().getPluginManager().getPlugin(name) != null
                && plugin.getServer().getPluginManager().isPluginEnabled(name);
    }
}
