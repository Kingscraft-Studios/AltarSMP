package net.kingscraft.zenixmc.altarsmp.weapon.knightfall;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.item.CustomItemRegistry;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** Central place for Knightfall enchant/path application. */
public final class KnightfallEnchantments {
  public static final String DENSITY = "DENSITY";
  public static final String BREACH = "BREACH";
  public static final long CHANGE_COOLDOWN_MILLIS = 24L * 60L * 60L * 1000L;

  public static final NamespacedKey PATH_KEY =
          new NamespacedKey(AltarSMP.getInstance(), "knightfall_path");
  public static final NamespacedKey CHANGED_AT_KEY =
          new NamespacedKey(AltarSMP.getInstance(), "knightfall_path_changed_at");

  private KnightfallEnchantments() {
  }

  public static boolean isForbidden(Enchantment enchantment) {
    return enchantment.equals(Enchantment.DENSITY)
            || enchantment.equals(Enchantment.BREACH)
            || enchantment.equals(Enchantment.WIND_BURST);
  }

  public static String getStoredPath(Player player) {
    return player.getPersistentDataContainer().get(PATH_KEY, PersistentDataType.STRING);
  }

  public static Long getLastChange(Player player) {
    return player.getPersistentDataContainer().get(CHANGED_AT_KEY, PersistentDataType.LONG);
  }

  public static void setPath(Player player, String path) {
    player.getPersistentDataContainer().set(PATH_KEY, PersistentDataType.STRING, path);
    player.getPersistentDataContainer().set(CHANGED_AT_KEY, PersistentDataType.LONG, System.currentTimeMillis());
  }

  /** Applies Wind Burst and the saved Density/Breach path to one Knightfall mace. */
  public static void apply(Player player, ItemStack item) {
    if (player == null || !KnightfallListener.isKnightfall(item)) {
      return;
    }
    ItemMeta meta = item.getItemMeta();
    if (meta == null) {
      return;
    }

    int kills = AltarSMP.getInstance().knightFallKillTracker.getKillCount(player);
    if (kills >= 2 && meta.getEnchantLevel(Enchantment.WIND_BURST) < 1) {
      meta.addEnchant(Enchantment.WIND_BURST, 1, true);
    }

    String path = getStoredPath(player);
    if (path == null) {
      path = meta.getPersistentDataContainer().get(PATH_KEY, PersistentDataType.STRING);
    }
    if (DENSITY.equals(path) || BREACH.equals(path)) {
      Enchantment wanted = DENSITY.equals(path) ? Enchantment.DENSITY : Enchantment.BREACH;
      Enchantment other = DENSITY.equals(path) ? Enchantment.BREACH : Enchantment.DENSITY;
      int level = DENSITY.equals(path) ? 5 : 4;
      meta.removeEnchant(other);
      if (meta.getEnchantLevel(wanted) != level) {
        meta.addEnchant(wanted, level, true);
      }
      meta.getPersistentDataContainer().set(PATH_KEY, PersistentDataType.STRING, path);
    }

    CustomItemRegistry.applyKnightfallDisplay(meta, kills);
    item.setItemMeta(meta);
  }

  public static boolean hasKnightfall(Player player) {
    if (player == null) {
      return false;
    }
    for (ItemStack item : player.getInventory().getContents()) {
      if (KnightfallListener.isKnightfall(item)) {
        return true;
      }
    }
    return KnightfallListener.isKnightfall(player.getInventory().getItemInOffHand());
  }

  /** Applies saved Knightfall enchants to every Knightfall mace the player carries. */
  public static void applyToAll(Player player) {
    if (player == null) {
      return;
    }
    for (ItemStack item : player.getInventory().getContents()) {
      apply(player, item);
    }
    apply(player, player.getInventory().getItemInOffHand());
  }
}
