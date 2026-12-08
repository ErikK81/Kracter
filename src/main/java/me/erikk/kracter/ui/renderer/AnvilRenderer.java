package me.erikk.kracter.ui.renderer;

import java.util.HashMap;
import java.util.Map;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.input.UIInputAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.InventoryView;

/** Native anvil renderer for integrations that need an anvil input surface. */
public final class AnvilRenderer implements UIRenderer {

    private final Map<UISession, AnvilInventory> inventories = new HashMap<>();

    @Override public String type() { return "ANVIL"; }

    @Override
    public void open(UISession session) {
        InventoryView view = session.context().player().openAnvil(
                session.context().player().getLocation(), true);
        if (view != null && view.getTopInventory() instanceof AnvilInventory anvil) {
            inventories.put(session, anvil);
        }
    }

    @Override
    public void render(UISession session) {
        // The stage-specific identity GUI owns the input item and validation.
        // This renderer intentionally exposes only the native surface to API users.
    }

    @Override
    public void click(UISession session, InventoryClickEvent event) {
        AnvilInventory anvil = inventories.get(session);
        if (anvil == null || !anvil.equals(event.getView().getTopInventory())) return;
        event.setCancelled(true);
        if (event.getRawSlot() == 2) session.handleAction(UIInputAction.CONFIRM);
    }

    @Override
    public void close(UISession session) {
        AnvilInventory anvil = inventories.remove(session);
        if (anvil != null) {
            anvil.setItem(0, null);
            anvil.setItem(1, null);
            anvil.setItem(2, null);
            if (session.context().player().getOpenInventory().getTopInventory().equals(anvil)) {
                session.context().player().closeInventory();
            }
        }
    }
}
