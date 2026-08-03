package org.resourceunifier.migration.chunk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.storage.MigrationTarget;
import org.resourceunifier.migration.storage.StorageMigrationAdapter;
import org.resourceunifier.migration.storage.StorageMigrationResult;
import org.resourceunifier.migration.storage.UnsupportedStorageDetector;

import java.util.List;
import java.util.Optional;

public final class ChunkStorageMigrator {
    private ChunkStorageMigrator() {
    }

    public static void migrateChunk(LevelChunk chunk, MigrationContext context) {
        var dimension = chunk.getLevel().dimension().location();

        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (context.timeBudget().exhausted()) {
                return;
            }
            BlockPos pos = blockEntity.getBlockPos();
            if (UnsupportedStorageDetector.isUnsupportedBlockEntity(blockEntity)) {
                UnsupportedStorageDetector.reportBlockEntity(
                        context,
                        dimension,
                        pos,
                        blockEntity,
                        "unsupported storage class"
                );
                continue;
            }

            MigrationTarget target = new MigrationTarget.BlockEntityTarget(dimension, pos, blockEntity);
            Optional<StorageMigrationAdapter> adapter = MigrationServices.adapterRegistry().findAdapter(target);
            if (adapter.isEmpty()) {
                boolean looksLikeStorage = blockEntity instanceof net.minecraft.world.Container;
                if (!looksLikeStorage) {
                    var handler = chunk.getLevel().getCapability(
                            net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            pos,
                            null
                    );
                    looksLikeStorage = handler != null;
                }
                if (looksLikeStorage) {
                    UnsupportedStorageDetector.reportBlockEntity(
                            context,
                            dimension,
                            pos,
                            blockEntity,
                            "no adapter"
                    );
                }
                continue;
            }
            StorageMigrationResult result = adapter.get().apply(target, context);
            if (result.mutated()) {
                blockEntity.setChanged();
                chunk.setUnsaved(true);
            }
        }

        List<ItemEntity> items = chunk.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                chunkBounds(chunk),
                entity -> true
        );
        for (ItemEntity itemEntity : items) {
            if (context.timeBudget().timeExhausted()) {
                return;
            }
            MigrationTarget target = new MigrationTarget.ItemEntityTarget(dimension, itemEntity);
            MigrationServices.adapterRegistry().findAdapter(target)
                    .ifPresent(adapter -> adapter.apply(target, context));
            context.counters().incrementEntitiesMigrated();
        }

        for (Entity entity : chunk.getLevel().getEntitiesOfClass(
                Entity.class,
                chunkBounds(chunk),
                entity -> entity instanceof net.minecraft.world.Container && !(entity instanceof ItemEntity)
        )) {
            if (context.timeBudget().timeExhausted()) {
                return;
            }
            MigrationTarget target = new MigrationTarget.EntityTarget(dimension, entity.getId(), entity);
            MigrationServices.adapterRegistry().findAdapter(target)
                    .ifPresent(adapter -> adapter.apply(target, context));
        }
    }

    private static AABB chunkBounds(LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        return new AABB(pos.getMinBlockX(), minY, pos.getMinBlockZ(), pos.getMaxBlockX() + 1, maxY, pos.getMaxBlockZ() + 1);
    }
}
