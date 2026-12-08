package me.erikk.kracter.session;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import me.erikk.kracter.api.CharacterCreationStartEvent;
import me.erikk.kracter.api.CharacterCreationEndEvent;
import me.erikk.kracter.api.CharacterData;
import me.erikk.kracter.api.CharacterDeletedEvent;
import me.erikk.kracter.api.CharacterSavedEvent;
import me.erikk.kracter.api.SessionEndReason;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.individuality.IndividualityEffectService;
import me.erikk.kracter.individuality.IndividualityManager;
import me.erikk.kracter.equipment.EquipmentDefinition;
import me.erikk.kracter.equipment.EquipmentResolver;
import me.erikk.kracter.persistence.CharacterPersistence;
import me.erikk.kracter.persistence.CharacterRecord;
import me.erikk.kracter.persistence.CharacterSlot;
import me.erikk.kracter.ui.engine.UIManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Thread-confined registry for independent player creation sessions. */
public final class SessionManager {

    private final JavaPlugin plugin;
    private final ConfigurationManager configuration;
    private final UIManager uiManager;
    private final IndividualityManager individualityManager;
    private final CharacterPersistence persistence;
    private final IndividualityEffectService effects;
    private final EquipmentResolver equipmentResolver;
    private final Map<UUID, CharacterCreationSession> sessions = new HashMap<>();

    public SessionManager(
            JavaPlugin plugin,
            ConfigurationManager configuration,
            UIManager uiManager,
            IndividualityManager individualityManager,
            CharacterPersistence persistence,
            IndividualityEffectService effects
    ) {
        this.plugin = plugin;
        this.configuration = configuration;
        this.uiManager = uiManager;
        this.individualityManager = individualityManager;
        this.persistence = persistence;
        this.effects = effects;
        this.equipmentResolver = new EquipmentResolver(plugin);
    }

    public boolean start(Player player) {
        return start(player, CharacterSlot.DEFAULT);
    }

    public boolean start(Player player, String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        if (sessions.containsKey(player.getUniqueId())) {
            return false;
        }
        if (persistence.loadConfirmed(player.getUniqueId(), normalizedSlot).isPresent()) {
            return false;
        }
        if (persistence.loadPendingFinalization(player.getUniqueId(), normalizedSlot).isPresent()) {
            player.sendMessage(org.bukkit.ChatColor.YELLOW
                    + "A finalização interrompida será recuperada ao entrar no servidor.");
            return false;
        }
        CharacterCreationStartEvent startEvent = new CharacterCreationStartEvent(player, false);
        Bukkit.getPluginManager().callEvent(startEvent);
        if (startEvent.isCancelled()) {
            return false;
        }

        return registerAndStart(player, normalizedSlot, null, false);
    }

    public boolean edit(Player player) {
        return edit(player, activeCharacterSlot(player.getUniqueId()));
    }

    public boolean edit(Player player, String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        UUID playerId = player.getUniqueId();
        if (sessions.containsKey(playerId)) {
            return false;
        }
        CharacterRecord record = persistence.loadConfirmed(playerId, normalizedSlot).orElse(null);
        if (record == null) {
            return false;
        }
        CharacterCreationStartEvent startEvent = new CharacterCreationStartEvent(player, true);
        Bukkit.getPluginManager().callEvent(startEvent);
        if (startEvent.isCancelled()) {
            return false;
        }
        return registerAndStart(player, normalizedSlot, record, true);
    }

    private boolean registerAndStart(
            Player player,
            String slot,
            CharacterRecord editingRecord,
            boolean editing
    ) {
        UUID playerId = player.getUniqueId();
        CharacterCreationSession session = new CharacterCreationSession(
                plugin, configuration, uiManager, player, slot,
                individualityManager, persistence, effects,
                editingRecord,
                () -> finish(player, slot, editing)
        );
        sessions.put(playerId, session);
        try {
            session.start();
            return true;
        } catch (RuntimeException exception) {
            sessions.remove(playerId);
            session.close();
            throw exception;
        }
    }

    public void delete(Player player) {
        delete(player, activeCharacterSlot(player.getUniqueId()));
    }

    public void delete(Player player, String slot) {
        String normalizedSlot = CharacterSlot.normalize(slot);
        UUID playerId = player.getUniqueId();
        CharacterCreationSession active = sessions.get(playerId);
        if (active != null && active.characterSlot().equals(normalizedSlot)) {
            end(playerId);
        } else if (active != null) {
            player.sendMessage(org.bukkit.ChatColor.YELLOW
                    + "Finalize ou saia da sessao do slot '" + active.characterSlot()
                    + "' antes de excluir outro slot.");
            return;
        }
        CharacterRecord record = persistence.loadConfirmed(playerId, normalizedSlot).orElse(null);
        if (record == null) {
            persistence.delete(playerId, normalizedSlot);
            player.sendMessage(org.bukkit.ChatColor.GREEN + "Rascunho do personagem excluido.");
            return;
        }
        player.sendMessage(org.bukkit.ChatColor.YELLOW + "Removendo personagem e efeitos aplicados...");
        effects.removePersisted(player, record).whenComplete((ignored, error) ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (error != null) {
                        player.sendMessage(org.bukkit.ChatColor.RED + "Nao foi possivel excluir os efeitos: "
                                + rootMessage(error));
                        return;
                    }
                    try {
                        persistence.delete(playerId, normalizedSlot);
                        Bukkit.getPluginManager().callEvent(new CharacterDeletedEvent(
                                player, CharacterData.from(playerId, record)));
                        player.sendMessage(org.bukkit.ChatColor.GREEN + "Personagem excluido com sucesso.");
                    } catch (RuntimeException exception) {
                        player.sendMessage(org.bukkit.ChatColor.RED + "Nao foi possivel excluir os dados do personagem.");
                    }
                }));
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    public boolean end(UUID playerId) {
        return end(playerId, SessionEndReason.MANUAL);
    }

    public boolean end(UUID playerId, SessionEndReason reason) {
        CharacterCreationSession session = sessions.remove(playerId);
        if (session == null) {
            return false;
        }
        session.close();
        Bukkit.getPluginManager().callEvent(new CharacterCreationEndEvent(playerId, session.player(), reason));
        return true;
    }

    public CharacterCreationSession get(UUID playerId) {
        return sessions.get(playerId);
    }

    public Set<UUID> activeSessionIds() {
        return Set.copyOf(sessions.keySet());
    }

    public Optional<CharacterRecord> loadCharacter(UUID playerId) {
        return loadCharacter(playerId, activeCharacterSlot(playerId));
    }

    public Optional<CharacterRecord> loadCharacter(UUID playerId, String slot) {
        return persistence.loadConfirmed(playerId, slot);
    }

    public boolean hasConfirmedCharacter(UUID playerId) {
        return hasConfirmedCharacter(playerId, activeCharacterSlot(playerId));
    }

    public boolean hasConfirmedCharacter(UUID playerId, String slot) {
        return persistence.loadConfirmed(playerId, slot).isPresent();
    }

    public Set<String> characterSlots(UUID playerId) {
        return persistence.slots(playerId);
    }

    public String activeCharacterSlot(UUID playerId) {
        return persistence.activeSlot(playerId);
    }

    public boolean selectCharacter(Player player, String slot) {
        if (sessions.containsKey(player.getUniqueId())) {
            return false;
        }
        return persistence.selectSlot(player.getUniqueId(), slot);
    }

    /** Resumes a finalization journal created before a server crash. */
    public void recover(Player player) {
        for (String slot : characterSlots(player.getUniqueId())) {
            recover(player, slot);
        }
    }

    /** Resumes a finalization journal for one character slot. */
    private void recover(Player player, String slot) {
        UUID playerId = player.getUniqueId();
        CharacterRecord confirmed = persistence.loadConfirmed(playerId, slot).orElse(null);
        if (confirmed != null) {
            java.util.Optional<IndividualityEffectService.EffectPlan> editRecovery =
                    persistence.loadEditRecovery(playerId, slot);
            if (editRecovery.isPresent()) {
                player.sendMessage(org.bukkit.ChatColor.YELLOW
                        + "Restaurando a edição interrompida do personagem...");
                effects.applyPrepared(player, editRecovery.get()).whenComplete((ignored, error) ->
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (error != null) {
                                plugin.getLogger().log(java.util.logging.Level.SEVERE,
                                        "Não foi possível restaurar a edição de " + playerId + ".", error);
                                player.sendMessage(org.bukkit.ChatColor.RED
                                        + "A restauração da edição falhou; tente novamente mais tarde.");
                                return;
                            }
                            persistence.clearFinalization(playerId, slot);
                            player.sendMessage(org.bukkit.ChatColor.GREEN
                                    + "O personagem anterior foi restaurado com sucesso.");
                        }));
                return;
            }
            if (persistence.needsEquipmentDelivery(playerId, slot)) {
                giveRecoveredEquipment(player, confirmed.initialEquipment());
                persistence.markEquipmentDelivered(playerId, slot);
            }
            return;
        }
        CharacterPersistence.PendingFinalization pending = persistence.loadPendingFinalization(playerId, slot)
                .orElse(null);
        if (pending == null) {
            return;
        }
        player.sendMessage(org.bukkit.ChatColor.YELLOW
                + "Recuperando a finalização interrompida do personagem...");
        effects.applyPrepared(player, pending.plan()).whenComplete((applied, error) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (error != null) {
                        plugin.getLogger().log(java.util.logging.Level.SEVERE,
                                "Não foi possível recuperar a finalização de " + playerId + ".", error);
                        player.sendMessage(org.bukkit.ChatColor.RED
                                + "A recuperação falhou; o rascunho foi preservado para nova tentativa.");
                        return;
                    }
                    CreationProgress progress = pending.progress();
                    try {
                        persistence.saveConfirmed(playerId, slot, progress, new CharacterRecord(
                                true,
                                progress.raceId(),
                                progress.height(),
                                progress.characterName(),
                                progress.attributes(),
                                new ArrayList<>(progress.initialEquipment()),
                                new ArrayList<>(progress.individualities()),
                                applied.mmocoreBefore(),
                                applied.mmocoreAfter(),
                                applied.luckPermsNodes()
                        ), false);
                        giveRecoveredEquipment(player, progress.initialEquipment());
                        persistence.markEquipmentDelivered(playerId, slot);
                        player.sendMessage(org.bukkit.ChatColor.GREEN
                                + "Personagem recuperado com sucesso após a interrupção do servidor.");
                    } catch (RuntimeException exception) {
                        plugin.getLogger().log(java.util.logging.Level.SEVERE,
                                "Falha ao salvar a recuperação de " + playerId + ".", exception);
                        player.sendMessage(org.bukkit.ChatColor.RED
                                + "A recuperação falhou; tente novamente após reiniciar o servidor.");
                    }
                }));
    }

    private void giveRecoveredEquipment(Player player, java.util.Collection<String> equipmentIds) {
        for (String id : equipmentIds) {
            EquipmentDefinition definition = configuration.equipment(id);
            if (definition == null) {
                continue;
            }
            equipmentResolver.resolve(definition, player).ifPresent(item -> player.getInventory().addItem(item));
        }
    }

    private void finish(Player player, String slot, boolean editing) {
        UUID playerId = player.getUniqueId();
        persistence.loadConfirmed(playerId, slot).ifPresent(record -> Bukkit.getPluginManager().callEvent(
                new CharacterSavedEvent(player, CharacterData.from(playerId, record), editing)));
        end(playerId, SessionEndReason.COMPLETED);
    }

    public void tick() {
        for (CharacterCreationSession session : new ArrayList<>(sessions.values())) {
            session.tick();
        }
    }

    public void closeAll() {
        for (UUID uuid : new ArrayList<>(sessions.keySet())) {
            end(uuid, SessionEndReason.PLUGIN_DISABLE);
        }
    }
}
