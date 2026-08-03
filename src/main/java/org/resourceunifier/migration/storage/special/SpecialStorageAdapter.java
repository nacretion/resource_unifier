package org.resourceunifier.migration.storage.special;

import net.minecraft.server.MinecraftServer;
import org.resourceunifier.migration.core.MigrationContext;

import java.util.List;

/**
 * Special storage systems that need dedicated adapters beyond generic ItemHandler/Container.
 */
public interface SpecialStorageAdapter {
    String id();

    boolean isModPresent();

    /**
     * Analyze current world/runtime for supported and unsupported targets.
     */
    SpecialStorageAnalysis analyze(MinecraftServer server);

    SpecialStoragePlan dryRun(MinecraftServer server, MigrationContext context);

    SpecialStorageResult apply(MinecraftServer server, MigrationContext context);

    SpecialStorageResult verify(MinecraftServer server, MigrationContext context);

    default boolean blocksApplyWhenUnsupported() {
        return true;
    }
}
