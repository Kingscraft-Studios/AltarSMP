package net.kingscraft.zenixmc.altarsmp.weapon.bloodlust;

import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Removes one bite's temporary health modifiers. Entities are looked up again
 * by UUID instead of holding stale references, and cleanup also happens on
 * join/quit/respawn so a logout can never leave the drain behind.
 */
class CrimsonBiteModifierTask extends BukkitRunnable {
  private final NamespacedKey key;
  private final UUID victimId;
  private final UUID attackerId;
  private final AttributeModifier victimModifier;
  private final AttributeModifier attackerModifier;

  CrimsonBiteModifierTask(NamespacedKey key, UUID victimId, AttributeModifier victimModifier,
                          UUID attackerId, AttributeModifier attackerModifier) {
    this.key = key;
    this.victimId = victimId;
    this.victimModifier = victimModifier;
    this.attackerId = attackerId;
    this.attackerModifier = attackerModifier;
  }

  public void run() {
    CrimsonBiteManager.removeBiteModifier(this.victimId, this.key, this.victimModifier);
    CrimsonBiteManager.removeBiteModifier(this.attackerId, this.key, this.attackerModifier);
  }
}
