package org.resourceunifier.unification.item;

import net.minecraft.world.item.ItemStack;

/**
 * Abstraction over an inventory's slots for batch canonicalization.
 *
 * <p>{@link #get(int)} returns the current stack for the slot. Implementations may return a live
 * view; callers must not mutate the returned stack in place.
 */
public interface CanonicalizationSlotAccess {
    int size();

    /**
     * @return current stack in the slot (may be a live reference)
     */
    ItemStack get(int index);

    /**
     * @return {@code false} if the write was refused
     */
    boolean set(int index, ItemStack stack);

    void markDirty();

    String ownerLabel();
}
