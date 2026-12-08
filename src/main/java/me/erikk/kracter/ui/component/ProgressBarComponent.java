package me.erikk.kracter.ui.component;

import java.util.ArrayList;
import java.util.List;
import me.erikk.kracter.ui.engine.UIContext;
import me.erikk.kracter.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ProgressBarComponent implements UIComponent {

    private final String id;
    private final int slot;
    private final String source;
    private final String maxSource;
    private final int length;
    private boolean visible = true;

    public ProgressBarComponent(String id, int slot, String source, String maxSource, int length) {
        this.id = id;
        this.slot = slot;
        this.source = source;
        this.maxSource = maxSource;
        this.length = Math.max(1, length);
    }

    @Override public String id() { return id; }
    @Override public int slot() { return slot; }
    @Override public boolean visible() { return visible; }
    @Override public void visible(boolean visible) { this.visible = visible; }

    @Override
    public ItemStack item(UIContext context) {
        int current = context.number(source);
        int max = Math.max(1, context.number(maxSource));
        int filled = Math.min(length, Math.max(0, (int) Math.round((double) current / max * length)));
        String bar = "&b" + "|".repeat(filled) + "&7" + "|".repeat(length - filled);
        ItemStack item = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(TextUtil.component(bar + " &f" + current + "/" + max));
        meta.lore(new ArrayList<>(List.of(TextUtil.component("&7" + source))));
        item.setItemMeta(meta);
        return item;
    }
}
