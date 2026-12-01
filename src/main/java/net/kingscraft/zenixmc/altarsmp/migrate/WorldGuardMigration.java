package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.core.worldguard.WorldGuardHook;

/** Re-reads hooks.worldguard so toggling it works without a restart. */
public final class WorldGuardMigration implements Migration {
   @Override
   public String name() {
      return "worldguard-support";
   }

   @Override
   public void apply() {
      WorldGuardHook.reload();
   }
}
