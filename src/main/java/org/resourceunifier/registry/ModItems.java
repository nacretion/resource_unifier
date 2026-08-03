package org.resourceunifier.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.resourceunifier.ResourceUnifierMod;

/**
 * Canonical tin items and BlockItems.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ResourceUnifierMod.MOD_ID);

    public static final DeferredItem<BlockItem> TIN_ORE = ITEMS.registerSimpleBlockItem(TinIds.TIN_ORE.getPath(), ModBlocks.TIN_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TIN_ORE = ITEMS.registerSimpleBlockItem(TinIds.DEEPSLATE_TIN_ORE.getPath(), ModBlocks.DEEPSLATE_TIN_ORE);
    public static final DeferredItem<BlockItem> TIN_BLOCK = ITEMS.registerSimpleBlockItem(TinIds.TIN_BLOCK.getPath(), ModBlocks.TIN_BLOCK);
    public static final DeferredItem<BlockItem> RAW_TIN_BLOCK = ITEMS.registerSimpleBlockItem(TinIds.RAW_TIN_BLOCK.getPath(), ModBlocks.RAW_TIN_BLOCK);

    public static final DeferredItem<Item> RAW_TIN = ITEMS.registerSimpleItem(TinIds.RAW_TIN.getPath());
    public static final DeferredItem<Item> TIN_INGOT = ITEMS.registerSimpleItem(TinIds.TIN_INGOT.getPath());
    public static final DeferredItem<Item> TIN_NUGGET = ITEMS.registerSimpleItem(TinIds.TIN_NUGGET.getPath());
    public static final DeferredItem<Item> TIN_DUST = ITEMS.registerSimpleItem(TinIds.TIN_DUST.getPath());

    private ModItems() {
    }
}
