package org.resourceunifier.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Common {@code c:*} tin tags actually used by Mekanism / MI / EnderIO in this pack (1.21.1 singular paths).
 */
public final class CommonTinTags {
    public static final TagKey<Block> BLOCK_ORES_TIN = block("ores/tin");
    public static final TagKey<Block> BLOCK_STORAGE_BLOCKS_TIN = block("storage_blocks/tin");
    public static final TagKey<Block> BLOCK_STORAGE_BLOCKS_RAW_TIN = block("storage_blocks/raw_tin");
    public static final TagKey<Block> BLOCK_ORES_IN_GROUND_STONE = block("ores_in_ground/stone");
    public static final TagKey<Block> BLOCK_ORES_IN_GROUND_DEEPSLATE = block("ores_in_ground/deepslate");

    public static final TagKey<Item> ITEM_ORES_TIN = item("ores/tin");
    public static final TagKey<Item> ITEM_RAW_MATERIALS_TIN = item("raw_materials/tin");
    public static final TagKey<Item> ITEM_INGOTS_TIN = item("ingots/tin");
    public static final TagKey<Item> ITEM_NUGGETS_TIN = item("nuggets/tin");
    public static final TagKey<Item> ITEM_DUSTS_TIN = item("dusts/tin");
    public static final TagKey<Item> ITEM_STORAGE_BLOCKS_TIN = item("storage_blocks/tin");
    public static final TagKey<Item> ITEM_STORAGE_BLOCKS_RAW_TIN = item("storage_blocks/raw_tin");
    public static final TagKey<Item> ITEM_ORES_IN_GROUND_STONE = item("ores_in_ground/stone");
    public static final TagKey<Item> ITEM_ORES_IN_GROUND_DEEPSLATE = item("ores_in_ground/deepslate");

    private CommonTinTags() {
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
