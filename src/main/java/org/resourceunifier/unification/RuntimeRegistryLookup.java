package org.resourceunifier.unification;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * Runtime lookup against frozen BuiltInRegistries.
 */
public final class RuntimeRegistryLookup implements RegistryLookup {
    @Override
    public Optional<Item> getItem(ResourceLocation id) {
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.ITEM.get(id));
    }

    @Override
    public Optional<Block> getBlock(ResourceLocation id) {
        if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.BLOCK.get(id));
    }
}
