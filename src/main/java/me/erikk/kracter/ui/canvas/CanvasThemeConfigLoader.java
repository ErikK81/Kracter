package me.erikk.kracter.ui.canvas;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public final class CanvasThemeConfigLoader {
    public Map<String, CanvasTheme> load(File file) {
        if (file == null || !file.isFile()) return Map.of();
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("themes");
        if (root == null) return Map.of();
        Map<String, CanvasTheme> result = new LinkedHashMap<>();
        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            result.put(id.toLowerCase(java.util.Locale.ROOT), new CanvasTheme(
                    id, strings(section.getConfigurationSection("colors")),
                    strings(section.getConfigurationSection("textures")),
                    strings(section.getConfigurationSection("icons")),
                    section.getString("font", ""), integers(section.getConfigurationSection("spacing"))));
        }
        return Map.copyOf(result);
    }

    private Map<String, String> strings(ConfigurationSection section) {
        if (section == null) return Map.of();
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) result.put(key, section.getString(key, ""));
        return result;
    }

    private Map<String, Integer> integers(ConfigurationSection section) {
        if (section == null) return Map.of();
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) result.put(key, section.getInt(key));
        return result;
    }
}
