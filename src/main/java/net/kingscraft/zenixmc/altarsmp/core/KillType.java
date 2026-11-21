package net.kingscraft.zenixmc.altarsmp.core;

/** The weapon kill counters stored in the shared {@code kills.yml}. */
public enum KillType {
   KNIGHTFALL("KnightFall"),
   ANCIENTBLADE("AncientBlade"),
   BLOODLUST("BloodLust");

   private final String section;

   KillType(String section) {
      this.section = section;
   }

   public String section() {
      return this.section;
   }
}
