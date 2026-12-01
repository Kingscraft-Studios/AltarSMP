package net.kingscraft.zenixmc.altarsmp.vampire;

import io.papermc.paper.world.MoonPhase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

class VampireSunAndMoonTask extends BukkitRunnable {
  private static final Component VAMPIRE_BLOOD_MOON_MSG = Component.text("The blood moon is rising.", NamedTextColor.RED);

  public void run() {
    for (World world : Bukkit.getWorlds()) {
      if (world.getMoonPhase() == MoonPhase.FULL_MOON) {
        if (!world.getPlayers().isEmpty() && VampireEventManager.markBloodMoonAnnounced(world)) {
          for (Player player : world.getPlayers()) {
            player.sendMessage(VAMPIRE_BLOOD_MOON_MSG);
            if (VampireEventManager.isVampire(player))
              player.addPotionEffect(new PotionEffect(PotionEffectType.HEALTH_BOOST, 18000, 4));
          }
        }
      } else {
        VampireEventManager.clearBloodMoonAnnouncement(world);
      }
    }

    for (Player player : Bukkit.getOnlinePlayers()) {
      if (VampireEventManager.isPale(player)) {
        if (player.getWorld().isClearWeather()) {
          player.addPotionEffect(new PotionEffect(PotionEffectType.HEALTH_BOOST, 40, 0));
          continue;
        }
        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0));
        continue;
      }

      if (VampireEventManager.isVampire(player)) {
        if (!player.getWorld().isDayTime()) {
          player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0));
          player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 40, 0));
          player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0));
          continue;
        }

        if (VampireEventManager.isExposedToSun(player))
          player.setFireTicks(80);
      }
    }
  }
}
