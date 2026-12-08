package me.erikk.kracter.camera;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/** Pure camera geometry. Angles are degrees; height is relative to the focus point. */
public final class CameraMath {

    private CameraMath() {
    }

    public static Location spherical(Location focus, double radius, double yaw, double height) {
        double safeHeight = Math.max(-radius + 0.001, Math.min(radius - 0.001, height));
        double horizontalRadius = Math.sqrt(Math.max(0.0, radius * radius - safeHeight * safeHeight));
        double yawRadians = Math.toRadians(yaw);

        Location camera = focus.clone().add(
                Math.sin(yawRadians) * horizontalRadius,
                safeHeight,
                Math.cos(yawRadians) * horizontalRadius
        );
        Vector lookDirection = focus.toVector().subtract(camera.toVector());
        camera.setDirection(lookDirection);
        return camera;
    }
}
