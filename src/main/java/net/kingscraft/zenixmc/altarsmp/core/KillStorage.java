package net.kingscraft.zenixmc.altarsmp.core;

import java.io.File;
import java.io.IOException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;

/**
 * Single backing store for every kill counter. All {@link KillTracker}s share
 * one FileConfiguration so a save from one tracker cannot wipe another's data.
 */
public final class KillStorage {
   private static KillStorage instance;

   private final AltarSMP plugin;
   private final File dataFile;
   private final FileConfiguration config;

   private KillStorage(AltarSMP plugin) {
      this.plugin = plugin;
      if (!plugin.getDataFolder().exists()) {
         plugin.getDataFolder().mkdirs();
      }
      this.dataFile = new File(plugin.getDataFolder(), "kills.yml");
      if (!this.dataFile.exists()) {
         try {
            this.dataFile.createNewFile();
         } catch (IOException exception) {
            exception.printStackTrace();
         }
      }
      this.config = YamlConfiguration.loadConfiguration(this.dataFile);
   }

   public static synchronized KillStorage get(AltarSMP plugin) {
      if (instance == null) {
         instance = new KillStorage(plugin);
      }
      return instance;
   }

   public ConfigurationSection section(KillType type) {
      ConfigurationSection section = this.config.getConfigurationSection(type.section());
      if (section == null) {
         section = this.config.createSection(type.section());
      }
      return section;
   }

   public void save() {
      try {
         this.config.save(this.dataFile);
      } catch (IOException exception) {
         this.plugin.getLogger().severe("Failed to save kills.yml!");
         exception.printStackTrace();
      }
   }
}
