package me.erikk.kracter.ui.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.erikk.kracter.ui.animation.AnimationType;
import me.erikk.kracter.ui.engine.UIRenderer;
import me.erikk.kracter.ui.engine.UISession;
import me.erikk.kracter.ui.component.UIOption;
import me.erikk.kracter.ui.config.UIStageConfig;
import me.erikk.kracter.ui.config.UILayoutType;
import me.erikk.kracter.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;

public final class HologramRenderer implements UIRenderer {

    private final Map<UISession, List<TextDisplay>> displays = new HashMap<>();
    private final Map<UISession, List<Player>> hiddenFrom = new HashMap<>();

    @Override public String type() { return "HOLOGRAM"; }

    @Override
    public void open(UISession session) {
        UIStageConfig.HologramSettings settings = session.context().configuration().hologram();
        int count = Math.max(1, Math.min(9, settings.visibleItems()));
        List<TextDisplay> created = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            TextDisplay display = (TextDisplay) session.context().player().getWorld()
                    .spawnEntity(session.context().anchor(), EntityType.TEXT_DISPLAY);
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setDefaultBackground(false);
            display.setSeeThrough(true);
            display.setShadowed(true);
            display.setLineWidth(320);
            display.setViewRange(32.0f);
            display.setTeleportDuration(settings.durationTicks());
            display.setInterpolationDuration(settings.durationTicks());
            display.setInterpolationDelay(0);
            created.add(display);
            hideFromOtherPlayers(session.context().player(), display, session);
        }
        displays.put(session, created);
        session.animations().start(session.context().configuration().animation(), settings.durationTicks());
    }

    @Override
    public void render(UISession session) {
        List<TextDisplay> created = displays.get(session);
        if (created == null) return;
        List<UIOption> options = session.context().options();
        UIStageConfig config = session.context().configuration();
        UIStageConfig.HologramSettings settings = config.hologram();
        AnimationType animation = config.animation();
        int selected = session.selectedIndex();
        int count = created.size();
        for (int displayIndex = 0; displayIndex < count; displayIndex++) {
            TextDisplay display = created.get(displayIndex);
            if (options.isEmpty()) {
                display.text(Component.empty());
                continue;
            }
            int optionIndex = visibleOptionIndex(selected, displayIndex, count, options.size());
            UIOption option = options.get(optionIndex);
            boolean selectedOption = optionIndex == selected;
            String color = selectedOption ? settings.selectedColor() : settings.unselectedColor();
            String marker = selectedOption ? "▶ " : "  ";
            StringBuilder text = new StringBuilder(marker).append(option.text());
            if (option.description() != null && !option.description().isBlank() && selectedOption) {
                text.append("\n&7").append(option.description());
            }
            display.text(colorText(color, TextUtil.color(text.toString())));
            double scale = selectedOption ? settings.selectedScale() : settings.unselectedScale();
            applyScale(display, scale);
            display.setTextOpacity(animation == AnimationType.FADE && !selectedOption
                    ? (byte) 150 : (byte) -1);
            move(display, session.context(), displayIndex, count,
                    config.layout() == UILayoutType.CAROUSEL || animation == AnimationType.CAROUSEL);
        }
    }

    @Override
    public void close(UISession session) {
        List<TextDisplay> created = displays.remove(session);
        if (created != null) {
            for (TextDisplay display : created) {
                if (!display.isDead()) display.remove();
            }
        }
        hiddenFrom.remove(session);
    }

    private int visibleOptionIndex(int selected, int displayIndex, int displayCount, int optionCount) {
        if (displayCount == 1) return selected;
        int start = Math.max(0, Math.min(optionCount - displayCount, selected - displayCount / 2));
        return Math.min(optionCount - 1, start + displayIndex);
    }

    private void move(TextDisplay display, me.erikk.kracter.ui.engine.UIContext context,
                      int index, int count, boolean carousel) {
        UIStageConfig.HologramSettings settings = context.configuration().hologram();
        Location location = context.anchor();
        double yaw = Math.toRadians(location.getYaw());
        Vector right = new Vector(Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vector forward = new Vector(-Math.sin(yaw), 0.0, Math.cos(yaw));
        location.add(right.multiply(settings.offsetX()));
        location.add(0.0, settings.offsetY(), 0.0);
        location.add(forward.multiply(settings.offsetZ()));
        if (carousel) {
            location.add(right.multiply((index - (count - 1) / 2.0) * settings.spacing()));
        } else {
            location.add(0.0, -index * settings.spacing(), 0.0);
        }
        display.teleport(location);
    }

    private void applyScale(TextDisplay display, double scale) {
        Transformation current = display.getTransformation();
        current.getScale().set((float) scale, (float) scale, (float) scale);
        display.setTransformation(current);
    }

    private Component colorText(String color, String text) {
        TextColor parsed = TextColor.fromHexString(color);
        Component component = TextUtil.component(text);
        return parsed == null ? component : component.color(parsed);
    }

    private void hideFromOtherPlayers(Player viewer, TextDisplay display, UISession session) {
        List<Player> hidden = hiddenFrom.computeIfAbsent(session, ignored -> new ArrayList<>());
        for (Player other : viewer.getServer().getOnlinePlayers()) {
            if (other.equals(viewer)) continue;
            other.hideEntity(viewer.getServer().getPluginManager().getPlugin("Kracter"), display);
            hidden.add(other);
        }
    }
}
