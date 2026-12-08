package me.erikk.kracter.ui.layout;

import java.util.List;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.engine.UIContext;

public interface UILayout {

    String id();

    List<UIPlacement> place(UIContext context, List<UIComponent> components);
}
