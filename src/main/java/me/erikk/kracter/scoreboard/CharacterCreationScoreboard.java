package me.erikk.kracter.scoreboard;

import java.util.HashSet;
import java.util.Set;
import me.erikk.kracter.config.LanguageManager;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.navigation.CreationNavigation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

/** Sidebar navigation panel kept as a configurable alternative to the hologram. */
public final class CharacterCreationScoreboard implements CreationNavigation {

    private final Player player;
    private final LanguageManager language;
    private final Set<String> entries = new HashSet<>();
    private final CreationStage[] stages = CreationStage.values();
    private Scoreboard scoreboard;
    private Objective objective;
    private int selectedIndex;
    private int unlockedIndex;

    public CharacterCreationScoreboard(Player player, LanguageManager language) {
        this.player = player;
        this.language = language;
    }

    @Override
    public void open() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }
        scoreboard = manager.getNewScoreboard();
        objective = scoreboard.registerNewObjective(
                "kracter_creator",
                Criteria.DUMMY,
                Component.text(language.text("hud.scoreboard-title", "Criação de Personagem"), NamedTextColor.DARK_AQUA)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        selectedIndex = 0;
        unlockedIndex = 0;
        refresh();
        player.setScoreboard(scoreboard);
    }

    @Override
    public void selectNext() {
        if (objective != null) {
            selectedIndex = (selectedIndex + 1) % (unlockedIndex + 1);
            refresh();
        }
    }

    @Override
    public void selectPrevious() {
        if (objective != null) {
            selectedIndex = Math.floorMod(selectedIndex - 1, unlockedIndex + 1);
            refresh();
        }
    }

    @Override
    public void setUnlockedThrough(CreationStage stage) {
        unlockedIndex = Math.max(0, Math.min(stages.length - 1, stage.ordinal()));
        selectedIndex = Math.min(selectedIndex, unlockedIndex);
        refresh();
    }

    @Override
    public CreationStage selectedStage() {
        return stages[selectedIndex];
    }

    @Override
    public void selectStage(CreationStage stage) {
        for (int index = 0; index < stages.length; index++) {
            if (stages[index] == stage) {
                selectedIndex = Math.min(index, unlockedIndex);
                refresh();
                return;
            }
        }
    }

    @Override
    public boolean isOpen() {
        return objective != null;
    }

    @Override
    public void close() {
        if (objective != null) {
            objective.unregister();
        }
        entries.clear();
        objective = null;
        scoreboard = null;
    }

    private void refresh() {
        if (scoreboard == null || objective == null) {
            return;
        }
        for (String entry : entries) {
            scoreboard.resetScores(entry);
        }
        entries.clear();
        addLine(language.text("hud.separator", "\u00a78\u00a7m----------------"), 8);
        for (int index = 0; index < stages.length; index++) {
            String marker = index == selectedIndex ? "\u00a7b\u27a4 "
                    : index > unlockedIndex ? "\u00a78\u2022 " : "\u00a77  ";
            addLine(marker + stages[index].displayName(language), 7 - index);
        }
        addLine(language.text("hud.separator-long", "\u00a78\u00a7m-----------------"), 2);
        addLine("\u00a7f" + language.text("hud.select", "W/S selecionar etapa"), 1);
        addLine("\u00a7f" + language.text("hud.open", "Espaço abrir/confirmar"), 0);
    }

    private void addLine(String text, int score) {
        objective.getScore(text).setScore(score);
        entries.add(text);
    }
}
