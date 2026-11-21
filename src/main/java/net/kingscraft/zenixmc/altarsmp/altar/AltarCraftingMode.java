package net.kingscraft.zenixmc.altarsmp.altar;

import java.util.Locale;

/** The three altar-crafting presets configured under {@code altar-crafting.mode}. */
public enum AltarCraftingMode {
   ORIGINAL,
   PLAYERS,
   RITUAL;

   public static AltarCraftingMode parse(String raw) {
      if (raw == null || raw.isBlank()) {
         return ORIGINAL;
      }
      try {
         return valueOf(raw.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException exception) {
         return ORIGINAL;
      }
   }
}
