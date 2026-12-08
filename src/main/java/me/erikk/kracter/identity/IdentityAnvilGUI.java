package me.erikk.kracter.identity;

import java.util.List;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.config.LanguageManager;
import me.erikk.kracter.creation.CreationProgress;
import me.erikk.kracter.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Native Paper anvil input for the identity stage. */
@SuppressWarnings({"deprecation", "removal"})
public final class IdentityAnvilGUI {

    private final Player player;
    private final CreationProgress progress;
    private final ConfigurationManager.IdentitySettings settings;
    private final LanguageManager language;
    private final Callbacks callbacks;
    private Inventory inventory;
    private boolean open;

    public IdentityAnvilGUI(
            Player player,
            CreationProgress progress,
            ConfigurationManager.IdentitySettings settings,
            LanguageManager language,
            Callbacks callbacks
    ) {
        this.player = player;
        this.progress = progress;
        this.settings = settings;
        this.language = language;
        this.callbacks = callbacks;
    }

    public void open() {
        if (open) {
            return;
        }
        InventoryView view = player.openAnvil(player.getLocation(), true);
        if (view == null || !(view.getTopInventory() instanceof AnvilInventory anvil)) {
            player.sendActionBar(Component.text(
                    language.text("gui.identity.open-failed", "Não foi possível abrir a bigorna."),
                    NamedTextColor.RED));
            return;
        }
        inventory = anvil;
        anvil.setRepairCostAmount(0);
        anvil.setMaximumRepairCost(40);
        anvil.setFirstItem(nameItem(progress.characterName()));
        open = true;
        player.updateInventory();
    }

    public void handleClick(InventoryClickEvent event) {
        if (!isThisInventory(event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() != 2) {
            return;
        }
        String name = normalizeName(resultName(event.getCurrentItem()));
        if (!isValidName(name)) {
            player.sendActionBar(Component.text(
                    language.text("gui.identity.invalid-name",
                            "Nome invalido: use de {min} a {max} caracteres.",
                            java.util.Map.of("min", settings.minLength(), "max", settings.maxLength())),
                    NamedTextColor.RED));
            return;
        }
        progress.characterName(name);
        clearAnvilItems();
        event.setCurrentItem(null);
        event.setCursor(null);
        close();
        callbacks.onNameConfirmed(name);
    }

    public void handleClose(InventoryCloseEvent event) {
        if (isThisInventory(event.getInventory())) {
            clearAnvilItems();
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
        clearAnvilItems();
        if (inventory != null && player.getOpenInventory().getTopInventory().equals(inventory)) {
            player.closeInventory();
        }
    }

    public boolean isOpen() {
        return open;
    }

    private ItemStack nameItem(String name) {
        ItemStack item = new ItemStack(Material.NAME_TAG);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name == null || name.isBlank()
                ? language.text("gui.identity.item-name", "Nome") : name));
        meta.lore(List.of(Component.text(TextUtil.color(
                language.text("gui.identity.item-lore", "&7Digite o nome no campo acima.")))));
        item.setItemMeta(meta);
        return item;
    }

    private String resultName(ItemStack result) {
        if (result == null || result.getType().isAir()) {
            return null;
        }
        ItemMeta meta = result.getItemMeta();
        if (meta == null) {
            return null;
        }
        if (meta.hasDisplayName()) {
            return ChatColor.stripColor(meta.getDisplayName());
        }
        if (meta.hasItemName()) {
            return meta.getItemName();
        }
        return null;
    }

    private String normalizeName(String name) {
        if (name == null) {
            return null;
        }
        return ChatColor.stripColor(name).replace('\u00A0', ' ').strip();
    }

    private boolean isValidName(String name) {
        return name != null
                && !name.isBlank()
                && name.length() >= settings.minLength()
                && name.length() <= settings.maxLength()
                && name.matches(settings.allowedPattern());
    }

    private boolean isThisInventory(Inventory candidate) {
        return open && inventory != null && inventory.equals(candidate);
    }

    private void clearAnvilItems() {
        if (inventory instanceof AnvilInventory anvil) {
            anvil.setItem(0, null);
            anvil.setItem(1, null);
            anvil.setItem(2, null);
        }
    }

    public interface Callbacks {
        void onNameConfirmed(String name);
    }
}
