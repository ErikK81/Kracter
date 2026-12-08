package me.erikk.kracter.ui.component;

import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.ui.input.UIInputAction;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ButtonComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final Material material;
    private final String text;
    private final UIInputAction action;
    private boolean visible = true;

    public ButtonComponent(String id, int slot, Material material, String text, UIInputAction action) {
        this.id = id;
        this.slot = slot;
        this.material = material;
        this.text = text;
        this.action = action;
    }

    public UIInputAction action() { return action; }
    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }

    @Override
    public ItemStack item(UIContext context) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(TextUtil.component(context.resolve(text)));
        item.setItemMeta(meta);
        return item;
    }
}
