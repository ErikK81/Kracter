package me.erikk.kracter.ui.layout;

import java.util.ArrayList;
import java.util.List;
import me.erikk.kracter.ui.component.UIComponent;
import me.erikk.kracter.ui.engine.UIContext;

public final class VerticalLayout implements UILayout {

    @Override public String id() { return "VERTICAL"; }

    @Override
    public List<UIPlacement> place(UIContext context, List<UIComponent> components) {
        List<UIPlacement> result = new ArrayList<>();
        int index = 0;
        for (UIComponent component : components) {
            result.add(new UIPlacement(component, -1, 0, -index++ * 0.25, 0));
        }
        return result;
    }
}
