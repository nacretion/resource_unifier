package org.resourceunifier.testing;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModItems;
import org.resourceunifier.tags.CommonTinTags;

@GameTestHolder(ResourceUnifierMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TinLootAndTagGameTests {
    private TinLootAndTagGameTests() {
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void oreDropsRawTinWithoutSilk(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, ModBlocks.TIN_ORE.get());
        helper.assertBlockPresent(ModBlocks.TIN_ORE.get(), pos);

        helper.runAfterDelay(1, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(pos), true, helper.makeMockPlayer(GameType.SURVIVAL));
            helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.RAW_TIN.get(), pos, 2.0));
        });
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void oreDropsSelfWithSilkTouch(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, ModBlocks.TIN_ORE.get());

        var enchants = helper.getLevel().registryAccess()
                .lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(enchants.getOrThrow(Enchantments.SILK_TOUCH), 1);

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);

        var drops = net.minecraft.world.level.block.Block.getDrops(
                helper.getBlockState(pos),
                helper.getLevel(),
                helper.absolutePos(pos),
                null,
                player,
                pick
        );
        helper.assertTrue(
                drops.stream().anyMatch(stack -> stack.is(ModItems.TIN_ORE.get()) && stack.getCount() >= 1),
                "Silk Touch should drop tin_ore block, got " + drops
        );
        helper.assertTrue(
                drops.stream().noneMatch(stack -> stack.is(ModItems.RAW_TIN.get())),
                "Silk Touch must not drop raw_tin"
        );
        helper.succeed();
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void deepslateOreDropsRawTin(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, ModBlocks.DEEPSLATE_TIN_ORE.get());
        helper.runAfterDelay(1, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(pos), true, helper.makeMockPlayer(GameType.SURVIVAL));
            helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.RAW_TIN.get(), pos, 2.0));
        });
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void storageBlocksDropSelf(GameTestHelper helper) {
        BlockPos tin = BlockPos.ZERO.above();
        BlockPos raw = BlockPos.ZERO.above().east();
        helper.setBlock(tin, ModBlocks.TIN_BLOCK.get());
        helper.setBlock(raw, ModBlocks.RAW_TIN_BLOCK.get());
        helper.runAfterDelay(1, () -> {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.getLevel().destroyBlock(helper.absolutePos(tin), true, player);
            helper.getLevel().destroyBlock(helper.absolutePos(raw), true, player);
            helper.succeedWhen(() -> {
                helper.assertItemEntityPresent(ModItems.TIN_BLOCK.get(), tin, 2.0);
                helper.assertItemEntityPresent(ModItems.RAW_TIN_BLOCK.get(), raw, 2.0);
            });
        });
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void canonicalFormsAreInCommonTags(GameTestHelper helper) {
        assertTagged(helper, ModBlocks.TIN_ORE.get(), CommonTinTags.BLOCK_ORES_TIN);
        assertTagged(helper, ModBlocks.DEEPSLATE_TIN_ORE.get(), CommonTinTags.BLOCK_ORES_TIN);
        assertTagged(helper, ModBlocks.TIN_BLOCK.get(), CommonTinTags.BLOCK_STORAGE_BLOCKS_TIN);
        assertTagged(helper, ModBlocks.RAW_TIN_BLOCK.get(), CommonTinTags.BLOCK_STORAGE_BLOCKS_RAW_TIN);

        helper.assertTrue(
                ModItems.RAW_TIN.get().builtInRegistryHolder().is(CommonTinTags.ITEM_RAW_MATERIALS_TIN),
                "raw_tin missing from c:raw_materials/tin"
        );
        helper.assertTrue(
                ModItems.TIN_INGOT.get().builtInRegistryHolder().is(CommonTinTags.ITEM_INGOTS_TIN),
                "tin_ingot missing from c:ingots/tin"
        );
        helper.assertTrue(
                ModItems.TIN_NUGGET.get().builtInRegistryHolder().is(CommonTinTags.ITEM_NUGGETS_TIN),
                "tin_nugget missing from c:nuggets/tin"
        );
        helper.assertTrue(
                ModItems.TIN_DUST.get().builtInRegistryHolder().is(CommonTinTags.ITEM_DUSTS_TIN),
                "tin_dust missing from c:dusts/tin"
        );
        helper.assertTrue(
                ModBlocks.TIN_ORE.get().builtInRegistryHolder().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE),
                "tin_ore not mineable/pickaxe"
        );
        helper.assertTrue(
                ModBlocks.TIN_ORE.get().builtInRegistryHolder().is(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL),
                "tin_ore missing needs_stone_tool"
        );
        helper.assertFalse(
                ModBlocks.TIN_ORE.get().builtInRegistryHolder().is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL),
                "tin_ore must not be needs_iron_tool"
        );
        helper.succeed();
    }

    private static void assertTagged(GameTestHelper helper, Block block, net.minecraft.tags.TagKey<Block> tag) {
        helper.assertTrue(block.builtInRegistryHolder().is(tag), block + " missing from " + tag.location());
    }
}
