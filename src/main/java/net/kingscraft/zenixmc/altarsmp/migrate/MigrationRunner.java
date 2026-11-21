package net.kingscraft.zenixmc.altarsmp.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;

/** Runs every migration in order, isolating failures so one bad file does not abort the rest. */
public final class MigrationRunner {
   private final List<Migration> migrations;

   public MigrationRunner() {
      this.migrations = List.of(
              new ConfigFileMigration(),
              new WorldGuardMigration(),
              new StaticSettingsMigration(),
              new VampireFileMigration(),
              new TrustFileMigration(),
              new AltarFileMigration(),
              new RitualFileMigration(),
              new AltarCraftingMigration()
      );
   }

   public MigrationResult runAll() {
      List<String> succeeded = new ArrayList<>();
      List<String> failed = new ArrayList<>();
      List<String> errors = new ArrayList<>();

      for (Migration migration : this.migrations) {
         try {
            migration.apply();
            succeeded.add(migration.name());
         } catch (Exception exception) {
            failed.add(migration.name());
            errors.add(migration.name() + ": " + exception.getMessage());
            AltarSMP.getInstance().getLogger().log(Level.SEVERE,
                    "Migration failed: " + migration.name(), exception);
         }
      }

      return new MigrationResult(succeeded, failed, errors);
   }
}
