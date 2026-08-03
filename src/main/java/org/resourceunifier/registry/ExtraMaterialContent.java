package org.resourceunifier.registry;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Canonical blocks/items for M12 materials beyond tin.
 */
public final class ExtraMaterialContent {
    // Lead
    public static final DeferredBlock<Block> LEAD_ORE = ore("lead_ore", MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredBlock<Block> DEEPSLATE_LEAD_ORE = ore("deepslate_lead_ore", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F);
    public static final DeferredBlock<Block> LEAD_BLOCK = metal("lead_block", MapColor.METAL);
    public static final DeferredBlock<Block> RAW_LEAD_BLOCK = metal("raw_lead_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> LEAD_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("lead_ore", LEAD_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_LEAD_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("deepslate_lead_ore", DEEPSLATE_LEAD_ORE);
    public static final DeferredItem<BlockItem> LEAD_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("lead_block", LEAD_BLOCK);
    public static final DeferredItem<BlockItem> RAW_LEAD_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("raw_lead_block", RAW_LEAD_BLOCK);
    public static final DeferredItem<Item> RAW_LEAD = ModItems.ITEMS.registerSimpleItem("raw_lead");
    public static final DeferredItem<Item> LEAD_INGOT = ModItems.ITEMS.registerSimpleItem("lead_ingot");
    public static final DeferredItem<Item> LEAD_NUGGET = ModItems.ITEMS.registerSimpleItem("lead_nugget");
    public static final DeferredItem<Item> LEAD_DUST = ModItems.ITEMS.registerSimpleItem("lead_dust");

    // Uranium
    public static final DeferredBlock<Block> URANIUM_ORE = ore("uranium_ore", MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredBlock<Block> DEEPSLATE_URANIUM_ORE = ore("deepslate_uranium_ore", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F);
    public static final DeferredBlock<Block> URANIUM_BLOCK = metal("uranium_block", MapColor.COLOR_LIGHT_GREEN);
    public static final DeferredBlock<Block> RAW_URANIUM_BLOCK = metal("raw_uranium_block", MapColor.COLOR_LIGHT_GREEN);
    public static final DeferredItem<BlockItem> URANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("uranium_ore", URANIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_URANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("deepslate_uranium_ore", DEEPSLATE_URANIUM_ORE);
    public static final DeferredItem<BlockItem> URANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("uranium_block", URANIUM_BLOCK);
    public static final DeferredItem<BlockItem> RAW_URANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("raw_uranium_block", RAW_URANIUM_BLOCK);
    public static final DeferredItem<Item> RAW_URANIUM = ModItems.ITEMS.registerSimpleItem("raw_uranium");
    public static final DeferredItem<Item> URANIUM_INGOT = ModItems.ITEMS.registerSimpleItem("uranium_ingot");
    public static final DeferredItem<Item> URANIUM_NUGGET = ModItems.ITEMS.registerSimpleItem("uranium_nugget");
    public static final DeferredItem<Item> URANIUM_DUST = ModItems.ITEMS.registerSimpleItem("uranium_dust");

    // Nickel
    public static final DeferredBlock<Block> NICKEL_ORE = ore("nickel_ore", MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredBlock<Block> DEEPSLATE_NICKEL_ORE = ore("deepslate_nickel_ore", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F);
    public static final DeferredBlock<Block> NICKEL_BLOCK = metal("nickel_block", MapColor.METAL);
    public static final DeferredBlock<Block> RAW_NICKEL_BLOCK = metal("raw_nickel_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> NICKEL_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("nickel_ore", NICKEL_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_NICKEL_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("deepslate_nickel_ore", DEEPSLATE_NICKEL_ORE);
    public static final DeferredItem<BlockItem> NICKEL_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("nickel_block", NICKEL_BLOCK);
    public static final DeferredItem<BlockItem> RAW_NICKEL_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("raw_nickel_block", RAW_NICKEL_BLOCK);
    public static final DeferredItem<Item> RAW_NICKEL = ModItems.ITEMS.registerSimpleItem("raw_nickel");
    public static final DeferredItem<Item> NICKEL_INGOT = ModItems.ITEMS.registerSimpleItem("nickel_ingot");
    public static final DeferredItem<Item> NICKEL_NUGGET = ModItems.ITEMS.registerSimpleItem("nickel_nugget");
    public static final DeferredItem<Item> NICKEL_DUST = ModItems.ITEMS.registerSimpleItem("nickel_dust");

    // Aluminum (product-only; bauxite intentionally not unified)
    public static final DeferredBlock<Block> ALUMINUM_BLOCK = metal("aluminum_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> ALUMINUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("aluminum_block", ALUMINUM_BLOCK);
    public static final DeferredItem<Item> ALUMINUM_INGOT = ModItems.ITEMS.registerSimpleItem("aluminum_ingot");
    public static final DeferredItem<Item> ALUMINUM_NUGGET = ModItems.ITEMS.registerSimpleItem("aluminum_nugget");
    public static final DeferredItem<Item> ALUMINUM_DUST = ModItems.ITEMS.registerSimpleItem("aluminum_dust");

    // Silver
    public static final DeferredBlock<Block> SILVER_ORE = ore("silver_ore", MapColor.STONE, SoundType.STONE, 3.0F);
    public static final DeferredBlock<Block> DEEPSLATE_SILVER_ORE = ore("deepslate_silver_ore", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F);
    public static final DeferredBlock<Block> SILVER_BLOCK = metal("silver_block", MapColor.METAL);
    public static final DeferredBlock<Block> RAW_SILVER_BLOCK = metal("raw_silver_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> SILVER_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("silver_ore", SILVER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SILVER_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("deepslate_silver_ore", DEEPSLATE_SILVER_ORE);
    public static final DeferredItem<BlockItem> SILVER_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("silver_block", SILVER_BLOCK);
    public static final DeferredItem<BlockItem> RAW_SILVER_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("raw_silver_block", RAW_SILVER_BLOCK);
    public static final DeferredItem<Item> RAW_SILVER = ModItems.ITEMS.registerSimpleItem("raw_silver");
    public static final DeferredItem<Item> SILVER_INGOT = ModItems.ITEMS.registerSimpleItem("silver_ingot");
    public static final DeferredItem<Item> SILVER_NUGGET = ModItems.ITEMS.registerSimpleItem("silver_nugget");
    public static final DeferredItem<Item> SILVER_DUST = ModItems.ITEMS.registerSimpleItem("silver_dust");

    // Alloys (product-only)
    public static final DeferredBlock<Block> STEEL_BLOCK = metal("steel_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> STEEL_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("steel_block", STEEL_BLOCK);
    public static final DeferredItem<Item> STEEL_INGOT = ModItems.ITEMS.registerSimpleItem("steel_ingot");
    public static final DeferredItem<Item> STEEL_NUGGET = ModItems.ITEMS.registerSimpleItem("steel_nugget");
    public static final DeferredItem<Item> STEEL_DUST = ModItems.ITEMS.registerSimpleItem("steel_dust");

    public static final DeferredBlock<Block> BRONZE_BLOCK = metal("bronze_block", MapColor.METAL);
    public static final DeferredItem<BlockItem> BRONZE_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("bronze_block", BRONZE_BLOCK);
    public static final DeferredItem<Item> BRONZE_INGOT = ModItems.ITEMS.registerSimpleItem("bronze_ingot");
    public static final DeferredItem<Item> BRONZE_NUGGET = ModItems.ITEMS.registerSimpleItem("bronze_nugget");
    public static final DeferredItem<Item> BRONZE_DUST = ModItems.ITEMS.registerSimpleItem("bronze_dust");

    public static final DeferredBlock<Block> ELECTRUM_BLOCK = metal("electrum_block", MapColor.GOLD);
    public static final DeferredItem<BlockItem> ELECTRUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem("electrum_block", ELECTRUM_BLOCK);
    public static final DeferredItem<Item> ELECTRUM_INGOT = ModItems.ITEMS.registerSimpleItem("electrum_ingot");
    public static final DeferredItem<Item> ELECTRUM_NUGGET = ModItems.ITEMS.registerSimpleItem("electrum_nugget");
    public static final DeferredItem<Item> ELECTRUM_DUST = ModItems.ITEMS.registerSimpleItem("electrum_dust");

    private ExtraMaterialContent() {
    }

    /** Forces class initialization so DeferredRegisters capture these entries. */
    public static void bootstrap() {
        // no-op
    }

    private static DeferredBlock<Block> ore(String name, MapColor color, SoundType sound, float hardness) {
        return ModBlocks.BLOCKS.register(
                name,
                () -> new DropExperienceBlock(
                        UniformInt.of(0, 2),
                        BlockBehaviour.Properties.of()
                                .mapColor(color)
                                .strength(hardness, 3.0F)
                                .requiresCorrectToolForDrops()
                                .sound(sound)
                )
        );
    }

    private static DeferredBlock<Block> metal(String name, MapColor color) {
        return ModBlocks.BLOCKS.register(
                name,
                () -> new Block(
                        BlockBehaviour.Properties.of()
                                .mapColor(color)
                                .strength(5.0F, 6.0F)
                                .requiresCorrectToolForDrops()
                                .sound(SoundType.METAL)
                )
        );
    }
}
