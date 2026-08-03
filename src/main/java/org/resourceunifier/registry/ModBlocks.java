package org.resourceunifier.registry;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.resourceunifier.ResourceUnifierMod;

/**
 * Canonical tin blocks for M2. Loot tables are deferred to M3.
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ResourceUnifierMod.MOD_ID);

    public static final DeferredBlock<Block> TIN_ORE = BLOCKS.register(
            TinIds.TIN_ORE.getPath(),
            () -> new DropExperienceBlock(
                    UniformInt.of(0, 2),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(3.0F, 3.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.STONE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_TIN_ORE = BLOCKS.register(
            TinIds.DEEPSLATE_TIN_ORE.getPath(),
            () -> new DropExperienceBlock(
                    UniformInt.of(0, 2),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .strength(4.5F, 3.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> TIN_BLOCK = BLOCKS.register(
            TinIds.TIN_BLOCK.getPath(),
            () -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
            )
    );

    public static final DeferredBlock<Block> RAW_TIN_BLOCK = BLOCKS.register(
            TinIds.RAW_TIN_BLOCK.getPath(),
            () -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(5.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.STONE)
                            .pushReaction(PushReaction.NORMAL)
            )
    );

    private ModBlocks() {
    }
}
