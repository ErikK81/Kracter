package me.erikk.kracter.api;

import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired after a creation session is closed and its resources are restored. */
public final class CharacterCreationEndEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final UUID playerId;
    private final Player player;
    private final SessionEndReason reason;

    public CharacterCreationEndEvent(UUID playerId, Player player, SessionEndReason reason) {
        this.playerId = playerId;
        this.player = player;
        this.reason = reason;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    /** May be null when the player disconnected before the event was dispatched. */
    public Player getPlayer() {
        return player;
    }

    public SessionEndReason getReason() {
        return reason;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
