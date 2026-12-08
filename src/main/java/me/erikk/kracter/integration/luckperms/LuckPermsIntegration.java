package me.erikk.kracter.integration.luckperms;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Optional LuckPerms 5.x adapter. Reflection keeps Kracter loadable when LuckPerms is absent.
 * The method names used here are the public LuckPerms API: UserManager, NodeMap and Node builders.
 */
public final class LuckPermsIntegration {

    private static final String API_CLASS = "net.luckperms.api.LuckPerms";
    private final Plugin plugin;
    private final Object api;

    public LuckPermsIntegration() {
        this.plugin = Bukkit.getPluginManager().getPlugin("LuckPerms");
        this.api = resolveApi(plugin);
    }

    public boolean isAvailable() {
        return plugin != null && plugin.isEnabled() && api != null;
    }

    public boolean hasGroup(UUID uuid, String group) {
        Object user = loadedUser(uuid);
        if (user == null) {
            return false;
        }
        try {
            Object groups = invoke(user, "getInheritedGroups", invoke(user, "getQueryOptions"));
            if (groups instanceof Collection<?> collection) {
                for (Object inherited : collection) {
                    Object name = invoke(inherited, "getName");
                    if (group.equalsIgnoreCase(String.valueOf(name))) {
                        return true;
                    }
                }
            }
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Falha ao consultar grupo LuckPerms: " + exception.getMessage());
        }
        return false;
    }

    public CompletableFuture<MutationResult> addEffects(UUID uuid, Collection<String> permissions, Collection<String> groups) {
        if (permissions.isEmpty() && groups.isEmpty()) {
            return CompletableFuture.completedFuture(new MutationResult(null, false));
        }
        if (!isAvailable()) {
            return CompletableFuture.failedFuture(new IllegalStateException("LuckPerms não está disponível."));
        }

        return loadUser(uuid).thenCompose(user -> {
            try {
                Object data = invoke(user, "data");
                java.util.List<Object> added = new java.util.ArrayList<>();
                for (String permission : permissions) {
                    Object node = buildNode("net.luckperms.api.node.types.PermissionNode", permission);
                    if (addIfMissing(data, user, node)) {
                        added.add(node);
                    }
                }
                for (String group : groups) {
                    Object node = buildNode("net.luckperms.api.node.types.InheritanceNode", group);
                    if (addIfMissing(data, user, node)) {
                        added.add(node);
                    }
                }
                return saveUser(user).thenApply(ignored -> new MutationResult(new OwnedNodes(user, data, added), !added.isEmpty()));
            } catch (ReflectiveOperationException exception) {
                return CompletableFuture.failedFuture(exception);
            }
        });
    }

    public CompletableFuture<Void> removeEffects(MutationResult mutation) {
        if (mutation == null || mutation.ownedNodes() == null || !mutation.changed()) {
            return CompletableFuture.completedFuture(null);
        }
        try {
            for (Object node : mutation.ownedNodes().nodes()) {
                invoke(mutation.ownedNodes().data(), "remove", node);
            }
            return saveUser(mutation.ownedNodes().user());
        } catch (ReflectiveOperationException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    public CompletableFuture<Void> removeOwnedEffects(UUID uuid, Collection<String> keys) {
        if (keys.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        if (!isAvailable()) {
            return CompletableFuture.failedFuture(new IllegalStateException("LuckPerms não está disponível."));
        }
        return loadUser(uuid).thenCompose(user -> {
            try {
                Object data = invoke(user, "data");
                for (String key : keys) {
                    Object node = key.startsWith("group:")
                            ? buildNode("net.luckperms.api.node.types.InheritanceNode", key.substring("group:".length()))
                            : buildNode("net.luckperms.api.node.types.PermissionNode", key);
                    invoke(data, "remove", node);
                }
                return saveUser(user);
            } catch (ReflectiveOperationException exception) {
                return CompletableFuture.failedFuture(exception);
            }
        });
    }

    private boolean addIfMissing(Object data, Object user, Object node) throws ReflectiveOperationException {
        Object key = invoke(node, "getKey");
        Object nodes = invoke(user, "getNodes");
        if (nodes instanceof Collection<?> collection) {
            for (Object existing : collection) {
                if (String.valueOf(key).equals(String.valueOf(invoke(existing, "getKey")))) {
                    // Never replace an existing node, including an explicit denial owned by another plugin.
                    return false;
                }
            }
        }
        invoke(data, "add", node);
        return true;
    }

    private Object buildNode(String type, String value) throws ReflectiveOperationException {
        Class<?> nodeType = Class.forName(type);
        Method builderMethod = nodeType.getMethod("builder", String.class);
        Object builder = builderMethod.invoke(null, value);
        invoke(builder, "value", true);
        return invoke(builder, "build");
    }

    private Object loadedUser(UUID uuid) {
        if (!isAvailable()) {
            return null;
        }
        try {
            return invoke(invoke(api, "getUserManager"), "getUser", uuid);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Falha ao consultar usuário LuckPerms: " + exception.getMessage());
            return null;
        }
    }

    private CompletableFuture<Object> loadUser(UUID uuid) {
        Object user = loadedUser(uuid);
        if (user != null) {
            return CompletableFuture.completedFuture(user);
        }
        try {
            Object future = invoke(invoke(api, "getUserManager"), "loadUser", uuid);
            if (future instanceof CompletionStage<?> stage) {
                return stage.thenApply(value -> (Object) value).toCompletableFuture();
            }
            return CompletableFuture.failedFuture(new IllegalStateException("LuckPerms não retornou um carregamento assíncrono."));
        } catch (ReflectiveOperationException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    private CompletableFuture<Void> saveUser(Object user) throws ReflectiveOperationException {
        Object result = invoke(invoke(api, "getUserManager"), "saveUser", user);
        if (result instanceof CompletionStage<?> stage) {
            return stage.thenApply(ignored -> (Void) null).toCompletableFuture();
        }
        return CompletableFuture.completedFuture(null);
    }

    private Object resolveApi(Plugin luckPerms) {
        if (luckPerms == null || !luckPerms.isEnabled()) {
            return null;
        }
        try {
            Class<?> apiClass = Class.forName(API_CLASS, true, luckPerms.getClass().getClassLoader());
            Object registration = Bukkit.getServicesManager().getRegistration(apiClass);
            return registration == null ? null : invoke(registration, "getProvider");
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    private Object invoke(Object target, String name, Object... args) throws ReflectiveOperationException {
        Method selected = null;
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
                selected = method;
                break;
            }
        }
        if (selected == null) {
            throw new NoSuchMethodException(name);
        }
        return selected.invoke(target, args);
    }

    private Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == boolean.class) return Boolean.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        return type;
    }

    public record MutationResult(OwnedNodes ownedNodes, boolean changed) {
    }

    public record OwnedNodes(Object user, Object data, java.util.List<Object> nodes) {
    }
}
