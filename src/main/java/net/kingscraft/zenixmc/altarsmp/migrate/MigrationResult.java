package net.kingscraft.zenixmc.altarsmp.migrate;

import java.util.List;

/** Outcome of a full reload, reported back to the command sender. */
public record MigrationResult(List<String> succeeded, List<String> failed, List<String> errors) {

   public boolean allSucceeded() {
      return this.failed.isEmpty();
   }

   public String summary() {
      int total = this.succeeded.size() + this.failed.size();
      return "Reload complete: " + this.succeeded.size() + "/" + total + " migrations succeeded.";
   }
}
