package org.resourceunifier.migration.queue;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import org.resourceunifier.migration.core.WorldIdentity;
import org.resourceunifier.migration.regionindex.AnvilRegionIndexReader;
import org.resourceunifier.unification.MappingHash;
import org.resourceunifier.unification.ReplacementMap;

import java.util.ArrayList;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class MigrationPlanBuilder {
    public static final int SCHEMA_VERSION = 1;
    public static final int ORDERING_VERSION = 1;

    private MigrationPlanBuilder() {
    }

    public static MigrationPlan fromLoadedChunks(MinecraftServer server, ReplacementMap map, WorldIdentity identity) {
        Set<ChunkCoord> coords = new TreeSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            ResourceLocation dimension = level.dimension().location();
            ServerChunkCache cache = level.getChunkSource();
            int radius = server.getPlayerList().getViewDistance() + 1;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.level() != level) {
                    continue;
                }
                ChunkPos center = player.chunkPosition();
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        ChunkPos pos = new ChunkPos(center.x + dx, center.z + dz);
                        if (cache.chunkMap.getVisibleChunkIfPresent(pos.toLong()) != null) {
                            coords.add(new ChunkCoord(dimension, pos.x, pos.z));
                        }
                    }
                }
            }
        }
        return build(server, map, identity, List.copyOf(coords));
    }

    public static MigrationPlan fromRadius(
            MinecraftServer server,
            ReplacementMap map,
            WorldIdentity identity,
            BlockPos center,
            int radiusBlocks
    ) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) {
            throw new IllegalStateException("Overworld missing");
        }
        ResourceLocation dimension = level.dimension().location();
        int chunkRadius = (radiusBlocks + 15) / 16;
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;

        Set<ChunkCoord> coords = new TreeSet<>();
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                coords.add(new ChunkCoord(dimension, centerChunkX + dx, centerChunkZ + dz));
            }
        }
        return build(server, map, identity, List.copyOf(coords));
    }

    public static MigrationPlan fromDimension(
            MinecraftServer server,
            ReplacementMap map,
            WorldIdentity identity,
            ResourceLocation dimensionId
    ) throws IOException {
        ResourceKey<Level> key = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimensionId);
        ServerLevel level = server.getLevel(key);
        if (level == null) {
            throw new IllegalArgumentException("Unknown dimension: " + dimensionId);
        }
        Path regionDir = server.getWorldPath(LevelResource.ROOT)
                .resolve(dimensionFolder(level))
                .resolve("region");
        Set<ChunkCoord> coords = new TreeSet<>();
        for (ChunkPos pos : AnvilRegionIndexReader.listExistingChunks(regionDir)) {
            coords.add(new ChunkCoord(dimensionId, pos.x, pos.z));
        }
        return build(server, map, identity, List.copyOf(coords));
    }

    public static MigrationPlan fromAllExisting(MinecraftServer server, ReplacementMap map, WorldIdentity identity)
            throws IOException {
        Set<ChunkCoord> coords = new TreeSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            ResourceLocation dimension = level.dimension().location();
            Path regionDir = server.getWorldPath(LevelResource.ROOT)
                    .resolve(dimensionFolder(level))
                    .resolve("region");
            for (ChunkPos pos : AnvilRegionIndexReader.listExistingChunks(regionDir)) {
                coords.add(new ChunkCoord(dimension, pos.x, pos.z));
            }
        }
        return build(server, map, identity, List.copyOf(coords));
    }

    private static MigrationPlan build(
            MinecraftServer server,
            ReplacementMap map,
            WorldIdentity identity,
            List<ChunkCoord> chunks
    ) {
        List<ResourceLocation> dimensions = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            dimensions.add(level.dimension().location());
        }
        dimensions.sort(Comparator.comparing(ResourceLocation::toString));

        int mappingVersion = map.mappingVersions().values().stream().max(Integer::compareTo).orElse(1);
        return new MigrationPlan(
                mappingVersion,
                MappingHash.compute(map),
                SCHEMA_VERSION,
                dimensions,
                List.copyOf(chunks),
                Instant.now(),
                identity,
                identity.seedFingerprint(),
                ORDERING_VERSION
        );
    }

    private static String dimensionFolder(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            return "";
        }
        if (level.dimension() == Level.NETHER) {
            return "DIM-1";
        }
        if (level.dimension() == Level.END) {
            return "DIM1";
        }
        ResourceLocation id = level.dimension().location();
        return "dimensions/" + id.getNamespace() + "/" + id.getPath();
    }
}
