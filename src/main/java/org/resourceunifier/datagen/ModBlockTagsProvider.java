package org.resourceunifier.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.registry.ExtraMaterialContent;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.tags.CommonTinTags;

import java.util.concurrent.CompletableFuture;

public final class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper
    ) {
        super(output, lookupProvider, ResourceUnifierMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(CommonTinTags.BLOCK_ORES_TIN)
                .add(ModBlocks.TIN_ORE.get())
                .add(ModBlocks.DEEPSLATE_TIN_ORE.get());

        tag(CommonTinTags.BLOCK_STORAGE_BLOCKS_TIN).add(ModBlocks.TIN_BLOCK.get());
        tag(CommonTinTags.BLOCK_STORAGE_BLOCKS_RAW_TIN).add(ModBlocks.RAW_TIN_BLOCK.get());

        tag(CommonTinTags.BLOCK_ORES_IN_GROUND_STONE).add(ModBlocks.TIN_ORE.get());
        tag(CommonTinTags.BLOCK_ORES_IN_GROUND_DEEPSLATE).add(ModBlocks.DEEPSLATE_TIN_ORE.get());

        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ModBlocks.TIN_ORE.get())
                .add(ModBlocks.DEEPSLATE_TIN_ORE.get())
                .add(ModBlocks.TIN_BLOCK.get())
                .add(ModBlocks.RAW_TIN_BLOCK.get())
                .add(ExtraMaterialContent.LEAD_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_LEAD_ORE.get())
                .add(ExtraMaterialContent.LEAD_BLOCK.get())
                .add(ExtraMaterialContent.RAW_LEAD_BLOCK.get())
                .add(ExtraMaterialContent.URANIUM_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_URANIUM_ORE.get())
                .add(ExtraMaterialContent.URANIUM_BLOCK.get())
                .add(ExtraMaterialContent.RAW_URANIUM_BLOCK.get())
                .add(ExtraMaterialContent.NICKEL_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_NICKEL_ORE.get())
                .add(ExtraMaterialContent.NICKEL_BLOCK.get())
                .add(ExtraMaterialContent.RAW_NICKEL_BLOCK.get())
                .add(ExtraMaterialContent.SILVER_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_SILVER_ORE.get())
                .add(ExtraMaterialContent.SILVER_BLOCK.get())
                .add(ExtraMaterialContent.RAW_SILVER_BLOCK.get())
                .add(ExtraMaterialContent.ALUMINUM_BLOCK.get())
                .add(ExtraMaterialContent.STEEL_BLOCK.get())
                .add(ExtraMaterialContent.BRONZE_BLOCK.get())
                .add(ExtraMaterialContent.ELECTRUM_BLOCK.get());

        // Mekanism + MI both place these ores/storage in needs_stone_tool (not iron/diamond).
        tag(BlockTags.NEEDS_STONE_TOOL)
                .add(ModBlocks.TIN_ORE.get())
                .add(ModBlocks.DEEPSLATE_TIN_ORE.get())
                .add(ModBlocks.TIN_BLOCK.get())
                .add(ModBlocks.RAW_TIN_BLOCK.get())
                .add(ExtraMaterialContent.LEAD_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_LEAD_ORE.get())
                .add(ExtraMaterialContent.LEAD_BLOCK.get())
                .add(ExtraMaterialContent.RAW_LEAD_BLOCK.get())
                .add(ExtraMaterialContent.URANIUM_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_URANIUM_ORE.get())
                .add(ExtraMaterialContent.URANIUM_BLOCK.get())
                .add(ExtraMaterialContent.RAW_URANIUM_BLOCK.get())
                .add(ExtraMaterialContent.NICKEL_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_NICKEL_ORE.get())
                .add(ExtraMaterialContent.NICKEL_BLOCK.get())
                .add(ExtraMaterialContent.RAW_NICKEL_BLOCK.get())
                .add(ExtraMaterialContent.SILVER_ORE.get())
                .add(ExtraMaterialContent.DEEPSLATE_SILVER_ORE.get())
                .add(ExtraMaterialContent.SILVER_BLOCK.get())
                .add(ExtraMaterialContent.RAW_SILVER_BLOCK.get())
                .add(ExtraMaterialContent.ALUMINUM_BLOCK.get())
                .add(ExtraMaterialContent.STEEL_BLOCK.get())
                .add(ExtraMaterialContent.BRONZE_BLOCK.get())
                .add(ExtraMaterialContent.ELECTRUM_BLOCK.get());
    }
}
