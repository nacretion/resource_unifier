package org.resourceunifier.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.registry.ModItems;
import org.resourceunifier.tags.CommonTinTags;

import java.util.concurrent.CompletableFuture;

public final class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            CompletableFuture<TagsProvider.TagLookup<Block>> blockTags,
            ExistingFileHelper existingFileHelper
    ) {
        super(output, lookupProvider, blockTags, ResourceUnifierMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(CommonTinTags.ITEM_RAW_MATERIALS_TIN).add(ModItems.RAW_TIN.get());
        tag(CommonTinTags.ITEM_INGOTS_TIN).add(ModItems.TIN_INGOT.get());
        tag(CommonTinTags.ITEM_NUGGETS_TIN).add(ModItems.TIN_NUGGET.get());
        tag(CommonTinTags.ITEM_DUSTS_TIN).add(ModItems.TIN_DUST.get());

        copy(CommonTinTags.BLOCK_ORES_TIN, CommonTinTags.ITEM_ORES_TIN);
        copy(CommonTinTags.BLOCK_STORAGE_BLOCKS_TIN, CommonTinTags.ITEM_STORAGE_BLOCKS_TIN);
        copy(CommonTinTags.BLOCK_STORAGE_BLOCKS_RAW_TIN, CommonTinTags.ITEM_STORAGE_BLOCKS_RAW_TIN);
        copy(CommonTinTags.BLOCK_ORES_IN_GROUND_STONE, CommonTinTags.ITEM_ORES_IN_GROUND_STONE);
        copy(CommonTinTags.BLOCK_ORES_IN_GROUND_DEEPSLATE, CommonTinTags.ITEM_ORES_IN_GROUND_DEEPSLATE);
    }
}
