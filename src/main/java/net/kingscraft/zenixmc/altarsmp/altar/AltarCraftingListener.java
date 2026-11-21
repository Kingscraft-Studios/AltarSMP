package net.kingscraft.zenixmc.altarsmp.altar;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Announces when the online population crosses the PLAYERS preset threshold.
 * Registered unconditionally, but does nothing unless that preset is active.
 */
public final class AltarCraftingListener implements Listener {
   private boolean unlocked;

   public AltarCraftingListener() {
      refresh();
   }

   /** Recomputes the cached population gate after the preset settings change. */
   public void refresh() {
      this.unlocked = AltarCraftingService.playersUnlocked();
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      // Join/quit events fire before the server's online list is final.
      Bukkit.getScheduler().runTask(AltarSMP.getInstance(), this::updatePopulation);
   }

   @EventHandler
   public void onPlayerQuit(PlayerQuitEvent event) {
      Bukkit.getScheduler().runTask(AltarSMP.getInstance(), this::updatePopulation);
   }

   private void updatePopulation() {
      if (!AltarCraftingService.isPlayers()) {
         return;
      }
      int required = AltarCraftingService.requiredPlayers();
      int players = AltarCraftingService.countPlayers(null);
      boolean nowUnlocked = players >= required;
      if (nowUnlocked == this.unlocked) {
         return;
      }
      this.unlocked = nowUnlocked;

      if (!AltarCraftingService.announcePlayers()) {
         return;
      }
      Bukkit.broadcast(nowUnlocked
              ? AltarCraftingService.playersActivatedMessage(players, required)
              : AltarCraftingService.playersDeactivatedMessage(players, required));
      AltarCraftingService.playToAll(Sound.BLOCK_NOTE_BLOCK_BELL, nowUnlocked ? 1.4F : 0.8F);
   }
}
