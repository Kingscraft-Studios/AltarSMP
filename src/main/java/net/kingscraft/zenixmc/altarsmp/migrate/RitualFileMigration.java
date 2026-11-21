package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.altar.CraftingRitualManager;

/** Flushes active rituals to rituals.yml, reloads it, and resumes with correct timers. */
public final class RitualFileMigration implements Migration {
   @Override
   public String name() {
      return "rituals.yml";
   }

   @Override
   public void apply() {
      CraftingRitualManager manager = CraftingRitualManager.instance();
      if (manager == null) {
         return;
      }
      manager.shutdown();
      manager.reloadFromFile();
      manager.loadRituals();
   }
}
