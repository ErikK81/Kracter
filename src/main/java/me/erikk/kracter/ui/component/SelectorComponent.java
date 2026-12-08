package me.erikk.kracter.ui.component;

import java.util.List;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.ui.input.UIInputAction;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class SelectorComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final List<UIOption> options;
    private final UIInputAction action;
    private boolean visible = true;

    public SelectorComponent(String id, int slot, List<UIOption> options, UIInputAction action) {
        this.id = id;
        this.slot = slot;
        this.options = List.copyOf(options);
        this.action = action;
    }

    public List<UIOption> options() { return options; }
    public UIInputAction action() { return action; }
    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }

    @Override
    public ItemStack item(UIContext context) {
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(TextUtil.component("&b" + id));
        int count = options.isEmpty() ? context.options().size() : options.size();
        meta.lore(List.of(TextUtil.component("&7Opcoes disponiveis: " + count)));
        item.setItemMeta(meta);
        return item;
    }
}
