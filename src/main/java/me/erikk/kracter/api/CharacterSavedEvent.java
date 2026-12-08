package me.erikk.kracter.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired after a character is persisted and its final effects succeed. */
public final class CharacterSavedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final CharacterData character;
    private final boolean editing;

    public CharacterSavedEvent(Player player, CharacterData character, boolean editing) {
        this.player = player;
        this.character = character;
        this.editing = editing;
    }

    public Player getPlayer() {
        return player;
    }

    public CharacterData getCharacter() {
        return character;
    }

    public boolean isEditing() {
        return editing;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
