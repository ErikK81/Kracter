package me.erikk.kracter.ui.component;

import java.util.List;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class AttributeComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final String attribute;
    private final int max;
    private boolean visible = true;

    public AttributeComponent(String id, int slot, String attribute, int max) {
        this.id = id;
        this.slot = slot;
        this.attribute = attribute;
        this.max = max;
    }

    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }

    @Override
    public ItemStack item(UIContext context) {
        int value = context.number("attribute." + attribute);
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(TextUtil.component("&f" + attribute + " &e" + value + "&7/" + max));
        meta.lore(List.of(TextUtil.component("&7Clique para alterar")));
        item.setItemMeta(meta);
        return item;
    }
}
