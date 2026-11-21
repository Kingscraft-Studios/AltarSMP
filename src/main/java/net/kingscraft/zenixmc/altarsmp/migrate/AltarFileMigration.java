package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.altar.AltarManager;

/** Reloads altars.yml and rebuilds both the altar type map and placed altars. */
public final class AltarFileMigration implements Migration {
   @Override
   public String name() {
      return "altars.yml";
   }

   @Override
   public void apply() {
      AltarSMP plugin = AltarSMP.getInstance();
      AltarManager manager = plugin.altarConfigManager;

      // loadAltars() only adds entries, so clear the cached type map first.
      manager.altars.clear();
      manager.loadAltars();
      manager.loadAltarConfig();

      plugin.altarController.removeAllAltars();
      plugin.altarController.loadAltars();
   }
}
