package org.resourceunifier.migration.storage.special;

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import org.resourceunifier.migration.core.MigrationContext;

import java.util.List;

public final class MekanismQioSpecialStorageAdapter implements SpecialStorageAdapter {
    @Override
    public String id() {
        return "mekanism_qio";
    }

    @Override
    public boolean isModPresent() {
        return ModList.get().isLoaded("mekanism");
    }

    @Override
    public SpecialStorageAnalysis analyze(MinecraftServer server) {
        boolean present = isModPresent();
        List<String> notes = present
                ? List.of("Mekanism present; QIO frequencies not claimed supported (bins/machines use ItemHandler)")
                : List.of("Mekanism absent");
        return new SpecialStorageAnalysis(id(), present, false, 0, 0, notes);
    }

    @Override
    public SpecialStoragePlan dryRun(MinecraftServer server, MigrationContext context) {
        return new SpecialStoragePlan(id(), 0, 0, false, analyze(server).notes());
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
