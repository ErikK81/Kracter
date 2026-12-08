package me.erikk.kracter.ui.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.individuality.IndividualityManager;
import me.erikk.kracter.ui.component.UIOption;
import me.erikk.kracter.ui.config.UIInterfaceType;
import me.erikk.kracter.ui.config.UILayoutType;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.ui.engine.UIManager;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.input.UIInputAction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Adapts existing creation rules to the generic UI engine without copying validation. */
public final class StageUIAdapter {

    private final UIManager manager;
    private final ConfigurationManager configuration;
    private final IndividualityManager individualities;
    private final Consumer<String> equipmentPreview;

    public StageUIAdapter(UIManager manager, ConfigurationManager configuration, IndividualityManager individualities) {
        this(manager, configuration, individualities, ignored -> { });
    }

    public StageUIAdapter(
            UIManager manager,
            ConfigurationManager configuration,
            IndividualityManager individualities,
            Consumer<String> equipmentPreview
    ) {
        this.manager = manager;
        this.configuration = configuration;
        this.individualities = individualities;
        this.equipmentPreview = equipmentPreview == null ? ignored -> { } : equipmentPreview;
    }

    public boolean usesHologram(CreationStage stage) {
        return manager.stage(stage).type() == UIInterfaceType.HOLOGRAM
                && (stage == CreationStage.RACE
                || stage == CreationStage.HEIGHT
                || stage == CreationStage.EQUIPMENT
                || stage == CreationStage.INDIVIDUALITIES);
    }

    public boolean usesDialog(CreationStage stage) {
        return manager.stage(stage).type() == UIInterfaceType.DIALOG
                && stage != CreationStage.IDENTITY;
    }

    public boolean usesCanvas(CreationStage stage) {
        return manager.stage(stage).type() == UIInterfaceType.CANVAS
                && stage != CreationStage.IDENTITY;
    }

    public UISession open(
            Player player,
            CreationStage stage,
            CreationProgress progress,
            Location anchor,
            Consumer<String> message,
            Runnable onContinue,
            Runnable onBack,
            Runnable onDraftChanged
    ) {
        UIStageConfig settings = manager.stage(stage);
        if (settings.type() != UIInterfaceType.HOLOGRAM
                && settings.type() != UIInterfaceType.DIALOG
                && settings.type() != UIInterfaceType.CANVAS) {
            return null;
        }
        UIContext context = new UIContext(player, stage, progress, settings, anchor);
        context.options().addAll(options(stage, progress));
        if (stage == CreationStage.ATTRIBUTES) {
            context.value("attribute-points", configuration.creation().attributePoints());
            context.value("attribute-limits", configuration.creation().attributeLimits());
            context.value("attribute-ids", List.copyOf(configuration.creation().attributes()));
            updateAttributeDisplayValues(context);
        }
        context.actionHandler(action -> handleAction(
                context, action, message, onContinue, onBack, onDraftChanged));
        UISession session = manager.open(context);
        String preferredOption = preferredOption(stage, progress);
        if (preferredOption != null) {
            session.selectOption(preferredOption);
            session.render();
        }
        return session;
    }

    private List<UIOption> options(CreationStage stage, CreationProgress progress) {
        List<UIOption> options = new ArrayList<>();
        switch (stage) {
            case RACE -> {
                configuration.creation().races().forEach(id ->
                        options.add(new UIOption("race:" + id, "Raça: " + id, "Selecione a raça", Material.PLAYER_HEAD)));
            }
            case HEIGHT -> {
                ConfigurationManager.HeightSettings limits = configuration.creation()
                        .heightForRace(progress.raceId());
                double current = progress.hasHeight() ? progress.height() : limits.defaultValue();
                current = Math.max(limits.min(), Math.min(limits.max(), current));
                current = Math.round(current * 100.0) / 100.0;
                int minimum = (int) Math.round(limits.min() * 100.0);
                int maximum = (int) Math.round(limits.max() * 100.0);
                for (int hundredths = minimum; hundredths <= maximum; hundredths++) {
                    double value = hundredths / 100.0;
                    addHeightOption(options, value, limits, Math.abs(value - current) < 0.0001);
                }
            }
            case EQUIPMENT -> {
                configuration.equipmentDefinitions().values().forEach(definition ->
                        options.add(new UIOption("equipment:" + definition.id(),
                                definition.id(), "Selecionar ou remover equipamento", Material.CHEST)));
            }
            case INDIVIDUALITIES -> {
                individualities.all().forEach(definition ->
                        options.add(new UIOption("individuality:" + definition.id(),
                                definition.name(), "Selecionar ou remover individualidade", definition.material())));
            }
            case ATTRIBUTES -> configuration.creation().attributes().forEach(id ->
                    options.add(new UIOption("attribute:" + id, id,
                            "Distribua pontos neste atributo", Material.PAPER)));
            default -> { }
        }
        return options;
    }

    private String preferredOption(CreationStage stage, CreationProgress progress) {
        return switch (stage) {
            case RACE -> progress.raceId() == null ? null : "race:" + progress.raceId();
            case HEIGHT -> progress.hasHeight() ? "height:" + formatHeight(progress.height()) : null;
            default -> null;
        };
    }

    private void addHeightOption(
            List<UIOption> options,
            double value,
            ConfigurationManager.HeightSettings limits,
            boolean selected
    ) {
        String description = selected
                ? "Altura atual | Limites: " + formatHeight(limits.min()) + " - " + formatHeight(limits.max())
                : "Escolher esta altura";
        options.add(new UIOption(
                "height:" + formatHeight(value),
                formatHeight(value) + " blocos",
                description,
                selected ? Material.LIME_DYE : Material.ARMOR_STAND
        ));
    }

    private String formatHeight(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private void handleAction(
            UIContext context,
            UIInputAction action,
            Consumer<String> message,
            Runnable onContinue,
            Runnable onBack,
            Runnable onDraftChanged
    ) {
        if (action == UIInputAction.BACK) {
            manager.close(context.player());
            onBack.run();
            return;
        }
        if (context.stage() == CreationStage.ATTRIBUTES
                && (context.configuration().type() == UIInterfaceType.DIALOG
                || context.configuration().type() == UIInterfaceType.CANVAS)) {
            handleAttributeAction(context, action, message, onContinue, onDraftChanged);
            return;
        }
        if (action == UIInputAction.SELECT) {
            applySelection(context, message);
            context.value("selection-applied", context.value("selected-option"));
            onDraftChanged.run();
            renderActive(context);
            return;
        }
        if (action != UIInputAction.CONFIRM) {
            return;
        }
        String selected = String.valueOf(context.value("selected-option"));
        CreationProgress progress = context.progress();
        boolean carouselConfirmation = context.configuration().layout() == UILayoutType.VERTICAL
                || context.configuration().layout() == UILayoutType.CAROUSEL;
        String confirmedOption = String.valueOf(context.value("carousel-confirmed-option"));
        boolean selectionAlreadyApplied = selected.equals(
                String.valueOf(context.value("selection-applied")));
        if (carouselConfirmation && selected.equals(confirmedOption)) {
            manager.close(context.player());
            onContinue.run();
            return;
        }
        if (carouselConfirmation) {
            context.value("carousel-confirmed-option", selected);
        }
        if (!selectionAlreadyApplied && selected.startsWith("race:")) {
            progress.raceId(selected.substring("race:".length()));
            message.accept("Raça selecionada: " + progress.raceId());
        } else if (!selectionAlreadyApplied && selected.startsWith("height:")) {
            try {
                double value = Double.parseDouble(selected.substring("height:".length()));
                ConfigurationManager.HeightSettings limits = configuration.creation()
                        .heightForRace(progress.raceId());
                progress.height(Math.max(limits.min(), Math.min(limits.max(), value)));
                message.accept("Altura selecionada: " + formatHeight(progress.height()) + " blocos");
            } catch (NumberFormatException exception) {
                message.accept("Altura configurada e invalida.");
            }
        } else if (!selectionAlreadyApplied && selected.startsWith("equipment:")) {
            String id = selected.substring("equipment:".length());
            toggle(progress.initialEquipment(), id);
            equipmentPreview.accept(id);
        } else if (!selectionAlreadyApplied && selected.startsWith("individuality:")) {
            String id = selected.substring("individuality:".length());
            IndividualityManager.SelectionResult result = individualities.toggle(
                    context.player(), progress.raceId(), progress.individualities(), id);
            message.accept(result.message());
        }
        context.value("selection-applied", selected);
        onDraftChanged.run();
        if (carouselConfirmation) {
            message.accept("Opção selecionada. Pressione Espaço novamente para confirmar a etapa.");
        } else {
            manager.close(context.player());
            onContinue.run();
            return;
        }
        UISession active = manager.active(context.player());
        if (active != null) {
            // Keep the existing option list and index so the selected item
            // remains visible after the first confirmation.
            active.render();
        }
    }

    private void applySelection(UIContext context, Consumer<String> message) {
        String selected = String.valueOf(context.value("selected-option"));
        CreationProgress progress = context.progress();
        if (selected.startsWith("race:")) {
            progress.raceId(selected.substring("race:".length()));
            message.accept("Raça selecionada: " + progress.raceId()
                    + ". Pressione Espaço para confirmar.");
        } else if (selected.startsWith("height:")) {
            try {
                double value = Double.parseDouble(selected.substring("height:".length()));
                ConfigurationManager.HeightSettings limits = configuration.creation()
                        .heightForRace(progress.raceId());
                progress.height(Math.max(limits.min(), Math.min(limits.max(), value)));
                message.accept("Altura selecionada. Pressione Espaço para confirmar.");
            } catch (NumberFormatException exception) {
                message.accept("Altura configurada e invalida.");
            }
        } else if (selected.startsWith("equipment:")) {
            String id = selected.substring("equipment:".length());
            toggle(progress.initialEquipment(), id);
            equipmentPreview.accept(id);
            message.accept("Equipamento atualizado.");
        } else if (selected.startsWith("individuality:")) {
            String id = selected.substring("individuality:".length());
            IndividualityManager.SelectionResult result = individualities.toggle(
                    context.player(), progress.raceId(), progress.individualities(), id);
            message.accept(result.message());
        }
    }

    private void handleAttributeAction(
            UIContext context,
            UIInputAction action,
            Consumer<String> message,
            Runnable onContinue,
            Runnable onDraftChanged
    ) {
        if (action == UIInputAction.CONFIRM
                && context.value("dialog-attribute-values") instanceof Map<?, ?> rawValues) {
            applyDialogAttributeValues(context, rawValues, message, onContinue, onDraftChanged);
            return;
        }
        if (action == UIInputAction.INCREASE || action == UIInputAction.DECREASE) {
            String selected = String.valueOf(context.value("selected-option"));
            if (!selected.startsWith("attribute:")) {
                return;
            }
            String id = selected.substring("attribute:".length());
            int current = context.progress().attributes().getOrDefault(id, 0);
            int amount = context.value("attribute-adjustment") instanceof Number number
                    ? Math.max(1, number.intValue()) : 1;
            int target = action == UIInputAction.INCREASE
                    ? Math.min(maximum(context, id), current + amount)
                    : Math.max(0, current - amount);
            if (action == UIInputAction.INCREASE
                    && (target == current || !canAfford(context, id, target))) {
                message.accept("Nao e possivel distribuir mais pontos aqui.");
                return;
            }
            context.progress().attributes().put(id, target);
            onDraftChanged.run();
            updateAttributeDisplayValues(context);
            renderActive(context);
            return;
        }
        if (action == UIInputAction.RESET) {
            context.progress().attributes().clear();
            onDraftChanged.run();
            updateAttributeDisplayValues(context);
            renderActive(context);
            return;
        }
        if (action != UIInputAction.CONFIRM) {
            return;
        }
        String error = validateAttributes(context);
        if (error != null) {
            message.accept(error);
            return;
        }
        manager.close(context.player());
        onContinue.run();
    }

    private void applyDialogAttributeValues(
            UIContext context,
            Map<?, ?> rawValues,
            Consumer<String> message,
            Runnable onContinue,
            Runnable onDraftChanged
    ) {
        Map<String, Integer> previous = new java.util.HashMap<>(context.progress().attributes());
        Map<String, Integer> candidate = new java.util.LinkedHashMap<>();
        for (String id : configuration.creation().attributes()) {
            Object raw = rawValues.get(id);
            if (!(raw instanceof Number number)) {
                message.accept("Valor ausente para o atributo " + id + ".");
                return;
            }
            int value = number.intValue();
            if (value < 0 || value > maximum(context, id)) {
                message.accept("O atributo " + id + " excede o limite permitido.");
                return;
            }
            candidate.put(id, value);
        }
        context.progress().attributes().clear();
        context.progress().attributes().putAll(candidate);
        String error = validateAttributes(context);
        if (error != null) {
            context.progress().attributes().clear();
            context.progress().attributes().putAll(previous);
            message.accept(error);
            return;
        }
        context.value("dialog-attribute-values", null);
        onDraftChanged.run();
        updateAttributeDisplayValues(context);
        manager.close(context.player());
        onContinue.run();
    }

    private void renderActive(UIContext context) {
        UISession active = manager.active(context.player());
        if (active != null) {
            active.render();
        }
    }

    private void updateAttributeDisplayValues(UIContext context) {
        context.value("remaining-points", Math.max(0,
                configuration.creation().attributePoints() - spent(context, context.progress().attributes())));
    }

    private boolean canAfford(UIContext context, String id, int target) {
        return spent(context, withValue(context.progress().attributes(), id, target))
                <= configuration.creation().attributePoints();
    }

    private Map<String, Integer> withValue(Map<String, Integer> source, String id, int value) {
        Map<String, Integer> result = new java.util.HashMap<>(source);
        result.put(id, value);
        return result;
    }

    private int spent(UIContext context, Map<String, Integer> values) {
        if (!context.configuration().attributes().progressiveCosts()) {
            return values.values().stream().mapToInt(Integer::intValue).sum();
        }
        int total = 0;
        for (int value : values.values()) {
            for (int level = 1; level <= value; level++) {
                total += costForLevel(context, level);
            }
        }
        return total;
    }

    private int costForLevel(UIContext context, int level) {
        return context.configuration().attributes().costRanges().stream()
                .filter(range -> level >= range.min() && level <= range.max())
                .mapToInt(UIStageConfig.CostRange::cost)
                .findFirst()
                .orElse(1);
    }

    private int maximum(UIContext context, String id) {
        return configuration.creation().attributeLimits()
                .getOrDefault(id, configuration.creation().attributePoints());
    }

    private String validateAttributes(UIContext context) {
        if (spent(context, context.progress().attributes()) != configuration.creation().attributePoints()) {
            return "Distribua exatamente " + configuration.creation().attributePoints() + " pontos.";
        }
        for (var entry : context.progress().attributes().entrySet()) {
            if (!configuration.creation().attributes().contains(entry.getKey())) {
                return "Atributo nao disponivel: " + entry.getKey();
            }
            if (entry.getValue() < 0 || entry.getValue() > maximum(context, entry.getKey())) {
                return "O atributo " + entry.getKey() + " excede o limite permitido.";
            }
        }
        return null;
    }

    private void toggle(java.util.Set<String> values, String id) {
        if (!values.remove(id)) values.add(id);
    }
}
