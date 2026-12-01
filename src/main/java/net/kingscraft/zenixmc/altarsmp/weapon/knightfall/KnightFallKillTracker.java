package net.kingscraft.zenixmc.altarsmp.weapon.knightfall;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.core.KillTracker;
import net.kingscraft.zenixmc.altarsmp.core.KillType;
import org.bukkit.entity.Player;

public class KnightFallKillTracker extends KillTracker {
  public KnightFallKillTracker(AltarSMP plugin) {
    super(plugin, KillType.KNIGHTFALL);
  }

  @Override
  public void setKillCount(Player player, int killCount) {
    super.setKillCount(player, killCount);
    if (player == null || !this.plugin.isEnabled()) {
      return;
    }
    this.plugin.getServer().getScheduler().runTask(this.plugin,
            () -> KnightfallEnchantments.applyToAll(player));
  }
}
