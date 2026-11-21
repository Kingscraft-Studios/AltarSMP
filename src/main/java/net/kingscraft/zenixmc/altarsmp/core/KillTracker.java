package net.kingscraft.zenixmc.altarsmp.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;

/** Tracks one weapon's kill counts inside the shared {@code kills.yml}. */
public class KillTracker {
  protected final AltarSMP plugin;
  protected final KillType killType;
  protected final Map<UUID, Integer> killCounts;

  public KillTracker(AltarSMP plugin, KillType killType) {
    this.plugin = plugin;
    this.killType = killType;
    this.killCounts = new HashMap<>();
    loadKillCounts();
  }

  protected boolean forceMax() {
    return false;
  }

  private ConfigurationSection section() {
    return KillStorage.get(this.plugin).section(this.killType);
  }

  protected void loadKillCounts() {
    ConfigurationSection section = section();
    for (String key : section.getKeys(false)) {
      try {
        UUID uuid = UUID.fromString(key);
        this.killCounts.put(uuid, section.getInt(key + ".kills", 0));
      } catch (IllegalArgumentException exception) {
        this.plugin.getLogger().warning("Invalid UUID in kills.yml (" + this.killType.section() + "): " + key);
      }
    }
  }

  public void incrementKillCount(Player player) {
    UUID uuid = player.getUniqueId();
    int newKillCount = getKillCount(player) + 1;
    this.killCounts.put(uuid, newKillCount);
    store(uuid, player.getName(), newKillCount);
  }

  public int getKillCount(Player player) {
    if (forceMax()) {
      return 10;
    }
    return this.killCounts.getOrDefault(player.getUniqueId(), 0);
  }

  public void setKillCount(Player player, int killCount) {
    if (forceMax()) {
      return;
    }
    UUID uuid = player.getUniqueId();
    this.killCounts.put(uuid, killCount);
    store(uuid, player.getName(), killCount);
  }

  private void store(UUID uuid, String name, int killCount) {
    ConfigurationSection section = section();
    section.set(uuid + ".name", name);
    section.set(uuid + ".kills", killCount);
    KillStorage.get(this.plugin).save();
  }

  public void resetKillCount(Player player) {
    setKillCount(player, 0);
  }

  public void saveDataFile() {
    KillStorage.get(this.plugin).save();
  }

  public void flush() {
    saveDataFile();
  }
}
