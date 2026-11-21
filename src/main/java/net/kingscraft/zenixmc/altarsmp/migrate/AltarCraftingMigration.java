package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.altar.CraftingRitualManager;

/** Applies altar-crafting preset changes to cached state and active rituals. */
public final class AltarCraftingMigration implements Migration {
   @Override
   public String name() {
      return "altar-crafting preset";
   }

   @Override
   public void apply() {
      // Reconfigure the PLAYERS threshold from the reloaded config.
      if (AltarSMP.getInstance().altarCraftingListener != null) {
         AltarSMP.getInstance().altarCraftingListener.refresh();
      }

      // In-flight rituals keep their original timers; only their visuals and
      // boss bars are refreshed so new preset settings take effect immediately.
      CraftingRitualManager manager = CraftingRitualManager.instance();
      if (manager != null) {
         manager.refreshActiveRituals();
      }
   }
}
