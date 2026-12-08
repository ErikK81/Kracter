package me.erikk.kracter.ui.engine;

import java.io.File;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.ui.config.UIConfig;
import me.erikk.kracter.ui.config.UIConfigLoader;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.canvas.CanvasThemeConfigLoader;
import me.erikk.kracter.ui.canvas.CanvasThemeRegistry;
import me.erikk.kracter.ui.resourcepack.ResourcePackEngine;
import me.erikk.kracter.ui.resourcepack.ResourcePackValidation;
import java.nio.file.Path;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class UIManager {

    private final JavaPlugin plugin;
    private final UIEngine engine;
    private final CanvasThemeRegistry themes = new CanvasThemeRegistry();
    private final ResourcePackEngine resourcePack;
    private UIConfig configuration;

    public UIManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.resourcePack = new ResourcePackEngine(plugin.getLogger());
        this.engine = new UIEngine(resourcePack.glyphs());
        reload();
    }

    public void reload() {
        configuration = new UIConfigLoader(plugin.getLogger()).load(
                new File(plugin.getDataFolder(), "interfaces.yml"),
                new File(plugin.getDataFolder(), "canvas.yml"));
        engine.canvases().replace(configuration.canvases());
        themes.replace(new CanvasThemeConfigLoader().load(new File(plugin.getDataFolder(), "themes.yml")));
        resourcePack.reload(new File(plugin.getDataFolder(), "resource-pack.yml"), configuration.canvases());
    }

    public JavaPlugin plugin() { return plugin; }
    public UIEngine engine() { return engine; }
    public UIConfig configuration() { return configuration; }
    public UIStageConfig stage(CreationStage stage) { return configuration.stage(stage); }
    public UISession active(Player player) { return engine.active(player); }
    public UISession open(UIContext context) {
        // Close through the manager first so a native dialog is explicitly
        // dismissed before the next renderer sends its interface.
        if (engine.active(context.player()) != null) {
            close(context.player());
        }
        return engine.open(context);
    }
    public void close(Player player) {
        UISession session = engine.active(player);
        engine.close(player);
        // Keep this explicit as a lifecycle boundary. It is harmless when
        // DialogRenderer already closed the dialog, and it also handles a
        // stale/missing renderer-side handle without touching inventories.
        if (session != null
                && ("DIALOG".equalsIgnoreCase(session.renderer().type())
                || "CANVAS".equalsIgnoreCase(session.renderer().type()))) {
            player.closeDialog();
        }
    }
    public void closeAll() { engine.closeAll(); }
    public void registerRenderer(UIRenderer renderer) { engine.registerRenderer(renderer); }
    public void registerLayout(me.erikk.kracter.ui.layout.UILayout layout) { engine.registerLayout(layout); }
    public CanvasThemeRegistry themes() { return themes; }
    public ResourcePackEngine resourcePack() { return resourcePack; }
    public java.util.Map<String, me.erikk.kracter.ui.canvas.CanvasDefinition> canvases() { return configuration.canvases(); }
    public ResourcePackValidation validateResourcePack() { return resourcePack.validate(); }
    public Path exportResourcePack() throws java.io.IOException { return resourcePack.export(); }
}
