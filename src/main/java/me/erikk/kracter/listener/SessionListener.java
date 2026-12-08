package me.erikk.kracter.listener;

import me.erikk.kracter.api.SessionEndReason;
import me.erikk.kracter.session.CharacterCreationSession;
import me.erikk.kracter.session.SessionManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Lifecycle and isolation hooks for active creation sessions. */
public final class SessionListener implements Listener {

    private final SessionManager sessions;
    private final JavaPlugin plugin;

    public SessionListener(JavaPlugin plugin, SessionManager sessions) {
        this.plugin = plugin;
        this.sessions = sessions;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring()) {
            // The camera entity, not the player entity, is moved by the controller.
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring() && event.getNewGameMode() != GameMode.SPECTATOR) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring()) {
            // Vanilla spectator mode uses sneak to leave an observed entity.
            event.setCancelled(true);
            session.resetCameraTarget();
        }
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring()) {
            session.handleInput(event.getInput());
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        CharacterCreationSession session = sessions.get(event.getWhoClicked().getUniqueId());
        if (session != null && !session.isRestoring()) {
            session.handleInventoryClick(event);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring()) {
            session.handleInventoryClose(event);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        CharacterCreationSession session = sessions.get(event.getWhoClicked().getUniqueId());
        if (session != null && !session.isRestoring()) {
            session.handleInventoryDrag(event);
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        CharacterCreationSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && !session.isRestoring() && event.getCause() != PlayerTeleportEvent.TeleportCause.PLUGIN) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (sessions.get(event.getPlayer().getUniqueId()) != null) {
            sessions.end(event.getPlayer().getUniqueId(), SessionEndReason.WORLD_CHANGE);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (sessions.get(event.getEntity().getUniqueId()) != null) {
            Bukkit.getScheduler().runTask(
                    plugin,
                    () -> sessions.end(event.getEntity().getUniqueId(), SessionEndReason.DEATH)
            );
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.end(event.getPlayer().getUniqueId(), SessionEndReason.DISCONNECT);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> sessions.recover(event.getPlayer()));
    }
}
