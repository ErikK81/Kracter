package me.erikk.kracter.api;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.erikk.kracter.persistence.CharacterRecord;

/** Immutable public representation of a confirmed Kracter character. */
public record CharacterData(
        UUID playerId,
        boolean confirmed,
        String race,
        double height,
        String name,
        Map<String, Integer> attributes,
        List<String> initialEquipment,
        List<String> individualities,
        Map<String, Integer> mmocoreBefore,
        Map<String, Integer> mmocoreAfter,
        Set<String> luckPermsNodes
) {
    public CharacterData {
        attributes = Map.copyOf(attributes);
        initialEquipment = List.copyOf(initialEquipment);
        individualities = List.copyOf(individualities);
        mmocoreBefore = Map.copyOf(mmocoreBefore);
        mmocoreAfter = Map.copyOf(mmocoreAfter);
        luckPermsNodes = Set.copyOf(luckPermsNodes);
    }

    public static CharacterData from(UUID playerId, CharacterRecord record) {
        return new CharacterData(
                playerId,
                record.confirmed(),
                record.race(),
                record.height(),
                record.name(),
                record.attributes(),
                record.initialEquipment(),
                record.individualities(),
                record.mmocoreBefore(),
                record.mmocoreAfter(),
                record.luckPermsNodes()
        );
    }
}
