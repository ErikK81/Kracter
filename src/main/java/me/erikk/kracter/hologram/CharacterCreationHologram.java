package me.erikk.kracter.hologram;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import me.erikk.kracter.config.ConfigurationManager.HologramPosition;
import me.erikk.kracter.config.LanguageManager;
import me.erikk.kracter.creation.CreationStage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/** Per-player floating navigation panel used instead of the sidebar scoreboard. */
public final class CharacterCreationHologram implements me.erikk.kracter.navigation.CreationNavigation {

    private final Plugin plugin;
    private final Player player;
    private final LanguageManager language;
    private final Location anchor;
    private final CreationStage[] stages = CreationStage.values();
    private final Set<UUID> hiddenFrom = new HashSet<>();
    private TextDisplay display;
    private int selectedIndex;
    private int unlockedIndex;

    public CharacterCreationHologram(
            Plugin plugin,
            Player player,
            Location focus,
            double initialYaw,
            HologramPosition position,
            double sideDistance,
            LanguageManager language
    ) {
        this.plugin = plugin;
        this.player = player;
        this.language = language;
        this.anchor = calculateAnchor(focus, initialYaw, position, sideDistance);
    }

    @Override
    public void open() {
        if (display != null && display.isValid()) {
            return;
        }
        display = (TextDisplay) player.getWorld().spawnEntity(anchor, EntityType.TEXT_DISPLAY);
        display.setBillboard(Display.Billboard.CENTER);
        display.setAlignment(TextDisplay.TextAlignment.CENTER);
        display.setDefaultBackground(false);
        display.setSeeThrough(true);
        display.setShadowed(true);
        display.setLineWidth(320);
        display.setViewRange(32.0f);
        display.setTeleportDuration(1);
        selectedIndex = 0;
        unlockedIndex = 0;
        hideFromOtherPlayers();
        refresh();
    }

    @Override
    public void selectNext() {
        if (!isOpen()) {
            return;
        }
        selectedIndex = (selectedIndex + 1) % (unlockedIndex + 1);
        refresh();
    }

    @Override
    public void selectPrevious() {
        if (!isOpen()) {
            return;
        }
        selectedIndex = Math.floorMod(selectedIndex - 1, unlockedIndex + 1);
        refresh();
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
        return display != null && display.isValid();
    }

    @Override
    public void close() {
        for (UUID uuid : hiddenFrom) {
            Player other = player.getServer().getPlayer(uuid);
            if (other != null && display != null) {
                other.showEntity(plugin, display);
            }
        }
        hiddenFrom.clear();
        if (display != null && !display.isDead()) {
            display.remove();
        }
        display = null;
    }

    private void refresh() {
        if (!isOpen()) {
            return;
        }
        Component text = Component.text(
                language.text("hud.title", "✦ CRIAÇÃO DE PERSONAGEM ✦"), NamedTextColor.DARK_AQUA);
        text = text.append(Component.text("\n"));
        for (int index = 0; index < stages.length; index++) {
            boolean locked = index > unlockedIndex;
            boolean selected = index == selectedIndex;
            NamedTextColor color = locked
                    ? NamedTextColor.DARK_GRAY
                    : selected ? NamedTextColor.AQUA : NamedTextColor.GRAY;
            String marker = locked ? "• " : selected ? "▶ " : "  ";
            text = text.append(Component.text(marker + stages[index].displayName(language), color));
            if (index + 1 < stages.length) {
                text = text.append(Component.text("\n"));
            }
        }
        text = text.append(Component.text(
                "\n\n" + language.text("hud.hologram-controls", "W/S selecionar  •  Espaço abrir"),
                NamedTextColor.WHITE));
        display.text(text);
    }

    private void hideFromOtherPlayers() {
        for (Player other : player.getServer().getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            other.hideEntity(plugin, display);
            hiddenFrom.add(other.getUniqueId());
        }
    }

    private Location calculateAnchor(
            Location focus,
            double initialYaw,
            HologramPosition position,
            double sideDistance
    ) {
        Location anchor = focus.clone();
        double yaw = Math.toRadians(initialYaw);
        Vector screenRight = new Vector(Math.cos(yaw), 0.0, -Math.sin(yaw));
        switch (position) {
            case LEFT -> anchor.add(screenRight.clone().multiply(-sideDistance)).add(0.0, 0.55, 0.0);
            case RIGHT -> anchor.add(screenRight.clone().multiply(sideDistance)).add(0.0, 0.55, 0.0);
            case TOP -> anchor.add(0.0, 2.65, 0.0);
        }
        return anchor;
    }
}
