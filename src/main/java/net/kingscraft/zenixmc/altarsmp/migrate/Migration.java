package net.kingscraft.zenixmc.altarsmp.migrate;

/** One step of {@code /altar reload}. Runs on the main thread. */
public interface Migration {
   String name();

   void apply() throws Exception;
}
