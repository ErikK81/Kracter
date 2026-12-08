package me.erikk.kracter.config;

import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import me.erikk.kracter.equipment.EquipmentConfigLoader;
import me.erikk.kracter.equipment.EquipmentDefinition;
import org.bukkit.inventory.ItemStack;

/** Reads and validates settings used by new sessions. */
public final class ConfigurationManager {

    private final JavaPlugin plugin;
    private final LanguageManager languageManager;
    private CameraSettings cameraSettings;
    private CreationSettings creationSettings;
    private InterfaceSettings interfaceSettings;
    private IdentitySettings identitySettings;
    private FinalizationCommands finalizationCommands;
    private Map<String, EquipmentDefinition> equipmentDefinitions;

    public ConfigurationManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.languageManager = new LanguageManager(plugin);
        reload();
    }

    public void reload() {
        languageManager.reload();
        FileConfiguration config = plugin.getConfig();
        FileConfiguration race = loadStageFile("race.yml");
        FileConfiguration height = loadStageFile("height.yml");
        FileConfiguration attributes = loadStageFile("attributes.yml");
        FileConfiguration identity = loadStageFile("identity.yml");
        FileConfiguration commands = loadStageFile("commands.yml");
        equipmentDefinitions = new EquipmentConfigLoader(plugin)
                .load(new File(plugin.getDataFolder(), "equipment.yml"));

        double distance = bounded(config.getDouble("camera.distance", 3.5), 0.5, 20.0, 3.5);
        double initialYaw = config.getDouble("camera.initial-yaw", 22.5);
        double initialPitch = bounded(config.getDouble("camera.initial-pitch", 0.0), -89.0, 89.0, 0.0);
        double smoothing = bounded(config.getDouble("camera.smoothing", 0.15), 0.01, 1.0, 0.15);
        double minHeight = config.getDouble("camera.min-height", -0.8);
        double maxHeight = config.getDouble("camera.max-height", 2.8);
        if (minHeight > maxHeight) {
            double swap = minHeight;
            minHeight = maxHeight;
            maxHeight = swap;
        }
        minHeight = bounded(minHeight, -distance + 0.001, distance - 0.001, -0.8);
        maxHeight = bounded(maxHeight, -distance + 0.001, distance - 0.001, 2.8);
        double focusHeight = bounded(config.getDouble("camera.focus-height", 1.4), 0.0, 10.0, 1.4);

        cameraSettings = new CameraSettings(
                distance, initialYaw, initialPitch, smoothing, minHeight, maxHeight, focusHeight
        );
        creationSettings = new CreationSettings(
                config.getBoolean("creation.freeze-player", true),
                config.getBoolean("creation.hide-other-players", true),
                config.getBoolean("creation.restore-location", true),
                nonEmpty(race.getStringList("races"), config.getStringList("creation.races"), List.of("human")),
                nonEmpty(attributes.getStringList("attributes"), config.getStringList("creation.attributes"),
                        List.of("strength", "agility", "intelligence", "vitality")),
                equipmentDefinitions,
                Math.max(0, attributes.getInt("points", config.getInt("creation.attribute-points", 0))),
                attributes.contains("limits")
                        ? integerMap(attributes.getConfigurationSection("limits"))
                        : integerMap(config.getConfigurationSection("creation.attribute-limits")),
                heightSettings(height)
        );
        interfaceSettings = new InterfaceSettings(
                config.getBoolean("interface.sounds", true),
                navigationType(config.getString("interface.navigation", "hologram")),
                hologramPosition(config.getString(
                        "interface.hologram.position",
                        config.getString("interface.hologram-position", "top")
                )),
                bounded(config.getDouble("interface.hologram.side-distance", 3.0), 1.0, 10.0, 3.0)
        );
        String identityPattern = identity.getString("name.allowed-pattern", "[\\p{L}\\p{N}_ -]+");
        try {
            Pattern.compile(identityPattern);
        } catch (PatternSyntaxException exception) {
            plugin.getLogger().warning("identity.yml: name.allowed-pattern invalido; usando o padrao padrao.");
            identityPattern = "[\\p{L}\\p{N}_ -]+";
        }
        identitySettings = new IdentitySettings(
                Math.max(1, identity.getInt("name.min-length", 3)),
                Math.max(1, identity.getInt("name.max-length", 24)),
                identityPattern
        );
        if (identitySettings.minLength() > identitySettings.maxLength()) {
            identitySettings = new IdentitySettings(
                    identitySettings.maxLength(), identitySettings.minLength(), identitySettings.allowedPattern());
        }
        finalizationCommands = new FinalizationCommands(
                commands.getStringList("create.player"),
                commands.getStringList("create.console"),
                commands.getStringList("edit.player"),
                commands.getStringList("edit.console")
        );
    }

    private FileConfiguration loadStageFile(String fileName) {
        File file = new File(plugin.getDataFolder(), fileName);
        return file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    private double bounded(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    private List<String> nonEmpty(List<String> values, List<String> legacy, List<String> fallback) {
        if (!values.isEmpty()) {
            return List.copyOf(values);
        }
        if (!legacy.isEmpty()) {
            return List.copyOf(legacy);
        }
        return List.copyOf(fallback);
    }

    private List<String> nonEmpty(List<String> values, List<String> legacy, List<String> config,
                                  List<String> fallback) {
        if (!values.isEmpty()) {
            return List.copyOf(values);
        }
        if (!legacy.isEmpty()) {
            return List.copyOf(legacy);
        }
        return nonEmpty(config, fallback);
    }

    private List<String> nonEmpty(List<String> values, List<String> fallback) {
        return values.isEmpty() ? fallback : List.copyOf(values);
    }

    private Map<String, Integer> integerMap(org.bukkit.configuration.ConfigurationSection section) {
        if (section == null) {
            return Map.of();
        }
        Map<String, Integer> values = new java.util.LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            values.put(key.toLowerCase(java.util.Locale.ROOT), Math.max(0, section.getInt(key)));
        }
        return Map.copyOf(values);
    }

    private Map<String, HeightSettings> heightSettings(FileConfiguration configuration) {
        Map<String, HeightSettings> values = new java.util.LinkedHashMap<>();
        org.bukkit.configuration.ConfigurationSection races = configuration.getConfigurationSection("races");
        if (races == null) {
            plugin.getLogger().warning("height.yml: seção 'races' ausente; usando limites padrão.");
            return Map.of();
        }
        for (String race : races.getKeys(false)) {
            String path = race + ".";
            double min = bounded(configuration.getDouble(path + "min", 1.0), 0.01, 10.0, 1.0);
            double max = bounded(configuration.getDouble(path + "max", 2.0), 0.01, 10.0, 2.0);
            if (min > max) {
                double swap = min;
                min = max;
                max = swap;
            }
            double defaultValue = bounded(configuration.getDouble(path + "default", (min + max) / 2.0),
                    min, max, (min + max) / 2.0);
            values.put(race.toLowerCase(java.util.Locale.ROOT),
                    new HeightSettings(min, max, defaultValue));
        }
        return Map.copyOf(values);
    }

    private NavigationType navigationType(String value) {
        if (value == null) {
            return NavigationType.HOLOGRAM;
        }
        try {
            return NavigationType.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("interface.navigation invalido; usando hologram.");
            return NavigationType.HOLOGRAM;
        }
    }

    private HologramPosition hologramPosition(String value) {
        if (value == null) {
            return HologramPosition.TOP;
        }
        try {
            return HologramPosition.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("interface.hologram.position invalido; usando top.");
            return HologramPosition.TOP;
        }
    }

    public CameraSettings camera() {
        return cameraSettings;
    }

    public CreationSettings creation() {
        return creationSettings;
    }

    public InterfaceSettings interfaceSettings() {
        return interfaceSettings;
    }

    public IdentitySettings identity() {
        return identitySettings;
    }

    public LanguageManager language() {
        return languageManager;
    }

    public FinalizationCommands finalizationCommands() {
        return finalizationCommands;
    }

    public Map<String, EquipmentDefinition> equipmentDefinitions() {
        return Map.copyOf(equipmentDefinitions);
    }

    public EquipmentDefinition equipment(String id) {
        EquipmentDefinition exact = equipmentDefinitions.get(id);
        if (exact != null || id == null) {
            return exact;
        }
        return equipmentDefinitions.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(id))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    public synchronized void saveEquipmentFromHand(String id, ItemStack item) {
        new EquipmentConfigLoader(plugin).saveHandItem(
                new File(plugin.getDataFolder(), "equipment.yml"), id, item);
        reload();
    }

    public synchronized boolean removeEquipment(String id) {
        EquipmentDefinition definition = equipment(id);
        if (definition == null) {
            return false;
        }
        new EquipmentConfigLoader(plugin).remove(
                new File(plugin.getDataFolder(), "equipment.yml"), definition.id());
        reload();
        return true;
    }

    public record CameraSettings(
            double distance,
            double initialYaw,
            double initialPitch,
            double smoothing,
            double minHeight,
            double maxHeight,
            double focusHeight
    ) {
    }

    public record CreationSettings(
            boolean freezePlayer,
            boolean hideOtherPlayers,
            boolean restoreLocation,
            List<String> races,
            List<String> attributes,
            Map<String, EquipmentDefinition> equipmentDefinitions,
            int attributePoints,
            Map<String, Integer> attributeLimits,
            Map<String, HeightSettings> heightLimits
    ) {
        public HeightSettings heightForRace(String race) {
            if (race != null) {
                HeightSettings settings = heightLimits.get(race.toLowerCase(java.util.Locale.ROOT));
                if (settings != null) {
                    return settings;
                }
            }
            return new HeightSettings(1.0, 2.0, 1.8);
        }

        public List<String> initialEquipment() {
            return List.copyOf(equipmentDefinitions.keySet());
        }
    }

    public record HeightSettings(double min, double max, double defaultValue) {
    }

    public record InterfaceSettings(
            boolean sounds,
            NavigationType navigation,
            HologramPosition hologramPosition,
            double hologramSideDistance
    ) {
    }

    public record IdentitySettings(
            int minLength,
            int maxLength,
            String allowedPattern
    ) {
    }

    /** Commands executed only after persistence and final effects succeed. */
    public record FinalizationCommands(
            List<String> createAsPlayer,
            List<String> createAsConsole,
            List<String> editAsPlayer,
            List<String> editAsConsole
    ) {
        public FinalizationCommands {
            createAsPlayer = List.copyOf(createAsPlayer);
            createAsConsole = List.copyOf(createAsConsole);
            editAsPlayer = List.copyOf(editAsPlayer);
            editAsConsole = List.copyOf(editAsConsole);
        }
    }

    public enum NavigationType {
        SCOREBOARD,
        HOLOGRAM
    }

    public enum HologramPosition {
        TOP,
        LEFT,
        RIGHT
    }
}
