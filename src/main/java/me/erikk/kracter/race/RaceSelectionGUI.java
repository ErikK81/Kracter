package me.erikk.kracter.race;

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

/** GUI for choosing the race of the current draft. */
public final class RaceSelectionGUI {

    private static final int PAGE_SIZE = 7;
    private static final int[] RACE_SLOTS = {10, 11, 12, 13, 14, 15, 16};

    private final Player player;
    private final ConfigurationManager configuration;
    private final CreationProgress progress;
    private final Callbacks callbacks;
    private final Map<Integer, Option> optionSlots = new HashMap<>();
    private Inventory inventory;
    private int page;
    private boolean open;

    public RaceSelectionGUI(
            Player player,
            ConfigurationManager configuration,
            CreationProgress progress,
            Callbacks callbacks
    ) {
        this.player = player;
        this.configuration = configuration;
        this.progress = progress;
        this.callbacks = callbacks;
    }

    public void open() {
        page = Math.max(0, Math.min(page, pageCount() - 1));
        inventory = Bukkit.createInventory(null, 54, Component.text(
                configuration.language().text("gui.race.title", "Raça")));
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
        if (rawSlot == 48) {
            close();
            callbacks.onBack();
            return;
        }
        if (rawSlot == 49) {
            if (progress.raceId() == null) {
                player.sendActionBar(Component.text("Selecione uma raça."));
                return;
            }
            close();
            callbacks.onContinue();
            return;
        }
        Option option = optionSlots.get(rawSlot);
        if (option == null) {
            return;
        }
        progress.raceId(option.id());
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
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }

        inventory.setItem(4, item(Material.PLAYER_HEAD, "&bRaça", List.of(
                "&7Escolha a raça para continuar.",
                "&7Página " + (page + 1) + "/" + pageCount()
        )));
        fillOptions(configuration.creation().races(), RACE_SLOTS);

        inventory.setItem(45, item(Material.ARROW, page == 0 ? "&8Página anterior" : "&ePágina anterior", List.of()));
        inventory.setItem(48, item(Material.BARRIER, "&cVoltar", List.of("&7Retorna ao painel principal")));
        inventory.setItem(49, item(Material.EMERALD, "&aConfirmar", List.of(
                "&7Raça: &f" + pretty(progress.raceId()),
                "&eClique para confirmar"
        )));
        inventory.setItem(53, item(Material.ARROW,
                page + 1 < pageCount() ? "&ePróxima página" : "&8Próxima página", List.of()));
    }

    private void fillOptions(List<String> ids, int[] slots) {
        int start = page * PAGE_SIZE;
        for (int index = 0; index < slots.length && start + index < ids.size(); index++) {
            String id = ids.get(start + index);
            int slot = slots[index];
            optionSlots.put(slot, new Option(id));
            boolean selected = id.equals(progress.raceId());
            inventory.setItem(slot, item(
                    Material.PLAYER_HEAD,
                    (selected ? "&a✓ " : "&f") + pretty(id),
                    List.of(selected ? "&aSelecionado" : "&7Clique para selecionar", "&8ID: " + id)
            ));
        }
    }

    private int pageCount() {
        int count = configuration.creation().races().size();
        return Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(TextUtil.color(name)));
        meta.lore(new ArrayList<>(lore.stream().map(line -> Component.text(TextUtil.color(line))).toList()));
        item.setItemMeta(meta);
        return item;
    }

    private String pretty(String value) {
        if (value == null || value.isBlank()) {
            return "Não definido";
        }
        String label = value.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }

    private boolean isThisInventory(Inventory candidate) {
        return open && inventory != null && inventory.equals(candidate);
    }

    private record Option(String id) {
    }

    public interface Callbacks {
        void onDraftChanged();

        void onBack();

        void onContinue();
    }
}
