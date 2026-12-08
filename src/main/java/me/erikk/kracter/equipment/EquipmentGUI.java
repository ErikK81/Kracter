package me.erikk.kracter.equipment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

/** GUI for selecting optional starter equipment before final confirmation. */
public final class EquipmentGUI {

    private static final int PAGE_SIZE = 36;

    private final Player player;
    private final ConfigurationManager configuration;
    private final EquipmentResolver resolver;
    private final CreationProgress progress;
    private final Callbacks callbacks;
    private final Map<Integer, String> optionSlots = new HashMap<>();
    private Inventory inventory;
    private int page;
    private boolean open;

    public EquipmentGUI(
            JavaPlugin plugin,
            Player player,
            ConfigurationManager configuration,
            CreationProgress progress,
            Callbacks callbacks
    ) {
        this.player = player;
        this.configuration = configuration;
        this.resolver = new EquipmentResolver(plugin);
        this.progress = progress;
        this.callbacks = callbacks;
    }

    public void open() {
        java.util.Set<String> normalized = new java.util.LinkedHashSet<>();
        for (String id : progress.initialEquipment()) {
            EquipmentDefinition definition = configuration.equipment(id);
            if (definition != null) {
                normalized.add(definition.id());
            }
        }
        progress.initialEquipment().clear();
        progress.initialEquipment().addAll(normalized);
        page = Math.max(0, Math.min(page, pageCount() - 1));
        inventory = Bukkit.createInventory(null, 54, Component.text(
                lang("gui.equipment.title", "Equipamentos iniciais")));
        open = true;
        refresh();
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!isThisInventory(event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        int rawSlot = event.getRawSlot();
        if (rawSlot == 45 && page > 0) {
            page--;
            refresh();
            return;
        }
        if (rawSlot == 53 && page + 1 < pageCount()) {
            page++;
            refresh();
            return;
        }
        if (rawSlot == 47) {
            progress.initialEquipment().clear();
            callbacks.onDraftChanged();
            refresh();
            return;
        }
        if (rawSlot == 48) {
            close();
            callbacks.onBack();
            return;
        }
        if (rawSlot == 49) {
            close();
            callbacks.onContinue();
            return;
        }
        String id = optionSlots.get(rawSlot);
        if (id == null) {
            return;
        }
        if (!progress.initialEquipment().add(id)) {
            progress.initialEquipment().remove(id);
        }
        callbacks.onDraftChanged();
        refresh();
    }

    public void handleClose(InventoryCloseEvent event) {
        if (isThisInventory(event.getInventory())) {
            open = false;
        }
    }

    public void handleDrag(InventoryDragEvent event) {
        if (isThisInventory(event.getView().getTopInventory())) {
            event.setCancelled(true);
        }
    }

    public void close() {
        open = false;
        if (inventory != null && player.getOpenInventory().getTopInventory().equals(inventory)) {
            player.closeInventory();
        }
    }

    public boolean isOpen() {
        return open;
    }

    private void refresh() {
        optionSlots.clear();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, simpleItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }

        List<EquipmentDefinition> options = available();
        int start = page * PAGE_SIZE;
        int end = Math.min(options.size(), start + PAGE_SIZE);
        for (int index = start; index < end; index++) {
            int slot = index - start;
            EquipmentDefinition definition = options.get(index);
            boolean selected = progress.initialEquipment().contains(definition.id());
            optionSlots.put(slot, definition.id());
            inventory.setItem(slot, displayItem(definition, selected));
        }

        inventory.setItem(40, simpleItem(Material.CHEST, lang("gui.equipment.header", "&bEquipamentos iniciais"),
                List.of(
                        lang("gui.equipment.header-lore.0", "&7Escolha os itens que receberá"),
                        lang("gui.equipment.header-lore.1", "&7quando confirmar o personagem."),
                        lang("gui.equipment.header-lore.2", "&fSelecionados: &e" + progress.initialEquipment().size())
                )));
        inventory.setItem(45, simpleItem(Material.ARROW,
                page == 0 ? "&8" + lang("gui.equipment.previous", "Página anterior")
                        : lang("gui.equipment.previous", "&ePágina anterior"), List.of()));
        inventory.setItem(47, simpleItem(Material.BARRIER, lang("gui.equipment.clear", "&cLimpar seleção"), List.of()));
        inventory.setItem(48, simpleItem(Material.BARRIER, lang("gui.equipment.back", "&cVoltar"),
                List.of(lang("gui.equipment.back-lore", "&7Retorna aos atributos"))));
        inventory.setItem(49, simpleItem(Material.EMERALD, lang("gui.equipment.continue", "&aConfirmar"),
                List.of(lang("gui.equipment.continue-lore", "&7Confirma os equipamentos"))));
        inventory.setItem(53, simpleItem(Material.ARROW,
                page + 1 < pageCount() ? lang("gui.equipment.next", "&ePróxima página")
                        : "&8" + lang("gui.equipment.next", "Próxima página"), List.of()));
    }

    private ItemStack displayItem(EquipmentDefinition definition, boolean selected) {
        ItemStack display = resolver.resolve(definition, player).orElseGet(() -> new ItemStack(Material.BARRIER));
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }
        if (!meta.hasDisplayName()) {
            meta.displayName(Component.text(TextUtil.color("&f" + pretty(definition.id()))));
        }
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(Component.text(TextUtil.color(selected
                ? lang("gui.equipment.selected", "&aSelecionado")
                : lang("gui.equipment.select", "&7Clique para selecionar"))));
        lore.add(Component.text(TextUtil.color(lang("gui.equipment.material", "&8ID: {id}")
                .replace("{id}", definition.id()))));
        meta.lore(lore);
        display.setItemMeta(meta);
        return display;
    }

    private List<EquipmentDefinition> available() {
        return configuration.equipmentDefinitions().values().stream().toList();
    }

    private int pageCount() {
        return Math.max(1, (available().size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private String pretty(String value) {
        String label = value.replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        return label.isBlank() ? value : Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }

    private String lang(String path, String fallback) {
        return configuration.language().text(path, fallback);
    }

    private ItemStack simpleItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material == null ? Material.BARRIER : material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(TextUtil.color(name)));
        meta.lore(new ArrayList<>(lore.stream()
                .map(line -> Component.text(TextUtil.color(line))).toList()));
        item.setItemMeta(meta);
        return item;
    }

    private boolean isThisInventory(Inventory candidate) {
        return open && inventory != null && inventory.equals(candidate);
    }

    public interface Callbacks {
        void onDraftChanged();

        void onBack();

        void onContinue();
    }
}
