package me.erikk.kracter.ui.canvas;

import me.erikk.kracter.ui.engine.UIContext;
import net.kyori.adventure.text.Component;

/** Graphic-only compilation contract. Native Dialog buttons and inputs remain outside this layer. */
public interface CanvasGraphicCompiler {
    Component compile(CanvasDefinition canvas, UIContext context);
}
