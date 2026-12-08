package me.erikk.kracter.api;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.session.SessionManager;
import me.erikk.kracter.persistence.CharacterSlot;
import me.erikk.kracter.ui.engine.UIManager;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.layout.UILayout;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.ui.engine.UISession;
import org.bukkit.entity.Player;

/** Public, stable entry point for integrations with Kracter. */
public final class KracterAPI {

    private final SessionManager sessions;
    private final UIManager uiManager;

    public KracterAPI(SessionManager sessions) {
        this(sessions, null);
    }

    public KracterAPI(SessionManager sessions, UIManager uiManager) {
        this.sessions = sessions;
        this.uiManager = uiManager;
    }

    public Optional<CharacterData> getCharacter(UUID playerId) {
        return getCharacter(playerId, CharacterSlot.DEFAULT);
    }

    /** Gets a confirmed character from a named slot. */
    public Optional<CharacterData> getCharacter(UUID playerId, String slot) {
        return sessions.loadCharacter(playerId, slot).map(record -> CharacterData.from(playerId, record));
    }

    public Optional<CharacterData> getCharacter(Player player) {
        return getCharacter(player.getUniqueId());
    }

    public Optional<CharacterData> getCharacter(Player player, String slot) {
        return getCharacter(player.getUniqueId(), slot);
    }

    public Optional<String> getCharacterName(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::name);
    }

    public Optional<String> getCharacterName(Player player) {
        return getCharacterName(player.getUniqueId());
    }

    public Optional<String> getRace(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::race);
    }

    public Optional<String> getRace(Player player) {
        return getRace(player.getUniqueId());
    }

    public Map<String, Integer> getAttributes(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::attributes).orElseGet(Map::of);
    }

    public Map<String, Integer> getAttributes(Player player) {
        return getAttributes(player.getUniqueId());
    }

    public int getAttribute(UUID playerId, String attributeId) {
        if (attributeId == null) {
            return 0;
        }
        return getCharacter(playerId)
                .map(CharacterData::attributes)
                .map(attributes -> attributes.entrySet().stream()
                        .filter(entry -> entry.getKey().equalsIgnoreCase(attributeId))
                        .mapToInt(Map.Entry::getValue)
                        .findFirst()
                        .orElse(0))
                .orElse(0);
    }

    public int getAttribute(Player player, String attributeId) {
        return getAttribute(player.getUniqueId(), attributeId);
    }

    public List<String> getIndividualities(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::individualities).orElseGet(List::of);
    }

    public List<String> getIndividualities(Player player) {
        return getIndividualities(player.getUniqueId());
    }

    public boolean hasIndividuality(UUID playerId, String individualityId) {
        if (individualityId == null) {
            return false;
        }
        return getIndividualities(playerId).stream()
                .anyMatch(id -> id.equalsIgnoreCase(individualityId));
    }

    public boolean hasIndividuality(Player player, String individualityId) {
        return hasIndividuality(player.getUniqueId(), individualityId);
    }

    public List<String> getInitialEquipment(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::initialEquipment).orElseGet(List::of);
    }

    public List<String> getInitialEquipment(Player player) {
        return getInitialEquipment(player.getUniqueId());
    }

    public boolean hasInitialEquipment(UUID playerId, String equipmentId) {
        if (equipmentId == null) {
            return false;
        }
        return getInitialEquipment(playerId).stream()
                .anyMatch(id -> id.equalsIgnoreCase(equipmentId));
    }

    public boolean hasInitialEquipment(Player player, String equipmentId) {
        return hasInitialEquipment(player.getUniqueId(), equipmentId);
    }

    public Map<String, Integer> getMMOCoreBefore(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::mmocoreBefore).orElseGet(Map::of);
    }

    public Map<String, Integer> getMMOCoreBefore(Player player) {
        return getMMOCoreBefore(player.getUniqueId());
    }

    public Map<String, Integer> getMMOCoreAfter(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::mmocoreAfter).orElseGet(Map::of);
    }

    public Map<String, Integer> getMMOCoreAfter(Player player) {
        return getMMOCoreAfter(player.getUniqueId());
    }

    public Set<String> getLuckPermsNodes(UUID playerId) {
        return getCharacter(playerId).map(CharacterData::luckPermsNodes).orElseGet(Set::of);
    }

    public Set<String> getLuckPermsNodes(Player player) {
        return getLuckPermsNodes(player.getUniqueId());
    }

    public boolean hasCharacter(UUID playerId) {
        return sessions.hasConfirmedCharacter(playerId);
    }

    public boolean hasCharacter(UUID playerId, String slot) {
        return sessions.hasConfirmedCharacter(playerId, slot);
    }

    public boolean hasCharacter(Player player) {
        return hasCharacter(player.getUniqueId());
    }

    public boolean hasCharacter(Player player, String slot) {
        return hasCharacter(player.getUniqueId(), slot);
    }

    public Set<String> getCharacterSlots(UUID playerId) {
        return sessions.characterSlots(playerId);
    }

    public Set<String> getCharacterSlots(Player player) {
        return getCharacterSlots(player.getUniqueId());
    }

    public String getActiveCharacterSlot(UUID playerId) {
        return sessions.activeCharacterSlot(playerId);
    }

    public String getActiveCharacterSlot(Player player) {
        return getActiveCharacterSlot(player.getUniqueId());
    }

    public boolean isInCreation(UUID playerId) {
        return sessions.get(playerId) != null;
    }

    public boolean isInCreation(Player player) {
        return isInCreation(player.getUniqueId());
    }

    public Set<UUID> activeSessions() {
        return sessions.activeSessionIds();
    }

    public boolean startCreation(Player player) {
        return sessions.start(player);
    }

    public boolean startCreation(Player player, String slot) {
        return sessions.start(player, slot);
    }

    public boolean editCharacter(Player player) {
        return sessions.edit(player);
    }

    public boolean editCharacter(Player player, String slot) {
        return sessions.edit(player, slot);
    }

    public boolean exitCreation(UUID playerId) {
        return sessions.end(playerId);
    }

    public boolean exitCreation(Player player) {
        return exitCreation(player.getUniqueId());
    }

    public UIManager uiManager() {
        return uiManager;
    }

    public void registerRenderer(UIRenderer renderer) {
        requireUIManager().registerRenderer(renderer);
    }

    public void registerLayout(UILayout layout) {
        requireUIManager().registerLayout(layout);
    }

    public UISession openInterface(UIContext context) {
        return requireUIManager().open(context);
    }

    public void closeInterface(Player player) {
        requireUIManager().close(player);
    }

    public UISession activeInterface(Player player) {
        return requireUIManager().active(player);
    }

    private UIManager requireUIManager() {
        if (uiManager == null) {
            throw new IllegalStateException("Kracter UI Engine nao esta disponivel.");
        }
        return uiManager;
    }

}
