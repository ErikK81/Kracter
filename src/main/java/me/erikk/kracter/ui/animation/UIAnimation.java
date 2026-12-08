package me.erikk.kracter.ui.animation;

public interface UIAnimation {

    AnimationType type();

    void start(int durationTicks);

    void stop();

    boolean running();
}
