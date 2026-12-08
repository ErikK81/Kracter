package me.erikk.kracter.equipment;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Loads and writes equipment definitions without requiring external item plugins. */
public final class EquipmentConfigLoader {

    private final JavaPlugin plugin;

    public EquipmentConfigLoader(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Map<String, EquipmentDefinition> load(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        Map<String, EquipmentDefinition> result = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("items");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) {
                    continue;
                }
                ItemStack item = entry.getItemStack("item");
                String material = entry.getString("material");
                if (item == null && material != null) {
                    Material parsed = Material.matchMaterial(material);
                    if (parsed != null) {
                        item = new ItemStack(parsed);
                    }
                }
                result.put(id, new EquipmentDefinition(
                        id,
                        item,
                        entry.getString("provider", "VANILLA"),
                        entry.getString("type"),
                        entry.getString("id")
                ));
            }
            return result;
        }

        // Compatibility with the old format: items: [WOODEN_SWORD, BREAD].
        List<String> legacy = config.getStringList("items");
        for (String material : legacy) {
            Material parsed = Material.matchMaterial(material);
            if (parsed != null) {
                result.put(material.toUpperCase(java.util.Locale.ROOT), new EquipmentDefinition(
                        material.toUpperCase(java.util.Locale.ROOT), new ItemStack(parsed),
                        "VANILLA", null, null));
            }
        }
        return result;
    }

    public void saveHandItem(File file, String id, ItemStack item) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        if (config.isList("items")) {
            List<String> legacy = config.getStringList("items");
            config.set("items", null);
            ConfigurationSection converted = config.createSection("items");
            for (String material : legacy) {
                converted.set(material.toUpperCase(java.util.Locale.ROOT) + ".material", material);
            }
        }
        ConfigurationSection items = config.getConfigurationSection("items");
        if (items == null) {
            items = config.createSection("items");
        }
        ConfigurationSection entry = items.getConfigurationSection(id);
        if (entry == null) {
            entry = items.createSection(id);
        }
        entry.set("provider", "HAND");
        entry.set("item", item.clone());
        save(config, file);
    }

    public void remove(File file, String id) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection items = config.getConfigurationSection("items");
        if (items != null) {
            items.set(id, null);
            save(config, file);
        }
    }

    private void save(YamlConfiguration config, File file) {
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Nao foi possivel salvar equipment.yml.", exception);
            throw new IllegalStateException("Falha ao salvar equipment.yml.", exception);
        }
    }
}
