package net.kingscraft.zenixmc.altarsmp.migrate;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import org.bukkit.configuration.file.YamlConfiguration;

/** Reloads config.yml and re-applies the bundled defaults, matching onEnable. */
public final class ConfigFileMigration implements Migration {
   @Override
   public String name() {
      return "config.yml";
   }

   @Override
   public void apply() throws Exception {
      AltarSMP plugin = AltarSMP.getInstance();
      plugin.reloadConfig();

      try (InputStream stream = plugin.getResource("config.yml")) {
         if (stream == null) {
            return;
         }
         YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                 new InputStreamReader(stream, StandardCharsets.UTF_8));
         plugin.getConfig().setDefaults(defaults);
         plugin.getConfig().options().copyDefaults(true);
         plugin.saveConfig();
      }
   }
}
