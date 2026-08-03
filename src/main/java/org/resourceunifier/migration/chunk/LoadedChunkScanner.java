package org.resourceunifier.migration.chunk;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.storage.MigrationTarget;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Scans currently loaded chunks/players/entities. Does not load additional chunks.
 */
public final class LoadedChunkScanner {
    private static final Method GET_CHUNKS;

    static {
        Method method = null;
        try {
            method = net.minecraft.server.level.ChunkMap.class.getDeclaredMethod("getChunks");
            method.setAccessible(true);
        } catch (ReflectiveOperationException ex) {
            ResourceUnifierMod.LOGGER.warn("Unable to access ChunkMap.getChunks(); falling back to entity/player scan", ex);
        }
        GET_CHUNKS = method;
    }

    private LoadedChunkScanner() {
    }

    public static void scanLoaded(MinecraftServer server, MigrationContext context) {
        for (ServerLevel level : server.getAllLevels()) {
            var dimension = level.dimension().location();
            ServerChunkCache cache = level.getChunkSource();

            for (LevelChunk chunk : collectLoadedChunks(level, cache)) {
                if (context.timeBudget().exhausted()) {
                    return;
                }
                ChunkBlockMigrator.migrate(chunk, context, ChunkBlockMigrator.Cursor.START);
                ChunkStorageMigrator.migrateChunk(chunk, context);
            }

            for (ServerPlayer player : level.players()) {
                if (context.timeBudget().exhausted()) {
                    return;
                }
                MigrationTarget target = new MigrationTarget.PlayerTarget(dimension, player);
                MigrationServices.adapterRegistry().findAdapter(target)
                        .ifPresent(adapter -> {
                            adapter.apply(target, context);
                            context.counters().incrementPlayersMigrated();
                        });
            }

            for (Entity entity : level.getAllEntities()) {
                if (context.timeBudget().exhausted()) {
                    return;
                }
                if (entity instanceof ItemEntity itemEntity) {
                    MigrationTarget target = new MigrationTarget.ItemEntityTarget(dimension, itemEntity);
                    MigrationServices.adapterRegistry().findAdapter(target)
                            .ifPresent(adapter -> adapter.apply(target, context));
                } else if (entity instanceof net.minecraft.world.Container) {
                    MigrationTarget target = new MigrationTarget.EntityTarget(dimension, entity.getId(), entity);
                    MigrationServices.adapterRegistry().findAdapter(target)
                            .ifPresent(adapter -> adapter.apply(target, context));
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<LevelChunk> collectLoadedChunks(ServerLevel level, ServerChunkCache cache) {
        Set<LevelChunk> chunks = new LinkedHashSet<>();

        if (GET_CHUNKS != null) {
            try {
                Iterable<ChunkHolder> holders = (Iterable<ChunkHolder>) GET_CHUNKS.invoke(cache.chunkMap);
                for (ChunkHolder holder : holders) {
                    LevelChunk chunk = holder.getTickingChunk();
                    if (chunk == null) {
                        chunk = holder.getFullChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).orElse(null);
                    }
                    if (chunk != null) {
                        chunks.add(chunk);
                    }
                }
                if (!chunks.isEmpty()) {
                    return chunks;
                }
            } catch (ReflectiveOperationException ex) {
                ResourceUnifierMod.LOGGER.debug("ChunkMap.getChunks reflection failed", ex);
            }
        }

        // Fallback: spawn + players + entities + forced chunks (no new generation).
        Set<ChunkPos> positions = new LinkedHashSet<>();
        positions.add(new ChunkPos(level.getSharedSpawnPos()));
        for (ServerPlayer player : level.players()) {
            ChunkPos center = player.chunkPosition();
            int radius = level.getServer().getPlayerList().getViewDistance() + 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    positions.add(new ChunkPos(center.x + dx, center.z + dz));
                }
            }
        }
        for (Entity entity : level.getAllEntities()) {
            positions.add(entity.chunkPosition());
        }
        for (long packed : level.getForcedChunks()) {
            positions.add(new ChunkPos(packed));
        }

        for (ChunkPos pos : positions) {
            LevelChunk chunk = cache.getChunkNow(pos.x, pos.z);
            if (chunk != null) {
                chunks.add(chunk);
            }
        }
        return chunks;
    }
}
