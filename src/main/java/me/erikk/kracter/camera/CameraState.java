package me.erikk.kracter.camera;

import me.erikk.kracter.config.ConfigurationManager.CameraSettings;
import org.bukkit.Location;

/** Keeps desired and interpolated camera values separate. */
public final class CameraState {

    private final CameraSettings settings;
    private final double radius;
    private Location focus;
    private double desiredYaw;
    private double currentYaw;
    private double desiredHeight;
    private double currentHeight;

    public CameraState(Location focus, CameraSettings settings) {
        this.settings = settings;
        this.radius = settings.distance();
        this.focus = focus.clone();
        this.desiredYaw = settings.initialYaw();
        this.currentYaw = desiredYaw;

        double initialHeight = radius * Math.sin(Math.toRadians(settings.initialPitch()));
        this.desiredHeight = clampHeight(initialHeight);
        this.currentHeight = desiredHeight;
    }

    public void setFocus(Location focus) {
        this.focus = focus.clone();
    }

    public Location interpolate() {
        currentYaw = interpolateAngle(currentYaw, desiredYaw, settings.smoothing());
        currentHeight = interpolate(currentHeight, desiredHeight, settings.smoothing());
        return CameraMath.spherical(focus, radius, currentYaw, currentHeight);
    }

    private double clampHeight(double height) {
        return Math.max(settings.minHeight(), Math.min(settings.maxHeight(), height));
    }

    private static double interpolate(double current, double target, double factor) {
        return current + (target - current) * factor;
    }

    private static double interpolateAngle(double current, double target, double factor) {
        double difference = ((target - current + 540.0) % 360.0) - 180.0;
        return current + difference * factor;
    }
}
