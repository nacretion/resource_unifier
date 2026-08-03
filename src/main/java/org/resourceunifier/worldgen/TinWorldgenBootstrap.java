package org.resourceunifier.worldgen;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.resourceunifier.registry.ModBlocks;

import java.util.List;

/**
 * Canonical tin ore worldgen bootstrap (Mekanism large-like profile; not Mek+MI sum).
 *
 * <p>Balance: size=9, count=12, trapezoid Y=-32..72, discard=0. 
 */
public final class TinWorldgenBootstrap {
    public static final int VEIN_SIZE = 9;
    public static final int VEINS_PER_CHUNK = 12;
    public static final int MIN_Y = -32;
    public static final int MAX_Y = 72;
    public static final float DISCARD_CHANCE_ON_AIR_EXPOSURE = 0.0F;

    private TinWorldgenBootstrap() {
    }

    public static void bootstrapConfigured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        List<OreConfiguration.TargetBlockState> targets = List.of(
                OreConfiguration.target(
                        new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
                        ModBlocks.TIN_ORE.get().defaultBlockState()
                ),
                OreConfiguration.target(
                        new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES),
                        ModBlocks.DEEPSLATE_TIN_ORE.get().defaultBlockState()
                )
        );
        FeatureUtils.register(
                context,
                TinWorldgenKeys.TIN_ORE,
                Feature.ORE,
                new OreConfiguration(targets, VEIN_SIZE, DISCARD_CHANCE_ON_AIR_EXPOSURE)
        );
    }

    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> configured = context.lookup(Registries.CONFIGURED_FEATURE);
        List<PlacementModifier> placement = List.of(
                CountPlacement.of(VEINS_PER_CHUNK),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.absolute(MIN_Y), VerticalAnchor.absolute(MAX_Y)),
                BiomeFilter.biome()
        );
        PlacementUtils.register(context, TinWorldgenKeys.TIN_ORE_PLACED, configured.getOrThrow(TinWorldgenKeys.TIN_ORE), placement);
    }

    public static void bootstrapBiomeModifiers(BootstrapContext<BiomeModifier> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
        context.register(
                TinWorldgenKeys.ADD_TIN_ORE,
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        HolderSet.direct(placed.getOrThrow(TinWorldgenKeys.TIN_ORE_PLACED)),
                        GenerationStep.Decoration.UNDERGROUND_ORES
                )
        );
    }

    public static RegistrySetBuilder registrySetBuilder() {
        return new RegistrySetBuilder()
                .add(Registries.CONFIGURED_FEATURE, TinWorldgenBootstrap::bootstrapConfigured)
                .add(Registries.PLACED_FEATURE, TinWorldgenBootstrap::bootstrapPlaced)
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, TinWorldgenBootstrap::bootstrapBiomeModifiers);
    }
}
