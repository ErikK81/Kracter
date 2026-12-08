package me.erikk.kracter.individuality;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import me.erikk.kracter.integration.luckperms.LuckPermsIntegration;
import me.erikk.kracter.integration.mmocore.MMOCoreIntegration;
import me.erikk.kracter.persistence.CharacterRecord;
import org.bukkit.entity.Player;

/** Applies only effects declared by this plugin and returns enough state for rollback. */
public final class IndividualityEffectService {

    private final IndividualityManager manager;
    private final MMOCoreIntegration mmocore;
    private final LuckPermsIntegration luckPerms;

    public IndividualityEffectService(
            IndividualityManager manager,
            MMOCoreIntegration mmocore,
            LuckPermsIntegration luckPerms
    ) {
        this.manager = manager;
        this.mmocore = mmocore;
        this.luckPerms = luckPerms;
    }

    public CompletableFuture<AppliedEffects> apply(Player player, Set<String> selected) {
        return apply(player, selected, Map.of());
    }

    public CompletableFuture<AppliedEffects> apply(
            Player player,
            Set<String> selected,
            Map<String, Integer> selectedAttributes
    ) {
        Map<String, Integer> bonuses = new LinkedHashMap<>();
        Set<String> permissions = new LinkedHashSet<>();
        Set<String> groups = new LinkedHashSet<>();
        for (String id : selected) {
            IndividualityDefinition definition = manager.get(id);
            if (definition == null) {
                return CompletableFuture.failedFuture(new IllegalArgumentException("Individualidade inexistente: " + id));
            }
            definition.mmocoreAttributeBonuses().forEach((key, value) -> bonuses.merge(key, value, Integer::sum));
            permissions.addAll(definition.luckPermsPermissions());
            groups.addAll(definition.luckPermsGroups());
        }

        Map<String, Integer> before = new LinkedHashMap<>();
        Map<String, Integer> targetValues = new LinkedHashMap<>();
        try {
            if (!bonuses.isEmpty() || !selectedAttributes.isEmpty()) {
                if (!mmocore.isAvailable()) {
                    return CompletableFuture.failedFuture(new IllegalStateException("MMOCore é necessário para os bônus de atributos configurados."));
                }
                before.putAll(mmocore.readBaseAttributes(player, unionKeys(selectedAttributes, bonuses)));
                selectedAttributes.forEach((key, value) -> targetValues.put(
                        key,
                        before.getOrDefault(key, 0) + value
                ));
                bonuses.forEach((key, value) -> targetValues.merge(
                        key,
                        before.getOrDefault(key, 0) + value,
                        (selectedValue, bonusValue) -> selectedValue + value
                ));
                mmocore.setBaseAttributes(player, targetValues);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        Map<String, Integer> after = new LinkedHashMap<>();
        after.putAll(targetValues);
        return luckPerms.addEffects(player.getUniqueId(), permissions, groups)
                .handle((mutation, error) -> {
                    if (error != null) {
                        rollbackAttributes(player, before);
                        throw new CompletionException(error);
                    }
                    Set<String> nodes = mutation.ownedNodes() == null
                            ? Set.of()
                            : new LinkedHashSet<>(mutation.ownedNodes().nodes().stream().map(this::nodeKey).toList());
                    return new AppliedEffects(before, after, nodes, mutation);
                });
    }

    /** Captures the baseline before finalization so it can be resumed after a crash. */
    public EffectPlan prepare(
            Player player,
            Set<String> selected,
            Map<String, Integer> selectedAttributes
    ) throws ReflectiveOperationException {
        Map<String, Integer> bonuses = new LinkedHashMap<>();
        Set<String> permissions = new LinkedHashSet<>();
        Set<String> groups = new LinkedHashSet<>();
        for (String id : selected) {
            IndividualityDefinition definition = manager.get(id);
            if (definition == null) {
                throw new IllegalArgumentException("Individualidade inexistente: " + id);
            }
            definition.mmocoreAttributeBonuses().forEach((key, value) -> bonuses.merge(key, value, Integer::sum));
            permissions.addAll(definition.luckPermsPermissions());
            groups.addAll(definition.luckPermsGroups());
        }
        Map<String, Integer> before = new LinkedHashMap<>();
        Map<String, Integer> after = new LinkedHashMap<>();
        if (!bonuses.isEmpty() || !selectedAttributes.isEmpty()) {
            if (!mmocore.isAvailable()) {
                throw new IllegalStateException("MMOCore é necessário para os bônus de atributos configurados.");
            }
            before.putAll(mmocore.readBaseAttributes(player, unionKeys(selectedAttributes, bonuses)));
            selectedAttributes.forEach((key, value) -> after.put(key, before.getOrDefault(key, 0) + value));
            bonuses.forEach((key, value) -> after.merge(
                    key, before.getOrDefault(key, 0) + value, (selectedValue, ignored) -> selectedValue + value));
        }
        return new EffectPlan(before, after, permissions, groups);
    }

    /** Applies absolute values from a prepared plan, making retry safe after a crash. */
    public CompletableFuture<AppliedEffects> applyPrepared(Player player, EffectPlan plan) {
        try {
            mmocore.setBaseAttributes(player, plan.mmocoreAfter());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }
        return luckPerms.addEffects(player.getUniqueId(), plan.permissions(), plan.groups())
                .handle((mutation, error) -> {
                    if (error != null) {
                        rollbackAttributes(player, plan.mmocoreBefore());
                        throw new CompletionException(error);
                    }
                    Set<String> nodes = mutation.ownedNodes() == null
                            ? Set.of()
                            : new LinkedHashSet<>(mutation.ownedNodes().nodes().stream().map(this::nodeKey).toList());
                    return new AppliedEffects(
                            plan.mmocoreBefore(), plan.mmocoreAfter(), nodes, mutation);
                });
    }

    private Set<String> unionKeys(Map<String, Integer> attributes, Map<String, Integer> bonuses) {
        Set<String> keys = new LinkedHashSet<>(attributes.keySet());
        keys.addAll(bonuses.keySet());
        return keys;
    }

    public void rollback(Player player, AppliedEffects applied) {
        try {
            if (!applied.mmocoreBefore().isEmpty()) {
                mmocore.restoreBaseAttributes(player, applied.mmocoreBefore());
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Falha ao reverter atributos MMOCore.", exception);
        }
        luckPerms.removeEffects(applied.mutation()).exceptionally(error -> {
            return null;
        });
    }

    public CompletableFuture<Void> removePersisted(Player player, CharacterRecord record) {
        CompletableFuture<Void> luckPermsRemoval = luckPerms.removeOwnedEffects(
                player.getUniqueId(), record.luckPermsNodes()
        );
        if (record.mmocoreBefore().isEmpty()) {
            return luckPermsRemoval;
        }
        try {
            if (!mmocore.isAvailable()) {
                return CompletableFuture.failedFuture(new IllegalStateException("MMOCore não está disponível para reversão."));
            }
            Map<String, Integer> current = mmocore.readBaseAttributes(player, record.mmocoreAfter().keySet());
            Map<String, Integer> restore = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : record.mmocoreAfter().entrySet()) {
                if (current.getOrDefault(entry.getKey(), Integer.MIN_VALUE).equals(entry.getValue())) {
                    restore.put(entry.getKey(), record.mmocoreBefore().get(entry.getKey()));
                }
            }
            mmocore.restoreBaseAttributes(player, restore);
            return luckPermsRemoval;
        } catch (ReflectiveOperationException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    private String nodeKey(Object node) {
        try {
            Object key = node.getClass().getMethod("getKey").invoke(node);
            return String.valueOf(key);
        } catch (ReflectiveOperationException exception) {
            return "";
        }
    }

    private void rollbackAttributes(Player player, Map<String, Integer> before) {
        try {
            mmocore.restoreBaseAttributes(player, before);
        } catch (ReflectiveOperationException exception) {
            throw new CompletionException(new IllegalStateException("Falha ao reverter atributos MMOCore.", exception));
        }
    }

    public record AppliedEffects(
            Map<String, Integer> mmocoreBefore,
            Map<String, Integer> mmocoreAfter,
            Set<String> luckPermsNodes,
            LuckPermsIntegration.MutationResult mutation
    ) {
    }

    public record EffectPlan(
            Map<String, Integer> mmocoreBefore,
            Map<String, Integer> mmocoreAfter,
            Set<String> permissions,
            Set<String> groups
    ) {
    }
}
