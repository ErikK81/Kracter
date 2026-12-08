package me.erikk.kracter.race;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

/** GUI for choosing a height within the limits configured for the selected race. */
public final class HeightSelectionGUI {

    private final Player player;
    private final ConfigurationManager configuration;
    private final CreationProgress progress;
    private final Callbacks callbacks;
    private Inventory inventory;
    private boolean open;

    public HeightSelectionGUI(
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
        normalizeHeight();
        callbacks.onDraftChanged();
        inventory = Bukkit.createInventory(null, 54, Component.text(
                configuration.language().text("gui.height.title", "Altura")));
        open = true;
        refresh();
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!isThisInventory(event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 21) {
            adjust(-step(event));
        } else if (slot == 23) {
            adjust(step(event));
        } else if (slot == 48) {
            close();
            callbacks.onBack();
        } else if (slot == 49) {
            if (!isValid()) {
                player.sendActionBar(Component.text("A altura selecionada está fora dos limites da raça."));
                return;
            }
            close();
            callbacks.onContinue();
        }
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

    private void adjust(double amount) {
        ConfigurationManager.HeightSettings limits = limits();
        double value = progress.hasHeight() ? progress.height() : limits.defaultValue();
        value = Math.round((value + amount) * 100.0) / 100.0;
        progress.height(Math.max(limits.min(), Math.min(limits.max(), value)));
        callbacks.onDraftChanged();
        refresh();
    }

    private double step(InventoryClickEvent event) {
        return event.isShiftClick() ? 0.10 : 0.01;
    }

    private void normalizeHeight() {
        ConfigurationManager.HeightSettings limits = limits();
        if (!progress.hasHeight()) {
            progress.height(limits.defaultValue());
        } else {
            double value = Math.max(limits.min(), Math.min(limits.max(), progress.height()));
            progress.height(Math.round(value * 100.0) / 100.0);
        }
    }

    private boolean isValid() {
        ConfigurationManager.HeightSettings limits = limits();
        return progress.hasHeight()
                && progress.height() >= limits.min()
                && progress.height() <= limits.max();
    }

    private ConfigurationManager.HeightSettings limits() {
        return configuration.creation().heightForRace(progress.raceId());
    }

    private void refresh() {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }
        ConfigurationManager.HeightSettings limits = limits();
        inventory.setItem(4, item(Material.ARMOR_STAND, "&bAltura do personagem", List.of(
                "&7Raça: &f" + pretty(progress.raceId()),
                "&7Use os botões para ajustar a altura.",
                "&7Clique: 0.01 | Shift: 0.10 bloco"
        )));
        inventory.setItem(21, item(Material.RED_DYE, "&cDiminuir", List.of("&7-0.01 bloco", "&7Shift: -0.10")));
        inventory.setItem(22, item(Material.ARMOR_STAND,
                "&e" + format(progress.height()) + " blocos", List.of(
                        "&7Mínimo: &f" + format(limits.min()),
                        "&7Máximo: &f" + format(limits.max())
                )));
        inventory.setItem(23, item(Material.LIME_DYE, "&aAumentar", List.of("&7+0.01 bloco", "&7Shift: +0.10")));
        inventory.setItem(48, item(Material.BARRIER, "&cVoltar", List.of("&7Retorna à seleção de raça")));
        inventory.setItem(49, item(Material.EMERALD, "&aConfirmar", List.of(
                "&7Altura: &f" + format(progress.height()) + " blocos",
                "&eClique para confirmar"
        )));
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(TextUtil.color(name)));
        meta.lore(new ArrayList<>(lore.stream()
                .map(line -> Component.text(TextUtil.color(line))).toList()));
        item.setItemMeta(meta);
        return item;
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String pretty(String value) {
        if (value == null || value.isBlank()) {
            return "Não definida";
        }
        String label = value.replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(label.charAt(0)) + label.substring(1);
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
