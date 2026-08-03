package org.resourceunifier.migration.testing;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.LoadedMigrationService;
import org.resourceunifier.migration.core.MigrationCounters;
import org.resourceunifier.migration.core.MigrationEngine;
import org.resourceunifier.migration.core.MigrationJobState;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.migration.reporting.MigrationVerifyVerdict;
import org.resourceunifier.migration.state.MigrationSavedData;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModItems;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.UUID;

/**
 * Headless migration integration for isolated {@code resource_unifier_migration_test} only.
 * Never opens CurseForge user saves.
 */
@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class MigrationIntegrationRunner {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String PROP_ENABLE = "resource_unifier.migrationIntegration";
    public static final String PROP_CHUNKS = "resource_unifier.migrationIntegration.chunks";
    public static final String PROP_SEED = "resource_unifier.migrationIntegration.seed";

    public static final long DEFAULT_SEED = 42_424_242L;
    public static final int DEFAULT_CHUNKS = 256;

    private MigrationIntegrationRunner() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROP_ENABLE)) {
            return;
        }

        MinecraftServer server = event.getServer();
        long started = System.currentTimeMillis();
        boolean pass = false;
        try {
            pass = runFlow(server);
        } catch (Exception ex) {
            LOGGER.error("Migration integration failed", ex);
        }
        long elapsed = System.currentTimeMillis() - started;
        LOGGER.info("Migration integration elapsed={}ms verdict={}", elapsed, pass ? "PASS" : "FAIL");
        boolean finalPass = pass;
        server.execute(() -> server.halt(!finalPass));
    }

    static boolean runFlow(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        long seed = Long.getLong(PROP_SEED, DEFAULT_SEED);
        int targetChunks = Math.max(64, Integer.getInteger(PROP_CHUNKS, DEFAULT_CHUNKS));

        long fixtureStart = System.currentTimeMillis();
        prepareFixture(level, targetChunks);
        long fixtureMs = System.currentTimeMillis() - fixtureStart;

        MigrationEngine engine = MigrationServices.engine();

        long planStart = System.currentTimeMillis();
        MigrationPlan plan = engine.createPlanAll(server);
        long planMs = System.currentTimeMillis() - planStart;
        LOGGER.info("Plan chunks={} planMs={}", plan.chunkCount(), planMs);

        MigrationCounters dryLoaded = LoadedMigrationService.dryRun(server);
        LOGGER.info(
                "Loaded dry-run blocks={} items={} unsupported={}",
                dryLoaded.blocksReplaced(),
                dryLoaded.itemStacksReplaced(),
                dryLoaded.unsupported().size()
        );

        engine.acknowledgeBackup(server, "synthetic-integration", new UUID(0L, 1L));

        long dryStart = System.currentTimeMillis();
        engine.startDryRun(server);
        DrainStats dryDrain = drainQueue(server, engine);
        long dryMs = System.currentTimeMillis() - dryStart;
        MigrationSavedData afterDry = MigrationSavedData.get(server);
        if (afterDry.state() != MigrationJobState.COMPLETED) {
            LOGGER.error("Dry-run did not complete, state={}", afterDry.state());
            return false;
        }
        long dryBlocks = afterDry.counters().blocksReplaced();
        long dryItems = afterDry.counters().itemStacksReplaced();
        LOGGER.info("Queue dry-run blocks={} items={} ms={} maxTickMs={}", dryBlocks, dryItems, dryMs, dryDrain.maxTickMs);

        long applyStart = System.currentTimeMillis();
        engine.startApply(server);
        // Pause mid-run then resume.
        for (int i = 0; i < 8; i++) {
            engine.onServerTick(server);
        }
        if (MigrationSavedData.get(server).state().isRunning()) {
            engine.pause(server);
            engine.resume(server);
        }
        DrainStats applyDrain = drainQueue(server, engine);
        long applyMs = System.currentTimeMillis() - applyStart;
        MigrationSavedData afterApply = MigrationSavedData.get(server);
        if (afterApply.state() != MigrationJobState.COMPLETED) {
            LOGGER.error("Apply did not complete, state={} error={}", afterApply.state(), afterApply.lastError());
            return false;
        }

        long unexpected = afterApply.counters().unexpectedGeneratedChunks();
        long processed = afterApply.counters().chunksProcessed();
        double chunksPerSec = applyMs > 0 ? processed * 1000.0 / applyMs : 0.0;

        // Always finish with a loaded-world pass so entities/inventories still in memory are covered.
        LoadedMigrationService.apply(server);

        MigrationVerifyVerdict verdict = engine.verify(server);
        boolean pass = (verdict == MigrationVerifyVerdict.VERIFIED_SUPPORTED_SCOPE
                || verdict == MigrationVerifyVerdict.VERIFIED_WITH_UNSUPPORTED_STORAGES)
                && unexpected == 0;

        LOGGER.info(
                """
                Migration integration report:
                  seed={}
                  fixtureMs={}
                  plannedChunks={}
                  processedChunks={}
                  dryBlocks={} dryItems={} dryMs={}
                  applyBlocks={} applyItems={} applyMs={}
                  maxTickMs={} avgChunksPerSec={}
                  unexpectedGeneratedChunks={}
                  unsupported={}
                  verdict={}
                  pass={}
                """,
                seed,
                fixtureMs,
                plan.chunkCount(),
                processed,
                dryBlocks,
                dryItems,
                dryMs,
                afterApply.counters().blocksReplaced(),
                afterApply.counters().itemStacksReplaced(),
                applyMs,
                Math.max(dryDrain.maxTickMs, applyDrain.maxTickMs),
                String.format("%.2f", chunksPerSec),
                unexpected,
                afterApply.counters().unsupported().size(),
                verdict,
                pass
        );
        return pass;
    }

    private static void prepareFixture(ServerLevel level, int targetChunks) {
        BlockPos base = new BlockPos(8, -60, 8);
        level.setBlock(base, ModBlocks.TIN_ORE.get().defaultBlockState(), 3);
        level.setBlock(base.east(), Blocks.IRON_ORE.defaultBlockState(), 3);

        Optional.ofNullable(foreignBlock("mekanism", "tin_ore"))
                .ifPresent(block -> level.setBlock(base.north(), block.defaultBlockState(), 3));
        Optional.ofNullable(foreignBlock("mekanism", "deepslate_tin_ore"))
                .ifPresent(block -> level.setBlock(base.north().east(), block.defaultBlockState(), 3));
        Optional.ofNullable(foreignBlock("modern_industrialization", "tin_ore"))
                .ifPresent(block -> level.setBlock(base.south(), block.defaultBlockState(), 3));
        Optional.ofNullable(foreignBlock("modern_industrialization", "tin_block"))
                .ifPresent(block -> level.setBlock(base.south().east(), block.defaultBlockState(), 3));
        Optional.ofNullable(foreignBlock("mekanism", "block_tin"))
                .ifPresent(block -> level.setBlock(base.north().west(), block.defaultBlockState(), 3));

        level.setBlock(base.west(), Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(base.west()) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
            Optional.ofNullable(foreignItem("mekanism", "ingot_tin")).ifPresent(item ->
                    chest.setItem(1, new ItemStack(item, 16))
            );
            Optional.ofNullable(foreignItem("modern_industrialization", "tin_dust")).ifPresent(item ->
                    chest.setItem(2, new ItemStack(item, 32))
            );
            Optional.ofNullable(foreignItem("enderio", "powdered_tin")).ifPresent(item ->
                    chest.setItem(3, new ItemStack(item, 4))
            );
            chest.setItem(4, new ItemStack(ModItems.TIN_INGOT.get(), 1));
            chest.setChanged();
        }

        level.setBlock(base.below(), Blocks.FURNACE.defaultBlockState(), 3);
        if (level.getBlockEntity(base.below()) instanceof AbstractFurnaceBlockEntity furnace) {
            Optional.ofNullable(foreignItem("mekanism", "raw_tin")).ifPresent(item ->
                    furnace.setItem(0, new ItemStack(item, 3))
            );
            furnace.setChanged();
        }

        ItemEntity control = new ItemEntity(
                level,
                base.getX() + 0.5,
                base.getY() + 1.5,
                base.getZ() + 0.5,
                new ItemStack(Items.DIAMOND)
        );
        level.addFreshEntity(control);
        // Keep foreign nugget in the chest so it is covered by Container migration reliably.
        if (level.getBlockEntity(base.west()) instanceof ChestBlockEntity chest2) {
            Optional.ofNullable(foreignItem("mekanism", "nugget_tin")).ifPresent(item -> {
                chest2.setItem(5, new ItemStack(item, 9));
                chest2.setChanged();
            });
        }

        // Ensure a spread of existing chunks for the 256-chunk smoke enumeration.
        int radius = (int) Math.ceil(Math.sqrt(targetChunks) / 2.0);
        int generated = 0;
        for (int cx = -radius; cx <= radius && generated < targetChunks; cx++) {
            for (int cz = -radius; cz <= radius && generated < targetChunks; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                if (level.getChunkSource().getChunk(pos.x, pos.z, ChunkStatus.FULL, true) instanceof LevelChunk chunk) {
                    chunk.setUnsaved(true);
                    generated++;
                }
            }
        }
        level.getChunkSource().save(true);
        LOGGER.info("Prepared fixture existingChunks≈{}", generated);
    }

    private static DrainStats drainQueue(MinecraftServer server, MigrationEngine engine) {
        long maxTick = 0L;
        for (int i = 0; i < 200_000; i++) {
            long tickStart = System.nanoTime();
            engine.onServerTick(server);
            long tickMs = (System.nanoTime() - tickStart) / 1_000_000L;
            maxTick = Math.max(maxTick, tickMs);
            if (!MigrationSavedData.get(server).state().isRunning()) {
                break;
            }
        }
        return new DrainStats(maxTick);
    }

    private record DrainStats(long maxTickMs) {
    }

    private static net.minecraft.world.level.block.Block foreignBlock(String namespace, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        return BuiltInRegistries.BLOCK.containsKey(id) ? BuiltInRegistries.BLOCK.get(id) : null;
    }

    private static net.minecraft.world.item.Item foreignItem(String namespace, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        return BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : null;
    }
}
