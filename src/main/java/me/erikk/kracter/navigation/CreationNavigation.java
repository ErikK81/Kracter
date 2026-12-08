package me.erikk.kracter.navigation;

import me.erikk.kracter.creation.CreationStage;

/** Common navigation contract shared by the scoreboard and hologram panels. */
public interface CreationNavigation {

    void open();

    void selectNext();

    void selectPrevious();

    void setUnlockedThrough(CreationStage stage);

    CreationStage selectedStage();

    void selectStage(CreationStage stage);

    boolean isOpen();

    void close();
}
