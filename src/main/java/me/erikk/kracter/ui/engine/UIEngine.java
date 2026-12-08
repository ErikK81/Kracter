package me.erikk.kracter.ui.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.erikk.kracter.ui.layout.GridLayout;
import me.erikk.kracter.ui.layout.UILayout;
import me.erikk.kracter.ui.layout.VerticalLayout;
import me.erikk.kracter.ui.layout.CarouselLayout;
import me.erikk.kracter.ui.layout.AttributeBarsLayout;
import me.erikk.kracter.ui.renderer.HologramRenderer;
import me.erikk.kracter.ui.renderer.InventoryRenderer;
import me.erikk.kracter.ui.renderer.AnvilRenderer;
import me.erikk.kracter.ui.renderer.DialogRenderer;
import me.erikk.kracter.ui.renderer.CanvasRenderer;
import me.erikk.kracter.ui.canvas.CanvasRegistry;
import me.erikk.kracter.ui.resourcepack.GlyphRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class UIEngine {

    private final Map<String, UIRenderer> renderers = new HashMap<>();
    private final Map<String, UILayout> layouts = new HashMap<>();
    private final Map<UUID, UISession> sessions = new HashMap<>();
    private final CanvasRegistry canvasRegistry = new CanvasRegistry();

    public UIEngine() {
        this(null);
    }

    public UIEngine(GlyphRegistry glyphRegistry) {
        registerRenderer(new InventoryRenderer());
        registerRenderer(new HologramRenderer());
        registerRenderer(new AnvilRenderer());
        DialogRenderer dialogRenderer = new DialogRenderer(glyphRegistry);
        registerRenderer(dialogRenderer);
        registerRenderer(new CanvasRenderer(dialogRenderer, canvasRegistry));
        registerLayout(new GridLayout());
        registerLayout(new VerticalLayout());
        registerLayout(new CarouselLayout());
        registerLayout(new AttributeBarsLayout());
    }

    public void registerRenderer(UIRenderer renderer) {
        renderers.put(renderer.type().toUpperCase(java.util.Locale.ROOT), renderer);
    }

    public void registerLayout(UILayout layout) {
        layouts.put(layout.id().toUpperCase(java.util.Locale.ROOT), layout);
    }

    public CanvasRegistry canvases() {
        return canvasRegistry;
    }

    public UILayout layout(String id) {
        return layouts.get(id.toUpperCase(java.util.Locale.ROOT));
    }

    public UISession open(UIContext context) {
        close(context.player().getUniqueId());
        UIRenderer renderer = renderers.get(context.configuration().type().name());
        if (renderer == null) {
            throw new IllegalArgumentException("Nenhum renderer UI registrado para " + context.configuration().type());
        }
        UISession session = new UISession(this, context.player().getUniqueId(), context, renderer);
        sessions.put(session.id(), session);
        session.open();
        return session;
    }

    public UISession active(Player player) {
        return sessions.get(player.getUniqueId());
    }

    public void handleInput(Player player, org.bukkit.Input input) {
        UISession session = active(player);
        if (session != null) session.handleInput(input);
    }

    public void handleInventoryClick(Player player, InventoryClickEvent event) {
        UISession session = active(player);
        if (session != null) session.handleClick(event);
    }

    public void close(Player player) {
        close(player.getUniqueId());
    }

    void close(UUID id) {
        UISession session = sessions.remove(id);
        if (session != null) session.closeFromEngine();
    }

    public void closeAll() {
        for (UUID id : java.util.List.copyOf(sessions.keySet())) close(id);
    }
}
