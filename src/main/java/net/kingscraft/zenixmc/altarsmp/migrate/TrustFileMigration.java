package net.kingscraft.zenixmc.altarsmp.migrate;

import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.core.TrustManager;

/** Reloads trusts.yml into the live trust manager. */
public final class TrustFileMigration implements Migration {
   @Override
   public String name() {
      return "trusts.yml";
   }

   @Override
   public void apply() {
      if (AltarSMP.trust == null) {
         AltarSMP.trust = new TrustManager();
      } else {
         AltarSMP.trust.reload();
      }
   }
}
