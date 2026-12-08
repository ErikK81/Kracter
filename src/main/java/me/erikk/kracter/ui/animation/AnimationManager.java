package me.erikk.kracter.ui.animation;

import java.util.EnumMap;
import java.util.Map;

/** Keeps animation state independent from renderers. */
public final class AnimationManager {

    private final Map<AnimationType, AnimationState> states = new EnumMap<>(AnimationType.class);

    public void start(AnimationType type, int durationTicks) {
        stopAll();
        states.put(type, new AnimationState(Math.max(0, durationTicks), true));
    }

    public void stopAll() {
        states.replaceAll((type, state) -> new AnimationState(state.durationTicks(), false));
    }

    public boolean isRunning(AnimationType type) {
        return states.getOrDefault(type, new AnimationState(0, false)).running();
    }

    public record AnimationState(int durationTicks, boolean running) {
    }
}
