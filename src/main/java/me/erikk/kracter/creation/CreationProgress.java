package me.erikk.kracter.creation;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import me.erikk.kracter.individuality.IndividualitySelection;

/** Mutable draft kept in a session and persisted before final confirmation. */
public final class CreationProgress {

    private String raceId;
    private double height = Double.NaN;
    private final Map<String, Integer> attributes = new LinkedHashMap<>();
    private final Set<String> initialEquipment = new LinkedHashSet<>();
    private final Set<String> individualities = new LinkedHashSet<>();
    private final IndividualitySelection individualitySelection = new IndividualitySelection(individualities);
    private String characterName;
    private int completedStage = -1;

    public CreationProgress(String defaultRace) {
        this.raceId = defaultRace;
    }

    public String raceId() {
        return raceId;
    }

    public void raceId(String raceId) {
        this.raceId = raceId;
    }

    public double height() {
        return height;
    }

    public boolean hasHeight() {
        return Double.isFinite(height);
    }

    public void height(double height) {
        this.height = height;
    }

    public Map<String, Integer> attributes() {
        return attributes;
    }

    public Set<String> individualities() {
        return individualities;
    }

    public Set<String> initialEquipment() {
        return initialEquipment;
    }

    public IndividualitySelection individualitySelection() {
        return individualitySelection;
    }

    public String characterName() {
        return characterName;
    }

    public void characterName(String characterName) {
        this.characterName = characterName;
    }

    public int completedStage() {
        return completedStage;
    }

    public void completedStage(int completedStage) {
        this.completedStage = Math.max(-1, Math.min(CreationStage.values().length - 1, completedStage));
    }

    public boolean isStageCompleted(CreationStage stage) {
        return completedStage >= stage.ordinal();
    }

    public void completeStage(CreationStage stage) {
        completedStage = Math.max(completedStage, stage.ordinal());
    }

    public void invalidateFrom(CreationStage stage) {
        completedStage = Math.min(completedStage, stage.ordinal() - 1);
        if (stage.ordinal() <= CreationStage.HEIGHT.ordinal()) {
            height = Double.NaN;
        }
        if (stage.ordinal() <= CreationStage.ATTRIBUTES.ordinal()) {
            attributes.clear();
        }
        if (stage.ordinal() <= CreationStage.EQUIPMENT.ordinal()) {
            initialEquipment.clear();
        }
        if (stage.ordinal() <= CreationStage.INDIVIDUALITIES.ordinal()) {
            individualities.clear();
        }
        if (stage.ordinal() <= CreationStage.IDENTITY.ordinal()) {
            characterName = null;
        }
    }
}
