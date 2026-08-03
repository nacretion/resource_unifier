package org.resourceunifier.unification.item;

import net.minecraft.world.item.ItemStack;

/**
 * Canonicalizes foreign item stacks to their canonical counterparts.
 */
public interface ItemCanonicalizer {
    CanonicalizationResult canonicalize(ItemStack source);

    CanonicalizationResult canonicalizeCopy(ItemStack source);

    boolean requiresCanonicalization(ItemStack source);

    InventoryCanonicalizationResult canonicalizeSlots(
            CanonicalizationSlotAccess slots,
            CanonicalizationContext context
    );
}
