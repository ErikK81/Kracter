package me.erikk.kracter.ui.component;

import me.erikk.kracter.ui.engine.UIContext;
import org.bukkit.inventory.ItemStack;

public final class ItemComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final ItemStack source;
    private boolean visible = true;

    public ItemComponent(String id, int slot, ItemStack source) {
        this.id = id;
        this.slot = slot;
        this.source = source == null ? null : source.clone();
    }

    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }
    @Override public ItemStack item(UIContext context) { return source == null ? null : source.clone(); }
}
