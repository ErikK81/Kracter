package me.erikk.kracter.ui.layout;

import java.util.ArrayList;
import java.util.List;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.engine.UIContext;

public final class CarouselLayout implements UILayout {

    @Override public String id() { return "CAROUSEL"; }

    @Override
    public List<UIPlacement> place(UIContext context, List<UIComponent> components) {
        List<UIPlacement> result = new ArrayList<>();
        int index = 0;
        for (UIComponent component : components) {
            result.add(new UIPlacement(component, -1, (index++ - (components.size() - 1) / 2.0) * 0.8, 0, 0));
        }
        return result;
    }
}
