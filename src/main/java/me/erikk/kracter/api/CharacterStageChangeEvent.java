package me.erikk.kracter.api;

import me.erikk.kracter.creation.CreationStage;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired when the player opens a creation stage. */
public final class CharacterStageChangeEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final CreationStage previousStage;
    private final CreationStage stage;
    private final boolean editing;
    private boolean cancelled;

    public CharacterStageChangeEvent(
            Player player,
            CreationStage previousStage,
            CreationStage stage,
            boolean editing
    ) {
        this.player = player;
        this.previousStage = previousStage;
        this.stage = stage;
        this.editing = editing;
    }

    public Player getPlayer() {
        return player;
    }

    public CreationStage getPreviousStage() {
        return previousStage;
    }

    public CreationStage getStage() {
        return stage;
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
