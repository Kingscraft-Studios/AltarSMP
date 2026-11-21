package net.kingscraft.zenixmc.altarsmp.altar;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Reads the {@code altar-crafting} config section and owns the hardcoded
 * messages/sounds used by the PLAYERS and RITUAL presets. Text and audio are
 * deliberately not configurable; only the toggles and numbers live in config.
 */
public final class AltarCraftingService {
   private static final String ROOT = "altar-crafting";

   private AltarCraftingService() {
   }

   // ── Mode ────────────────────────────────────────────────────────────────

   public static AltarCraftingMode mode() {
      return AltarCraftingMode.parse(AltarSMP.getInstance().getConfig()
              .getString(ROOT + ".mode", "ORIGINAL"));
   }

   public static boolean isOriginal() {
      return mode() == AltarCraftingMode.ORIGINAL;
   }

   public static boolean isPlayers() {
      return mode() == AltarCraftingMode.PLAYERS;
   }

   public static boolean isRitual() {
      return mode() == AltarCraftingMode.RITUAL;
   }

   // ── PLAYERS preset ──────────────────────────────────────────────────────

   public static int requiredPlayers() {
      return Math.max(0, AltarSMP.getInstance().getConfig()
              .getInt(ROOT + ".players.required-players", 6));
   }

   public static boolean countOps() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".players.count-ops", true);
   }

   public static boolean announcePlayers() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".players.announce", true);
   }

   public static long lockedMessageCooldownMs() {
      return Math.max(0L, AltarSMP.getInstance().getConfig()
              .getInt(ROOT + ".players.locked-message-cooldown", 2)) * 1000L;
   }

   /** Counts online players, optionally ignoring one (used on join/quit). */
   public static int countPlayers(Player exclude) {
      int count = 0;
      for (Player player : Bukkit.getOnlinePlayers()) {
         if (exclude != null && player.getUniqueId().equals(exclude.getUniqueId())) {
            continue;
         }
         if (countOps() || !player.isOp()) {
            count++;
         }
      }
      return count;
   }

   public static boolean playersUnlocked() {
      return countPlayers(null) >= requiredPlayers();
   }

   // ── RITUAL preset ───────────────────────────────────────────────────────

   public static int ritualDurationMinutes() {
      return Math.max(1, AltarSMP.getInstance().getConfig()
              .getInt(ROOT + ".ritual.duration-minutes", 5));
   }

   public static boolean announceRitualStart() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".ritual.announce-start", true);
   }

   public static boolean announceRitualCompletion() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".ritual.announce-completion", true);
   }

   public static boolean announceReminders() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".ritual.announce-reminders", true);
   }

   public static int ritualReminderMinutes() {
      return Math.max(0, AltarSMP.getInstance().getConfig()
              .getInt(ROOT + ".ritual.reminder-interval-minutes", 1));
   }

   public static float ritualItemScale() {
      return (float) Math.max(0.1D, AltarSMP.getInstance().getConfig()
              .getDouble(ROOT + ".ritual.item-display-scale", 2.5D));
   }

   public static boolean ritualParticles() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".ritual.ritual-particles", true);
   }

   public static boolean ritualBossBar() {
      return AltarSMP.getInstance().getConfig()
              .getBoolean(ROOT + ".ritual.ritual-bossbar", true);
   }

   // ── Sounds (hardcoded) ──────────────────────────────────────────────────

   public static void playTo(Player player, Sound sound, float pitch) {
      player.playSound(player.getLocation(), sound, 1.0F, pitch);
   }

   public static void playToAll(Sound sound, float pitch) {
      for (Player player : Bukkit.getOnlinePlayers()) {
         playTo(player, sound, pitch);
      }
   }

   // ── Messages (hardcoded) ────────────────────────────────────────────────

   public static Component playersLockedMessage(int players, int required) {
      return Component.text()
              .append(Component.text("Altar crafting requires at least ", NamedTextColor.RED))
              .append(Component.text(required, NamedTextColor.WHITE, TextDecoration.BOLD))
              .append(Component.text(" players online. ", NamedTextColor.RED))
              .append(Component.text("(" + players + "/" + required + ")", NamedTextColor.GRAY))
              .build();
   }

   public static Component playersActivatedMessage(int players, int required) {
      return Component.text()
              .append(Component.text("Altar crafting is now ", NamedTextColor.GREEN))
              .append(Component.text("ACTIVE", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
              .append(Component.text(" ", NamedTextColor.GREEN))
              .append(Component.text("(" + players + "/" + required + " players online)", NamedTextColor.GRAY))
              .build();
   }

   public static Component playersDeactivatedMessage(int players, int required) {
      return Component.text()
              .append(Component.text("Altar crafting is now ", NamedTextColor.RED))
              .append(Component.text("DISABLED", NamedTextColor.DARK_RED, TextDecoration.BOLD))
              .append(Component.text(" ", NamedTextColor.RED))
              .append(Component.text("(" + players + "/" + required + " players online)", NamedTextColor.GRAY))
              .build();
   }

   public static Component ritualStartMessage(String starter, Location location, int minutes) {
      return Component.text()
              .append(Component.text("========== ", NamedTextColor.GOLD))
              .append(Component.text("ALTAR RITUAL STARTED", NamedTextColor.YELLOW, TextDecoration.BOLD))
              .append(Component.text(" ==========", NamedTextColor.GOLD))
              .append(Component.newline())
              .append(Component.text("Started by: ", NamedTextColor.GRAY))
              .append(Component.text(starter, NamedTextColor.WHITE))
              .append(Component.newline())
              .append(coordinatesLine(location))
              .append(Component.newline())
              .append(Component.text("The legendary will drop in ", NamedTextColor.GRAY))
              .append(Component.text(minutes + " minute(s)", NamedTextColor.YELLOW))
              .append(Component.text(".", NamedTextColor.GRAY))
              .build();
   }

   public static Component ritualReminderMessage(String starter, Location location, int minutesLeft) {
      return Component.text()
              .append(Component.text("[Ritual] ", NamedTextColor.GOLD, TextDecoration.BOLD))
              .append(Component.text(starter + "'s ritual", NamedTextColor.YELLOW))
              .append(Component.text(" finishes in ", NamedTextColor.GRAY))
              .append(Component.text(minutesLeft + " minute(s)", NamedTextColor.WHITE))
              .append(Component.text(" at ", NamedTextColor.GRAY))
              .append(Component.text(coordinates(location), NamedTextColor.WHITE))
              .build();
   }

   public static Component ritualCompleteMessage(String starter, Component itemName, Location location) {
      return Component.text()
              .append(Component.text("========== ", NamedTextColor.GOLD))
              .append(Component.text("RITUAL COMPLETE", NamedTextColor.YELLOW, TextDecoration.BOLD))
              .append(Component.text(" ==========", NamedTextColor.GOLD))
              .append(Component.newline())
              .append(Component.text(starter, NamedTextColor.WHITE))
              .append(Component.text("'s ritual finished! ", NamedTextColor.GRAY))
              .append(itemName.colorIfAbsent(NamedTextColor.GOLD).decorate(TextDecoration.BOLD))
              .append(Component.text(" has dropped.", NamedTextColor.GRAY))
              .append(Component.newline())
              .append(coordinatesLine(location))
              .build();
   }

   private static Component coordinatesLine(Location location) {
      return Component.text()
              .append(Component.text("Coordinates: ", NamedTextColor.GRAY))
              .append(Component.text(coordinates(location), NamedTextColor.WHITE))
              .append(Component.text(" | Dimension: ", NamedTextColor.GRAY))
              .append(Component.text(dimension(location), NamedTextColor.WHITE))
              .build();
   }

   private static String coordinates(Location location) {
      return "x: " + location.getBlockX() + ", y: " + location.getBlockY()
              + ", z: " + location.getBlockZ();
   }

   private static String dimension(Location location) {
      World world = location.getWorld();
      if (world == null) {
         return "unknown";
      }
      return world.getEnvironment().name() + " (" + world.getName() + ")";
   }
}
