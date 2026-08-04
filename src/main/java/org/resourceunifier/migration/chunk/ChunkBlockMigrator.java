package org.resourceunifier.migration.chunk;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationCounters;
import org.resourceunifier.unification.block.BlockStateCanonicalizer;
import org.slf4j.Logger;

import java.util.Optional;

public final class ChunkBlockMigrator {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ChunkBlockMigrator() {
    }

    public record Cursor(int sectionIndex, int blockIndex) {
        public static final Cursor START = new Cursor(0, 0);
    }

    public static Cursor migrate(
            LevelChunk chunk,
            MigrationContext context,
            Cursor cursor
    ) {
        MigrationCounters counters = context.counters();
        LevelChunkSection[] sections = chunk.getSections();
        int sectionStart = cursor.sectionIndex();
        int blockStart = cursor.blockIndex();
        boolean chunkDirty = false;

        for (int sectionIndex = sectionStart; sectionIndex < sections.length; sectionIndex++) {
            LevelChunkSection section = sections[sectionIndex];
            if (section == null || section.hasOnlyAir()) {
                blockStart = 0;
                continue;
            }
            if (!context.timeBudget().tryConsumeSection()) {
                if (chunkDirty) {
                    chunk.setUnsaved(true);
                }
                return new Cursor(sectionIndex, blockStart);
            }

            int startBlock = sectionIndex == sectionStart ? blockStart : 0;
            for (int blockIndex = startBlock; blockIndex < 4096; blockIndex++) {
                if (!context.timeBudget().tryConsumeBlock()) {
                    if (chunkDirty) {
                        chunk.setUnsaved(true);
                    }
                    return new Cursor(sectionIndex, blockIndex);
                }

                int localX = blockIndex & 15;
                int localY = (blockIndex >> 8) & 15;
                int localZ = (blockIndex >> 4) & 15;
                BlockState state = section.getBlockState(localX, localY, localZ);
                if (state.isAir()) {
                    continue;
                }

                counters.addBlocksExamined(1);
                Optional<Block> targetBlock = MaterialServices.replacementMap().canonicalBlock(state.getBlock());
                if (targetBlock.isEmpty()) {
                    continue;
                }
                BlockState canonical = BlockStateCanonicalizer.canonicalize(state, targetBlock.get());
                if (canonical.equals(state)) {
                    continue;
                }

                int worldY = chunk.getSectionYFromSectionIndex(sectionIndex) * 16 + localY;
                BlockPos pos = new BlockPos(
                        chunk.getPos().getMinBlockX() + localX,
                        worldY,
                        chunk.getPos().getMinBlockZ() + localZ
                );

                BlockEntity blockEntity = chunk.getBlockEntity(pos);
                if (blockEntity != null) {
                    counters.addBlocksSkipped(1);
                    LOGGER.warn(
                            "[{}] Skipping foreign mapped block with block entity at {}",
                            ResourceUnifierMod.MOD_ID,
                            pos
                    );
                    continue;
                }

                if (context.dryRun()) {
                    counters.addBlocksReplaced(1);
                    continue;
                }

                // Palette-only write: LevelChunk#setBlockState still queues lightEngine.checkBlock /
                // updateSectionStatus and onPlace/onRemove, which keeps ChunkMap.hasWork() true for
                // a very long time in MinecraftServer.stopServer's drain loop after large applies.
                // Ore→ore replacements share shape/light props; heightmaps stay valid without updates.
                section.setBlockState(localX, localY, localZ, canonical);
                chunkDirty = true;
                counters.addBlocksReplaced(1);
            }
            blockStart = 0;
        }
        if (chunkDirty) {
            chunk.setUnsaved(true);
        }
        return new Cursor(sections.length, 0);
    }
}
