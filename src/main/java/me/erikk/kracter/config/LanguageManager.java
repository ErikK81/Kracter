package me.erikk.kracter.config;

import java.io.File;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Loads all player-facing labels from lang.yml. */
public final class LanguageManager {

    private final JavaPlugin plugin;
    private FileConfiguration language;

    public LanguageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "lang.yml");
        language = file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    public String text(String path, String fallback) {
        return language.getString(path, fallback);
    }

    public String text(String path, String fallback, Map<String, ?> replacements) {
        String value = text(path, fallback);
        for (Map.Entry<String, ?> entry : replacements.entrySet()) {
            value = value.replace("{" + entry.getKey() + "}", String.valueOf(entry.getValue()));
        }
        return value;
    }

    public List<String> list(String path, List<String> fallback) {
        return language.getStringList(path).isEmpty() ? fallback : language.getStringList(path);
    }
}
