package me.erikk.kracter.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Cancellable;

/** Fired before a creation or edition session is opened. */
public final class CharacterCreationStartEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final boolean editing;
    private boolean cancelled;

    public CharacterCreationStartEvent(Player player, boolean editing) {
        this.player = player;
        this.editing = editing;
    }

    public Player getPlayer() {
        return player;
    }

    public boolean isEditing() {
        return editing;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
