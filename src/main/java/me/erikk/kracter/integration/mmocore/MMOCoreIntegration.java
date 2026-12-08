package me.erikk.kracter.integration.mmocore;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Optional adapter for MMOCore's public PlayerData/PlayerAttributes API. */
public final class MMOCoreIntegration {

    private final Plugin plugin;

    public MMOCoreIntegration() {
        this.plugin = Bukkit.getPluginManager().getPlugin("MMOCore");
    }

    public boolean isAvailable() {
        return plugin != null && plugin.isEnabled() && classAvailable("net.Indyuce.mmocore.api.player.PlayerData");
    }

    public Map<String, Integer> readBaseAttributes(Player player, Iterable<String> ids) throws ReflectiveOperationException {
        Object data = playerData(player);
        Object attributes = invoke(data, "getAttributes");
        Map<String, Integer> values = new LinkedHashMap<>();
        for (String id : ids) {
            Object instance = invoke(attributes, "getInstance", id);
            values.put(id, ((Number) invoke(instance, "getBase")).intValue());
        }
        return values;
    }

    public Map<String, Integer> applyBaseBonuses(Player player, Map<String, Integer> bonuses) throws ReflectiveOperationException {
        if (bonuses.isEmpty()) {
            return Map.of();
        }
        Object data = playerData(player);
        Object attributes = invoke(data, "getAttributes");
        Map<String, Integer> before = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : bonuses.entrySet()) {
            Object instance = invoke(attributes, "getInstance", entry.getKey());
            int current = ((Number) invoke(instance, "getBase")).intValue();
            before.put(entry.getKey(), current);
            invoke(instance, "setBase", current + entry.getValue());
        }
        return before;
    }

    public void restoreBaseAttributes(Player player, Map<String, Integer> previous) throws ReflectiveOperationException {
        if (previous.isEmpty()) {
            return;
        }
        Object data = playerData(player);
        Object attributes = invoke(data, "getAttributes");
        for (Map.Entry<String, Integer> entry : previous.entrySet()) {
            Object instance = invoke(attributes, "getInstance", entry.getKey());
            invoke(instance, "setBase", entry.getValue());
        }
    }

    public void setBaseAttributes(Player player, Map<String, Integer> values) throws ReflectiveOperationException {
        if (values.isEmpty()) {
            return;
        }
        Object data = playerData(player);
        Object attributes = invoke(data, "getAttributes");
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            Object instance = invoke(attributes, "getInstance", entry.getKey());
            invoke(instance, "setBase", entry.getValue());
        }
    }

    private Object playerData(Player player) throws ReflectiveOperationException {
        if (!isAvailable()) {
            throw new IllegalStateException("MMOCore não está disponível.");
        }
        Class<?> playerDataClass = Class.forName("net.Indyuce.mmocore.api.player.PlayerData");
        return playerDataClass.getMethod("get", Player.class).invoke(null, player);
    }

    private boolean classAvailable(String name) {
        try {
            Class.forName(name, false, plugin.getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    private Object invoke(Object target, String name, Object... args) throws ReflectiveOperationException {
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != args.length) {
                continue;
            }
            boolean compatible = true;
            Class<?>[] types = method.getParameterTypes();
            for (int index = 0; index < types.length; index++) {
                if (args[index] != null && !wrap(types[index]).isAssignableFrom(args[index].getClass())) {
                    compatible = false;
                    break;
                }
            }
            if (compatible) {
                return method.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private Class<?> wrap(Class<?> type) {
        if (type == int.class) return Integer.class;
        return type;
    }
}
