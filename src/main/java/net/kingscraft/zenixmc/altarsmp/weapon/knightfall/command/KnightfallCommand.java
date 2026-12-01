package net.kingscraft.zenixmc.altarsmp.weapon.knightfall.command;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.menu.DialogBuilder;
import net.kingscraft.zenixmc.altarsmp.weapon.knightfall.KnightfallEnchantments;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

/** Handles the optional Density/Breach choice for the Knightfall mace. */
public final class KnightfallCommand implements CommandExecutor, TabCompleter, Listener {

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (!(sender instanceof Player player)) {
      sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
      return true;
    }
    if (args.length == 0 || !args[0].equalsIgnoreCase("path")) {
      player.sendMessage(Component.text("Usage: /knightfall path", NamedTextColor.RED));
      return true;
    }
    if (AltarSMP.getInstance().knightFallKillTracker.getKillCount(player) < 8) {
      player.sendMessage(Component.text("Reach 8 Knightfall kills to unlock your mace path.", NamedTextColor.RED));
      return true;
    }

    String current = KnightfallEnchantments.getStoredPath(player);
    if (current != null) {
      Long lastChange = KnightfallEnchantments.getLastChange(player);
      long elapsed = Math.max(0L, System.currentTimeMillis() - (lastChange == null ? 0L : lastChange));
      long remaining = KnightfallEnchantments.CHANGE_COOLDOWN_MILLIS - elapsed;
      if (remaining > 0) {
        player.sendMessage(Component.text("You can change your Knightfall path again in "
                + formatDuration(remaining) + ".", NamedTextColor.RED));
        return true;
      }
    }

    openPathDialog(player);
    return true;
  }

  @Override
  public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
    if (args.length == 1) {
      return List.of("path");
    }
    return List.of();
  }

  private void openPathDialog(Player player) {
    DialogBuilder.singleOption("knightfall_path")
            .title(Component.text("Knightfall Path", NamedTextColor.RED, TextDecoration.BOLD))
            .description(Component.text("Choose how your Knightfall mace strikes. Changing paths has a 24 hour cooldown."))
            .addOption(KnightfallEnchantments.DENSITY, Component.text("Density V", NamedTextColor.GOLD)
                    .append(Component.text(" - crushing single-target force", NamedTextColor.GRAY)))
            .addOption(KnightfallEnchantments.BREACH, Component.text("Breach IV", NamedTextColor.GOLD)
                    .append(Component.text(" - shatter enemy defenses", NamedTextColor.GRAY)))
            .onOptionSubmit((submitter, choice) -> {
              AltarSMP plugin = AltarSMP.getInstance();
              if (!plugin.isEnabled()) {
                return;
              }
              plugin.getServer().getScheduler().runTask(plugin, () -> selectPath(submitter, choice));
            })
            .show(player);
  }

  private void selectPath(Player player, String choice) {
    String path = choice == null ? "" : choice.toUpperCase(Locale.ROOT);
    if (!path.equals(KnightfallEnchantments.DENSITY) && !path.equals(KnightfallEnchantments.BREACH)) {
      player.sendMessage(Component.text("Invalid Knightfall path.", NamedTextColor.RED));
      return;
    }

    String current = KnightfallEnchantments.getStoredPath(player);
    if (current != null && current.equals(path)) {
      KnightfallEnchantments.applyToAll(player);
      player.sendMessage(Component.text("Knightfall path is already " + path + ".", NamedTextColor.YELLOW));
      return;
    }

    KnightfallEnchantments.setPath(player, path);
    KnightfallEnchantments.applyToAll(player);
    if (KnightfallEnchantments.hasKnightfall(player)) {
      player.sendMessage(Component.text("Knightfall path set to " + path + ".", NamedTextColor.GREEN));
    } else {
      player.sendMessage(Component.text("Knightfall path saved to " + path
              + ". It will be applied when you hold a Knightfall mace.", NamedTextColor.YELLOW));
    }
    player.playSound(player, Sound.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
  }

  private String formatDuration(long millis) {
    long minutes = Math.max(1L, millis / 60000L);
    long hours = minutes / 60L;
    long remainder = minutes % 60L;
    return hours > 0L ? hours + "h " + remainder + "m" : remainder + "m";
  }

  @EventHandler
  public void onPlayerJoin(PlayerJoinEvent event) {
    KnightfallEnchantments.applyToAll(event.getPlayer());
  }

  @EventHandler
  public void onItemHeld(PlayerItemHeldEvent event) {
    ItemStack held = event.getPlayer().getInventory().getItem(event.getNewSlot());
    KnightfallEnchantments.apply(event.getPlayer(), held);
  }
}
