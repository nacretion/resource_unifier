package org.resourceunifier.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.resourceunifier.registry.ExtraMaterialContent;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModItems;

import java.util.Set;
import java.util.stream.Collectors;

public final class ModBlockLootSubProvider extends BlockLootSubProvider {
    public ModBlockLootSubProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        add(ModBlocks.TIN_ORE.get(), block -> createOreDrops(block, ModItems.RAW_TIN.get()));
        add(ModBlocks.DEEPSLATE_TIN_ORE.get(), block -> createOreDrops(block, ModItems.RAW_TIN.get()));
        dropSelf(ModBlocks.TIN_BLOCK.get());
        dropSelf(ModBlocks.RAW_TIN_BLOCK.get());

        add(ExtraMaterialContent.LEAD_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_LEAD.get()));
        add(ExtraMaterialContent.DEEPSLATE_LEAD_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_LEAD.get()));
        dropSelf(ExtraMaterialContent.LEAD_BLOCK.get());
        dropSelf(ExtraMaterialContent.RAW_LEAD_BLOCK.get());

        add(ExtraMaterialContent.URANIUM_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_URANIUM.get()));
        add(ExtraMaterialContent.DEEPSLATE_URANIUM_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_URANIUM.get()));
        dropSelf(ExtraMaterialContent.URANIUM_BLOCK.get());
        dropSelf(ExtraMaterialContent.RAW_URANIUM_BLOCK.get());

        add(ExtraMaterialContent.NICKEL_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_NICKEL.get()));
        add(ExtraMaterialContent.DEEPSLATE_NICKEL_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_NICKEL.get()));
        dropSelf(ExtraMaterialContent.NICKEL_BLOCK.get());
        dropSelf(ExtraMaterialContent.RAW_NICKEL_BLOCK.get());

        add(ExtraMaterialContent.SILVER_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_SILVER.get()));
        add(ExtraMaterialContent.DEEPSLATE_SILVER_ORE.get(), block -> createOreDrops(block, ExtraMaterialContent.RAW_SILVER.get()));
        dropSelf(ExtraMaterialContent.SILVER_BLOCK.get());
        dropSelf(ExtraMaterialContent.RAW_SILVER_BLOCK.get());

        dropSelf(ExtraMaterialContent.ALUMINUM_BLOCK.get());
        dropSelf(ExtraMaterialContent.STEEL_BLOCK.get());
        dropSelf(ExtraMaterialContent.BRONZE_BLOCK.get());
        dropSelf(ExtraMaterialContent.ELECTRUM_BLOCK.get());
    }

    private LootTable.Builder createOreDrops(Block block, Item rawItem) {
        var fortune = this.registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        return createSilkTouchDispatchTable(
                block,
                (LootPoolEntryContainer.Builder<?>) applyExplosionDecay(
                        block,
                        LootItem.lootTableItem(rawItem)
                                .apply(ApplyBonusCount.addOreBonusCount(fortune))
                )
        );
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(DeferredHolder::get).collect(Collectors.toList());
    }
}
