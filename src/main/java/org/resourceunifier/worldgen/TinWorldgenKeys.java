package org.resourceunifier.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.resourceunifier.ResourceUnifierMod;

/**
 * Centralized worldgen registry keys for canonical tin.
 */
public final class TinWorldgenKeys {
    public static final ResourceKey<ConfiguredFeature<?, ?>> TIN_ORE = configured("tin_ore");
    public static final ResourceKey<PlacedFeature> TIN_ORE_PLACED = placed("tin_ore");
    public static final ResourceKey<BiomeModifier> ADD_TIN_ORE = biomeModifier("add_tin_ore");

    public static final ResourceKey<BiomeModifier> REMOVE_MEKANISM_TIN = biomeModifier("remove_mekanism_tin");
    public static final ResourceKey<BiomeModifier> REMOVE_MI_TIN = biomeModifier("remove_modern_industrialization_tin");

    private TinWorldgenKeys() {
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String path) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, id(path));
    }

    private static ResourceKey<PlacedFeature> placed(String path) {
        return ResourceKey.create(Registries.PLACED_FEATURE, id(path));
    }

    private static ResourceKey<BiomeModifier> biomeModifier(String path) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, id(path));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, path);
    }
}
