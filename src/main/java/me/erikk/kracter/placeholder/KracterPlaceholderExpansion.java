package me.erikk.kracter.placeholder;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.erikk.kracter.Kracter;
import me.erikk.kracter.api.CharacterData;
import me.erikk.kracter.api.KracterAPI;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/** Optional PlaceholderAPI expansion exposed by Kracter itself. */
public final class KracterPlaceholderExpansion extends PlaceholderExpansion {

    private final KracterAPI api;
    private final String version;

    public KracterPlaceholderExpansion(Kracter plugin) {
        this.api = plugin.getAPI();
        this.version = plugin.getDescription().getVersion();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "kracter";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Kracter";
    }

    @Override
    public @NotNull String getVersion() {
        return version;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return null;
        }
        UUID playerId = player.getUniqueId();
        String key = params.toLowerCase(Locale.ROOT);
        Optional<CharacterData> character = api.getCharacter(playerId);

        return switch (key) {
            case "uuid", "player_uuid" -> playerId.toString();
            case "has_character", "confirmed" -> Boolean.toString(character.isPresent());
            case "in_creation", "creating" -> Boolean.toString(api.isInCreation(playerId));
            case "character_name", "name" -> character.map(CharacterData::name).orElse("");
            case "race", "character_race" -> character.map(CharacterData::race).orElse("");
            case "height", "character_height" -> character
                    .map(data -> Double.toString(data.height())).orElse("");
            case "individualities", "character_individualities" -> character
                    .map(data -> String.join(",", data.individualities())).orElse("");
            case "individuality_count" -> Integer.toString(character
                    .map(data -> data.individualities().size()).orElse(0));
            case "equipment", "initial_equipment" -> character
                    .map(data -> String.join(",", data.initialEquipment())).orElse("");
            case "equipment_count", "initial_equipment_count" -> Integer.toString(character
                    .map(data -> data.initialEquipment().size()).orElse(0));
            case "luckperms_nodes", "permissions" -> character
                    .map(data -> String.join(",", data.luckPermsNodes())).orElse("");
            case "luckperms_count", "permission_count" -> Integer.toString(character
                    .map(data -> data.luckPermsNodes().size()).orElse(0));
            default -> resolveDynamic(key, character);
        };
    }

    private String resolveDynamic(String key, Optional<CharacterData> character) {
        if (key.startsWith("attribute_") || key.startsWith("attr_")) {
            String attribute = key.startsWith("attribute_")
                    ? key.substring("attribute_".length())
                    : key.substring("attr_".length());
            return Integer.toString(character.map(data -> data.attributes()
                    .getOrDefault(attribute, 0)).orElse(0));
        }
        if (key.startsWith("has_individuality_")) {
            String id = key.substring("has_individuality_".length());
            return Boolean.toString(character.map(data -> data.individualities().stream()
                    .anyMatch(value -> value.equalsIgnoreCase(id))).orElse(false));
        }
        if (key.startsWith("has_equipment_")) {
            String id = key.substring("has_equipment_".length());
            return Boolean.toString(character.map(data -> data.initialEquipment().stream()
                    .anyMatch(value -> value.equalsIgnoreCase(id))).orElse(false));
        }
        if (key.startsWith("mmocore_before_")) {
            String attribute = key.substring("mmocore_before_".length());
            return Integer.toString(character.map(data -> data.mmocoreBefore()
                    .getOrDefault(attribute, 0)).orElse(0));
        }
        if (key.startsWith("mmocore_after_")) {
            String attribute = key.substring("mmocore_after_".length());
            return Integer.toString(character.map(data -> data.mmocoreAfter()
                    .getOrDefault(attribute, 0)).orElse(0));
        }
        if (key.startsWith("mmocore_")) {
            String attribute = key.substring("mmocore_".length());
            return Integer.toString(character.map(data -> data.mmocoreAfter()
                    .getOrDefault(attribute, 0)).orElse(0));
        }
        if (key.startsWith("has_node_")) {
            String node = key.substring("has_node_".length());
            return Boolean.toString(character.map(data -> data.luckPermsNodes().stream()
                    .anyMatch(value -> value.equalsIgnoreCase(node))).orElse(false));
        }
        return null;
    }
}
