package me.erikk.kracter.individuality;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.config.LanguageManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Paginated inventory for choosing and reviewing individualities. */
public final class IndividualityGUI {

    private final Player player;
    private final IndividualityManager manager;
    private final LanguageManager language;
    private final CreationProgress progress;
    private final Callbacks callbacks;
    private Inventory inventory;
    private final Map<Integer, String> optionSlots = new HashMap<>();
    private int page;
    private boolean open;

    public IndividualityGUI(
            Player player,
            IndividualityManager manager,
            CreationProgress progress,
            LanguageManager language,
            Callbacks callbacks
    ) {
        this.player = player;
        this.manager = manager;
        this.progress = progress;
        this.language = language;
        this.callbacks = callbacks;
    }

    public void open() {
        page = Math.max(0, Math.min(page, pageCount() - 1));
        inventory = Bukkit.createInventory(null, manager.guiSettings().size(),
                Component.text(language.text("gui.individualities.title", manager.guiSettings().title())));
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
        int previousSlot = inventory.getSize() - 9;
        int backSlot = inventory.getSize() - 6;
        int nextSlot = inventory.getSize() - 1;
        if (rawSlot == previousSlot && page > 0) {
            page--;
            refresh();
            return;
        }
        if (rawSlot == nextSlot && page + 1 < pageCount()) {
            page++;
            refresh();
            return;
        }
        if (rawSlot == backSlot) {
            close();
            callbacks.onBack();
            return;
        }
        if (rawSlot == inventory.getSize() - 5) {
            IndividualityRequirementValidator.Validation validation = manager.validator().validateAll(
                    player, progress.raceId(), progress.individualities()
            );
            if (!validation.valid()) {
                player.sendActionBar(Component.text(validation.message(), NamedTextColor.RED));
                return;
            }
            close();
            callbacks.onContinue();
            return;
        }
        String id = optionSlots.get(rawSlot);
        if (id == null) {
            return;
        }
        IndividualityManager.SelectionResult result = manager.toggle(
                player, progress.raceId(), progress.individualities(), id
        );
        player.sendActionBar(Component.text(result.message(), result.valid() ? NamedTextColor.GREEN : NamedTextColor.RED));
        if (result.valid()) {
            callbacks.onDraftChanged();
            refresh();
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

    private void refresh() {
        if (inventory == null) {
            return;
        }
        optionSlots.clear();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }

        List<IndividualityDefinition> definitions = new ArrayList<>(manager.all());
        int start = page * contentSize();
        int end = Math.min(definitions.size(), start + contentSize());
        List<Integer> freeSlots = contentSlots();
        for (int index = start; index < end; index++) {
            IndividualityDefinition definition = definitions.get(index);
            int slot = chooseSlot(definition, freeSlots);
            if (slot < 0) {
                continue;
            }
            freeSlots.remove(Integer.valueOf(slot));
            optionSlots.put(slot, definition.id());
            boolean selected = progress.individualities().contains(definition.id());
            IndividualityRequirementValidator.Validation requirement = manager.validator().validate(
                    definition, player, progress.raceId(), new java.util.HashSet<>(progress.individualities())
            );
            List<String> lore = new ArrayList<>(definition.description());
            lore.add("");
            lore.add(selected ? "&aSelecionada - clique para remover" : "&eClique para selecionar");
            if (!definition.enabled()) {
                lore.add("&cDesabilitada");
            } else if (!selected && !requirement.valid()) {
                lore.add("&cBloqueada: " + requirement.message());
            }
            lore.add("&7Efeitos MMOCore: " + definition.mmocoreAttributeBonuses().size());
            inventory.setItem(slot, item(definition.material(),
                    (selected ? "&a✔ " : "&f") + definition.name(), lore));
        }

        int previousSlot = inventory.getSize() - 9;
        int backSlot = inventory.getSize() - 6;
        int nextSlot = inventory.getSize() - 1;
        inventory.setItem(previousSlot, item(Material.ARROW, page == 0 ? "&8Página anterior" : "&ePágina anterior", List.of()));
        inventory.setItem(backSlot, item(Material.BARRIER, "&cVoltar", List.of("&7Retorna à etapa anterior")));
        inventory.setItem(nextSlot, item(Material.ARROW,
                page + 1 < pageCount() ? "&ePróxima página" : "&8Próxima página", List.of()));
        inventory.setItem(inventory.getSize() - 5,
                item(Material.EMERALD, "&aConfirmar", List.of(
                        "&7Selecionadas: &f" + progress.individualities().size()
                                + "&7/&f" + manager.guiSettings().maximum(),
                        "&eClique para confirmar"
                )));
    }

    private int chooseSlot(IndividualityDefinition definition, List<Integer> freeSlots) {
        if (definition.slot() >= 0 && freeSlots.contains(definition.slot())) {
            return definition.slot();
        }
        return freeSlots.isEmpty() ? -1 : freeSlots.get(0);
    }

    private List<Integer> contentSlots() {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSize() - 9; slot++) {
            slots.add(slot);
        }
        return slots;
    }

    private int contentSize() {
        return manager.guiSettings().size() - 9;
    }

    private int pageCount() {
        return Math.max(1, (manager.all().size() + contentSize() - 1) / contentSize());
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(TextUtil.color(name)));
        meta.lore(lore.stream().map(line -> Component.text(TextUtil.color(line))).toList());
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
