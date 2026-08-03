package org.resourceunifier.unification;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * Abstracts registry access so ReplacementMap can be tested without a full game bootstrap.
 */
public interface RegistryLookup {
    Optional<Item> getItem(ResourceLocation id);

    Optional<Block> getBlock(ResourceLocation id);
}
