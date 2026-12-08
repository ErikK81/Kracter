package me.erikk.kracter.ui.renderer;

import java.util.HashMap;
import java.util.Map;
import me.erikk.kracter.ui.component.ButtonComponent;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.layout.UIPlacement;
import me.erikk.kracter.ui.layout.UILayout;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

public final class InventoryRenderer implements UIRenderer {

    private final Map<UISession, Inventory> inventories = new HashMap<>();
    private final Map<UISession, Map<Integer, UIComponent>> slots = new HashMap<>();

    @Override public String type() { return "INVENTORY"; }

    @Override
    public void open(UISession session) {
        Inventory inventory = Bukkit.createInventory(
                null,
                session.context().inventorySize(),
                Component.text(session.context().resolve("Kracter UI - {stage}"))
        );
        inventories.put(session, inventory);
        slots.put(session, new HashMap<>());
        session.context().player().openInventory(inventory);
    }

    @Override
    public void render(UISession session) {
        Inventory inventory = inventories.get(session);
        if (inventory == null) return;
        inventory.clear();
        Map<Integer, UIComponent> mapped = slots.computeIfAbsent(session, ignored -> new HashMap<>());
        mapped.clear();
        UILayout layout = session.engine().layout(session.context().configuration().layout().name());
        if (layout == null) return;
        for (UIPlacement placement : layout.place(session.context(), session.context().components())) {
            UIComponent component = placement.component();
            if (!component.visible() || placement.slot() < 0 || placement.slot() >= inventory.getSize()) continue;
            if (component.item(session.context()) == null) continue;
            inventory.setItem(placement.slot(), component.item(session.context()));
            mapped.put(placement.slot(), component);
        }
    }

    @Override
    public void click(UISession session, InventoryClickEvent event) {
        Inventory inventory = inventories.get(session);
        if (inventory == null || !inventory.equals(event.getView().getTopInventory())) return;
        event.setCancelled(true);
        UIComponent component = slots.getOrDefault(session, Map.of()).get(event.getRawSlot());
        if (component instanceof ButtonComponent button) {
            session.context().action(button.action());
        }
    }

    @Override
    public void close(UISession session) {
        Inventory inventory = inventories.remove(session);
        slots.remove(session);
        if (inventory != null && session.context().player().getOpenInventory().getTopInventory().equals(inventory)) {
            session.context().player().closeInventory();
        }
    }
}
