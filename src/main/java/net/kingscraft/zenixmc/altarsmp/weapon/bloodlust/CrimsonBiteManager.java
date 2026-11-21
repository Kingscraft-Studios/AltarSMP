package net.kingscraft.zenixmc.altarsmp.weapon.bloodlust;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import net.kingscraft.zenixmc.altarsmp.vampire.VampireListener;

/**
 * Owns the temporary max-health modifiers used by Crimson Bite.
 *
 * <p>The old implementation used a random modifier key per bite and only tried
 * to remove it from the entity objects that happened to still be around when
 * the timer fired. Logging out (or a restart) destroyed that reference, so the
 * -4 HP modifier survived on the player and even resetting the base value to 20
 * did not remove it. Keys are now deterministic and every modifier is cleaned
 * up on join, quit, respawn and plugin shutdown.</p>
 */
public final class CrimsonBiteManager implements Listener {
  private static final String KEY_PREFIX = "crimson_bite";

  public CrimsonBiteManager() {
  }

  public static NamespacedKey biteKey(Player attacker, LivingEntity victim) {
    return new NamespacedKey(VampireListener.plugin,
        KEY_PREFIX + "_" + attacker.getUniqueId() + "_" + victim.getUniqueId());
  }

  private static NamespacedKey namespaceKey() {
    return new NamespacedKey(VampireListener.plugin, KEY_PREFIX);
  }

  public static boolean isBiteModifier(AttributeModifier modifier) {
    if (modifier == null || modifier.getKey() == null) {
      return false;
    }
    NamespacedKey key = modifier.getKey();
    return key.getNamespace().equals(namespaceKey().getNamespace())
        && key.getKey().startsWith(KEY_PREFIX);
  }

  /** Removes every leftover Crimson Bite modifier and restores the health ratio. */
  public static void cleanup(LivingEntity entity) {
    if (entity == null) {
      return;
    }
    AttributeInstance health = entity.getAttribute(Attribute.MAX_HEALTH);
    if (health == null) {
      return;
    }
    List<AttributeModifier> stale = new ArrayList<>();
    for (AttributeModifier modifier : health.getModifiers()) {
      if (isBiteModifier(modifier)) {
        stale.add(modifier);
      }
    }
    if (stale.isEmpty()) {
      return;
    }
    double previousMax = health.getValue();
    for (AttributeModifier modifier : stale) {
      health.removeModifier(modifier);
    }
    restoreHealth(entity, health, previousMax);
  }

  private static void restoreHealth(LivingEntity entity, AttributeInstance health, double previousMax) {
    if (entity.isDead()) {
      return;
    }
    double newMax = health.getValue();
    double ratio = previousMax > 0.0D ? Math.min(1.0D, entity.getHealth() / previousMax) : 1.0D;
    entity.setHealth(Math.max(1.0D, Math.min(newMax, ratio * newMax)));
  }

  /** Removes one specific modifier, never touching a newer bite that reused the key. */
  static void removeBiteModifier(UUID entityId, NamespacedKey key, AttributeModifier modifier) {
    Entity entity = Bukkit.getEntity(entityId);
    if (!(entity instanceof LivingEntity living)) {
      return;
    }
    AttributeInstance health = living.getAttribute(Attribute.MAX_HEALTH);
    if (health == null) {
      return;
    }
    AttributeModifier current = health.getModifier(key);
    // Compare unique ids, not just the key: a newer bite may have replaced the
    // modifier and its timer must not be cancelled by this older task.
    if (!modifier.equals(current)) {
      return;
    }
    double previousMax = health.getValue();
    health.removeModifier(modifier);
    restoreHealth(living, health, previousMax);
  }

  @EventHandler(priority = EventPriority.MONITOR)
  public void onJoin(PlayerJoinEvent event) {
    cleanup(event.getPlayer());
  }

  @EventHandler(priority = EventPriority.MONITOR)
  public void onQuit(PlayerQuitEvent event) {
    cleanup(event.getPlayer());
  }

  @EventHandler(priority = EventPriority.MONITOR)
  public void onRespawn(PlayerRespawnEvent event) {
    cleanup(event.getPlayer());
  }
}
