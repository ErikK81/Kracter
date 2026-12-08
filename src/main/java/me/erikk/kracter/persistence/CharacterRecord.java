package me.erikk.kracter.persistence;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record CharacterRecord(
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
}
