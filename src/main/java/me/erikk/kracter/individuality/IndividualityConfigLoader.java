package me.erikk.kracter.individuality;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Loads and validates individualities.yml without mixing GUI or effect logic. */
public final class IndividualityConfigLoader {

    private final JavaPlugin plugin;

    public IndividualityConfigLoader(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public LoadedIndividualities load(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        String title = TextUtil.color(config.getString("gui.title", "Individualidades"));
        int size = config.getInt("gui.size", 54);
        int min = Math.max(0, config.getInt("selection.min", 0));
        int max = Math.max(min, config.getInt("selection.max", 3));

        if (size < 9 || size > 54 || size % 9 != 0) {
            plugin.getLogger().warning("individualities.yml: gui.size deve ser múltiplo de 9 entre 9 e 54; usando 54.");
            size = 54;
        }

        Map<String, IndividualityDefinition> definitions = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("individualities");
        if (section == null) {
            plugin.getLogger().warning("individualities.yml: seção 'individualities' ausente; nenhuma individualidade carregada.");
            return new LoadedIndividualities(new GUISettings(title, size, min, max), definitions);
        }

        for (String rawId : section.getKeys(false)) {
            String id = normalize(rawId);
            ConfigurationSection item = section.getConfigurationSection(rawId);
            if (item == null || id.isBlank()) {
                plugin.getLogger().warning("individualities.yml: entrada inválida: " + rawId);
                continue;
            }
            if (definitions.containsKey(id)) {
                plugin.getLogger().warning("individualities.yml: ID duplicado após normalização: " + id + "; usando a última entrada.");
            }

            Material material = Material.matchMaterial(item.getString("material", "PAPER"));
            if (material == null) {
                plugin.getLogger().warning("individualities.yml: material inválido em " + id + "; usando PAPER.");
                material = Material.PAPER;
            }

            int slot = item.getInt("slot", -1);
            if (slot >= size - 9 || slot < -1) {
                plugin.getLogger().warning("individualities.yml: slot inválido em " + id + "; a GUI escolherá automaticamente.");
                slot = -1;
            }

            ConfigurationSection requirements = item.getConfigurationSection("requirements");
            ConfigurationSection effects = item.getConfigurationSection("effects");
            String name = item.getString("name", id);
            if (name == null || name.isBlank()) {
                plugin.getLogger().warning("individualities.yml: nome vazio em " + id + "; usando o ID.");
                name = id;
            }
            definitions.put(id, new IndividualityDefinition(
                    id,
                    name,
                    material,
                    slot,
                    item.getStringList("description"),
                    item.getBoolean("enabled", true),
                    strings(requirements, "races"),
                    strings(requirements, "permissions"),
                    strings(requirements, "groups"),
                    strings(item, "incompatible-with"),
                    integers(effects == null ? null : effects.getConfigurationSection("mmocore.attributes")),
                    strings(effects == null ? null : effects.getConfigurationSection("luckperms"), "permissions"),
                    strings(effects == null ? null : effects.getConfigurationSection("luckperms"), "groups")
            ));
        }

        return new LoadedIndividualities(new GUISettings(title, size, min, max), definitions);
    }

    private Set<String> strings(ConfigurationSection section, String path) {
        if (section == null) {
            return Set.of();
        }
        List<String> values = section.getStringList(path);
        Set<String> result = new HashSet<>();
        for (String value : values) {
            String normalized = normalize(value);
            if (!normalized.isBlank()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private Map<String, Integer> integers(ConfigurationSection section) {
        if (section == null) {
            return Map.of();
        }
        Map<String, Integer> result = new HashMap<>();
        for (String key : section.getKeys(false)) {
            int value = section.getInt(key);
            if (value != 0) {
                result.put(normalize(key), value);
            }
        }
        return result;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record GUISettings(String title, int size, int minimum, int maximum) {
    }

    public record LoadedIndividualities(GUISettings gui, Map<String, IndividualityDefinition> definitions) {
    }
}
