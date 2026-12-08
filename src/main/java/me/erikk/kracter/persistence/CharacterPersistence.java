package me.erikk.kracter.persistence;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.individuality.IndividualityEffectService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Atomic-ish persistence for multiple character slots per player UUID. */
public final class CharacterPersistence {

    private final JavaPlugin plugin;
    private final File characterDirectory;
    private final File legacyFile;

    public CharacterPersistence(JavaPlugin plugin) {
        this.plugin = plugin;
        this.characterDirectory = new File(plugin.getDataFolder(), "characters");
        this.legacyFile = new File(plugin.getDataFolder(), "characters.yml");
        characterDirectory.mkdirs();
    }

    public synchronized Optional<CreationProgress> loadDraft(UUID uuid, String defaultRace) {
        return loadDraft(uuid, CharacterSlot.DEFAULT, defaultRace);
    }

    public synchronized Optional<CreationProgress> loadDraft(UUID uuid, String slot, String defaultRace) {
        ConfigurationSection player = findPlayer(uuid, slot);
        if (player == null || player.getBoolean("confirmed", false)) {
            return Optional.empty();
        }
        CreationProgress progress = new CreationProgress(player.getString("race", defaultRace));
        int completedStage = player.getInt("completed-stage", -1);
        int stageVersion = player.getInt("stage-version", 1);
        if (stageVersion < 4 && completedStage >= 0) {
            // Older drafts used a different stage layout. Force the new height
            // stage to be completed again instead of trusting stale progress.
            completedStage = CreationStage.RACE.ordinal();
        } else if (stageVersion == 4 && completedStage >= 2) {
            // Version 4 used an obsolete extra stage. Remove it while
            // preserving later progress.
            completedStage = Math.min(completedStage - 1, CreationStage.IDENTITY.ordinal());
        }
        progress.completedStage(completedStage);
        if (player.contains("height")) {
            progress.height(player.getDouble("height"));
        }
        progress.characterName(player.getString("name"));
        ConfigurationSection attributes = player.getConfigurationSection("attributes");
        if (attributes != null) {
            for (String key : attributes.getKeys(false)) {
                progress.attributes().put(key, attributes.getInt(key));
            }
        }
        progress.initialEquipment().addAll(player.getStringList("initial-equipment"));
        progress.individualities().addAll(player.getStringList("individualities"));
        return Optional.of(progress);
    }

    public synchronized Optional<CharacterRecord> loadConfirmed(UUID uuid) {
        return loadConfirmed(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized Optional<CharacterRecord> loadConfirmed(UUID uuid, String slot) {
        ConfigurationSection player = findPlayer(uuid, slot);
        if (player == null || !player.getBoolean("confirmed", false)) {
            return Optional.empty();
        }
        return Optional.of(readRecord(player));
    }

    /** Returns every slot that has persisted data for the player. */
    public synchronized Set<String> slots(UUID uuid) {
        Set<String> slots = new LinkedHashSet<>();
        File file = playerFile(uuid);
        if (file.isFile()) {
            YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
            if (data.isConfigurationSection("character")) {
                slots.add(CharacterSlot.DEFAULT);
            }
            if (data.isConfigurationSection("finalization")) {
                slots.add(CharacterSlot.DEFAULT);
            }
            ConfigurationSection named = data.getConfigurationSection("characters");
            if (named != null) {
                for (String key : named.getKeys(false)) {
                    try {
                        slots.add(CharacterSlot.normalize(key));
                    } catch (IllegalArgumentException ignored) {
                        plugin.getLogger().warning("Slot de personagem ignorado por ser invalido: " + key);
                    }
                }
            }
        }
        if (slots.isEmpty() && legacyFile.isFile()
                && YamlConfiguration.loadConfiguration(legacyFile)
                .isConfigurationSection("players." + uuid)) {
            slots.add(CharacterSlot.DEFAULT);
        }
        return Set.copyOf(slots);
    }

    public synchronized String activeSlot(UUID uuid) {
        File file = playerFile(uuid);
        if (file.isFile()) {
            String configured = YamlConfiguration.loadConfiguration(file).getString("active-slot");
            if (configured != null) {
                try {
                    String normalized = CharacterSlot.normalize(configured);
                    if (loadConfirmed(uuid, normalized).isPresent()) {
                        return normalized;
                    }
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("active-slot invalido para " + uuid + ".");
                }
            }
        }
        return loadConfirmed(uuid, CharacterSlot.DEFAULT).isPresent()
                ? CharacterSlot.DEFAULT
                : slots(uuid).stream().sorted().findFirst().orElse(CharacterSlot.DEFAULT);
    }

    public synchronized boolean selectSlot(UUID uuid, String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        if (loadConfirmed(uuid, normalizedSlot).isEmpty()) {
            return false;
        }
        YamlConfiguration data = loadPlayerFile(uuid);
        data.set("active-slot", normalizedSlot);
        save(data, playerFile(uuid));
        return true;
    }

    public synchronized void delete(UUID uuid) {
        delete(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized void delete(UUID uuid, String slot) {
        try {
            String normalizedSlot = CharacterSlot.normalize(slot);
            if (!CharacterSlot.DEFAULT.equals(normalizedSlot)) {
                File file = playerFile(uuid);
                if (file.isFile()) {
                    YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
                    data.set(characterPath(normalizedSlot), null);
                    save(data, file);
                }
                return;
            }
            File file = playerFile(uuid);
            if (file.isFile()) {
                YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
                ConfigurationSection namedCharacters = data.getConfigurationSection("characters");
                if (namedCharacters != null && !namedCharacters.getKeys(false).isEmpty()) {
                    data.set("character", null);
                    data.set("finalization", null);
                    save(data, file);
                } else {
                    Files.deleteIfExists(file.toPath());
                }
            }
            if (legacyFile.isFile()) {
                YamlConfiguration legacy = YamlConfiguration.loadConfiguration(legacyFile);
                legacy.set("players." + uuid, null);
                save(legacy, legacyFile);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "NÃ£o foi possÃ­vel excluir o personagem " + uuid + ".", exception);
            throw new IllegalStateException("Falha ao excluir o personagem.", exception);
        }
    }

    public synchronized void saveDraft(UUID uuid, CreationProgress progress) {
        saveDraft(uuid, CharacterSlot.DEFAULT, progress);
    }

    public synchronized void saveDraft(UUID uuid, String slot, CreationProgress progress) {
        YamlConfiguration data = loadPlayerFile(uuid);
        String path = characterPath(slot);
        data.set(path + ".confirmed", false);
        writeProgress(data, path, progress);
        save(data, playerFile(uuid));
    }

    public synchronized void saveConfirmed(
            UUID uuid,
            CreationProgress progress,
            CharacterRecord effects,
            boolean equipmentDelivered
    ) {
        saveConfirmed(uuid, CharacterSlot.DEFAULT, progress, effects, equipmentDelivered);
    }

    public synchronized void saveConfirmed(
            UUID uuid,
            String slot,
            CreationProgress progress,
            CharacterRecord effects,
            boolean equipmentDelivered
    ) {
        YamlConfiguration data = loadPlayerFile(uuid);
        String path = characterPath(slot);
        data.set(path + ".confirmed", true);
        writeProgress(data, path, progress);
        data.set(path + ".initial-equipment", new ArrayList<>(effects.initialEquipment()));
        data.set(path + ".mmocore-before", effects.mmocoreBefore());
        data.set(path + ".mmocore-after", effects.mmocoreAfter());
        data.set(path + ".luckperms-nodes", new ArrayList<>(effects.luckPermsNodes()));
        data.set(path + ".equipment-delivered", equipmentDelivered);
        data.set(finalizationPath(slot), null);
        save(data, playerFile(uuid));
    }

    public synchronized boolean needsEquipmentDelivery(UUID uuid) {
        return needsEquipmentDelivery(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized boolean needsEquipmentDelivery(UUID uuid, String slot) {
        ConfigurationSection player = findPlayer(uuid, slot);
        return player != null
                && player.getBoolean("confirmed", false)
                && !player.getBoolean("equipment-delivered", true);
    }

    public synchronized void markEquipmentDelivered(UUID uuid) {
        markEquipmentDelivered(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized void markEquipmentDelivered(UUID uuid, String slot) {
        File file = playerFile(uuid);
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        data.set(characterPath(slot) + ".equipment-delivered", true);
        save(data, file);
    }

    public synchronized void saveFinalizationPending(
            UUID uuid,
            CreationProgress progress,
            IndividualityEffectService.EffectPlan plan
    ) {
        saveFinalizationPending(uuid, CharacterSlot.DEFAULT, progress, plan);
    }

    public synchronized void saveFinalizationPending(
            UUID uuid,
            String slot,
            CreationProgress progress,
            IndividualityEffectService.EffectPlan plan
    ) {
        YamlConfiguration data = loadPlayerFile(uuid);
        String path = finalizationPath(slot);
        writeProgress(data, path, progress);
        data.set(path + ".active", true);
        data.set(path + ".mmocore-before", plan.mmocoreBefore());
        data.set(path + ".mmocore-after", plan.mmocoreAfter());
        data.set(path + ".permissions", new ArrayList<>(plan.permissions()));
        data.set(path + ".groups", new ArrayList<>(plan.groups()));
        data.set(path + ".created-at", System.currentTimeMillis());
        save(data, playerFile(uuid));
    }

    public synchronized Optional<PendingFinalization> loadPendingFinalization(UUID uuid) {
        return loadPendingFinalization(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized Optional<PendingFinalization> loadPendingFinalization(UUID uuid, String slot) {
        File file = playerFile(uuid);
        if (!file.isFile()) {
            return Optional.empty();
        }
        ConfigurationSection pending = YamlConfiguration.loadConfiguration(file)
                .getConfigurationSection(finalizationPath(slot));
        if (pending == null || !pending.getBoolean("active", false)
                || "EDIT".equalsIgnoreCase(pending.getString("mode", "CREATE"))) {
            return Optional.empty();
        }
        CreationProgress progress = new CreationProgress(pending.getString("race", ""));
        progress.completedStage(pending.getInt("completed-stage", -1));
        if (pending.contains("height")) {
            progress.height(pending.getDouble("height"));
        }
        progress.characterName(pending.getString("name"));
        ConfigurationSection attributes = pending.getConfigurationSection("attributes");
        if (attributes != null) {
            for (String key : attributes.getKeys(false)) {
                progress.attributes().put(key, attributes.getInt(key));
            }
        }
        progress.initialEquipment().addAll(pending.getStringList("initial-equipment"));
        progress.individualities().addAll(pending.getStringList("individualities"));
        return Optional.of(new PendingFinalization(progress, new IndividualityEffectService.EffectPlan(
                integerMap(pending.getConfigurationSection("mmocore-before")),
                integerMap(pending.getConfigurationSection("mmocore-after")),
                new LinkedHashSet<>(pending.getStringList("permissions")),
                new LinkedHashSet<>(pending.getStringList("groups"))
        )));
    }

    public synchronized void saveEditRecovery(UUID uuid, CharacterRecord previous) {
        saveEditRecovery(uuid, CharacterSlot.DEFAULT, previous);
    }

    public synchronized void saveEditRecovery(UUID uuid, String slot, CharacterRecord previous) {
        YamlConfiguration data = loadPlayerFile(uuid);
        String path = finalizationPath(slot);
        data.set(path + ".active", true);
        data.set(path + ".mode", "EDIT");
        data.set(path + ".mmocore-before", previous.mmocoreBefore());
        data.set(path + ".mmocore-after", previous.mmocoreAfter());
        data.set(path + ".luckperms-nodes", new ArrayList<>(previous.luckPermsNodes()));
        data.set(path + ".created-at", System.currentTimeMillis());
        save(data, playerFile(uuid));
    }

    public synchronized Optional<IndividualityEffectService.EffectPlan> loadEditRecovery(UUID uuid) {
        return loadEditRecovery(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized Optional<IndividualityEffectService.EffectPlan> loadEditRecovery(UUID uuid, String slot) {
        File file = playerFile(uuid);
        if (!file.isFile()) {
            return Optional.empty();
        }
        ConfigurationSection pending = YamlConfiguration.loadConfiguration(file)
                .getConfigurationSection(finalizationPath(slot));
        if (pending == null || !pending.getBoolean("active", false)
                || !"EDIT".equalsIgnoreCase(pending.getString("mode", ""))) {
            return Optional.empty();
        }
        Set<String> permissions = new LinkedHashSet<>();
        Set<String> groups = new LinkedHashSet<>();
        for (String node : pending.getStringList("luckperms-nodes")) {
            if (node.startsWith("group:")) {
                groups.add(node.substring("group:".length()));
            } else if (!node.isBlank()) {
                permissions.add(node);
            }
        }
        return Optional.of(new IndividualityEffectService.EffectPlan(
                integerMap(pending.getConfigurationSection("mmocore-before")),
                integerMap(pending.getConfigurationSection("mmocore-after")),
                permissions,
                groups
        ));
    }

    public synchronized void clearFinalization(UUID uuid) {
        clearFinalization(uuid, CharacterSlot.DEFAULT);
    }

    public synchronized void clearFinalization(UUID uuid, String slot) {
        File file = playerFile(uuid);
        if (!file.isFile()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        data.set(finalizationPath(slot), null);
        save(data, file);
    }

    private void writeProgress(YamlConfiguration data, String path, CreationProgress progress) {
        data.set(path + ".race", progress.raceId());
        data.set(path + ".height", progress.hasHeight() ? progress.height() : null);
        data.set(path + ".origin", null);
        data.set(path + ".stage-version", 5);
        data.set(path + ".completed-stage", progress.completedStage());
        data.set(path + ".name", progress.characterName());
        data.set(path + ".attributes", progress.attributes());
        data.set(path + ".initial-equipment", new ArrayList<>(progress.initialEquipment()));
        data.set(path + ".individualities", new ArrayList<>(progress.individualities()));
    }

    private CharacterRecord readRecord(ConfigurationSection player) {
        Map<String, Integer> attributes = new LinkedHashMap<>();
        ConfigurationSection attributeSection = player.getConfigurationSection("attributes");
        if (attributeSection != null) {
            for (String key : attributeSection.getKeys(false)) {
                attributes.put(key, attributeSection.getInt(key));
            }
        }
        return new CharacterRecord(
                true,
                player.getString("race", ""),
                player.getDouble("height", 1.8),
                player.getString("name", ""),
                attributes,
                player.getStringList("initial-equipment"),
                player.getStringList("individualities"),
                integerMap(player.getConfigurationSection("mmocore-before")),
                integerMap(player.getConfigurationSection("mmocore-after")),
                new LinkedHashSet<>(player.getStringList("luckperms-nodes"))
        );
    }

    private ConfigurationSection findPlayer(UUID uuid) {
        return findPlayer(uuid, CharacterSlot.DEFAULT);
    }

    private ConfigurationSection findPlayer(UUID uuid, String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        File file = playerFile(uuid);
        if (file.isFile()) {
            ConfigurationSection player = YamlConfiguration.loadConfiguration(file)
                    .getConfigurationSection(characterPath(normalizedSlot));
            if (player != null) {
                return player;
            }
        }
        // The legacy file only represents the old default character.
        if (!CharacterSlot.DEFAULT.equals(normalizedSlot)) {
            return null;
        }
        if (!legacyFile.isFile()) {
            return null;
        }
        return YamlConfiguration.loadConfiguration(legacyFile)
                .getConfigurationSection("players." + uuid);
    }

    private String characterPath(String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        return CharacterSlot.DEFAULT.equals(normalizedSlot)
                ? "character"
                : "characters." + normalizedSlot;
    }

    private String finalizationPath(String slot) {
        return CharacterSlot.DEFAULT.equals(CharacterSlot.normalize(slot))
                ? "finalization"
                : characterPath(slot) + ".finalization";
    }

    private YamlConfiguration loadPlayerFile(UUID uuid) {
        File file = playerFile(uuid);
        return file.isFile() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    private File playerFile(UUID uuid) {
        return new File(characterDirectory, uuid + ".yml");
    }

    private Map<String, Integer> integerMap(ConfigurationSection section) {
        Map<String, Integer> result = new LinkedHashMap<>();
        if (section != null) {
            for (String key : section.getKeys(false)) {
                result.put(key, section.getInt(key));
            }
        }
        return result;
    }

    public record PendingFinalization(
            CreationProgress progress,
            IndividualityEffectService.EffectPlan plan
    ) {
    }

    private void save(YamlConfiguration data, File file) {
        File temporary = new File(file.getParentFile(), file.getName() + ".tmp");
        try {
            data.save(temporary);
            try {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Não foi possível salvar " + file.getName() + ".", exception);
            throw new IllegalStateException("Falha ao persistir o personagem.", exception);
        }
    }
}
