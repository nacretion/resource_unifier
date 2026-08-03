package org.resourceunifier.migration.core;

import net.minecraft.server.MinecraftServer;
import org.resourceunifier.migration.chunk.LoadedChunkScanner;
import org.resourceunifier.migration.reporting.MigrationReportWriter;
import org.resourceunifier.migration.reporting.MigrationVerifyVerdict;
import org.resourceunifier.migration.state.MigrationSavedData;
import org.resourceunifier.unification.MappingHash;
import org.resourceunifier.unification.item.ComponentPolicyMode;
import org.resourceunifier.config.ResourceUnifierConfig;

import java.io.IOException;

public final class LoadedMigrationService {
    private LoadedMigrationService() {
    }

    public static MigrationCounters dryRun(MinecraftServer server) {
        MigrationContext context = context(server, MigrationMode.DRY_RUN);
        run(server, context);
        try {
            MigrationReportWriter.writeDryRun(
                    server,
                    context.counters(),
                    MigrationJobState.DRY_RUN_RUNNING,
                    worldIdentity(server)
            );
        } catch (IOException ignored) {
        }
        return context.counters();
    }

    public static MigrationCounters apply(MinecraftServer server) {
        MigrationContext context = context(server, MigrationMode.APPLY);
        run(server, context);
        try {
            MigrationReportWriter.writeApply(
                    server,
                    context.counters(),
                    MigrationJobState.APPLY_RUNNING,
                    worldIdentity(server)
            );
        } catch (IOException ignored) {
        }
        return context.counters();
    }

    public static MigrationVerifyVerdict verify(MinecraftServer server) {
        return MigrationServices.engine().verify(server);
    }

    public static void run(MinecraftServer server, MigrationContext context) {
        context.timeBudget().beginTick();
        LoadedChunkScanner.scanLoaded(server, context);
    }

    private static MigrationContext context(MinecraftServer server, MigrationMode mode) {
        // Loaded commands are one-shot operator actions, not tick-budgeted queue work.
        TimeBudget budget = new TimeBudget(
                60_000L,
                Integer.MAX_VALUE / 4,
                Integer.MAX_VALUE / 4,
                Integer.MAX_VALUE / 4,
                Integer.MAX_VALUE / 4
        );
        return new MigrationContext(
                mode,
                MappingHash.compute(org.resourceunifier.materials.MaterialServices.replacementMap()),
                ComponentPolicyMode.fromConfig(ResourceUnifierConfig.MIGRATION_COMPONENT_POLICY.get()),
                server,
                budget,
                new MigrationCounters()
        );
    }

    private static WorldIdentity worldIdentity(MinecraftServer server) {
        return WorldIdentity.from(server.overworld(), server.getWorldData().getLevelName());
    }
}
