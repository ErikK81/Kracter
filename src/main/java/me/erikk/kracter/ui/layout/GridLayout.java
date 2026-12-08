package me.erikk.kracter.ui.layout;

import java.util.ArrayList;
import java.util.List;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.engine.UIContext;

public final class GridLayout implements UILayout {

    @Override public String id() { return "GRID"; }

    @Override
    public List<UIPlacement> place(UIContext context, List<UIComponent> components) {
        List<UIPlacement> result = new ArrayList<>();
        int fallback = 0;
        for (UIComponent component : components) {
            int slot = component.slot() < 0 ? fallback++ : component.slot();
            result.add(new UIPlacement(component, slot, slot % 9, slot / 9, 0));
        }
        return result;
    }
}
