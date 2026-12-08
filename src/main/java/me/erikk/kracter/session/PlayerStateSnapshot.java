package me.erikk.kracter.session;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

/** State changed by a creation session and restored when it closes. */
public record PlayerStateSnapshot(
        Location location,
        GameMode gameMode,
        boolean allowFlight,
        boolean flying,
        boolean invulnerable,
        boolean collidable,
        float walkSpeed,
        float flySpeed,
        double movementSpeedBaseValue,
        Scoreboard scoreboard
) {

    public static PlayerStateSnapshot capture(Player player) {
        return new PlayerStateSnapshot(
                player.getLocation().clone(),
                player.getGameMode(),
                player.getAllowFlight(),
                player.isFlying(),
                player.isInvulnerable(),
                player.isCollidable(),
                player.getWalkSpeed(),
                player.getFlySpeed(),
                movementSpeedBaseValue(player),
                player.getScoreboard()
        );
    }

    private static double movementSpeedBaseValue(Player player) {
        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        return movement == null ? 0.1D : movement.getBaseValue();
    }

    public void restore(Player player, boolean restoreLocation) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setSpectatorTarget(null);
        }
        player.setGameMode(gameMode);
        player.setAllowFlight(allowFlight);
        if (allowFlight) {
            player.setFlying(flying);
        }
        player.setInvulnerable(invulnerable);
        player.setCollidable(collidable);
        player.setWalkSpeed(walkSpeed);
        player.setFlySpeed(flySpeed);
        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movement != null && Double.isFinite(movementSpeedBaseValue)) {
            movement.setBaseValue(movementSpeedBaseValue);
        }
        player.setScoreboard(scoreboard);
        if (restoreLocation && location.getWorld() != null && player.getWorld() != location.getWorld()) {
            player.teleport(location);
        } else if (restoreLocation) {
            player.teleport(location);
        }
    }
}
