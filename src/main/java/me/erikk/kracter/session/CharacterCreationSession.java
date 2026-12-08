package me.erikk.kracter.session;

import java.util.UUID;
import me.erikk.kracter.api.CharacterCreationConfirmEvent;
import me.erikk.kracter.api.CharacterStageChangeEvent;
import me.erikk.kracter.api.CharacterStageCompleteEvent;
import me.erikk.kracter.attributes.AttributeGUI;
import me.erikk.kracter.camera.CameraController;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.creation.CreationDraftValidator;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.individuality.IndividualityEffectService;
import me.erikk.kracter.individuality.IndividualityGUI;
import me.erikk.kracter.individuality.IndividualityManager;
import me.erikk.kracter.navigation.CreationNavigation;
import me.erikk.kracter.hologram.CharacterCreationHologram;
import me.erikk.kracter.identity.IdentityAnvilGUI;
import me.erikk.kracter.equipment.EquipmentDefinition;
import me.erikk.kracter.equipment.EquipmentGUI;
import me.erikk.kracter.equipment.EquipmentResolver;
import me.erikk.kracter.finalization.FinalizationCommandExecutor;
import me.erikk.kracter.persistence.CharacterPersistence;
import me.erikk.kracter.persistence.CharacterRecord;
import me.erikk.kracter.race.RaceSelectionGUI;
import me.erikk.kracter.race.HeightSelectionGUI;
import me.erikk.kracter.scene.CharacterPresentation;
import me.erikk.kracter.scene.CreationScene;
import me.erikk.kracter.scoreboard.CharacterCreationScoreboard;
import me.erikk.kracter.ui.engine.UIManager;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.integration.StageUIAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Owns the camera, draft, UI and finalization of one player. */
public final class CharacterCreationSession {

    private static final int HOLD_INITIAL_DELAY_TICKS = 4;
    private static final int HOLD_REPEAT_INTERVAL_TICKS = 2;
    private static final double DEFAULT_PLAYER_MOVEMENT_SPEED = 0.1D;

    private final JavaPlugin plugin;
    private final ConfigurationManager configuration;
    private final UUID playerId;
    private final String characterSlot;
    private final NamespacedKey movementFreezeKey;
    private final Player player;
    private final PlayerStateSnapshot originalState;
    private final CreationScene scene;
    private final CharacterPresentation presentation;
    private final CameraController camera;
    private final CreationNavigation hologram;
    private final IndividualityManager individualityManager;
    private final CharacterPersistence persistence;
    private final IndividualityEffectService effects;
    private final EquipmentResolver equipmentResolver;
    private final UIManager uiManager;
    private final StageUIAdapter stageUI;
    private final CreationDraftValidator draftValidator;
    private final FinalizationCommandExecutor finalizationCommands;
    private final CreationProgress progress;
    private final CharacterRecord editingRecord;
    private final Runnable onFinished;
    private IndividualityGUI individualityGUI;
    private RaceSelectionGUI raceSelectionGUI;
    private HeightSelectionGUI heightSelectionGUI;
    private IdentityAnvilGUI identityAnvilGUI;
    private AttributeGUI attributeGUI;
    private EquipmentGUI equipmentGUI;
    private UISession uiSession;
    private AttributeModifier movementFreezeModifier;

    private boolean restoring;
    private boolean confirming;
    private boolean forwardPressed;
    private boolean backwardPressed;
    private boolean jumpPressed;
    private int navigationHoldTicks;
    private CreationStage activeStage;

    public CharacterCreationSession(
            JavaPlugin plugin,
            ConfigurationManager configuration,
            UIManager uiManager,
            Player player,
            String characterSlot,
            IndividualityManager individualityManager,
            CharacterPersistence persistence,
            IndividualityEffectService effects,
            CharacterRecord editingRecord,
            Runnable onFinished
    ) {
        this.plugin = plugin;
        this.configuration = configuration;
        this.uiManager = uiManager;
        this.stageUI = new StageUIAdapter(
                uiManager, configuration, individualityManager, this::previewEquipment);
        this.playerId = player.getUniqueId();
        this.characterSlot = characterSlot;
        this.movementFreezeKey = new NamespacedKey(plugin, "creation-movement-freeze");
        this.player = player;
        repairLegacyMovementSpeed();
        this.originalState = PlayerStateSnapshot.capture(player);
        this.scene = new CreationScene(plugin, player);
        this.presentation = new CharacterPresentation(plugin, player);
        this.camera = new CameraController(player,
                player.getLocation().clone().add(0.0, configuration.camera().focusHeight(), 0.0),
                configuration.camera());
        this.hologram = createNavigation();
        this.individualityManager = individualityManager;
        this.persistence = persistence;
        this.effects = effects;
        this.equipmentResolver = new EquipmentResolver(plugin);
        this.draftValidator = new CreationDraftValidator(
                configuration, individualityManager, equipmentResolver);
        this.finalizationCommands = new FinalizationCommandExecutor(plugin, configuration);
        this.editingRecord = editingRecord;
        this.onFinished = onFinished;
        this.progress = editingRecord == null
                ? persistence.loadDraft(
                        playerId,
                        characterSlot,
                        configuration.creation().races().get(0)
                ).orElseGet(() -> new CreationProgress(configuration.creation().races().get(0)))
                : progressFrom(editingRecord);
    }

    private CreationProgress progressFrom(CharacterRecord record) {
        CreationProgress loaded = new CreationProgress(record.race());
        loaded.height(record.height());
        loaded.attributes().putAll(record.attributes());
        loaded.initialEquipment().addAll(record.initialEquipment());
        loaded.individualities().addAll(record.individualities());
        loaded.characterName(record.name());
        loaded.completedStage(CreationStage.IDENTITY.ordinal());
        return loaded;
    }

    private CreationNavigation createNavigation() {
        if (configuration.interfaceSettings().navigation()
                == ConfigurationManager.NavigationType.SCOREBOARD) {
            return new CharacterCreationScoreboard(player, configuration.language());
        }
        Location focus = originalState.location().clone().add(
                0.0,
                configuration.camera().focusHeight(),
                0.0
        );
        return new CharacterCreationHologram(
                plugin,
                player,
                focus,
                configuration.camera().initialYaw(),
                configuration.interfaceSettings().hologramPosition(),
                configuration.interfaceSettings().hologramSideDistance(),
                configuration.language()
        );
    }

    public void start() {
        scene.prepare(configuration.creation().hideOtherPlayers());
        presentation.start();
        if (configuration.creation().freezePlayer()) {
            applyMovementFreeze();
            player.setAllowFlight(true);
            player.setFlying(false);
        }
        player.setInvulnerable(true);
        player.setGameMode(GameMode.SPECTATOR);
        camera.start();
        hologram.open();
        CreationStage firstAvailableStage = requiredStage();
        if (editingRecord != null) {
            // In edit mode every existing stage can be selected. If a stage is
            // changed, the normal ordered flow will require all following
            // stages to be confirmed again before the final save.
            hologram.setUnlockedThrough(CreationStage.IDENTITY);
            firstAvailableStage = CreationStage.RACE;
        } else {
            hologram.setUnlockedThrough(firstAvailableStage);
        }
        hologram.selectStage(firstAvailableStage);
        saveDraft();
        if (configuration.interfaceSettings().sounds()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 0.9f);
        }
    }

    public void tick() {
        if (!player.isOnline() || player.isDead()) {
            return;
        }
        Location focus = originalState.location().clone().add(0.0, configuration.camera().focusHeight(), 0.0);
        camera.tick(focus);
        if (uiSession != null && uiSession.isOpen()) {
            uiSession.tick();
            return;
        }
        if (hasLegacyInterfaceOpen()) {
            navigationHoldTicks = 0;
            return;
        }
        if (forwardPressed && !backwardPressed) {
            repeatMainNavigation(true);
        } else if (backwardPressed && !forwardPressed) {
            repeatMainNavigation(false);
        } else {
            navigationHoldTicks = 0;
        }
    }

    public void handleInput(Input input) {
        if (uiSession != null && uiSession.isOpen()) {
            uiSession.handleInput(input);
            rememberInput(input);
            return;
        }
        if (hasLegacyInterfaceOpen()) {
            rememberInput(input);
            return;
        }
        boolean forward = input.isForward();
        boolean backward = input.isBackward();
        boolean jump = input.isJump();
        if (jump && !jumpPressed) {
            activateStage(hologram.selectedStage());
            // Do not let the key that opened a stage immediately activate or
            // navigate the newly opened interface.
            forwardPressed = false;
            backwardPressed = false;
            jumpPressed = true;
            navigationHoldTicks = 0;
            return;
        }
        if (forward && !forwardPressed && !backward) {
            hologram.selectPrevious();
        } else if (backward && !backwardPressed && !forward) {
            hologram.selectNext();
        }
        forwardPressed = forward;
        backwardPressed = backward;
        jumpPressed = jump;
    }

    private void rememberInput(Input input) {
        forwardPressed = input.isForward();
        backwardPressed = input.isBackward();
        jumpPressed = input.isJump();
        navigationHoldTicks = 0;
    }

    private void repeatMainNavigation(boolean previous) {
        navigationHoldTicks++;
        if (navigationHoldTicks < HOLD_INITIAL_DELAY_TICKS
                || (navigationHoldTicks - HOLD_INITIAL_DELAY_TICKS) % HOLD_REPEAT_INTERVAL_TICKS != 0) {
            return;
        }
        if (previous) {
            hologram.selectPrevious();
        } else {
            hologram.selectNext();
        }
    }

    private boolean hasLegacyInterfaceOpen() {
        return (individualityGUI != null && individualityGUI.isOpen())
                || (raceSelectionGUI != null && raceSelectionGUI.isOpen())
                || (heightSelectionGUI != null && heightSelectionGUI.isOpen())
                || (attributeGUI != null && attributeGUI.isOpen())
                || (equipmentGUI != null && equipmentGUI.isOpen())
                || (identityAnvilGUI != null && identityAnvilGUI.isOpen());
    }

    private void clearClosedUISession() {
        if (uiSession != null && !uiSession.isOpen()) {
            uiSession = null;
        }
    }

    public void handleInventoryClick(InventoryClickEvent event) {
        if (uiSession != null && uiSession.isOpen()) {
            uiSession.handleClick(event);
            return;
        }
        if (individualityGUI != null) {
            individualityGUI.handleClick(event);
        }
        if (raceSelectionGUI != null) {
            raceSelectionGUI.handleClick(event);
        }
        if (heightSelectionGUI != null) {
            heightSelectionGUI.handleClick(event);
        }
        if (identityAnvilGUI != null) {
            identityAnvilGUI.handleClick(event);
        }
        if (attributeGUI != null) {
            attributeGUI.handleClick(event);
        }
        if (equipmentGUI != null) {
            equipmentGUI.handleClick(event);
        }
    }

    public void handleInventoryClose(InventoryCloseEvent event) {
        if (uiSession != null && uiSession.isOpen()
                && "INVENTORY".equalsIgnoreCase(uiSession.renderer().type())) {
            uiSession.close();
            uiSession = null;
            return;
        }
        if (individualityGUI != null) {
            individualityGUI.handleClose(event);
        }
        if (raceSelectionGUI != null) {
            raceSelectionGUI.handleClose(event);
        }
        if (heightSelectionGUI != null) {
            heightSelectionGUI.handleClose(event);
        }
        if (identityAnvilGUI != null) {
            identityAnvilGUI.handleClose(event);
        }
        if (attributeGUI != null) {
            attributeGUI.handleClose(event);
        }
        if (equipmentGUI != null) {
            equipmentGUI.handleClose(event);
        }
    }

    public void handleInventoryDrag(InventoryDragEvent event) {
        if (uiSession != null && uiSession.isOpen()) {
            event.setCancelled(true);
            return;
        }
        if (individualityGUI != null) {
            individualityGUI.handleDrag(event);
        }
        if (raceSelectionGUI != null) {
            raceSelectionGUI.handleDrag(event);
        }
        if (heightSelectionGUI != null) {
            heightSelectionGUI.handleDrag(event);
        }
        if (identityAnvilGUI != null) {
            identityAnvilGUI.handleDrag(event);
        }
        if (attributeGUI != null) {
            attributeGUI.handleDrag(event);
        }
        if (equipmentGUI != null) {
            equipmentGUI.handleDrag(event);
        }
    }

    private void activateStage(CreationStage stage) {
        CreationStage required = requiredStage();
        if (stage.ordinal() > required.ordinal()) {
            hologram.selectStage(required);
            player.sendActionBar(Component.text(
                    "Complete primeiro a etapa: " + required.displayName(), NamedTextColor.YELLOW));
            return;
        }
        CharacterStageChangeEvent stageEvent = new CharacterStageChangeEvent(
                player, activeStage, stage, editingRecord != null);
        Bukkit.getPluginManager().callEvent(stageEvent);
        if (stageEvent.isCancelled()) {
            return;
        }
        activeStage = stage;
        switch (stage) {
            case RACE -> openRaceSelection();
            case HEIGHT -> openHeightSelection();
            case ATTRIBUTES -> openAttributes();
            case EQUIPMENT -> openEquipment();
            case INDIVIDUALITIES -> openIndividualities();
            case IDENTITY -> {
                if (editingRecord != null || progress.characterName() == null || progress.characterName().isBlank()) {
                    openIdentity();
                } else {
                    confirmCreation();
                }
            }
        }
    }

    /** Opens a specific stage requested by the edit command. */
    public void openStage(CreationStage stage) {
        if (editingRecord == null) {
            return;
        }
        hologram.selectStage(stage);
        activateStage(stage);
    }

    public void openAttributes() {
        if (requiredStage().ordinal() < CreationStage.ATTRIBUTES.ordinal()) {
            player.sendActionBar(Component.text(
                    "Complete primeiro a etapa: " + requiredStage().displayName(), NamedTextColor.YELLOW));
            return;
        }
        if ((stageUI.usesDialog(CreationStage.ATTRIBUTES)
                || stageUI.usesCanvas(CreationStage.ATTRIBUTES)) && openConfiguredStage(
                CreationStage.ATTRIBUTES,
                () -> finishStage(
                        CreationStage.ATTRIBUTES,
                        CreationStage.INDIVIDUALITIES,
                        CreationStage.EQUIPMENT,
                        "Atributos definidos.",
                        NamedTextColor.GREEN),
                () -> hologram.selectStage(CreationStage.HEIGHT))) {
            return;
        }
        if (attributeGUI == null) {
            attributeGUI = new AttributeGUI(player, configuration, progress, new AttributeGUI.Callbacks() {
                @Override
                public void onDraftChanged() {
                    saveDraft();
                }

                @Override
                public void onBack() {
                    hologram.selectStage(CreationStage.HEIGHT);
                }

                @Override
                public void onContinue() {
                    finishStage(
                            CreationStage.ATTRIBUTES,
                            CreationStage.INDIVIDUALITIES,
                            CreationStage.EQUIPMENT,
                            "Atributos definidos.",
                            NamedTextColor.GREEN);
                }
            }, uiManager.stage(CreationStage.ATTRIBUTES));
        }
        attributeGUI.open();
    }

    private void openEquipment() {
        if ((stageUI.usesHologram(CreationStage.EQUIPMENT)
                || stageUI.usesCanvas(CreationStage.EQUIPMENT)) && openConfiguredStage(
                CreationStage.EQUIPMENT,
                () -> finishStage(
                        CreationStage.EQUIPMENT,
                        CreationStage.INDIVIDUALITIES,
                        CreationStage.INDIVIDUALITIES,
                        "Equipamentos definidos.",
                        NamedTextColor.GREEN),
                () -> hologram.selectStage(CreationStage.ATTRIBUTES))) {
            return;
        }
        if (equipmentGUI == null) {
            equipmentGUI = new EquipmentGUI(plugin, player, configuration, progress, new EquipmentGUI.Callbacks() {
                @Override
                public void onDraftChanged() {
                    saveDraft();
                }

                @Override
                public void onBack() {
                    hologram.selectStage(CreationStage.ATTRIBUTES);
                }

                @Override
                public void onContinue() {
                    finishStage(
                            CreationStage.EQUIPMENT,
                            CreationStage.INDIVIDUALITIES,
                            CreationStage.INDIVIDUALITIES,
                            "Equipamentos definidos.",
                            NamedTextColor.GREEN);
                }
            });
        }
        equipmentGUI.open();
    }

    private void openIndividualities() {
        if ((stageUI.usesHologram(CreationStage.INDIVIDUALITIES)
                || stageUI.usesCanvas(CreationStage.INDIVIDUALITIES)) && openConfiguredStage(
                CreationStage.INDIVIDUALITIES,
                () -> finishStage(
                        CreationStage.INDIVIDUALITIES,
                        CreationStage.IDENTITY,
                        CreationStage.IDENTITY,
                        "Individualidades definidas. Abra a etapa de identidade.",
                        NamedTextColor.GREEN),
                () -> hologram.selectStage(CreationStage.EQUIPMENT))) {
            return;
        }
        if (individualityGUI == null) {
            individualityGUI = new IndividualityGUI(
                    player, individualityManager, progress, configuration.language(), new IndividualityGUI.Callbacks() {
                @Override
                public void onDraftChanged() {
                    saveDraft();
                }

                @Override
                public void onBack() {
                    hologram.selectStage(CreationStage.EQUIPMENT);
                }

                @Override
                public void onContinue() {
                    finishStage(
                            CreationStage.INDIVIDUALITIES,
                            CreationStage.IDENTITY,
                            CreationStage.IDENTITY,
                            "Individualidades definidas. Abra a etapa de identidade.",
                            NamedTextColor.GREEN);
                }
            });
        }
        individualityGUI.open();
    }

    public void openRaceSelection() {
        if ((stageUI.usesDialog(CreationStage.RACE)
                || stageUI.usesHologram(CreationStage.RACE)
                || stageUI.usesCanvas(CreationStage.RACE)) && openConfiguredStage(
                CreationStage.RACE,
                () -> {
                    progress.invalidateFrom(CreationStage.HEIGHT);
                    presentation.restoreHeight();
                    finishStage(
                            CreationStage.RACE,
                            null,
                            CreationStage.HEIGHT,
                            "Raça definida.",
                            NamedTextColor.GREEN);
                },
                () -> hologram.selectStage(CreationStage.RACE))) {
            return;
        }
        if (raceSelectionGUI == null) {
            raceSelectionGUI = new RaceSelectionGUI(player, configuration, progress, new RaceSelectionGUI.Callbacks() {
                @Override
                public void onDraftChanged() {
                    saveDraft();
                }

                @Override
                public void onBack() {
                    hologram.selectStage(CreationStage.RACE);
                }

                @Override
                public void onContinue() {
                    progress.invalidateFrom(CreationStage.HEIGHT);
                    presentation.restoreHeight();
                    finishStage(
                            CreationStage.RACE,
                            null,
                            CreationStage.HEIGHT,
                            "Raça definida.",
                            NamedTextColor.GREEN);
                }
            });
        }
        raceSelectionGUI.open();
    }

    private void openHeightSelection() {
        if (stageUI.usesHologram(CreationStage.HEIGHT)
                || stageUI.usesCanvas(CreationStage.HEIGHT)) {
            ConfigurationManager.HeightSettings limits = configuration.creation()
                    .heightForRace(progress.raceId());
            if (!progress.hasHeight()) {
                progress.height(limits.defaultValue());
                saveDraft();
            } else {
                double normalized = Math.max(limits.min(), Math.min(limits.max(), progress.height()));
                progress.height(Math.round(normalized * 100.0) / 100.0);
            }
            presentation.previewHeight(progress.height());
                if (openConfiguredStage(
                    CreationStage.HEIGHT,
                    () -> finishStage(
                            CreationStage.HEIGHT,
                            null,
                            CreationStage.ATTRIBUTES,
                            "Altura definida.",
                            NamedTextColor.GREEN),
                    () -> {
                        presentation.restoreHeight();
                        hologram.selectStage(CreationStage.RACE);
                    },
                    () -> {
                        presentation.previewHeight(progress.height());
                        saveDraft();
                    })) {
                return;
            }
        }
        if (heightSelectionGUI == null) {
            heightSelectionGUI = new HeightSelectionGUI(player, configuration, progress,
                    new HeightSelectionGUI.Callbacks() {
                        @Override
                        public void onDraftChanged() {
                            presentation.previewHeight(progress.height());
                            saveDraft();
                        }

                        @Override
                        public void onBack() {
                            presentation.restoreHeight();
                            hologram.selectStage(CreationStage.HEIGHT);
                        }

                        @Override
                        public void onContinue() {
                            finishStage(
                                    CreationStage.HEIGHT,
                                    null,
                                    CreationStage.ATTRIBUTES,
                                    "Altura definida.",
                                    NamedTextColor.GREEN);
                        }
                    });
        }
        heightSelectionGUI.open();
    }

    private boolean openConfiguredStage(CreationStage stage, Runnable onContinue, Runnable onBack) {
        return openConfiguredStage(stage, onContinue, onBack, this::saveDraft);
    }

    private boolean openConfiguredStage(
            CreationStage stage,
            Runnable onContinue,
            Runnable onBack,
            Runnable onDraftChanged
    ) {
        if (uiSession != null || uiManager.active(player) != null) {
            uiManager.close(player);
            uiSession = null;
        }
        Location anchor = originalState.location().clone().add(
                0.0, configuration.camera().focusHeight(), 0.0);
        anchor.setYaw((float) configuration.camera().initialYaw());
        anchor.setPitch((float) configuration.camera().initialPitch());
        uiSession = stageUI.open(
                player,
                stage,
                progress,
                anchor,
                message -> player.sendActionBar(Component.text(message, NamedTextColor.AQUA)),
                () -> {
                    clearClosedUISession();
                    onContinue.run();
                },
                () -> {
                    clearClosedUISession();
                    onBack.run();
                },
                onDraftChanged
        );
        if (uiSession != null) {
            uiSession.context().closeHandler(this::clearClosedUISession);
        }
        clearClosedUISession();
        return uiSession != null;
    }

    private void previewEquipment(String id) {
        EquipmentDefinition definition = configuration.equipment(id);
        if (definition == null || !progress.initialEquipment().contains(id)) {
            presentation.restorePreview();
            return;
        }
        equipmentResolver.resolve(definition, player).ifPresentOrElse(
                presentation::previewMainHand,
                presentation::restorePreview);
    }

    public void openIdentity() {
        if (requiredStage().ordinal() < CreationStage.IDENTITY.ordinal()) {
            player.sendActionBar(Component.text(
                    "Complete primeiro a etapa: " + requiredStage().displayName(), NamedTextColor.YELLOW));
            return;
        }
        if (identityAnvilGUI == null) {
            identityAnvilGUI = new IdentityAnvilGUI(
                    player, progress, configuration.identity(), configuration.language(), name -> {
                completeStage(CreationStage.IDENTITY);
                saveDraft();
                updateUnlockedStage();
                hologram.selectStage(CreationStage.IDENTITY);
                player.sendActionBar(Component.text("Nome definido. Finalizando personagem...", NamedTextColor.GREEN));
                confirmCreation();
            });
        }
        identityAnvilGUI.open();
    }

    private void completeStage(CreationStage stage) {
        boolean wasCompleted = progress.isStageCompleted(stage);
        progress.completeStage(stage);
        if (!wasCompleted) {
            Bukkit.getPluginManager().callEvent(new CharacterStageCompleteEvent(player, stage));
        }
    }

    /** Applies the common post-stage transition used by every renderer. */
    private void finishStage(
            CreationStage completed,
            CreationStage invalidateFrom,
            CreationStage next,
            String message,
            NamedTextColor color
    ) {
        if (invalidateFrom != null) {
            progress.invalidateFrom(invalidateFrom);
        }
        completeStage(completed);
        saveDraft();
        updateUnlockedStage();
        hologram.selectStage(next);
        player.sendActionBar(Component.text(message, color));
    }

    private void confirmCreation() {
        if (confirming) {
            return;
        }
        String validationError = draftValidator.validate(player, progress);
        if (validationError != null) {
            player.sendActionBar(Component.text(validationError, NamedTextColor.RED));
            return;
        }
        CharacterCreationConfirmEvent confirmEvent = new CharacterCreationConfirmEvent(
                player, editingRecord != null);
        Bukkit.getPluginManager().callEvent(confirmEvent);
        if (confirmEvent.isCancelled()) {
            player.sendActionBar(Component.text("A confirmação foi bloqueada por uma integração.", NamedTextColor.RED));
            return;
        }
        IndividualityEffectService.EffectPlan preparedPlan = null;
        if (editingRecord == null) {
            try {
                preparedPlan = effects.prepare(player, progress.individualities(), progress.attributes());
                persistence.saveFinalizationPending(playerId, characterSlot, progress, preparedPlan);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                player.sendActionBar(Component.text(
                        "Não foi possível preparar a finalização: " + rootMessage(exception), NamedTextColor.RED));
                return;
            }
        } else {
            try {
                persistence.saveEditRecovery(playerId, characterSlot, editingRecord);
            } catch (RuntimeException exception) {
                player.sendActionBar(Component.text(
                        "Não foi possível preparar a edição: " + rootMessage(exception), NamedTextColor.RED));
                return;
            }
        }
        confirming = true;
        player.sendActionBar(Component.text("Aplicando criação do personagem...", NamedTextColor.YELLOW));
        applyFinalEffects(preparedPlan).whenComplete((applied, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (error != null) {
                confirming = false;
                persistence.clearFinalization(playerId, characterSlot);
                player.sendActionBar(Component.text("Criação não aplicada: " + rootMessage(error), NamedTextColor.RED));
                return;
            }
            try {
                persistence.saveConfirmed(playerId, characterSlot, progress, new CharacterRecord(
                        true,
                        progress.raceId(),
                        progress.height(),
                        progress.characterName(),
                        progress.attributes(),
                        new java.util.ArrayList<>(progress.initialEquipment()),
                        new java.util.ArrayList<>(progress.individualities()),
                        applied.mmocoreBefore(),
                        applied.mmocoreAfter(),
                        applied.luckPermsNodes()
                ), editingRecord != null);
                if (editingRecord == null) {
                    giveConfiguredEquipment();
                    persistence.markEquipmentDelivered(playerId, characterSlot);
                }
                player.sendMessage(Component.text("Personagem criado com sucesso.", NamedTextColor.GREEN));
                onFinished.run();
                finalizationCommands.execute(player, playerId, progress, editingRecord != null);
            } catch (RuntimeException exception) {
                confirming = false;
                player.sendActionBar(Component.text("Falha ao salvar o personagem; efeitos revertidos.", NamedTextColor.RED));
                effects.rollback(player, applied);
                if (editingRecord != null) {
                    effects.apply(player, new java.util.LinkedHashSet<>(editingRecord.individualities()), editingRecord.attributes());
                }
            }
        }));
    }

    private java.util.concurrent.CompletableFuture<IndividualityEffectService.AppliedEffects> applyFinalEffects(
            IndividualityEffectService.EffectPlan preparedPlan
    ) {
        if (editingRecord == null) {
            return effects.applyPrepared(player, preparedPlan);
        }
        return effects.removePersisted(player, editingRecord)
                .thenCompose(ignored -> effects.apply(player, progress.individualities(), progress.attributes()))
                .handle((applied, error) -> {
                    if (error != null) {
                        effects.apply(player, new java.util.LinkedHashSet<>(editingRecord.individualities()), editingRecord.attributes());
                        throw new java.util.concurrent.CompletionException(error);
                    }
                    return applied;
                });
    }

    private void giveConfiguredEquipment() {
        java.util.Map<Integer, org.bukkit.inventory.ItemStack> leftovers = new java.util.LinkedHashMap<>();
        for (String id : progress.initialEquipment()) {
            EquipmentDefinition definition = configuration.equipment(id);
            if (definition == null) {
                continue;
            }
            equipmentResolver.resolve(definition, player).ifPresentOrElse(
                    item -> leftovers.putAll(player.getInventory().addItem(item)),
                    () -> player.sendMessage(Component.text(
                            "O equipamento '" + id + "' nao esta disponivel neste servidor.", NamedTextColor.RED))
            );
        }
        if (!leftovers.isEmpty()) {
            player.sendMessage(Component.text(
                    "Alguns equipamentos iniciais nao couberam no inventario.", NamedTextColor.YELLOW));
        }
    }

    private void giveInitialEquipment() {
        java.util.Map<Integer, org.bukkit.inventory.ItemStack> leftovers = new java.util.LinkedHashMap<>();
        for (String id : progress.initialEquipment()) {
            Material material = Material.matchMaterial(id);
            if (material != null) {
                leftovers.putAll(player.getInventory().addItem(new org.bukkit.inventory.ItemStack(material)));
            }
        }
        if (!leftovers.isEmpty()) {
            player.sendMessage(Component.text(
                    "Alguns equipamentos iniciais não couberam no inventário.", NamedTextColor.YELLOW));
        }
    }

    public void setName(String name) {
        ConfigurationManager.IdentitySettings identity = configuration.identity();
        if (name == null
                || name.length() < identity.minLength()
                || name.length() > identity.maxLength()
                || !name.matches(identity.allowedPattern())) {
            player.sendMessage(Component.text(
                    "Nome inválido. Use de " + identity.minLength() + " a "
                            + identity.maxLength() + " caracteres.", NamedTextColor.RED));
            return;
        }
        progress.characterName(name);
        saveDraft();
        player.sendMessage(Component.text("Nome definido: " + name, NamedTextColor.GREEN));
    }

    public void setRace(String race) {
        if (!configuration.creation().races().contains(race)) {
            player.sendMessage(Component.text("Raça indisponível: " + race, NamedTextColor.RED));
            return;
        }
        progress.raceId(race);
        saveDraft();
    }

    public void setHeight(double value) {
        ConfigurationManager.HeightSettings limits = configuration.creation().heightForRace(progress.raceId());
        if (!Double.isFinite(value) || value < limits.min() || value > limits.max()) {
            player.sendMessage(Component.text(
                    "Altura inválida. Use entre " + limits.min() + " e " + limits.max() + " blocos.",
                    NamedTextColor.RED));
            return;
        }
        progress.height(Math.round(value * 100.0) / 100.0);
        saveDraft();
    }

    public void setAttribute(String id, int value) {
        if (value < 0 || (configuration.creation().attributeLimits().containsKey(id)
                && value > configuration.creation().attributeLimits().get(id))) {
            player.sendMessage(Component.text("Valor de atributo inválido.", NamedTextColor.RED));
            return;
        }
        progress.attributes().put(id, value);
        saveDraft();
    }

    private void saveDraft() {
        if (editingRecord == null) {
            persistence.saveDraft(playerId, characterSlot, progress);
        }
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    private CreationStage requiredStage() {
        int next = Math.min(progress.completedStage() + 1, CreationStage.values().length - 1);
        return CreationStage.values()[Math.max(0, next)];
    }

    private void updateUnlockedStage() {
        hologram.setUnlockedThrough(requiredStage());
    }

    public void resetCameraTarget() {
        camera.resetTarget();
    }

    public Player player() {
        return player;
    }

    public void close() {
        if (restoring) return;
        restoring = true;
        forwardPressed = false;
        backwardPressed = false;
        jumpPressed = false;
        // Remove the temporary attribute modifier before saving or closing
        // any interface. This makes the restoration independent from a
        // possible failure while saving the draft or closing a GUI.
        removeMovementFreeze();
        if (!confirming && editingRecord == null) {
            saveDraft();
        }
        if (uiSession != null) {
            uiManager.close(player);
            player.closeDialog();
            uiSession = null;
        }
        if (individualityGUI != null) individualityGUI.close();
        if (raceSelectionGUI != null) raceSelectionGUI.close();
        if (heightSelectionGUI != null) heightSelectionGUI.close();
        if (attributeGUI != null) attributeGUI.close();
        if (equipmentGUI != null) equipmentGUI.close();
        if (identityAnvilGUI != null) identityAnvilGUI.close();
        hologram.close();
        camera.close();
        presentation.close();
        scene.restore();
        if (player.isOnline()) {
            originalState.restore(player, configuration.creation().restoreLocation());
            if (configuration.interfaceSettings().sounds()) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.25f, 0.65f);
            }
        }
    }

    public UUID playerId() { return playerId; }

    public String characterSlot() { return characterSlot; }

    public boolean isRestoring() { return restoring; }

    private void applyMovementFreeze() {
        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movement == null) {
            plugin.getLogger().warning("Não foi possível congelar movement_speed de " + player.getName()
                    + ": atributo indisponível.");
            return;
        }
        AttributeModifier existing = movement.getModifier(movementFreezeKey);
        if (existing != null) {
            movement.removeModifier(existing);
        }
        movementFreezeModifier = new AttributeModifier(
                movementFreezeKey,
                -1.0,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1
        );
        movement.addTransientModifier(movementFreezeModifier);
    }

    /**
     * Repairs players affected by versions that changed the base attribute
     * instead of using the temporary modifier below.
     */
    private void repairLegacyMovementSpeed() {
        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movement == null) {
            return;
        }

        AttributeModifier staleFreeze = movement.getModifier(movementFreezeKey);
        if (staleFreeze != null) {
            movement.removeModifier(staleFreeze);
        }

        if (movement.getBaseValue() <= 0.0D) {
            movement.setBaseValue(DEFAULT_PLAYER_MOVEMENT_SPEED);
            plugin.getLogger().warning("movement_speed de " + player.getName()
                    + " estava zerado por uma sessão antiga; valor padrão restaurado.");
        }
    }

    private void removeMovementFreeze() {
        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        AttributeModifier appliedModifier = movementFreezeModifier;
        movementFreezeModifier = null;
        if (movement == null) {
            return;
        }

        AttributeModifier existing = movement.getModifier(movementFreezeKey);
        if (existing != null) {
            movement.removeModifier(existing);
        }

        // Keep a fallback for servers that do not return a transient modifier
        // through getModifier(Key), while still removing only our modifier.
        if (appliedModifier != null && appliedModifier != existing) {
            movement.removeModifier(appliedModifier);
        }
    }
}
