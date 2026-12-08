package me.erikk.kracter.scene;

import java.util.ArrayList;
import java.util.List;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Native Minecraft mannequin used because vanilla spectator mode does not
 * render the local player's own body when the camera is attached elsewhere.
 */
public final class CharacterPresentation {

    private final Plugin plugin;
    private final Player viewer;
    private Mannequin mannequin;
    private final List<Player> hiddenFrom = new ArrayList<>();
    private final NamespacedKey heightPreviewKey;
    private ItemStack originalMainHand;
    private ItemStack originalOffHand;

    public CharacterPresentation(Plugin plugin, Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.heightPreviewKey = new NamespacedKey(plugin, "creation-height-preview");
    }

    public void start() {
        mannequin = (Mannequin) viewer.getWorld().spawnEntity(viewer.getLocation(), EntityType.MANNEQUIN);
        mannequin.setImmovable(true);
        mannequin.setInvulnerable(true);
        mannequin.setSilent(true);
        mannequin.setCanPickupItems(false);
        mannequin.setCollidable(false);
        mannequin.setRotation(0.0f, -10.0f);
        mannequin.setProfile(ResolvableProfile.resolvableProfile(viewer.getPlayerProfile()));

        copyAppearance();
        hideFromOtherPlayers();
    }

    private void copyAppearance() {
        EntityEquipment source = viewer.getEquipment();
        EntityEquipment target = mannequin.getEquipment();
        if (source == null || target == null) {
            return;
        }

        target.setBoots(copy(source.getBoots()));
        target.setLeggings(copy(source.getLeggings()));
        target.setChestplate(copy(source.getChestplate()));
        originalMainHand = copy(source.getItemInMainHand());
        originalOffHand = copy(source.getItemInOffHand());
        target.setItemInMainHand(copy(originalMainHand));
        target.setItemInOffHand(copy(originalOffHand));
        target.setHelmet(null);
    }

    public void previewMainHand(ItemStack item) {
        if (mannequin == null || mannequin.getEquipment() == null) return;
        mannequin.getEquipment().setItemInMainHand(copy(item));
    }

    public void restorePreview() {
        if (mannequin == null || mannequin.getEquipment() == null) return;
        mannequin.getEquipment().setItemInMainHand(copy(originalMainHand));
        mannequin.getEquipment().setItemInOffHand(copy(originalOffHand));
    }

    /** Applies a temporary, isolated scale modifier to the preview mannequin. */
    public void previewHeight(double height) {
        if (mannequin == null || !Double.isFinite(height)) return;
        AttributeInstance scale = mannequin.getAttribute(Attribute.SCALE);
        if (scale == null) return;
        AttributeModifier previous = scale.getModifier(heightPreviewKey);
        if (previous != null) scale.removeModifier(previous);
        double normalizedScale = Math.max(0.01, height / 1.8);
        scale.addTransientModifier(new AttributeModifier(
                heightPreviewKey,
                normalizedScale - 1.0,
                AttributeModifier.Operation.ADD_NUMBER
        ));
    }

    /** Removes only the temporary height modifier created by this session. */
    public void restoreHeight() {
        if (mannequin == null) return;
        AttributeInstance scale = mannequin.getAttribute(Attribute.SCALE);
        if (scale == null) return;
        AttributeModifier modifier = scale.getModifier(heightPreviewKey);
        if (modifier != null) scale.removeModifier(modifier);
    }

    private ItemStack copy(ItemStack item) {
        return item == null ? null : item.clone();
    }

    private void hideFromOtherPlayers() {
        for (Player other : viewer.getServer().getOnlinePlayers()) {
            if (!other.equals(viewer)) {
                other.hideEntity(plugin, mannequin);
                hiddenFrom.add(other);
            }
        }
    }

    public Entity entity() {
        return mannequin;
    }

    public void close() {
        restoreHeight();
        for (Player other : hiddenFrom) {
            if (other.isOnline() && mannequin != null) {
                other.showEntity(plugin, mannequin);
            }
        }
        hiddenFrom.clear();
        if (mannequin != null && !mannequin.isDead()) {
            mannequin.remove();
        }
        mannequin = null;
        originalMainHand = null;
        originalOffHand = null;
    }
}
