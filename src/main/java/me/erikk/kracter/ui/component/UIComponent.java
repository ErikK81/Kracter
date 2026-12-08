package me.erikk.kracter.ui.component;

import me.erikk.kracter.ui.engine.UIContext;
import org.bukkit.inventory.ItemStack;

public interface UIComponent {

    String id();

    int slot();

    boolean visible();

    void visible(boolean visible);

    ItemStack item(UIContext context);
}
