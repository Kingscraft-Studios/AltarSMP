package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.altar.AltarManager;
import net.kingscraft.zenixmc.altarsmp.altar.AltarRitualListener;
import net.kingscraft.zenixmc.altarsmp.bossbar.BossBarManager;
import net.kingscraft.zenixmc.altarsmp.copper.leggings.CopperLeggingsShockwaveAbility;
import net.kingscraft.zenixmc.altarsmp.item.CustomItemRegistry;
import net.kingscraft.zenixmc.altarsmp.weapon.paladin.PaladinEarthAbility;
import org.bukkit.configuration.file.FileConfiguration;

/** Refreshes static fields that were cached from config.yml at startup. */
public final class StaticSettingsMigration implements Migration {
   @Override
   public String name() {
      return "static settings";
   }

   @Override
   public void apply() {
      FileConfiguration config = AltarSMP.getInstance().getConfig();

      AltarManager.rotationSpeed = config.getDouble("settings.rotation_speed", 5.0D) * 0.01D;
      CustomItemRegistry.quickChargeLevel = config.getInt("preEnchantedVulcanQuickchargeLevel", 1);
      AltarRitualListener.reloadConfigValues();

      PaladinEarthAbility.EARTH_SHATTER_COOLDOWN = config.getInt("paladinEarthShatterCooldown", 45);
      PaladinEarthAbility.STALWART_ABSORPTION_COOLDOWN = config.getInt("paladinStalwartAbsorptionCooldown", 45);
      PaladinEarthAbility.STALWART_ABSORPTION_DURATION = config.getInt("paladinStalwartAbsorptionDuration", 5);

      BossBarManager.updateInterval = config.getInt("bossbar_update_interval", 1);
      CopperLeggingsShockwaveAbility.MAX_FALL_DAMAGE = config.getDouble("copperLeggingsMaxDamage", 30.0D);
   }
}
