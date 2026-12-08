package me.erikk.kracter.creation;

import java.util.Set;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.equipment.EquipmentDefinition;
import me.erikk.kracter.equipment.EquipmentResolver;
import me.erikk.kracter.individuality.IndividualityManager;
import me.erikk.kracter.individuality.IndividualityRequirementValidator;
import org.bukkit.entity.Player;

/**
 * Validates the complete creation draft without mutating it.
 *
 * <p>The session owns orchestration and persistence; this class owns the
 * rules that decide whether a draft is ready for final confirmation. Keeping
 * the rules here makes all renderers share the same validation path.</p>
 */
public final class CreationDraftValidator {

    private final ConfigurationManager configuration;
    private final IndividualityManager individualities;
    private final EquipmentResolver equipmentResolver;

    public CreationDraftValidator(
            ConfigurationManager configuration,
            IndividualityManager individualities,
            EquipmentResolver equipmentResolver
    ) {
        this.configuration = configuration;
        this.individualities = individualities;
        this.equipmentResolver = equipmentResolver;
    }

    public String validate(Player player, CreationProgress progress) {
        if (!progress.isStageCompleted(CreationStage.IDENTITY)) {
            return "Complete todas as etapas na ordem antes de confirmar.";
        }

        String race = progress.raceId();
        if (race == null || !configuration.creation().races().contains(race)) {
            return "Raca invalida: " + race;
        }

        ConfigurationManager.HeightSettings height = configuration.creation().heightForRace(race);
        if (!progress.hasHeight()
                || progress.height() < height.min()
                || progress.height() > height.max()) {
            return "Altura invalida para a raca selecionada: use entre "
                    + height.min() + " e " + height.max() + " blocos.";
        }

        String equipmentError = validateEquipment(player, progress.initialEquipment());
        if (equipmentError != null) {
            return equipmentError;
        }

        String attributesError = validateAttributes(progress);
        if (attributesError != null) {
            return attributesError;
        }

        String nameError = validateName(progress.characterName());
        if (nameError != null) {
            return nameError;
        }

        IndividualityRequirementValidator.Validation selection = individualities.validator()
                .validateAll(player, race, progress.individualities());
        return selection.valid() ? null : selection.message();
    }

    private String validateEquipment(Player player, Set<String> selected) {
        for (String id : selected) {
            EquipmentDefinition definition = configuration.equipment(id);
            if (definition == null) {
                return "Equipamento inicial invalido: " + id;
            }
            if (equipmentResolver.resolve(definition, player).isEmpty()) {
                return "O equipamento inicial nao esta disponivel: " + id;
            }
        }
        return null;
    }

    private String validateAttributes(CreationProgress progress) {
        for (String id : progress.attributes().keySet()) {
            if (!configuration.creation().attributes().contains(id)) {
                return "Atributo desconhecido: " + id;
            }
        }
        if (progress.attributes().values().stream().anyMatch(value -> value == null || value < 0)) {
            return "A distribuicao de atributos contem valores negativos.";
        }
        int points = progress.attributes().values().stream().mapToInt(Integer::intValue).sum();
        if (points != configuration.creation().attributePoints()) {
            return "Distribua exatamente " + configuration.creation().attributePoints()
                    + " pontos de atributo.";
        }
        for (var entry : progress.attributes().entrySet()) {
            Integer limit = configuration.creation().attributeLimits().get(entry.getKey());
            if (limit != null && entry.getValue() > limit) {
                return "O atributo " + entry.getKey() + " excede o limite de " + limit + ".";
            }
        }
        return null;
    }

    private String validateName(String name) {
        ConfigurationManager.IdentitySettings identity = configuration.identity();
        if (name == null
                || name.length() < identity.minLength()
                || name.length() > identity.maxLength()
                || !name.matches(identity.allowedPattern())) {
            return "Nome invalido. Use entre " + identity.minLength() + " e "
                    + identity.maxLength() + " caracteres.";
        }
        return null;
    }
}
