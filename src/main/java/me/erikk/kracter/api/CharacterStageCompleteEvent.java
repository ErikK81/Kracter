package me.erikk.kracter.api;

import me.erikk.kracter.creation.CreationStage;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired when a stage is completed in the draft. */
public final class CharacterStageCompleteEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final CreationStage stage;

    public CharacterStageCompleteEvent(Player player, CreationStage stage) {
        this.player = player;
        this.stage = stage;
    }

    public Player getPlayer() {
        return player;
    }

    public CreationStage getStage() {
        return stage;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
