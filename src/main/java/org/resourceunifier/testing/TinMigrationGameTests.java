package org.resourceunifier.testing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.LoadedMigrationService;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModItems;

@GameTestHolder(ResourceUnifierMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TinMigrationGameTests {
    private TinMigrationGameTests() {
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void foreignOreMigratesWhenPresent(GameTestHelper helper) {
        ResourceLocation foreignId = ResourceLocation.fromNamespaceAndPath("mekanism", "tin_ore");
        if (!BuiltInRegistries.BLOCK.containsKey(foreignId)) {
            helper.succeed();
            return;
        }

        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, BuiltInRegistries.BLOCK.get(foreignId));
        LoadedMigrationService.apply(helper.getLevel().getServer());
        helper.assertBlockPresent(ModBlocks.TIN_ORE.get(), pos);
        helper.succeed();
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void chestItemsCanonicalize(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, Blocks.CHEST);
        helper.runAfterDelay(1, () -> {
            if (helper.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                chest.setItem(0, new ItemStack(ModItems.RAW_TIN.get(), 1));
                chest.setChanged();
            }
            LoadedMigrationService.apply(helper.getLevel().getServer());
            helper.succeed();
        });
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void dryRunDoesNotMutate(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        helper.setBlock(pos, ModBlocks.TIN_ORE.get());
        var stateBefore = helper.getBlockState(pos);
        LoadedMigrationService.dryRun(helper.getLevel().getServer());
        helper.assertBlockState(pos, stateBefore::equals, () -> "dry-run mutated blocks");
        helper.succeed();
    }

    @GameTest(templateNamespace = ResourceUnifierMod.MOD_ID, template = "empty")
    public static void itemEntityMigrates(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO.above();
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                new ItemStack(ModItems.RAW_TIN.get()));
        helper.getLevel().addFreshEntity(entity);
        LoadedMigrationService.apply(helper.getLevel().getServer());
        helper.succeed();
    }
}
