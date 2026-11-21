package net.kingscraft.zenixmc.altarsmp.altar;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/** One in-flight RITUAL preset craft. Kept in memory and saved to rituals.yml. */
public final class CraftingRitual {
   private final String key;
   private final Location altarLocation;
   private final String altarType;
   private final UUID starterId;
   private final String starterName;
   private final ItemStack reward;
   private final List<ItemStack> extraDrops;
   private final boolean copperHelmet;
   private final boolean copperChestplate;
   private final long startedAt;
   private final long expiresAt;

   private ItemDisplay itemDisplay;
   private BossBar bossBar;
   private BukkitTask task;
   private BukkitTask reminderTask;
   private BukkitTask visualTask;

   public CraftingRitual(Location altarLocation, String altarType, UUID starterId, String starterName,
                         ItemStack reward, List<ItemStack> extraDrops, boolean copperHelmet,
                         boolean copperChestplate, long startedAt, long expiresAt) {
      this.key = keyOf(altarLocation);
      this.altarLocation = altarLocation.clone();
      this.altarType = altarType;
      this.starterId = starterId;
      this.starterName = starterName;
      this.reward = reward;
      this.extraDrops = new ArrayList<>(extraDrops);
      this.copperHelmet = copperHelmet;
      this.copperChestplate = copperChestplate;
      this.startedAt = startedAt;
      this.expiresAt = expiresAt;
   }

   public static String keyOf(Location location) {
      return location.getWorld().getName() + "_" + location.getBlockX() + "_"
              + location.getBlockY() + "_" + location.getBlockZ();
   }

   public String key() {
      return this.key;
   }

   public Location location() {
      return this.altarLocation.clone();
   }

   public String worldName() {
      return this.altarLocation.getWorld().getName();
   }

   public String altarType() {
      return this.altarType;
   }

   public UUID starterId() {
      return this.starterId;
   }

   public String starterName() {
      return this.starterName;
   }

   public ItemStack reward() {
      return this.reward;
   }

   public List<ItemStack> extraDrops() {
      return this.extraDrops;
   }

   public boolean copperHelmet() {
      return this.copperHelmet;
   }

   public boolean copperChestplate() {
      return this.copperChestplate;
   }

   public long startedAt() {
      return this.startedAt;
   }

   public long expiresAt() {
      return this.expiresAt;
   }

   /** Straight above the STRUCTURE_BLOCK so the drop lands on the altar base. */
   public Location dropLocation(World world) {
      return new Location(world, this.altarLocation.getX() + 0.5D,
              this.altarLocation.getY() + 1.0D, this.altarLocation.getZ() + 0.5D);
   }

   public long remainingMillis() {
      return Math.max(0L, this.expiresAt - System.currentTimeMillis());
   }

   public int remainingMinutes() {
      return (int) Math.max(1L, (this.remainingMillis() + 59_999L) / 60_000L);
   }

   public boolean isExpired() {
      return remainingMillis() <= 0L;
   }

   public ItemDisplay itemDisplay() {
      return this.itemDisplay;
   }

   public void setItemDisplay(ItemDisplay itemDisplay) {
      this.itemDisplay = itemDisplay;
   }

   public BossBar bossBar() {
      return this.bossBar;
   }

   public void setBossBar(BossBar bossBar) {
      this.bossBar = bossBar;
   }

   public void setTask(BukkitTask task) {
      this.task = task;
   }

   public void setReminderTask(BukkitTask reminderTask) {
      this.reminderTask = reminderTask;
   }

   public void setVisualTask(BukkitTask visualTask) {
      this.visualTask = visualTask;
   }

   public void cancelVisualTask() {
      if (this.visualTask != null) {
         this.visualTask.cancel();
         this.visualTask = null;
      }
   }

   public void cancelTasks() {
      cancelVisualTask();
      if (this.task != null) {
         this.task.cancel();
         this.task = null;
      }
      if (this.reminderTask != null) {
         this.reminderTask.cancel();
         this.reminderTask = null;
      }
   }
}
