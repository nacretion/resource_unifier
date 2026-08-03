package org.resourceunifier.migration.core;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.migration.chunk.ChunkBlockMigrator;
import org.resourceunifier.migration.chunk.ChunkStorageMigrator;
import org.resourceunifier.migration.chunk.ChunkTicketManager;
import org.resourceunifier.migration.queue.ChunkCoord;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.migration.queue.MigrationPlanBuilder;
import org.resourceunifier.migration.queue.MigrationQueue;
import org.resourceunifier.migration.reporting.MigrationReportWriter;
import org.resourceunifier.migration.reporting.MigrationVerifyVerdict;
import org.resourceunifier.migration.state.BackupAcknowledgementValidator;
import org.resourceunifier.migration.state.MigrationSavedData;
import org.resourceunifier.unification.MappingHash;
import org.resourceunifier.unification.item.ComponentPolicyMode;
import org.slf4j.Logger;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MigrationEngine {
    private static final Logger LOGGER = LogUtils.getLogger();

    private MigrationPlan currentPlan;
    private MigrationQueue queue;
    private MigrationMode activeMode = MigrationMode.DRY_RUN;
    private final Map<ResourceLocation, ChunkTicketManager> ticketManagers = new HashMap<>();
    private ChunkBlockMigrator.Cursor blockCursor = ChunkBlockMigrator.Cursor.START;
    private ChunkCoord currentChunk;
    private RetryPolicy retryPolicy = RetryPolicy.fromConfig();
    private final Map<ChunkCoord, Integer> chunkAttempts = new HashMap<>();

    public MigrationPlan createPlanLoaded(MinecraftServer server) {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromLoadedChunks(server, MaterialServices.replacementMap(), identity);
        storePlan(server, plan);
        return plan;
    }

    public MigrationPlan createPlanRadius(MinecraftServer server, BlockPos center, int radiusBlocks) {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromRadius(
                server,
                MaterialServices.replacementMap(),
                identity,
                center,
                radiusBlocks
        );
        storePlan(server, plan);
        return plan;
    }

    public MigrationPlan createPlanDimension(MinecraftServer server, ResourceLocation dimension) throws IOException {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromDimension(
                server,
                MaterialServices.replacementMap(),
                identity,
                dimension
        );
        storePlan(server, plan);
        return plan;
    }

    public MigrationPlan createPlanAll(MinecraftServer server) throws IOException {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromAllExisting(
                server,
                MaterialServices.replacementMap(),
                identity
        );
        storePlan(server, plan);
        return plan;
    }

    private void storePlan(MinecraftServer server, MigrationPlan plan) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PLANNED);
        this.currentPlan = plan;
        this.queue = new MigrationQueue(plan);
        saved.setMappingHash(plan.mappingHash());
        saved.setWorldIdentityId(plan.worldIdentity().id());
        saved.setQueueIndex(0);
        saved.setState(MigrationJobState.PLANNED);
        saved.setCounters(new MigrationCounters());
        try {
            MigrationReportWriter.writePlan(server, plan);
        } catch (IOException ex) {
            LOGGER.warn("Failed writing migration plan report", ex);
        }
    }

    public void startDryRun(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.requirePlanPresent(saved.state());
        MigrationStateMachine.requireNotRunning(saved.state());
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.DRY_RUN_RUNNING);
        resetQueueForRun(saved);
        activeMode = MigrationMode.DRY_RUN;
        saved.setState(MigrationJobState.DRY_RUN_RUNNING);
        chunkAttempts.clear();
        blockCursor = ChunkBlockMigrator.Cursor.START;
        currentChunk = null;
    }

    public void startApply(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.requirePlanPresent(saved.state());
        MigrationStateMachine.requireNotRunning(saved.state());

        String mappingHash = MappingHash.compute(MaterialServices.replacementMap());
        boolean bypass = MigrationSavedData.isTestBypassBackupEnabled()
                || !ResourceUnifierConfig.MIGRATION_REQUIRE_BACKUP_ACKNOWLEDGEMENT.get();
        BackupAcknowledgementValidator.ValidationResult validation = BackupAcknowledgementValidator.validate(
                saved.backupAcknowledgement(),
                currentPlan,
                worldIdentity(server),
                mappingHash,
                ResourceUnifierConfig.MIGRATION_BACKUP_ACKNOWLEDGEMENT_MAX_AGE_HOURS.get(),
                bypass
        );
        if (!validation.valid()) {
            throw new IllegalStateException("Backup acknowledgement invalid: " + validation.errors());
        }

        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.APPLY_RUNNING);
        resetQueueForRun(saved);
        activeMode = MigrationMode.APPLY;
        saved.setState(MigrationJobState.APPLY_RUNNING);
        chunkAttempts.clear();
        blockCursor = ChunkBlockMigrator.Cursor.START;
        currentChunk = null;
    }

    private void resetQueueForRun(MigrationSavedData saved) {
        if (currentPlan == null) {
            throw new IllegalStateException("Migration plan required");
        }
        this.queue = new MigrationQueue(currentPlan, 0);
        saved.setQueueIndex(0);
        saved.setCounters(new MigrationCounters());
    }

    public void pause(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.requireRunning(saved.state());
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PAUSED);
        releaseAllTickets(server);
        saved.setState(MigrationJobState.PAUSED);
    }

    public void resume(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state() != MigrationJobState.PAUSED) {
            throw new IllegalStateException("Migration is not paused");
        }
        MigrationJobState resumed = activeMode == MigrationMode.APPLY
                ? MigrationJobState.APPLY_RUNNING
                : MigrationJobState.DRY_RUN_RUNNING;
        MigrationStateMachine.validateTransition(saved.state(), resumed);
        saved.setState(resumed);
    }

    public void cancel(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state().isTerminal() || saved.state() == MigrationJobState.IDLE) {
            return;
        }
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.CANCELLED);
        releaseAllTickets(server);
        saved.setState(MigrationJobState.CANCELLED);
        saved.setLastError("cancelled by operator");
    }

    public MigrationStatus status(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        int total = currentPlan != null ? currentPlan.chunkCount() : 0;
        int index = queue != null ? queue.index() : saved.queueIndex();
        return new MigrationStatus(saved.state(), activeMode, index, total, saved.counters(), saved.lastError());
    }

    public MigrationVerifyVerdict verify(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state().isRunning()) {
            return MigrationVerifyVerdict.INCOMPLETE_QUEUE;
        }
        if (queue != null && !queue.isComplete()) {
            return MigrationVerifyVerdict.INCOMPLETE_QUEUE;
        }

        MigrationContext context = createContext(server, MigrationMode.DRY_RUN, new MigrationCounters());
        LoadedMigrationService.run(server, context);

        MigrationVerifyVerdict verdict;
        if (context.counters().blocksReplaced() > 0 || context.counters().itemStacksReplaced() > 0) {
            verdict = MigrationVerifyVerdict.FAILED_FOREIGN_RESOURCES_REMAIN;
        } else if (!context.counters().unsupported().isEmpty()) {
            verdict = MigrationVerifyVerdict.VERIFIED_WITH_UNSUPPORTED_STORAGES;
        } else {
            verdict = MigrationVerifyVerdict.VERIFIED_SUPPORTED_SCOPE;
        }

        try {
            MigrationReportWriter.writeVerify(server, context.counters(), verdict, worldIdentity(server));
        } catch (IOException ex) {
            LOGGER.warn("Failed writing verify report", ex);
        }

        if (verdict == MigrationVerifyVerdict.VERIFIED_SUPPORTED_SCOPE
                || verdict == MigrationVerifyVerdict.VERIFIED_WITH_UNSUPPORTED_STORAGES) {
            MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.VERIFIED);
            saved.setState(MigrationJobState.VERIFIED);
        }
        return verdict;
    }

    public void onServerTick(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (!saved.state().isRunning()) {
            return;
        }
        if (!ResourceUnifierConfig.MIGRATION_ENABLED.get()) {
            return;
        }

        ensureQueue(saved);
        MigrationContext context = createContext(server, activeMode);
        context.timeBudget().beginTick();

        if (queue.isComplete()) {
            completeJob(server, saved, context);
            return;
        }

        if (!context.timeBudget().tryConsumeChunk()) {
            return;
        }

        Optional<ChunkCoord> next = queue.peek();
        if (next.isEmpty()) {
            completeJob(server, saved, context);
            return;
        }

        ChunkCoord coord = next.get();
        ServerLevel level = resolveLevel(server, coord.dimension());
        if (level == null) {
            queue.next();
            saved.setQueueIndex(queue.index());
            return;
        }

        ChunkTicketManager tickets = ticketManagers.computeIfAbsent(
                coord.dimension(),
                id -> new ChunkTicketManager(level, ResourceUnifierConfig.MIGRATION_MAX_LOADED_CHUNKS.get())
        );

        ChunkPos chunkPos = new ChunkPos(coord.chunkX(), coord.chunkZ());
        boolean hadChunk = level.getChunkSource().hasChunk(chunkPos.x, chunkPos.z);

        if (!tickets.acquire(chunkPos)) {
            return;
        }

        try {
            ChunkAccess access = level.getChunkSource().getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true);
            if (!(access instanceof LevelChunk chunk)) {
                context.counters().incrementChunksSkipped();
                queue.next();
                saved.setQueueIndex(queue.index());
                return;
            }

            if (!hadChunk && chunk.getHighestFilledSectionIndex() < 0) {
                context.counters().incrementUnexpectedGeneratedChunks();
                saved.setState(MigrationJobState.FAILED);
                saved.setLastError("unexpected chunk generation at " + chunkPos);
                releaseAllTickets(server);
                return;
            }

            blockCursor = ChunkBlockMigrator.migrate(chunk, context, blockCursor);
            if (blockCursor.sectionIndex() >= chunk.getSections().length) {
                ChunkStorageMigrator.migrateChunk(chunk, context);
                if (!context.dryRun()) {
                    chunk.setUnsaved(true);
                }
                blockCursor = ChunkBlockMigrator.Cursor.START;
                queue.next();
                saved.setQueueIndex(queue.index());
                context.counters().incrementChunksProcessed();

                long processed = saved.counters().chunksProcessed() + 1;
                if (processed % ResourceUnifierConfig.MIGRATION_CHECKPOINT_EVERY_CHUNKS.get() == 0) {
                    saved.setCounters(context.counters());
                }
            }
        } catch (RuntimeException ex) {
            int attempt = chunkAttempts.merge(coord, 1, Integer::sum);
            if (retryPolicy.shouldRetry(attempt)) {
                LOGGER.warn("Retrying chunk {} after error: {}", coord, ex.getMessage());
            } else {
                LOGGER.error("Skipping chunk {} after retries", coord, ex);
                queue.next();
                saved.setQueueIndex(queue.index());
                context.counters().incrementChunksSkipped();
            }
        } finally {
            tickets.release(chunkPos);
        }
    }

    public void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        if (!ResourceUnifierConfig.MIGRATION_ENABLED.get()
                || !ResourceUnifierConfig.MIGRATION_LAZY_ENABLED.get()) {
            return;
        }
        MigrationSavedData saved = MigrationSavedData.get(level.getServer());
        if (!saved.migrationArmed()) {
            return;
        }
        if (saved.state().isRunning()) {
            return;
        }

        MigrationContext context = createContext(level.getServer(), MigrationMode.APPLY);
        context.timeBudget().beginTick();
        ChunkBlockMigrator.migrate(chunk, context, ChunkBlockMigrator.Cursor.START);
        ChunkStorageMigrator.migrateChunk(chunk, context);
        if (!context.dryRun()) {
            chunk.setUnsaved(true);
        }
    }

    public void armMigration(MinecraftServer server) {
        MigrationSavedData.get(server).setMigrationArmed(true);
    }

    public void disarmMigration(MinecraftServer server) {
        MigrationSavedData.get(server).setMigrationArmed(false);
    }

    public void acknowledgeBackup(
            MinecraftServer server,
            String label,
            UUID operatorUuid
    ) {
        WorldIdentity identity = worldIdentity(server);
        String mappingHash = MappingHash.compute(MaterialServices.replacementMap());
        MigrationSavedData.get(server).setBackupAcknowledgement(
                new MigrationSavedData.BackupAcknowledgement(
                        label,
                        Instant.now().toEpochMilli(),
                        mappingHash,
                        identity.id(),
                        operatorUuid
                )
        );
    }

    private void completeJob(MinecraftServer server, MigrationSavedData saved, MigrationContext context) {
        releaseAllTickets(server);
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.COMPLETED);
        saved.setState(MigrationJobState.COMPLETED);
        saved.setCounters(context.counters());
        try {
            if (activeMode == MigrationMode.DRY_RUN) {
                MigrationReportWriter.writeDryRun(server, context.counters(), saved.state(), worldIdentity(server));
            } else {
                MigrationReportWriter.writeApply(server, context.counters(), saved.state(), worldIdentity(server));
            }
        } catch (IOException ex) {
            LOGGER.warn("Failed writing migration report", ex);
        }
    }

    private void ensureQueue(MigrationSavedData saved) {
        if (queue == null && currentPlan != null) {
            queue = new MigrationQueue(currentPlan, saved.queueIndex());
        }
    }

    private void releaseAllTickets(MinecraftServer server) {
        ticketManagers.values().forEach(ChunkTicketManager::releaseAll);
        ticketManagers.clear();
    }

    private MigrationContext createContext(MinecraftServer server, MigrationMode mode) {
        return createContext(server, mode, MigrationSavedData.get(server).counters());
    }

    private MigrationContext createContext(MinecraftServer server, MigrationMode mode, MigrationCounters counters) {
        TimeBudget budget = new TimeBudget(
                ResourceUnifierConfig.MIGRATION_MAX_MS_PER_TICK.get(),
                ResourceUnifierConfig.MIGRATION_MAX_BLOCKS_PER_TICK.get(),
                ResourceUnifierConfig.MIGRATION_MAX_SECTIONS_PER_TICK.get(),
                ResourceUnifierConfig.MIGRATION_MAX_ITEM_STACKS_PER_TICK.get(),
                ResourceUnifierConfig.MIGRATION_MAX_CHUNKS_PER_TICK.get()
        );
        return new MigrationContext(
                mode,
                MappingHash.compute(MaterialServices.replacementMap()),
                ComponentPolicyMode.fromConfig(ResourceUnifierConfig.MIGRATION_COMPONENT_POLICY.get()),
                server,
                budget,
                counters
        );
    }

    private static WorldIdentity worldIdentity(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        String levelName = server.getWorldData().getLevelName();
        return WorldIdentity.from(overworld, levelName);
    }

    private static ServerLevel resolveLevel(MinecraftServer server, ResourceLocation dimension) {
        ResourceKey<Level> key = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimension);
        return server.getLevel(key);
    }

    public record MigrationStatus(
            MigrationJobState state,
            MigrationMode mode,
            int queueIndex,
            int queueTotal,
            MigrationCounters counters,
            String lastError
    ) {
    }
}
