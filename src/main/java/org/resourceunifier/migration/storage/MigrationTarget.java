package org.resourceunifier.migration.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

public sealed interface MigrationTarget permits
        MigrationTarget.BlockEntityTarget,
        MigrationTarget.EntityTarget,
        MigrationTarget.PlayerTarget,
        MigrationTarget.ItemEntityTarget,
        MigrationTarget.GenericHandlerTarget {

    ResourceLocation dimension();

    record BlockEntityTarget(ResourceLocation dimension, BlockPos pos, BlockEntity blockEntity) implements MigrationTarget {
    }

    record EntityTarget(ResourceLocation dimension, int entityId, Entity entity) implements MigrationTarget {
    }

    record PlayerTarget(ResourceLocation dimension, Player player) implements MigrationTarget {
        public int entityId() {
            return player.getId();
        }
    }

    record ItemEntityTarget(ResourceLocation dimension, ItemEntity itemEntity) implements MigrationTarget {
        public int entityId() {
            return itemEntity.getId();
        }
    }

    record GenericHandlerTarget(ResourceLocation dimension, BlockPos pos, Object handler, String description)
            implements MigrationTarget {
    }
}
