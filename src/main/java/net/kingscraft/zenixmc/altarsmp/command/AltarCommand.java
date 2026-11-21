package net.kingscraft.zenixmc.altarsmp.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kingscraft.zenixmc.altarsmp.altar.AltarController;
import net.kingscraft.zenixmc.altarsmp.altar.AltarInstance;
import net.kingscraft.zenixmc.altarsmp.altar.AltarManager;
import net.kingscraft.zenixmc.altarsmp.migrate.MigrationResult;
import net.kingscraft.zenixmc.altarsmp.migrate.MigrationRunner;
import net.kingscraft.zenixmc.altarsmp.menu.LegendaryItemConfigMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public record AltarCommand(AltarController altarController, AltarManager altarManager) implements CommandExecutor, TabCompleter {

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length < 1) {
      sendUsage(sender);
      return true;
    }

    String action = args[0].toLowerCase();

    // /altar reload works from console as well as in-game.
    if (action.equals("reload")) {
      MigrationResult result = new MigrationRunner().runAll();
      sender.sendMessage(Component.text(result.summary(),
              result.allSucceeded() ? NamedTextColor.GREEN : NamedTextColor.RED));
      for (String error : result.errors()) {
        sender.sendMessage(Component.text("  " + error, NamedTextColor.RED));
      }
      return true;
    }

    if (!(sender instanceof Player player)) {
      sender.sendMessage(Component.text("Only players can use this command!", NamedTextColor.RED));
      return true;
    }

    // Settings does not require a second argument.
    if (action.equals("settings")) {
      LegendaryItemConfigMenu.openConfigMenu(player);
      return true;
    }

    if (!action.equals("spawn") && !action.equals("remove")) {
      sendUsage(player);
      return true;
    }

    if (args.length < 2) {
      player.sendMessage(Component.text("Usage: /altar <spawn|remove> <type>", NamedTextColor.RED));
      return true;
    }

    String altarType = args[1];

    if (!this.altarManager.getAltarNames().contains(altarType)) {
      player.sendMessage(Component.text("Unknown altar type: " + altarType, NamedTextColor.RED));
      return true;
    }

    return switch (action) {
      case "spawn" -> {
        boolean success = this.altarController.createAltar(player.getLocation().getBlock().getLocation(), altarType);
        player.sendMessage(Component.text(success ? "Altar spawned!" : "Failed to spawn altar!",
                success ? NamedTextColor.GREEN : NamedTextColor.RED));
        yield true;
      }
      case "remove" -> {
        int removedCount = 0;
        for (AltarInstance altarInstance : this.altarController.getAltarsByType(altarType)) {
          if (this.altarController.removeAltar(altarInstance.getLocation())) {
            removedCount++;
          }
        }
        player.sendMessage(Component.text("Removed " + removedCount + " altar(s).", NamedTextColor.GREEN));
        yield true;
      }
      default -> {
        sendUsage(player);
        yield true;
      }
    };
  }

  private static void sendUsage(CommandSender sender) {
    sender.sendMessage(Component.text("Usage: /altar <spawn|remove|settings|reload> <type>", NamedTextColor.RED));
  }

  @Override
  public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
    List<String> suggestions = new ArrayList<>();
    if (args.length == 1) {
      suggestions.addAll(Arrays.asList("spawn", "remove", "settings", "reload"));
      return suggestions;
    }
    if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("remove"))) {
      String prefix = args[1].toUpperCase();
      this.altarManager.getAltarNames().stream()
              .filter(name -> isValidTab(prefix, name))
              .forEach(suggestions::add);
    }
    return suggestions;
  }

  public static boolean isValidTab(String prefix, String name) {
    return name.toUpperCase().startsWith(prefix);
  }

}
