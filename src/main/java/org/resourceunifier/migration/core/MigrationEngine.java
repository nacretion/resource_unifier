package org.resourceunifier.migration.core;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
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
    private static final long TELEMETRY_LOG_EVERY_TICKS = 200L;
    /** Extra ms beyond soft migration budget; hard wall so Post tick always returns. */
    private static final long HARD_TICK_SLACK_MS = 4L;
    /** Tiny post-complete assist — must never monopolize the live server tick. */
    private static final long COMPLETE_DRAIN_BUDGET_MS = 5L;
    private static final int COMPLETE_DRAIN_MAX_PASSES = 2;
    /** Cap for stopServer assist; still time-bounded (never tick(() -> true)). */
    private static final long STOP_DRAIN_BUDGET_MS = 100L;
    private static final int STOP_DRAIN_MAX_PASSES = 16;

    private MigrationPlan currentPlan;
    private MigrationQueue queue;
    private MigrationMode activeMode = MigrationMode.DRY_RUN;
    private final Map<ResourceLocation, ChunkTicketManager> ticketManagers = new HashMap<>();
    private ChunkBlockMigrator.Cursor blockCursor = ChunkBlockMigrator.Cursor.START;
    private ChunkCoord currentChunk;
    private boolean currentChunkStarted;
    private RetryPolicy retryPolicy = RetryPolicy.fromConfig();
    private final Map<ChunkCoord, Integer> chunkAttempts = new HashMap<>();
    private final MigrationTelemetry telemetry = new MigrationTelemetry();
    private long tickCounter;
    private boolean restoredThisProcess;
    /** Set by {@link #onServerStopping}; blocks further migration work if ticks still run. */
    private boolean shutdownRequested;
    private boolean interruptNoticeBroadcast;

    public MigrationTelemetry telemetry() {
        return telemetry;
    }

    public MigrationPlan createPlanLoaded(MinecraftServer server) {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromLoadedChunks(server, MaterialServices.replacementMap(), identity);
        storePlan(server, plan, MigrationSavedData.PlanKind.LOADED, "", 0, BlockPos.ZERO);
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
        storePlan(server, plan, MigrationSavedData.PlanKind.RADIUS, "", radiusBlocks, center);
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
        storePlan(server, plan, MigrationSavedData.PlanKind.DIMENSION, dimension.toString(), 0, BlockPos.ZERO);
        return plan;
    }

    public MigrationPlan createPlanAll(MinecraftServer server) throws IOException {
        WorldIdentity identity = worldIdentity(server);
        MigrationPlan plan = MigrationPlanBuilder.fromAllExisting(
                server,
                MaterialServices.replacementMap(),
                identity
        );
        storePlan(server, plan, MigrationSavedData.PlanKind.ALL, "", 0, BlockPos.ZERO);
        return plan;
    }

    private void storePlan(
            MinecraftServer server,
            MigrationPlan plan,
            MigrationSavedData.PlanKind kind,
            String dimension,
            int radiusBlocks,
            BlockPos center
    ) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PLANNED);
        this.currentPlan = plan;
        this.queue = new MigrationQueue(plan);
        saved.setMappingHash(plan.mappingHash());
        saved.setWorldIdentityId(plan.worldIdentity().id());
        saved.setQueueIndex(0);
        saved.setState(MigrationJobState.PLANNED);
        saved.setCounters(new MigrationCounters());
        saved.setPlanMetadata(kind, dimension, radiusBlocks, center.getX(), center.getY(), center.getZ());
        saved.setCursors(0, 0);
        saved.setActiveMode(MigrationMode.DRY_RUN);
        currentChunk = null;
        currentChunkStarted = false;
        blockCursor = ChunkBlockMigrator.Cursor.START;
        try {
            MigrationReportWriter.writePlan(server, plan);
        } catch (IOException ex) {
            LOGGER.warn("Failed writing migration plan report", ex);
        }
    }

    public void startDryRun(MinecraftServer server) {
        ensureRestored(server);
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.requirePlanPresent(saved.state());
        MigrationStateMachine.requireNotRunning(saved.state());
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.DRY_RUN_RUNNING);
        resetQueueForRun(saved);
        activeMode = MigrationMode.DRY_RUN;
        saved.setActiveMode(activeMode);
        saved.setState(MigrationJobState.DRY_RUN_RUNNING);
        chunkAttempts.clear();
        blockCursor = ChunkBlockMigrator.Cursor.START;
        currentChunk = null;
        currentChunkStarted = false;
        telemetry.reset();
    }

    public void startApply(MinecraftServer server) {
        ensureRestored(server);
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
        saved.setActiveMode(activeMode);
        saved.setState(MigrationJobState.APPLY_RUNNING);
        chunkAttempts.clear();
        blockCursor = ChunkBlockMigrator.Cursor.START;
        currentChunk = null;
        currentChunkStarted = false;
        telemetry.reset();
    }

    private void ensureRestored(MinecraftServer server) {
        try {
            restoreFromSavedData(server);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to restore migration plan: " + ex.getMessage(), ex);
        }
    }

    private void resetQueueForRun(MigrationSavedData saved) {
        if (currentPlan == null) {
            throw new IllegalStateException(
                    "Migration plan required. Run /resourceunifier migrate plan loaded|radius <blocks>|dimension <id>|all first."
            );
        }
        this.queue = new MigrationQueue(currentPlan, 0);
        saved.setQueueIndex(0);
        saved.setCounters(new MigrationCounters());
        saved.setCursors(0, 0);
    }

    public void pause(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        MigrationStateMachine.requireRunning(saved.state());
        MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PAUSED);
        persistCursor(saved);
        releaseAllTickets(server);
        saved.setState(MigrationJobState.PAUSED);
    }

    public void resume(MinecraftServer server) {
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state() != MigrationJobState.PAUSED) {
            throw new IllegalStateException("Migration is not paused");
        }
        ensureRestored(server);
        MigrationJobState resumed = activeMode == MigrationMode.APPLY
                ? MigrationJobState.APPLY_RUNNING
                : MigrationJobState.DRY_RUN_RUNNING;
        MigrationStateMachine.validateTransition(saved.state(), resumed);
        saved.setLastError("");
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
        currentChunk = null;
        currentChunkStarted = false;
    }

    public MigrationStatus status(MinecraftServer server) {
        // Never trigger heavy plan rebuild from status — read SavedData even if restore pending.
        MigrationSavedData saved = MigrationSavedData.get(server);
        int total = currentPlan != null ? currentPlan.chunkCount() : 0;
        int index = queue != null ? queue.index() : saved.queueIndex();
        MigrationStatus result = new MigrationStatus(
                saved.state(),
                saved.activeMode(),
                index,
                total,
                saved.counters(),
                saved.lastError()
        );
        LOGGER.info(
                "[resource_unifier] status state={} mode={} index={}/{} blocks={} items={} error={}",
                result.state(),
                result.mode(),
                result.queueIndex(),
                result.queueTotal(),
                result.counters().blocksReplaced(),
                result.counters().itemStacksReplaced(),
                result.lastError().isEmpty() ? "-" : result.lastError()
        );
        return result;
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

        releaseAllTickets(server);
        if (verdict == MigrationVerifyVerdict.VERIFIED_SUPPORTED_SCOPE
                || verdict == MigrationVerifyVerdict.VERIFIED_WITH_UNSUPPORTED_STORAGES) {
            MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.VERIFIED);
            saved.setState(MigrationJobState.VERIFIED);
        }
        return verdict;
    }

    /**
     * Rebuilds in-memory plan/queue from SavedData after a JVM restart.
     * Safe to call repeatedly; only restores once per process unless forced.
     * Interrupted mid-apply/dry-run jobs are moved to {@link MigrationJobState#PAUSED}
     * so join does not silently thrash the server.
     */
    public void restoreFromSavedData(MinecraftServer server) throws IOException {
        if (restoredThisProcess && currentPlan != null) {
            return;
        }
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state() == MigrationJobState.IDLE || saved.planKind() == MigrationSavedData.PlanKind.NONE) {
            restoredThisProcess = true;
            return;
        }

        String currentHash = MappingHash.compute(MaterialServices.replacementMap());
        if (!saved.mappingHash().isEmpty() && !saved.mappingHash().equals(currentHash)) {
            saved.setState(MigrationJobState.FAILED);
            saved.setLastError("mapping hash changed after restart; cancel and replan required");
            releaseAllTickets(server);
            restoredThisProcess = true;
            return;
        }

        boolean wasInterruptedRunning = saved.state().isRunning();
        if (wasInterruptedRunning) {
            MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PAUSED);
            saved.setState(MigrationJobState.PAUSED);
            String msg = "previous session interrupted mid-migration; paused — run /resourceunifier migrate resume";
            saved.setLastError(msg);
            LOGGER.warn(
                    "[resource_unifier] Interrupted {} job restored as PAUSED at queueIndex={} cursors={}:{}",
                    saved.activeMode(),
                    saved.queueIndex(),
                    saved.sectionCursor(),
                    saved.blockCursor()
            );
        }

        currentPlan = rebuildPlan(server, saved);
        queue = new MigrationQueue(currentPlan, saved.queueIndex());
        activeMode = saved.activeMode();
        blockCursor = new ChunkBlockMigrator.Cursor(saved.sectionCursor(), saved.blockCursor());
        currentChunk = null;
        currentChunkStarted = blockCursor.sectionIndex() > 0 || blockCursor.blockIndex() > 0;
        if (currentChunkStarted && !queue.isComplete()) {
            currentChunk = queue.peek().orElse(null);
        }
        releaseAllTickets(server);
        restoredThisProcess = true;
        LOGGER.info(
                "Restored migration job state={} mode={} queueIndex={}/{} cursors={}:{}",
                saved.state(),
                activeMode,
                saved.queueIndex(),
                currentPlan.chunkCount(),
                saved.sectionCursor(),
                saved.blockCursor()
            );
        if (wasInterruptedRunning) {
            broadcastInterruptNotice(server, saved);
        }
    }

    private void broadcastInterruptNotice(MinecraftServer server, MigrationSavedData saved) {
        if (interruptNoticeBroadcast) {
            return;
        }
        if (server.getPlayerList().getPlayerCount() <= 0) {
            return;
        }
        interruptNoticeBroadcast = true;
        int total = currentPlan != null ? currentPlan.chunkCount() : 0;
        Component message = Component.literal(
                "[resource_unifier] Migration was interrupted and is PAUSED at "
                        + saved.queueIndex() + "/" + total
                        + ". Run /resourceunifier migrate status, then resume or cancel confirm."
        );
        server.getPlayerList().broadcastSystemMessage(message, false);
        LOGGER.info("[resource_unifier] Notified players of paused interrupted migration");
    }

    private MigrationPlan rebuildPlan(MinecraftServer server, MigrationSavedData saved) throws IOException {
        WorldIdentity identity = worldIdentity(server);
        return switch (saved.planKind()) {
            case ALL -> MigrationPlanBuilder.fromAllExisting(server, MaterialServices.replacementMap(), identity);
            case LOADED -> MigrationPlanBuilder.fromLoadedChunks(server, MaterialServices.replacementMap(), identity);
            case DIMENSION -> MigrationPlanBuilder.fromDimension(
                    server,
                    MaterialServices.replacementMap(),
                    identity,
                    ResourceLocation.parse(saved.planDimension())
            );
            case RADIUS -> MigrationPlanBuilder.fromRadius(
                    server,
                    MaterialServices.replacementMap(),
                    identity,
                    new BlockPos(saved.planCenterX(), saved.planCenterY(), saved.planCenterZ()),
                    saved.planRadiusBlocks()
            );
            case NONE -> throw new IllegalStateException("No plan metadata to rebuild");
        };
    }

    public void onServerStarting(MinecraftServer server) {
        // Engine is process-singleton; reset per world session so stop flags / restore do not leak.
        shutdownRequested = false;
        restoredThisProcess = false;
        interruptNoticeBroadcast = false;
        currentPlan = null;
        queue = null;
        currentChunk = null;
        currentChunkStarted = false;
        blockCursor = ChunkBlockMigrator.Cursor.START;
        chunkAttempts.clear();
        ticketManagers.clear();
        tickCounter = 0;
        telemetry.reset();
        LOGGER.info("[resource_unifier] Migration engine reset for new server session ({})",
                server.getWorldData().getLevelName());
    }

    public void onServerStopping(MinecraftServer server) {
        shutdownRequested = true;
        MigrationSavedData saved = MigrationSavedData.get(server);
        try {
            if (saved.state().isRunning()) {
                LOGGER.warn(
                        "[resource_unifier] Server stopping with migration {}; pausing and releasing tickets",
                        saved.state()
                );
                MigrationStateMachine.validateTransition(saved.state(), MigrationJobState.PAUSED);
                persistCursor(saved);
                saved.setCounters(saved.counters());
                saved.setState(MigrationJobState.PAUSED);
                saved.setLastError("paused on server stop; resume after relaunch if desired");
            } else if (saved.state() == MigrationJobState.PAUSED) {
                persistCursor(saved);
            }
        } catch (RuntimeException ex) {
            LOGGER.error("[resource_unifier] Failed to pause migration on stop", ex);
        }
        releaseAllTickets(server);
        logChunkMapWork("serverStopping", server, 0);
        // Hard-capped assist only — never tick(() -> true); that wedges the server thread.
        assistChunkMapDrain(server, STOP_DRAIN_BUDGET_MS, STOP_DRAIN_MAX_PASSES);
        logChunkMapWork("serverStoppingAfterDrain", server, 0);
    }

    public void onServerTick(MinecraftServer server) {
        if (shutdownRequested || !server.isRunning() || server.isCurrentlySaving()) {
            return;
        }

        try {
            restoreFromSavedData(server);
        } catch (IOException ex) {
            LOGGER.error("Failed restoring migration job", ex);
            MigrationSavedData.get(server).setState(MigrationJobState.FAILED);
            MigrationSavedData.get(server).setLastError("restore failed: " + ex.getMessage());
            releaseAllTickets(server);
            return;
        }

        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state() == MigrationJobState.PAUSED && !interruptNoticeBroadcast) {
            broadcastInterruptNotice(server, saved);
        }
        if (!saved.state().isRunning()) {
            return;
        }
        if (!ResourceUnifierConfig.MIGRATION_ENABLED.get()) {
            return;
        }
        if (shutdownRequested || !server.isRunning()) {
            return;
        }

        ensureQueue(saved);
        MigrationContext context = createContext(server, activeMode);
        context.timeBudget().beginTick();
        tickCounter++;
        // Hard wall beyond soft budget so getChunk / storage work cannot monopolize the tick
        // (commands + pause/status run on the next server tick only if Post returns).
        long hardDeadlineNs = System.nanoTime()
                + (context.timeBudget().maxMillisecondsPerTick() + HARD_TICK_SLACK_MS) * 1_000_000L;

        int chunksStartedThisTick = 0;
        int chunksCompletedThisTick = 0;
        int sectionsBefore = context.timeBudget().sectionsConsumed();
        int blocksBefore = context.timeBudget().blocksConsumed();
        int itemsBefore = context.timeBudget().itemStacksConsumed();

        if (queue.isComplete()) {
            completeJob(server, saved, context);
            recordTick(context, 0, 0, sectionsBefore, blocksBefore, itemsBefore);
            return;
        }

        while (!queue.isComplete()
                && !context.timeBudget().anyLimitReached()
                && !shutdownRequested
                && server.isRunning()
                && System.nanoTime() < hardDeadlineNs) {
            Optional<ChunkCoord> next = queue.peek();
            if (next.isEmpty()) {
                break;
            }

            ChunkCoord coord = next.get();
            boolean continuing = currentChunkStarted && coord.equals(currentChunk);
            if (!continuing) {
                if (!context.timeBudget().tryConsumeChunkStart()) {
                    break;
                }
                chunksStartedThisTick++;
                currentChunk = coord;
                currentChunkStarted = true;
                blockCursor = ChunkBlockMigrator.Cursor.START;
            }

            if (context.timeBudget().timeExhausted() || System.nanoTime() >= hardDeadlineNs) {
                break;
            }

            ServerLevel level = resolveLevel(server, coord.dimension());
            if (level == null) {
                queue.next();
                saved.setQueueIndex(queue.index());
                currentChunk = null;
                currentChunkStarted = false;
                continue;
            }

            ChunkTicketManager tickets = ticketManagers.computeIfAbsent(
                    coord.dimension(),
                    id -> new ChunkTicketManager(level, ResourceUnifierConfig.MIGRATION_MAX_LOADED_MIGRATION_CHUNKS.get())
            );

            ChunkPos chunkPos = new ChunkPos(coord.chunkX(), coord.chunkZ());
            if (!tickets.ensure(chunkPos)) {
                context.timeBudget().markTicketsExhausted();
                break;
            }

            boolean hadChunk = level.getChunkSource().hasChunk(chunkPos.x, chunkPos.z);
            // Avoid starting a synchronous disk load when the soft budget is already nearly gone.
            if (!hadChunk && context.timeBudget().elapsedNanos() >= context.timeBudget().maxMillisecondsPerTick() * 500_000L) {
                break;
            }
            try {
                ChunkAccess access = level.getChunkSource().getChunk(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true);
                if (!(access instanceof LevelChunk chunk)) {
                    context.counters().incrementChunksSkipped();
                    tickets.release(chunkPos);
                    queue.next();
                    saved.setQueueIndex(queue.index());
                    currentChunk = null;
                    currentChunkStarted = false;
                    continue;
                }

                if (!hadChunk && chunk.getHighestFilledSectionIndex() < 0) {
                    context.counters().incrementUnexpectedGeneratedChunks();
                    saved.setState(MigrationJobState.FAILED);
                    saved.setLastError("unexpected chunk generation at " + chunkPos);
                    releaseAllTickets(server);
                    break;
                }

                blockCursor = ChunkBlockMigrator.migrate(chunk, context, blockCursor);
                persistCursor(saved);

                if (blockCursor.sectionIndex() >= chunk.getSections().length) {
                    ChunkStorageMigrator.migrateChunk(chunk, context);
                    if (!context.dryRun()) {
                        chunk.setUnsaved(true);
                    }
                    blockCursor = ChunkBlockMigrator.Cursor.START;
                    saved.setCursors(0, 0);
                    tickets.release(chunkPos);
                    queue.next();
                    saved.setQueueIndex(queue.index());
                    context.counters().incrementChunksProcessed();
                    chunksCompletedThisTick++;
                    currentChunk = null;
                    currentChunkStarted = false;

                    long processed = context.counters().chunksProcessed();
                    if (processed % ResourceUnifierConfig.MIGRATION_CHECKPOINT_EVERY_CHUNKS.get() == 0) {
                        saved.setCounters(context.counters());
                    }
                } else {
                    // Budget exhausted mid-chunk: keep ticket, continue next tick.
                    break;
                }

                // Invariant: defaults allow at most one new chunk start per tick.
                if (chunksStartedThisTick >= context.timeBudget().maxChunks()) {
                    break;
                }
            } catch (RuntimeException ex) {
                int attempt = chunkAttempts.merge(coord, 1, Integer::sum);
                if (retryPolicy.shouldRetry(attempt)) {
                    LOGGER.warn("Retrying chunk {} after error: {}", coord, ex.getMessage());
                    break;
                }
                LOGGER.error("Skipping chunk {} after retries", coord, ex);
                tickets.release(chunkPos);
                queue.next();
                saved.setQueueIndex(queue.index());
                context.counters().incrementChunksSkipped();
                currentChunk = null;
                currentChunkStarted = false;
                blockCursor = ChunkBlockMigrator.Cursor.START;
                saved.setCursors(0, 0);
            }
        }

        // Keep status counters live every tick (not only on checkpoint).
        saved.setCounters(context.counters());

        if (queue.isComplete() && saved.state().isRunning()) {
            completeJob(server, saved, context);
        }

        recordTick(context, chunksStartedThisTick, chunksCompletedThisTick, sectionsBefore, blocksBefore, itemsBefore);
    }

    private void recordTick(
            MigrationContext context,
            int chunksStartedThisTick,
            int chunksCompletedThisTick,
            int sectionsBefore,
            int blocksBefore,
            int itemsBefore
    ) {
        TimeBudget budget = context.timeBudget();
        int sectionsDelta = budget.sectionsConsumed() - sectionsBefore;
        int blocksDelta = budget.blocksConsumed() - blocksBefore;
        int itemsDelta = budget.itemStacksConsumed() - itemsBefore;
        long workUnits = chunksStartedThisTick + chunksCompletedThisTick + sectionsDelta + blocksDelta + itemsDelta;
        int activeTickets = ticketManagers.values().stream().mapToInt(ChunkTicketManager::activeCount).sum();
        BudgetExhaustionReason reason = savedRunningReason(context, budget);
        MigrationTelemetry.TickSnapshot snapshot = new MigrationTelemetry.TickSnapshot(
                tickCounter,
                workUnits,
                chunksStartedThisTick,
                chunksCompletedThisTick,
                Math.max(0, sectionsDelta),
                Math.max(0, blocksDelta),
                Math.max(0, itemsDelta),
                budget.elapsedNanos(),
                activeTickets,
                reason
        );
        telemetry.recordTick(snapshot);
        telemetry.logAggregateIfDue(TELEMETRY_LOG_EVERY_TICKS);
    }

    private BudgetExhaustionReason savedRunningReason(MigrationContext context, TimeBudget budget) {
        if (!context.server().isRunning()) {
            return BudgetExhaustionReason.NOT_RUNNING;
        }
        return budget.lastReason();
    }

    private void persistCursor(MigrationSavedData saved) {
        saved.setCursors(blockCursor.sectionIndex(), blockCursor.blockIndex());
        if (queue != null) {
            saved.setQueueIndex(queue.index());
        }
    }

    public void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        if (!ResourceUnifierConfig.MIGRATION_ENABLED.get()
                || !ResourceUnifierConfig.MIGRATION_LAZY_MIGRATION_ENABLED.get()) {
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
        saved.setCursors(0, 0);
        currentChunk = null;
        currentChunkStarted = false;
        // Do NOT run an unbounded ChunkMap drain here. tick(() -> true) previously wedged the
        // server thread for minutes after APPLY completed, so status/pause never ran.
        // Leave remaining light/unload work to vanilla ticks; stop path has a capped assist.
        assistChunkMapDrain(server, COMPLETE_DRAIN_BUDGET_MS, COMPLETE_DRAIN_MAX_PASSES);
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

    /**
     * Best-effort ChunkMap assist with a hard wall-clock budget.
     * Never uses {@code tick(() -> true)} — that can spin forever while hasWork stays true
     * and blocks Brigadier (status/pause) for the entire integrated-server session.
     */
    private void assistChunkMapDrain(MinecraftServer server, long budgetMs, int maxPasses) {
        long deadlineNs = System.nanoTime() + Math.max(0L, budgetMs) * 1_000_000L;
        int passes = 0;
        long startedNs = System.nanoTime();
        while (passes < maxPasses && anyChunkMapHasWork(server) && System.nanoTime() < deadlineNs) {
            for (ServerLevel level : server.getAllLevels()) {
                if (System.nanoTime() >= deadlineNs) {
                    break;
                }
                try {
                    level.getChunkSource().getLightEngine().runLightUpdates();
                } catch (RuntimeException ex) {
                    LOGGER.debug("Light drain failed for {}", level.dimension().location(), ex);
                }
                level.getChunkSource().tick(() -> System.nanoTime() < deadlineNs, false);
            }
            passes++;
        }
        long elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L;
        if (anyChunkMapHasWork(server)) {
            LOGGER.info(
                    "[resource_unifier] chunk map drain capped after {}ms/{} passes (budget={}ms, state={}); remaining work left to vanilla ticks",
                    elapsedMs,
                    passes,
                    budgetMs,
                    MigrationSavedData.get(server).state()
            );
        } else if (passes > 0) {
            LOGGER.info(
                    "[resource_unifier] drained chunk map work in {} pass(es) ({}ms, budget={}ms)",
                    passes,
                    elapsedMs,
                    budgetMs
            );
        }
    }

    private static boolean anyChunkMapHasWork(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getChunkSource().chunkMap.hasWork()) {
                return true;
            }
        }
        return false;
    }

    private static void logChunkMapWork(String phase, MinecraftServer server, int activeMigrationTickets) {
        for (ServerLevel level : server.getAllLevels()) {
            boolean hasWork = level.getChunkSource().chunkMap.hasWork();
            boolean hasTickets = level.getChunkSource().chunkMap.getDistanceManager().hasTickets();
            boolean lightWork = level.getChunkSource().getLightEngine().hasLightWork();
            LOGGER.info(
                    "[resource_unifier] {} dim={} hasWork={} lightWork={} hasTickets={} activeMigrationTickets={}",
                    phase,
                    level.dimension().location(),
                    hasWork,
                    lightWork,
                    hasTickets,
                    activeMigrationTickets
            );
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

    public int activeTicketCount() {
        return ticketManagers.values().stream().mapToInt(ChunkTicketManager::activeCount).sum();
    }

    private MigrationContext createContext(MinecraftServer server, MigrationMode mode) {
        return createContext(server, mode, MigrationSavedData.get(server).counters());
    }

    private MigrationContext createContext(MinecraftServer server, MigrationMode mode, MigrationCounters counters) {
        TimeBudget budget = new TimeBudget(
                ResourceUnifierConfig.MIGRATION_MAX_MILLISECONDS_PER_TICK.get(),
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
