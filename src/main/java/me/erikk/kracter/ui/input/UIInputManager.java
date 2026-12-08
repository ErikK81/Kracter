package me.erikk.kracter.ui.input;

import java.util.EnumSet;
import java.util.Set;
import me.erikk.kracter.ui.config.UIStageConfig;
import org.bukkit.Input;

/** Translates the subset of input exposed by Paper into abstract UI actions. */
public final class UIInputManager {

    public Set<UIInputAction> actions(Input input, UIStageConfig.Controls controls) {
        Set<UIInputAction> actions = EnumSet.noneOf(UIInputAction.class);
        if (input.isForward()) addFirstBound(actions, controls, "W",
                UIInputAction.PREVIOUS, UIInputAction.LEFT, UIInputAction.RIGHT);
        if (input.isBackward()) addFirstBound(actions, controls, "S",
                UIInputAction.NEXT, UIInputAction.LEFT, UIInputAction.RIGHT);
        if (input.isLeft()) addFirstBound(actions, controls, "A",
                UIInputAction.PREVIOUS, UIInputAction.LEFT, UIInputAction.RIGHT);
        if (input.isRight()) addFirstBound(actions, controls, "D",
                UIInputAction.NEXT, UIInputAction.RIGHT, UIInputAction.LEFT);
        if (input.isJump()) addFirstBound(actions, controls, "SPACE", UIInputAction.CONFIRM);
        if (input.isSneak()) addFirstBound(actions, controls, "SHIFT", UIInputAction.BACK);
        return actions;
    }

    private void addFirstBound(
            Set<UIInputAction> actions,
            UIStageConfig.Controls controls,
            String physicalKey,
            UIInputAction... candidates
    ) {
        for (UIInputAction candidate : candidates) {
            if (physicalKey.equalsIgnoreCase(controls.key(candidate, defaultKey(candidate)))) {
                actions.add(candidate);
                return;
            }
        }
    }

    private String defaultKey(UIInputAction action) {
        return switch (action) {
            case PREVIOUS -> "W";
            case NEXT -> "S";
            case LEFT -> "A";
            case RIGHT -> "D";
            case CONFIRM -> "SPACE";
            case BACK -> "SHIFT";
            default -> "";
        };
    }
}
