package me.erikk.kracter.camera;

import me.erikk.kracter.config.ConfigurationManager.CameraSettings;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

/**
 * Server-controlled mannequin camera entity. The player is only switched to spectator view;
 * the player's own entity is never teleported as part of camera movement.
 */
public final class CameraController {

    private final Player player;
    private final CameraState state;
    private Mannequin cameraEntity;

    public CameraController(Player player, Location focus, CameraSettings settings) {
        this.player = player;
        this.state = new CameraState(focus, settings);
    }

    public void start() {
        Location initial = state.interpolate();
        cameraEntity = (Mannequin) player.getWorld().spawnEntity(initial, EntityType.MANNEQUIN);
        cameraEntity.setInvisible(true);
        cameraEntity.setImmovable(true);
        cameraEntity.setInvulnerable(true);
        cameraEntity.setSilent(true);
        cameraEntity.setCollidable(false);

        player.setSpectatorTarget(cameraEntity);
    }

    public void tick(Location focus) {
        if (cameraEntity == null || !cameraEntity.isValid()) {
            return;
        }
        state.setFocus(focus);
        cameraEntity.teleport(state.interpolate());
    }

    public void resetTarget() {
        if (cameraEntity != null && cameraEntity.isValid() && player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(cameraEntity);
        }
    }

    public Mannequin cameraEntity() {
        return cameraEntity;
    }

    public void close() {
        if (cameraEntity != null && !cameraEntity.isDead()) {
            cameraEntity.remove();
        }
        cameraEntity = null;
    }
}
