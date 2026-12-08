package me.erikk.kracter.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired after a confirmed character and its managed effects are removed. */
public final class CharacterDeletedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final CharacterData character;

    public CharacterDeletedEvent(Player player, CharacterData character) {
        this.player = player;
        this.character = character;
    }

    public Player getPlayer() {
        return player;
    }

    public CharacterData getCharacter() {
        return character;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
