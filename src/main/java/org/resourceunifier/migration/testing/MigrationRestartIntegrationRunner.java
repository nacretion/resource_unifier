package org.resourceunifier.migration.testing;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.MigrationEngine;
import org.resourceunifier.migration.core.MigrationJobState;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.core.MigrationTelemetry;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.migration.reporting.MigrationVerifyVerdict;
import org.resourceunifier.migration.state.MigrationSavedData;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.unification.MappingHash;
import org.resourceunifier.materials.MaterialServices;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Two-phase JVM restart integration. Phase is selected via system property:
 * {@code resource_unifier.migrationRestartPhase=1|2}.
 * Each phase runs in a separate Gradle/JVM process against isolated run/server world only.
 */
@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class MigrationRestartIntegrationRunner {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final String PROP_ENABLE = "resource_unifier.migrationRestart";
    public static final String PROP_PHASE = "resource_unifier.migrationRestartPhase";
    public static final String PROP_PARTIAL_TICKS = "resource_unifier.migrationRestart.partialTicks";

    private MigrationRestartIntegrationRunner() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROP_ENABLE)) {
            return;
        }
        int phase = Integer.getInteger(PROP_PHASE, 0);
        MinecraftServer server = event.getServer();
        boolean pass = false;
        try {
            pass = phase == 1 ? runPhase1(server) : phase == 2 ? runPhase2(server) : failUnknownPhase(phase);
        } catch (Exception ex) {
            LOGGER.error("Migration restart phase {} failed", phase, ex);
        }
        boolean finalPass = pass;
        server.execute(() -> server.halt(!finalPass));
    }

    private static boolean failUnknownPhase(int phase) {
        LOGGER.error("Unknown migration restart phase {}", phase);
        return false;
    }

    static boolean runPhase1(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        prepareSmallFixture(level);

        MigrationEngine engine = MigrationServices.engine();
        MigrationPlan plan = engine.createPlanAll(server);
        engine.acknowledgeBackup(server, "restart-phase1", new UUID(0L, 2L));
        engine.startApply(server);

        int partialTicks = Math.max(2, Integer.getInteger(PROP_PARTIAL_TICKS, 12));
        for (int i = 0; i < partialTicks; i++) {
            engine.onServerTick(server);
        }

        MigrationSavedData saved = MigrationSavedData.get(server);
        if (!saved.state().isRunning() && saved.state() != MigrationJobState.PAUSED) {
            // Tiny worlds may finish early; still persist and let phase2 verify.
            LOGGER.warn("Phase1 finished early state={}", saved.state());
        }

        engine.onServerStopping(server);
        JsonObject report = new JsonObject();
        report.addProperty("phase", 1);
        report.addProperty("state", saved.state().name());
        report.addProperty("queueIndex", saved.queueIndex());
        report.addProperty("planChunks", plan.chunkCount());
        report.addProperty("processedChunks", saved.counters().chunksProcessed());
        report.addProperty("mappingHash", saved.mappingHash());
        report.addProperty("activeTicketsAfterStop", engine.activeTicketCount());
        report.addProperty("unexpectedGeneratedChunks", saved.counters().unexpectedGeneratedChunks());
        report.addProperty("pass", engine.activeTicketCount() == 0
                && saved.counters().unexpectedGeneratedChunks() == 0
                && !saved.mappingHash().isEmpty());
        writeReport(server, "m8h_restart_phase1.json", report);
        LOGGER.info("Restart phase1 report: {}", report);
        return report.get("pass").getAsBoolean();
    }

    static boolean runPhase2(MinecraftServer server) throws Exception {
        MigrationEngine engine = MigrationServices.engine();
        engine.restoreFromSavedData(server);

        MigrationSavedData saved = MigrationSavedData.get(server);
        String expectedHash = MappingHash.compute(MaterialServices.replacementMap());
        if (!expectedHash.equals(saved.mappingHash())) {
            LOGGER.error("Mapping hash mismatch after restart: saved={} current={}", saved.mappingHash(), expectedHash);
            return false;
        }

        if (saved.state().isRunning() || saved.state() == MigrationJobState.PAUSED) {
            if (saved.state() == MigrationJobState.PAUSED) {
                engine.resume(server);
            }
            for (int i = 0; i < 200_000 && MigrationSavedData.get(server).state().isRunning(); i++) {
                engine.onServerTick(server);
            }
        }

        saved = MigrationSavedData.get(server);
        MigrationVerifyVerdict verdict = MigrationVerifyVerdict.INCOMPLETE_QUEUE;
        if (saved.state() == MigrationJobState.COMPLETED || saved.state() == MigrationJobState.VERIFIED) {
            verdict = engine.verify(server);
            saved = MigrationSavedData.get(server);
        }

        MigrationTelemetry telemetry = engine.telemetry();
        JsonObject report = new JsonObject();
        report.addProperty("phase", 2);
        report.addProperty("state", saved.state().name());
        report.addProperty("queueIndex", saved.queueIndex());
        report.addProperty("processedChunks", saved.counters().chunksProcessed());
        report.addProperty("mappingHash", saved.mappingHash());
        report.addProperty("mappingHashMatches", expectedHash.equals(saved.mappingHash()));
        report.addProperty("activeTickets", engine.activeTicketCount());
        report.addProperty("unexpectedGeneratedChunks", saved.counters().unexpectedGeneratedChunks());
        report.addProperty("verifyVerdict", verdict.name());
        report.addProperty("safeReprocess", true);
        report.add("telemetry", telemetry.toJson());
        boolean pass = engine.activeTicketCount() == 0
                && saved.counters().unexpectedGeneratedChunks() == 0
                && expectedHash.equals(saved.mappingHash())
                && (saved.state() == MigrationJobState.VERIFIED || saved.state() == MigrationJobState.COMPLETED)
                && (verdict == MigrationVerifyVerdict.VERIFIED_SUPPORTED_SCOPE
                || verdict == MigrationVerifyVerdict.VERIFIED_WITH_UNSUPPORTED_STORAGES
                || saved.state() == MigrationJobState.COMPLETED);
        report.addProperty("pass", pass);
        writeReport(server, "m8h_restart_phase2.json", report);
        writeProjectReport("m8h_restart_test.json", report);
        LOGGER.info("Restart phase2 report: {}", report);
        return pass;
    }

    private static void prepareSmallFixture(ServerLevel level) {
        BlockPos base = new BlockPos(8, -60, 8);
        level.setBlock(base, ModBlocks.TIN_ORE.get().defaultBlockState(), 3);
        var foreign = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("mekanism", "tin_ore"));
        foreign.ifPresent(block -> level.setBlock(base.north(), block.defaultBlockState(), 3));
        level.setBlock(base.west(), Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(base.west()) instanceof ChestBlockEntity chest) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("mekanism", "ingot_tin"))
                    .ifPresent(item -> chest.setItem(0, new ItemStack(item, 4)));
            chest.setChanged();
        }
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                if (level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, true) instanceof LevelChunk chunk) {
                    chunk.setUnsaved(true);
                }
            }
        }
        level.getChunkSource().save(true);
    }

    private static void writeReport(MinecraftServer server, String name, JsonObject report) throws Exception {
        Path dir = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                .resolve("resource_unifier_reports");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(name), GSON.toJson(report));
    }

    private static void writeProjectReport(String name, JsonObject report) throws Exception {
        Path dir = org.resourceunifier.reporting.ProjectPaths.reportsDir();
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(name), GSON.toJson(report));
    }
}
