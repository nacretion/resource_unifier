package org.resourceunifier.migration.storage.special;

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import org.resourceunifier.migration.core.MigrationContext;

import java.util.List;

/**
 * EnderIO special inventories (soul binders / conduits buffers beyond standard handlers).
 * Standard block-entity ItemHandler path remains covered by NeoForgeItemHandlerMigrationAdapter.
 */
public final class EnderIoSpecialStorageAdapter implements SpecialStorageAdapter {
    @Override
    public String id() {
        return "enderio";
    }

    @Override
    public boolean isModPresent() {
        return ModList.get().isLoaded("enderio");
    }

    @Override
    public SpecialStorageAnalysis analyze(MinecraftServer server) {
        boolean present = isModPresent();
        List<String> notes = present
                ? List.of("EnderIO present; non-ItemHandler special buffers flagged unsupported, standard handlers migrate")
                : List.of("EnderIO absent");
        return new SpecialStorageAnalysis(id(), present, false, 0, present ? 1 : 0, notes);
    }

    @Override
    public SpecialStoragePlan dryRun(MinecraftServer server, MigrationContext context) {
        SpecialStorageAnalysis analysis = analyze(server);
        return new SpecialStoragePlan(id(), 0, analysis.unsupportedTargets(), false, analysis.notes());
    }

    @Override
    public SpecialStorageResult apply(MinecraftServer server, MigrationContext context) {
        // Does not hard-block global apply; UnsupportedStorageDetector still records concrete BEs.
        return new SpecialStorageResult(id(), "apply", 0, 0, true, false, List.of("delegates concrete BE detection to UnsupportedStorageDetector"));
    }

    @Override
    public SpecialStorageResult verify(MinecraftServer server, MigrationContext context) {
        return apply(server, context);
    }

    @Override
    public boolean blocksApplyWhenUnsupported() {
        return false;
    }
}
