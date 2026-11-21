package net.kingscraft.zenixmc.altarsmp.altar;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;

/**
 * Owns every active RITUAL preset craft. Rituals are stored in rituals.yml with
 * an absolute expiry time so they resume with the correct remaining duration
 * after a restart. If the server was offline when time ran out, they complete
 * as soon as the file is loaded.
 */
public final class CraftingRitualManager implements Listener {
   private static CraftingRitualManager instance;

   private final AltarSMP plugin;
   private final AltarController controller;
   private final File file;
   private FileConfiguration config;
   private final Map<String, CraftingRitual> rituals = new HashMap<>();

   private CraftingRitualManager(AltarSMP plugin, AltarController controller) {
      this.plugin = plugin;
      this.controller = controller;
      if (!plugin.getDataFolder().exists()) {
         plugin.getDataFolder().mkdirs();
      }
      this.file = new File(plugin.getDataFolder(), "rituals.yml");
      if (!this.file.exists()) {
         plugin.saveResource("rituals.yml", false);
      }
      this.config = YamlConfiguration.loadConfiguration(this.file);
   }

   public static synchronized CraftingRitualManager get(AltarSMP plugin, AltarController controller) {
      if (instance == null) {
         instance = new CraftingRitualManager(plugin, controller);
      }
      return instance;
   }

   public static CraftingRitualManager instance() {
      return instance;
   }

   /** Re-reads rituals.yml so pending rituals can be resumed after a reload. */
   public void reloadFromFile() {
      this.config = YamlConfiguration.loadConfiguration(this.file);
   }

   /** Re-binds visuals/settings for rituals that survived a config reload. */
   public void refreshActiveRituals() {
      for (CraftingRitual ritual : this.rituals.values()) {
         AltarInstance altar = this.controller.getAltarInstance(ritual.location());
         if (altar != null) {
            applyRitualVisual(ritual, altar);
         }
      }
   }

   /** Lets the normal rotation task leave ritual altars to their own animation. */
   public boolean isRitualAltar(Location location) {
      return this.rituals.containsKey(CraftingRitual.keyOf(location));
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      // Late joiners should see every ritual that is still running.
      for (CraftingRitual ritual : this.rituals.values()) {
         if (ritual.bossBar() != null) {
            ritual.bossBar().addPlayer(event.getPlayer());
         }
      }
   }

   private static double progress(CraftingRitual ritual) {
      long total = ritual.expiresAt() - ritual.startedAt();
      if (total <= 0L) {
         return 0.0D;
      }
      return Math.max(0.0D, Math.min(1.0D, (double) ritual.remainingMillis() / total));
   }

   private void setupBossBar(CraftingRitual ritual) {
      removeBossBar(ritual);
      if (!AltarCraftingService.ritualBossBar()) {
         return;
      }
      BossBar bar = Bukkit.createBossBar("Altar Ritual - " + ritual.starterName(),
              BarColor.PURPLE, BarStyle.SOLID);
      for (Player player : Bukkit.getOnlinePlayers()) {
         bar.addPlayer(player);
      }
      bar.setProgress(progress(ritual));
      bar.setVisible(true);
      ritual.setBossBar(bar);
   }

   private static void updateBossBar(CraftingRitual ritual) {
      if (ritual.bossBar() != null) {
         ritual.bossBar().setProgress(progress(ritual));
      }
   }

   private static void removeBossBar(CraftingRitual ritual) {
      BossBar bar = ritual.bossBar();
      if (bar == null) {
         return;
      }
      bar.removeAll();
      bar.setVisible(false);
      ritual.setBossBar(null);
   }

   /** Called a few ticks after enable, once worlds and altars are loaded. */
   public void loadRituals() {
      ConfigurationSection section = this.config.getConfigurationSection("rituals");
      if (section == null) {
         return;
      }
      for (String yamlKey : section.getKeys(false)) {
         String path = "rituals." + yamlKey;
         String worldName = this.config.getString(path + ".world");
         World world = worldName == null ? null : Bukkit.getWorld(worldName);
         if (world == null) {
            this.plugin.getLogger().warning("Skipping saved ritual at " + path + ": world not loaded.");
            continue;
         }
         ItemStack reward = readItem(this.config.getString(path + ".item"));
         if (reward == null) {
            this.plugin.getLogger().warning("Skipping saved ritual at " + path + ": missing reward.");
            continue;
         }
         UUID starterId;
         try {
            starterId = UUID.fromString(this.config.getString(path + ".starter-uuid", ""));
         } catch (IllegalArgumentException exception) {
            this.plugin.getLogger().warning("Skipping saved ritual at " + path + ": invalid starter UUID.");
            continue;
         }
         Location location = new Location(world,
                 this.config.getDouble(path + ".x"),
                 this.config.getDouble(path + ".y"),
                 this.config.getDouble(path + ".z"));
         List<ItemStack> extras = new ArrayList<>();
         List<?> rawExtras = this.config.getList(path + ".extra-drops");
         if (rawExtras != null) {
            for (Object raw : rawExtras) {
               ItemStack extra = readItem(raw == null ? null : raw.toString());
               if (extra != null) {
                  extras.add(extra);
               }
            }
         }
         long startedAt = this.config.getLong(path + ".started-at", System.currentTimeMillis());
         long expiresAt = this.config.getLong(path + ".expires-at", startedAt);
         CraftingRitual ritual = new CraftingRitual(location,
                 this.config.getString(path + ".type", ""),
                 starterId,
                 this.config.getString(path + ".starter-name", "Unknown"),
                 reward,
                 extras,
                 this.config.getBoolean(path + ".copper-helmet", false),
                 this.config.getBoolean(path + ".copper-chestplate", false),
                 startedAt,
                 expiresAt);
         this.rituals.put(ritual.key(), ritual);
         schedule(ritual);
         // Re-apply the visual: createAltar() skips the item display for used altars.
         AltarInstance altar = this.controller.getAltarInstance(location);
         if (altar != null) {
            applyRitualVisual(ritual, altar);
         }
      }
      if (!this.rituals.isEmpty()) {
         this.plugin.getLogger().info("Resumed " + this.rituals.size() + " altar ritual(s).");
      }
   }

   /** Items are stored as base64 so YAML never has to round-trip nested maps. */
   private static ItemStack readItem(String encoded) {
      if (encoded == null || encoded.isBlank()) {
         return null;
      }
      try {
         ItemStack item = ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded));
         return item == null || item.getType() == Material.AIR ? null : item;
      } catch (IllegalArgumentException | NullPointerException exception) {
         return null;
      }
   }

   private static String writeItem(ItemStack item) {
      return Base64.getEncoder().encodeToString(item.serializeAsBytes());
   }

   /** Starts a ritual for an altar that already had its ingredients consumed. */
   public void startRitual(AltarInstance altar, Player starter, ItemStack reward) {
      String type = altar.getType();
      List<ItemStack> extras = new ArrayList<>();
      if (type.equalsIgnoreCase("crazyslots")) {
         extras.add(new ItemStack(Material.DRAGON_EGG));
      }
      boolean copperHelmet = type.equalsIgnoreCase("copperhelmet");
      boolean copperChestplate = type.equalsIgnoreCase("copperchestplate");
      UUID starterId = starter.getUniqueId();
      if (copperHelmet) {
         AltarRitualListener.copperHelmetPlayers.put(starterId, starterId);
      }
      if (copperChestplate) {
         AltarRitualListener.copperChestplatePlayers.put(starterId, starterId);
      }

      long now = System.currentTimeMillis();
      long expires = now + AltarCraftingService.ritualDurationMinutes() * 60_000L;
      CraftingRitual ritual = new CraftingRitual(altar.getLocation(), type, starterId,
              starter.getName(), reward, extras, copperHelmet, copperChestplate, now, expires);
      this.rituals.put(ritual.key(), ritual);

      // The STRUCTURE_BLOCK stays as the altar base until the reward drops.
      this.controller.setAltarUsed(altar.getLocation(), true);

      if (AltarCraftingService.announceRitualStart()) {
         Bukkit.broadcast(AltarCraftingService.ritualStartMessage(starter.getName(),
                 altar.getLocation(), AltarCraftingService.ritualDurationMinutes()));
         AltarCraftingService.playToAll(Sound.BLOCK_NOTE_BLOCK_BELL, 1.2F);
      }

      save();
      schedule(ritual);
      applyRitualVisual(ritual, altar);
   }

   /** Swaps the normal altar display for the larger, animated ritual display. */
   private void applyRitualVisual(CraftingRitual ritual, AltarInstance altar) {
      altar.removeHolograms();

      ItemDisplay display = altar.getItemDisplay();
      if (display == null || display.isDead()) {
         this.controller.spawnItemDisplay(altar, ritual.location(), ritual.altarType());
         display = altar.getItemDisplay();
      }
      if (display != null && !display.isDead()) {
         ritual.setItemDisplay(display);
         float scale = AltarCraftingService.ritualItemScale();
         Transformation transformation = display.getTransformation();
         transformation.getScale().set(scale, scale, scale);
         display.setInterpolationDelay(0);
         display.setInterpolationDuration(10);
         display.setTransformation(transformation);
      }
      setupBossBar(ritual);
      startVisualTask(ritual);
   }

   /** Takes over rotation/bob for one ritual and draws the flashy particles. */
   private void startVisualTask(CraftingRitual ritual) {
      ritual.cancelVisualTask();
      BukkitTask visual = new BukkitRunnable() {
         private long ticks = 0L;
         private float ringRadius = 0.4F;

         @Override
         public void run() {
            this.ticks++;
            updateBossBar(ritual);

            ItemDisplay display = ritual.itemDisplay();
            if (display == null || display.isDead()) {
               AltarInstance altar = controller.getAltarInstance(ritual.location());
               if (altar != null && altar.getItemDisplay() != null && !altar.getItemDisplay().isDead()) {
                  display = altar.getItemDisplay();
                  ritual.setItemDisplay(display);
               }
            }
            if (display != null && !display.isDead()) {
               Transformation transformation = display.getTransformation();
               transformation.getLeftRotation().set(new AxisAngle4f(this.ticks * 0.055F, 0.0F, 1.0F, 0.0F));
               // Translation is relative to the display entity, which already
               // sits at the hologram height above the structure block.
               transformation.getTranslation().set(0.0F,
                       (float) Math.sin(this.ticks * 0.17D) * 0.35F, 0.0F);
               display.setInterpolationDelay(0);
               display.setInterpolationDuration(2);
               display.setTransformation(transformation);
            }

            if (AltarCraftingService.ritualParticles() && this.ticks % 3L == 0L) {
               this.ringRadius += 0.35F;
               if (this.ringRadius > 3.0F) {
                  this.ringRadius = 0.4F;
               }
               spawnRitualParticles(ritual, this.ringRadius);
            }
         }
      }.runTaskTimer(this.plugin, 1L, 1L);
      ritual.setVisualTask(visual);
   }

   private void spawnRitualParticles(CraftingRitual ritual, float ringRadius) {
      World world = Bukkit.getWorld(ritual.worldName());
      if (world == null) {
         return;
      }
      Location base = ritual.location().clone().add(0.5D, 0.15D, 0.5D);
      Location item = ritual.location().clone().add(0.5D,
              this.controller.getItemDisplayScale(ritual.altarType()), 0.5D);

      // Swirling energy at the altar base.
      world.spawnParticle(Particle.PORTAL, base, 12, 0.45D, 0.2D, 0.45D, 0.03D);

      // Vertical beam column connecting the base to the floating legendary.
      for (int i = 0; i < 6; i++) {
         world.spawnParticle(Particle.END_ROD, base.clone().add(0.0D, i * 0.45D, 0.0D),
                 3, 0.14D, 0.04D, 0.14D, 0.01D);
      }

      // Expanding gold ring that resets outward.
      Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(255, 215, 0), 1.4F);
      for (int i = 0; i < 20; i++) {
         double angle = i * (Math.PI * 2.0D / 20.0D);
         world.spawnParticle(Particle.DUST,
                 base.clone().add(Math.cos(angle) * ringRadius, 0.05D, Math.sin(angle) * ringRadius),
                 1, 0.0D, 0.0D, 0.0D, 0.0D, gold);
      }

      // Sparks around the enlarged item.
      world.spawnParticle(Particle.GLOW, item, 8, 0.7D, 0.7D, 0.7D, 0.02D);
   }

   private void schedule(CraftingRitual ritual) {
      ritual.cancelTasks();
      long delayTicks = Math.max(1L, ritual.remainingMillis() / 50L);
      BukkitTask task = new BukkitRunnable() {
         @Override
         public void run() {
            complete(ritual);
         }
      }.runTaskLater(this.plugin, delayTicks);
      ritual.setTask(task);

      int intervalMinutes = AltarCraftingService.ritualReminderMinutes();
      if (intervalMinutes > 0 && AltarCraftingService.announceReminders()) {
         long period = intervalMinutes * 60L * 20L;
         BukkitTask reminders = new BukkitRunnable() {
            @Override
            public void run() {
               if (ritual.isExpired()) {
                  cancel();
                  return;
               }
               if (AltarCraftingService.announceReminders()) {
                  Bukkit.broadcast(AltarCraftingService.ritualReminderMessage(
                          ritual.starterName(), ritual.location(), ritual.remainingMinutes()));
               }
            }
         }.runTaskTimer(this.plugin, period, period);
         ritual.setReminderTask(reminders);
      }
   }

   private void complete(CraftingRitual ritual) {
      if (!this.rituals.containsKey(ritual.key())) {
         return;
      }
      this.rituals.remove(ritual.key());
      ritual.cancelTasks();
      removeBossBar(ritual);

      World world = Bukkit.getWorld(ritual.worldName());
      if (world == null) {
         this.plugin.getLogger().warning("Could not complete ritual at " + ritual.key() + ": world is not loaded.");
      } else {
         // Drop on the altar's Y column and let it settle on the STRUCTURE_BLOCK.
         // No lightning: the resulting fire can destroy non-fireproof legendaries.
         Location dropLocation = ritual.dropLocation(world);
         drop(world, dropLocation, ritual.reward());
         for (ItemStack extra : ritual.extraDrops()) {
            drop(world, dropLocation, extra);
         }
         if (AltarCraftingService.announceRitualCompletion()) {
            Bukkit.broadcast(AltarCraftingService.ritualCompleteMessage(ritual.starterName(),
                    AltarManager.getItemDisplayName(ritual.reward()), ritual.location()));
            AltarCraftingService.playToAll(Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
         }
      }

      AltarInstance altar = this.controller.getAltarInstance(ritual.location());
      if (altar != null) {
         this.controller.setAltarUsed(ritual.location(), true);
         this.controller.removeAltar(ritual.location());
      }
      save();
   }

   private static void drop(World world, Location location, ItemStack item) {
      Item dropped = world.dropItem(location, item);
      dropped.setUnlimitedLifetime(true);
   }

   public void save() {
      this.config.set("rituals", null);
      for (CraftingRitual ritual : this.rituals.values()) {
         String path = "rituals." + yamlKey(ritual.key());
         ConfigurationSection section = this.config.createSection(path);
         Location location = ritual.location();
         section.set("world", location.getWorld().getName());
         section.set("x", location.getX());
         section.set("y", location.getY());
         section.set("z", location.getZ());
         section.set("type", ritual.altarType());
         section.set("starter-uuid", ritual.starterId().toString());
         section.set("starter-name", ritual.starterName());
         section.set("started-at", ritual.startedAt());
         section.set("expires-at", ritual.expiresAt());
         section.set("copper-helmet", ritual.copperHelmet());
         section.set("copper-chestplate", ritual.copperChestplate());
         section.set("item", writeItem(ritual.reward()));
         List<String> extras = new ArrayList<>();
         for (ItemStack extra : ritual.extraDrops()) {
            extras.add(writeItem(extra));
         }
         section.set("extra-drops", extras);
      }
      try {
         this.config.save(this.file);
      } catch (IOException exception) {
         this.plugin.getLogger().severe("Failed to save rituals.yml!");
         exception.printStackTrace();
      }
   }

   /** Cancels timers and flushes the remaining time to disk. */
   public void shutdown() {
      for (CraftingRitual ritual : this.rituals.values()) {
         ritual.cancelTasks();
         removeBossBar(ritual);
      }
      save();
      this.rituals.clear();
   }

   private static String yamlKey(String key) {
      return key.replace('.', '_');
   }
}
