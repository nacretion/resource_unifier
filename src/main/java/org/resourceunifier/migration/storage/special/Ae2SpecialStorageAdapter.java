package org.resourceunifier.migration.storage.special;

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import org.resourceunifier.migration.core.MigrationContext;

import java.util.ArrayList;
import java.util.List;

/**
 * AE2 / InfiniteStorageCell special storage.
 * Safe detection + documented gap: no public bulk cell rewrite API used.
 * Does not mark unsupportedTargets merely because the mod is installed; concrete
 * cell inventories are reported by UnsupportedStorageDetector during chunk scans.
 */
public final class Ae2SpecialStorageAdapter implements SpecialStorageAdapter {
    @Override
    public String id() {
        return "ae2";
    }

    @Override
    public boolean isModPresent() {
        return ModList.get().isLoaded("ae2") || ModList.get().isLoaded("appliedenergistics2");
    }

    @Override
    public SpecialStorageAnalysis analyze(MinecraftServer server) {
        List<String> notes = new ArrayList<>();
        boolean present = isModPresent();
        boolean infinite = ModList.get().isLoaded("infinitestoragecell");
        if (present) {
            notes.add("AE2 detected; network/cell contents require dedicated AE2 API — not claimed supported");
        }
        if (infinite) {
            notes.add("InfiniteStorageCell detected; not claimed supported");
        }
        return new SpecialStorageAnalysis(id(), present || infinite, false, 0, 0, notes);
    }

    @Override
    public SpecialStoragePlan dryRun(MinecraftServer server, MigrationContext context) {
        SpecialStorageAnalysis analysis = analyze(server);
        return new SpecialStoragePlan(id(), 0, 0, false, analysis.notes());
    }

    @Override
    public SpecialStorageResult apply(MinecraftServer server, MigrationContext context) {
        return new SpecialStorageResult(id(), "apply", 0, 0, true, false, analyze(server).notes());
    }

    @Override
    public SpecialStorageResult verify(MinecraftServer server, MigrationContext context) {
        return new SpecialStorageResult(id(), "verify", 0, 0, true, false, analyze(server).notes());
    }

    @Override
    public boolean blocksApplyWhenUnsupported() {
        return false;
    }
}
