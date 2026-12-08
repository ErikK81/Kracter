package me.erikk.kracter.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired before a configured finalization command is dispatched. */
public final class CharacterFinalizationCommandEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final CommandExecutor executor;
    private String command;
    private boolean cancelled;

    public CharacterFinalizationCommandEvent(Player player, String command, CommandExecutor executor) {
        this.player = player;
        this.command = command;
        this.executor = executor;
    }

    public Player getPlayer() {
        return player;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public CommandExecutor getExecutor() {
        return executor;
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

    public enum CommandExecutor {
        PLAYER,
        CONSOLE
    }
}
