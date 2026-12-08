package me.erikk.kracter.ui.renderer;

import me.erikk.kracter.ui.canvas.CanvasDefinition;
import me.erikk.kracter.ui.canvas.CanvasRegistry;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.engine.UISession;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Canvas visual layer backed by the native Paper Dialog API. */
public final class CanvasRenderer implements UIRenderer {

    private final DialogRenderer dialogRenderer;
    private final CanvasRegistry registry;

    public CanvasRenderer(DialogRenderer dialogRenderer, CanvasRegistry registry) {
        this.dialogRenderer = dialogRenderer;
        this.registry = registry;
    }

    @Override
    public String type() {
        return "CANVAS";
    }

    @Override
    public void open(UISession session) {
    }

    @Override
    public void render(UISession session) {
        CanvasDefinition canvas = registry.find(session.context().configuration().canvas().id());
        if (canvas != null) {
            UIStageConfig.CanvasSettings settings = session.context().configuration().canvas();
            canvas = new CanvasDefinition(
                    canvas.id(), settings.width(), settings.height(), canvas.layout(), canvas.columns(),
                    canvas.horizontalGap(), canvas.verticalGap(), canvas.padding(),
                    settings.strategy(), canvas.theme(), canvas.layers(), canvas.template(), canvas.parent(), canvas.variables());
        }
        dialogRenderer.renderCanvas(session, canvas);
    }

    @Override
    public void click(UISession session, InventoryClickEvent event) {
        dialogRenderer.click(session, event);
    }

    @Override
    public void close(UISession session) {
        dialogRenderer.close(session);
    }
}
