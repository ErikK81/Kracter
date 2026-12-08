package me.erikk.kracter.attributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.ui.config.UIStageConfig;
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

/** Legacy inventory GUI enhanced with the configurable ATTRIBUTE_BARS layout. */
public final class AttributeGUI {

    private static final int PAGE_SIZE = 36;

    private final Player player;
    private final ConfigurationManager configuration;
    private final CreationProgress progress;
    private final Callbacks callbacks;
    private final UIStageConfig uiConfiguration;
    private final Map<Integer, String> optionSlots = new HashMap<>();
    private final Map<Integer, UIStageConfig.Preset> presetSlots = new HashMap<>();
    private Inventory inventory;
    private int page;
    private boolean open;

    public AttributeGUI(Player player, ConfigurationManager configuration, CreationProgress progress, Callbacks callbacks) {
        this(player, configuration, progress, callbacks, null);
    }

    public AttributeGUI(
            Player player,
            ConfigurationManager configuration,
            CreationProgress progress,
            Callbacks callbacks,
            UIStageConfig uiConfiguration
    ) {
        this.player = player;
        this.configuration = configuration;
        this.progress = progress;
        this.callbacks = callbacks;
        this.uiConfiguration = uiConfiguration;
    }

    public void open() {
        page = Math.max(0, Math.min(page, pageCount() - 1));
        inventory = Bukkit.createInventory(null, 54, Component.text(
                configuration.language().text("gui.attributes.title", "Atributos")));
        open = true;
        refresh();
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!isThisInventory(event.getView().getTopInventory())) return;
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
            progress.attributes().clear();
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
            String error = validate();
            if (error != null) {
                player.sendActionBar(Component.text(error, NamedTextColor.RED));
                return;
            }
            close();
            callbacks.onContinue();
            return;
        }
        UIStageConfig.Preset preset = presetSlots.get(rawSlot);
        if (preset != null) {
            applyPreset(preset);
            return;
        }

        String id = optionSlots.get(rawSlot);
        if (id == null) return;
        int amount = event.isShiftClick() ? attributeSettings().shiftMultiplier() : 1;
        int current = progress.attributes().getOrDefault(id, 0);
        if (event.isLeftClick()) {
            int maximum = maximum(id);
            int target = Math.min(maximum, current + amount);
            if (current >= maximum || !canAffordIncrease(id, current, target)) {
                player.sendActionBar(Component.text("Nao e possivel distribuir mais pontos aqui.", NamedTextColor.RED));
                return;
            }
            progress.attributes().put(id, target);
        } else if (event.isRightClick()) {
            progress.attributes().put(id, Math.max(0, current - amount));
        } else {
            return;
        }
        callbacks.onDraftChanged();
        refresh();
    }

    public void handleClose(InventoryCloseEvent event) {
        if (isThisInventory(event.getInventory())) open = false;
    }

    public void handleDrag(InventoryDragEvent event) {
        if (isThisInventory(event.getView().getTopInventory())) event.setCancelled(true);
    }

    public void close() {
        open = false;
        if (inventory != null && player.getOpenInventory().getTopInventory().equals(inventory)) {
            player.closeInventory();
        }
    }

    public boolean isOpen() { return open; }

    private void refresh() {
        optionSlots.clear();
        presetSlots.clear();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of()));
        }

        UIStageConfig.AttributeSettings settings = attributeSettings();
        List<String> header = new ArrayList<>(List.of(
                "&7Clique esquerdo: &a+1",
                "&7Clique direito: &c-1",
                "&7Shift: altera " + settings.shiftMultiplier() + " pontos"
        ));
        if (settings.showRemainingPoints()) header.add("&fRestantes: &e" + remainingPoints());
        inventory.setItem(46, item(Material.BOOK, "&bDistribuicao de atributos", header));

        List<String> attributes = configuration.creation().attributes();
        int start = page * PAGE_SIZE;
        int end = Math.min(attributes.size(), start + PAGE_SIZE);
        for (int index = start; index < end; index++) {
            int slot = index - start;
            String id = attributes.get(index);
            optionSlots.put(slot, id);
            int value = progress.attributes().getOrDefault(id, 0);
            Integer limit = configuration.creation().attributeLimits().get(id);
            String limitText = limit == null ? "sem limite individual" : "limite: " + limit;
            inventory.setItem(slot, attributeItem(id, value, limitText, settings));
        }

        if (!settings.presets().isEmpty()) {
            int slot = 36;
            for (UIStageConfig.Preset preset : settings.presets()) {
                if (slot >= 45) break;
                presetSlots.put(slot, preset);
                inventory.setItem(slot, item(Material.BOOK, "&d" + preset.name(), List.of(
                        "&7Aplicar preset de atributos", "&8" + preset.attributes())));
                slot++;
            }
        }

        inventory.setItem(45, item(Material.ARROW, page == 0 ? "&8Pagina anterior" : "&ePagina anterior", List.of()));
        inventory.setItem(47, item(Material.BARRIER, "&cLimpar pontos", List.of("&7Zera a distribuicao atual")));
        inventory.setItem(48, item(Material.BARRIER, "&cVoltar", List.of("&7Retorna a etapa anterior")));
        inventory.setItem(49, item(Material.EMERALD, "&aConfirmar", List.of("&7Confirma a distribuicao")));
        inventory.setItem(53, item(Material.ARROW,
                page + 1 < pageCount() ? "&eProxima pagina" : "&8Proxima pagina", List.of()));
    }

    private ItemStack attributeItem(String id, int value, String limitText, UIStageConfig.AttributeSettings settings) {
        List<String> lore = new ArrayList<>(List.of(
                "&7Valor atual: &e" + value,
                "&7" + limitText,
                "",
                "&aEsquerdo +1 &7| &cDireito -1"
        ));
        if (settings.showProgressBars()) {
            int length = settings.progressLength();
            int filled = Math.min(length, (int) Math.round((double) value / Math.max(1, maximum(id)) * length));
            String character = settings.progressCharacter();
            lore.add("&b" + character.repeat(filled) + "&7" + character.repeat(Math.max(0, length - filled)));
        }
        if (settings.showPreview()) lore.add("&7Pre-visualizacao final: &f" + value);
        return item(Material.PAPER, "&f" + pretty(id), lore);
    }

    private String validate() {
        if (usedPoints() != configuration.creation().attributePoints()) {
            return "Distribua exatamente " + configuration.creation().attributePoints() + " pontos.";
        }
        for (var entry : progress.attributes().entrySet()) {
            if (!configuration.creation().attributes().contains(entry.getKey())) {
                return "Atributo nao disponivel: " + entry.getKey();
            }
            if (entry.getValue() < 0 || entry.getValue() > maximum(entry.getKey())) {
                return "O atributo " + entry.getKey() + " excede o limite permitido.";
            }
        }
        return null;
    }

    private void applyPreset(UIStageConfig.Preset preset) {
        Map<String, Integer> candidate = new HashMap<>();
        for (String id : configuration.creation().attributes()) {
            candidate.put(id, Math.max(0, preset.attributes().getOrDefault(id, 0)));
        }
        if (spent(candidate) != configuration.creation().attributePoints()
                || candidate.entrySet().stream().anyMatch(entry -> entry.getValue() > maximum(entry.getKey()))) {
            player.sendActionBar(Component.text("Preset invalido para o orcamento ou limites atuais.", NamedTextColor.RED));
            return;
        }
        progress.attributes().clear();
        progress.attributes().putAll(candidate);
        callbacks.onDraftChanged();
        refresh();
    }

    private boolean canAffordIncrease(String id, int current, int target) {
        Map<String, Integer> candidate = new HashMap<>(progress.attributes());
        candidate.put(id, target);
        return spent(candidate) <= configuration.creation().attributePoints();
    }

    private int usedPoints() { return spent(progress.attributes()); }

    private int spent(Map<String, Integer> values) {
        if (!attributeSettings().progressiveCosts()) {
            return values.values().stream().mapToInt(Integer::intValue).sum();
        }
        int total = 0;
        for (int value : values.values()) {
            for (int level = 1; level <= value; level++) total += costForLevel(level);
        }
        return total;
    }

    private int remainingPoints() { return Math.max(0, configuration.creation().attributePoints() - usedPoints()); }

    private int costForLevel(int level) {
        for (UIStageConfig.CostRange range : attributeSettings().costRanges()) {
            if (level >= range.min() && level <= range.max()) return range.cost();
        }
        return 1;
    }

    private UIStageConfig.AttributeSettings attributeSettings() {
        return uiConfiguration == null
                ? new UIStageConfig.AttributeSettings(6, true, false, false, "|", 10, 5, List.of(), false, List.of())
                : uiConfiguration.attributes();
    }

    private int maximum(String id) {
        return configuration.creation().attributeLimits().getOrDefault(id, configuration.creation().attributePoints());
    }

    private int pageCount() {
        return Math.max(1, (configuration.creation().attributes().size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private String pretty(String value) {
        String label = value.replace('_', ' ').replace('-', ' ');
        return label.isBlank() ? value : Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(TextUtil.color(name)));
        meta.lore(new ArrayList<>(lore.stream().map(line -> Component.text(TextUtil.color(line))).toList()));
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
