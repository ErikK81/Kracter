package me.erikk.kracter.ui.component;

import java.util.List;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class TextComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final String text;
    private boolean visible = true;

    public TextComponent(String id, int slot, String text) {
        this.id = id;
        this.slot = slot;
        this.text = text;
    }

    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }

    @Override
    public ItemStack item(UIContext context) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(TextUtil.component(context.resolve(text)));
        meta.lore(List.of());
        item.setItemMeta(meta);
        return item;
    }
}
