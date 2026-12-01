package net.kingscraft.zenixmc.altarsmp.weapon.knightfall;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public class KnightfallEnchantmentListener implements Listener {
  private static final long WARNING_COOLDOWN_MILLIS = 2000L;
  private static final Map<UUID, Long> LAST_WARNING = new HashMap<>();

  private static void warn(Player player) {
    Long last = LAST_WARNING.get(player.getUniqueId());
    long now = System.currentTimeMillis();
    if (last != null && now - last < WARNING_COOLDOWN_MILLIS) {
      return;
    }
    LAST_WARNING.put(player.getUniqueId(), now);
    player.sendMessage(Component.text("Knightfall enchants unlock through kills. Wind Burst I unlocks at 2 kills; use /knightfall path at 8 kills for Density V or Breach IV.", NamedTextColor.RED));
  }

  @EventHandler
  public void onEnchantItem(EnchantItemEvent event) {
    ItemStack item = event.getItem();
    if (!KnightfallListener.isKnightfall(item)) {
      return;
    }
    boolean blocked = event.getEnchantsToAdd().keySet().removeIf(KnightfallEnchantments::isForbidden);
    if (blocked) {
      warn(event.getEnchanter());
      if (event.getEnchantsToAdd().isEmpty()) {
        event.setCancelled(true);
      }
    }
  }

  @EventHandler
  public void onPrepareAnvil(PrepareAnvilEvent event) {
    ItemStack result = event.getResult();
    if (result == null || !KnightfallListener.isKnightfall(result)) {
      return;
    }
    if (!(event.getView().getPlayer() instanceof Player player)) {
      return;
    }

    ItemStack cleaned = result.clone();
    boolean blocked = false;
    for (Enchantment enchantment : List.of(Enchantment.DENSITY, Enchantment.BREACH, Enchantment.WIND_BURST)) {
      if (cleaned.containsEnchantment(enchantment)) {
        cleaned.removeEnchantment(enchantment);
        blocked = true;
      }
    }
    if (blocked) {
      event.setResult(cleaned);
      warn(player);
    }
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    LAST_WARNING.remove(event.getPlayer().getUniqueId());
  }
}
