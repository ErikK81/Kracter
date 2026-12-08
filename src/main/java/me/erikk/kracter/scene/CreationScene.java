package me.erikk.kracter.scene;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Handles viewer-specific scene visibility without changing global server state. */
public final class CreationScene {

    private final Plugin plugin;
    private final Player viewer;
    private final Set<UUID> hiddenBySession = new HashSet<>();

    public CreationScene(Plugin plugin, Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
    }

    public void prepare(boolean hideOtherPlayers) {
        if (!hideOtherPlayers) {
            return;
        }
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(viewer) || !viewer.canSee(other)) {
                continue;
            }
            viewer.hidePlayer(plugin, other);
            hiddenBySession.add(other.getUniqueId());
        }
    }

    public void restore() {
        for (UUID uuid : hiddenBySession) {
            Player other = Bukkit.getPlayer(uuid);
            if (other != null) {
                viewer.showPlayer(plugin, other);
            }
        }
        hiddenBySession.clear();
    }
}
