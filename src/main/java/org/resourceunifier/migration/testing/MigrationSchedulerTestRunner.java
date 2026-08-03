package org.resourceunifier.migration.testing;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.migration.core.BudgetExhaustionReason;
import org.resourceunifier.migration.core.MigrationEngine;
import org.resourceunifier.migration.core.MigrationJobState;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.core.MigrationTelemetry;
import org.resourceunifier.migration.state.MigrationSavedData;
import org.resourceunifier.registry.ModBlocks;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Proves production scheduler invariants via {@link MigrationEngine#onServerTick} only
 * (the same entrypoint used by {@code ServerTickEvent.Post}).
 */
@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class MigrationSchedulerTestRunner {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String PROP_ENABLE = "resource_unifier.migrationSchedulerTest";

    private MigrationSchedulerTestRunner() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROP_ENABLE)) {
            return;
        }
        MinecraftServer server = event.getServer();
        boolean pass = false;
        try {
            pass = run(server);
        } catch (Exception ex) {
            LOGGER.error("Scheduler test failed", ex);
        }
        boolean finalPass = pass;
        server.execute(() -> server.halt(!finalPass));
    }

    static boolean run(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) {
                if (level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true) instanceof LevelChunk chunk) {
                    chunk.setUnsaved(true);
                }
            }
        }
        level.setBlock(new BlockPos(8, -60, 8), ModBlocks.TIN_ORE.get().defaultBlockState(), 3);
        level.getChunkSource().save(true);

        MigrationEngine engine = MigrationServices.engine();
        engine.telemetry().reset();
        // Ensure no leftover job from a previous interrupted run.
        try {
            if (MigrationSavedData.get(server).state().isRunning()
                    || MigrationSavedData.get(server).state() == MigrationJobState.PAUSED) {
                engine.cancel(server);
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
        engine.createPlanAll(server);
        engine.acknowledgeBackup(server, "scheduler-test", new UUID(0L, 3L));
        engine.startApply(server);

        int maxStartsObserved = 0;
        int maxTicketsObserved = 0;
        boolean sawBudgetExhaustion = false;
        for (int i = 0; i < 5_000 && MigrationSavedData.get(server).state().isRunning(); i++) {
            engine.onServerTick(server);
            MigrationTelemetry.TickSnapshot tick = engine.telemetry().lastTick();
            maxStartsObserved = Math.max(maxStartsObserved, tick.chunksStarted());
            maxTicketsObserved = Math.max(maxTicketsObserved, tick.activeMigrationTickets());
            if (tick.budgetExhaustedReason() != BudgetExhaustionReason.NONE) {
                sawBudgetExhaustion = true;
            }
        }

        int ticketsAfterPause = 0;
        if (MigrationSavedData.get(server).state().isRunning()) {
            engine.pause(server);
            ticketsAfterPause = engine.activeTicketCount();
            engine.resume(server);
            for (int i = 0; i < 200_000 && MigrationSavedData.get(server).state().isRunning(); i++) {
                engine.onServerTick(server);
            }
        } else {
            ticketsAfterPause = engine.activeTicketCount();
        }
        MigrationSavedData saved = MigrationSavedData.get(server);
        if (saved.state() == MigrationJobState.COMPLETED) {
            engine.verify(server);
        }
        int ticketsAfterComplete = engine.activeTicketCount();

        JsonObject report = new JsonObject();
        report.addProperty("scheduler", "ServerTickEvent.Post -> MigrationEngine.onServerTick");
        report.addProperty("maxChunksPerTickConfig", ResourceUnifierConfig.MIGRATION_MAX_CHUNKS_PER_TICK.get());
        report.addProperty("maxLoadedMigrationChunksConfig", ResourceUnifierConfig.MIGRATION_MAX_LOADED_MIGRATION_CHUNKS.get());
        report.addProperty("maxMillisecondsPerTickConfig", ResourceUnifierConfig.MIGRATION_MAX_MILLISECONDS_PER_TICK.get());
        report.addProperty("maxChunkStartsObservedPerTick", maxStartsObserved);
        report.addProperty("maxActiveTicketsObserved", maxTicketsObserved);
        report.addProperty("sawBudgetExhaustion", sawBudgetExhaustion);
        report.addProperty("ticketsAfterPause", ticketsAfterPause);
        report.addProperty("ticketsAfterCompleteOrVerify", ticketsAfterComplete);
        report.addProperty("unexpectedGeneratedChunks", saved.counters().unexpectedGeneratedChunks());
        report.add("telemetry", engine.telemetry().toJson());
        boolean pass = ResourceUnifierConfig.MIGRATION_MAX_CHUNKS_PER_TICK.get() == 1
                && ResourceUnifierConfig.MIGRATION_MAX_LOADED_MIGRATION_CHUNKS.get() == 2
                && ResourceUnifierConfig.MIGRATION_MAX_MILLISECONDS_PER_TICK.get() == 8
                && maxStartsObserved <= 1
                && maxTicketsObserved <= 2
                && ticketsAfterPause == 0
                && ticketsAfterComplete == 0
                && saved.counters().unexpectedGeneratedChunks() == 0;
        report.addProperty("pass", pass);

        Path reports = Path.of("reports");
        // NeoForge run working directory is run/<name>; climb to project root.
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && cwd.getParent() != null && cwd.getParent().getFileName() != null
                && "run".equals(cwd.getParent().getFileName().toString())) {
            reports = cwd.getParent().getParent().resolve("reports");
        }
        Files.createDirectories(reports);
        Files.writeString(reports.resolve("m8h_scheduler_test.json"), GSON.toJson(report));
        LOGGER.info("Scheduler test report: {}", report);
        return pass;
    }
}
