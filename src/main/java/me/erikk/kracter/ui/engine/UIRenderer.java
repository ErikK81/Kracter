package me.erikk.kracter.ui.engine;

import org.bukkit.event.inventory.InventoryClickEvent;

public interface UIRenderer {

    String type();

    void open(UISession session);

    void render(UISession session);

    default void click(UISession session, InventoryClickEvent event) {
    }

    void close(UISession session);
}
