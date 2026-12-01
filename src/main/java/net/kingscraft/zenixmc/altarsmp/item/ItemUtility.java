package net.kingscraft.zenixmc.altarsmp.item;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;

public class ItemUtility {

  private static final Material CHAIN_MATERIAL = resolveChainMaterial();

  private static int getMinorVersion() {
    String version = Bukkit.getMinecraftVersion();
    String[] parts = version.split("\\.");

    if (parts.length == 0)
      return 0;

    try {
      int first = Integer.parseInt(parts[0]);
      if (first == 1 && parts.length > 1)
        return Integer.parseInt(parts[1]);
      return first;
    } catch (NumberFormatException ignored) {
      return 0;
    }
  }

  private static Material resolveChainMaterial() {
    for (String name : new String[]{"IRON_CHAIN", "CHAIN"}) {
      Material material = Material.matchMaterial(name, false);
      if (material != null)
        return material;
    }
    throw new IllegalStateException("No chain material is available on this server version.");
  }

  public static void spawnFlashParticle(Location location) {
    location.getWorld().spawnParticle(Particle.FLASH, location, 1, 0.0D, 0.0D, 0.0D, 0.0D, Color.WHITE);
  }

  public static Material getChainMaterial() {
    return CHAIN_MATERIAL;
  }

  public static void setConsumableData(ItemStack itemStack, String configKey) {
    setConsumableData(itemStack, AltarSMP.getInstance().getConfig().getDouble(configKey, 3.0D));
  }

  public static void setConsumableData(ItemStack itemStack, double seconds) {
    setConsumableData(itemStack, seconds, "");
  }

  public static void setConsumableData(ItemStack itemStack, double seconds, String soundKey) {
    float consumeSeconds = (float) seconds;
    Key consumeSound = Key.key(soundKey);

    ItemUseAnimation animation = getMinorVersion() >= 11 ? ItemUseAnimation.TRIDENT : ItemUseAnimation.BOW;

    itemStack.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable().consumeSeconds(consumeSeconds).animation(animation).hasConsumeParticles(false).sound(consumeSound));
  }
}
