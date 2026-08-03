package org.resourceunifier.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.neoforged.neoforge.registries.DeferredHolder;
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
        add(ModBlocks.TIN_ORE.get(), this::createTinOreDrops);
        add(ModBlocks.DEEPSLATE_TIN_ORE.get(), this::createTinOreDrops);
        dropSelf(ModBlocks.TIN_BLOCK.get());
        dropSelf(ModBlocks.RAW_TIN_BLOCK.get());
    }

    private LootTable.Builder createTinOreDrops(Block block) {
        var fortune = this.registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        return createSilkTouchDispatchTable(
                block,
                (LootPoolEntryContainer.Builder<?>) applyExplosionDecay(
                        block,
                        LootItem.lootTableItem(ModItems.RAW_TIN.get())
                                .apply(ApplyBonusCount.addOreBonusCount(fortune))
                )
        );
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(DeferredHolder::get).collect(Collectors.toList());
    }
}
