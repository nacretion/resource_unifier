package org.resourceunifier.testing.worldgen;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.reporting.WorldgenScanReport;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Headless Overworld tin ore scan triggered by {@code -Dresource_unifier.worldgenScan=true}.
 *
 * <p>Only touches the dedicated run/worldgenScan universe — never user {@code saves/}.
 */
@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class TinWorldgenScanRunner {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String PROP_ENABLE = "resource_unifier.worldgenScan";
    public static final String PROP_CHUNKS = "resource_unifier.worldgenScan.chunks";
    public static final String PROP_SEED = "resource_unifier.worldgenScan.seed";

    public static final long DEFAULT_SEED = 42_424_242L;
    public static final int DEFAULT_CHUNKS = 256;
    public static final int MIN_CHUNKS = 64;

    private static final List<ResourceLocation> TRACKED = List.of(
            ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, "tin_ore"),
            ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, "deepslate_tin_ore"),
            ResourceLocation.fromNamespaceAndPath("mekanism", "tin_ore"),
            ResourceLocation.fromNamespaceAndPath("mekanism", "deepslate_tin_ore"),
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "tin_ore"),
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "deepslate_tin_ore"),
            // Unrelated ore smoke checks (present only if those mods load).
            ResourceLocation.fromNamespaceAndPath("mekanism", "osmium_ore"),
            ResourceLocation.fromNamespaceAndPath("mekanism", "uranium_ore"),
            ResourceLocation.fromNamespaceAndPath("mekanism", "fluorite_ore"),
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "lead_ore"),
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "nickel_ore"),
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "bauxite_ore")
    );

    private TinWorldgenScanRunner() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROP_ENABLE)) {
            return;
        }

        MinecraftServer server = event.getServer();
        try {
            WorldgenScanReport report = runScan(server);
            LOGGER.info(report.toLogString());
            writeReport(server, report);
            boolean pass = "PASS".equals(report.verdict());
            server.execute(() -> server.halt(!pass));
        } catch (Exception ex) {
            LOGGER.error("Worldgen scan failed", ex);
            server.execute(() -> server.halt(true));
        }
    }

    public static WorldgenScanReport runScan(MinecraftServer server) {
        long started = System.currentTimeMillis();
        long seed = Long.getLong(PROP_SEED, DEFAULT_SEED);
        int chunkCount = Math.max(MIN_CHUNKS, Integer.getInteger(PROP_CHUNKS, DEFAULT_CHUNKS));

        ServerLevel level = server.overworld();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (ResourceLocation id : TRACKED) {
            counts.put(id.toString(), 0L);
        }

        int radius = (int) Math.ceil(Math.sqrt(chunkCount) / 2.0);
        int generated = 0;
        long blocks = 0;

        for (int cx = -radius; cx <= radius && generated < chunkCount; cx++) {
            for (int cz = -radius; cz <= radius && generated < chunkCount; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                ChunkAccess access = level.getChunkSource().getChunk(pos.x, pos.z, ChunkStatus.FULL, true);
                if (!(access instanceof LevelChunk chunk)) {
                    continue;
                }
                generated++;
                blocks += scanChunk(chunk, counts);
            }
        }

        long elapsed = System.currentTimeMillis() - started;
        String verdict = evaluate(counts);
        return new WorldgenScanReport(seed, generated, blocks, elapsed, counts, verdict);
    }

    private static long scanChunk(LevelChunk chunk, Map<String, Long> counts) {
        long scanned = 0;
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                int yMax = Math.min(maxY, Math.max(top, 64) + 8);
                for (int y = minY; y < yMax; y++) {
                    cursor.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                    BlockState state = chunk.getBlockState(cursor);
                    scanned++;
                    if (state.isAir()) {
                        continue;
                    }
                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if (id != null && counts.containsKey(id.toString())) {
                        counts.merge(id.toString(), 1L, Long::sum);
                    }
                }
            }
        }
        return scanned;
    }

    static String evaluate(Map<String, Long> counts) {
        long canonical = counts.getOrDefault("resource_unifier:tin_ore", 0L);
        long canonicalDeep = counts.getOrDefault("resource_unifier:deepslate_tin_ore", 0L);
        long mek = counts.getOrDefault("mekanism:tin_ore", 0L);
        long mekDeep = counts.getOrDefault("mekanism:deepslate_tin_ore", 0L);
        long mi = counts.getOrDefault("modern_industrialization:tin_ore", 0L);
        long miDeep = counts.getOrDefault("modern_industrialization:deepslate_tin_ore", 0L);

        if (canonical <= 0 || canonicalDeep <= 0) {
            return "FAIL_NO_CANONICAL_TIN";
        }
        if (mek != 0 || mekDeep != 0 || mi != 0 || miDeep != 0) {
            return "FAIL_FOREIGN_TIN_PRESENT";
        }
        return "PASS";
    }

    private static void writeReport(MinecraftServer server, WorldgenScanReport report) throws IOException {
        Path dir = server.getServerDirectory().resolve("resource_unifier_reports");
        Files.createDirectories(dir);
        Path file = dir.resolve("worldgen_scan_report.txt");
        Files.writeString(file, report.toLogString(), StandardCharsets.UTF_8);
        LOGGER.info("Wrote worldgen scan report to {}", file.toAbsolutePath());
    }
}
