package net.kingscraft.zenixmc.altarsmp.migrate;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import net.kingscraft.zenixmc.altarsmp.core.luckperms.LuckPermsHook;
import net.kingscraft.zenixmc.altarsmp.vampire.VampireEventManager;

/** Reloads vampire.yml and re-reads the vampire values from config.yml. */
public final class VampireFileMigration implements Migration {
   @Override
   public String name() {
      return "vampire.yml";
   }

   @Override
   public void apply() {
      VampireEventManager.loadVampireData();
      VampireEventManager.reloadConfigValues();
      LuckPermsHook.reload();
      for (Player player : Bukkit.getOnlinePlayers())
        VampireEventManager.updatePlayerDisplay(player);
      // Start or stop the sun-damage task to match the reloaded toggle.
      VampireEventManager.syncSunDamageTask();
   }
}
