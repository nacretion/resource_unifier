package org.resourceunifier.containment;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;
import org.resourceunifier.unification.item.DefaultItemCanonicalizer;

/**
 * Runtime foreign-output containment with anti-loop guard.
 */
public final class RuntimeContainment {
    private static final ThreadLocal<Boolean> REENTRY = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private RuntimeContainment() {
    }

    public static boolean isReentering() {
        return Boolean.TRUE.equals(REENTRY.get());
    }

    public static ItemStack canonicalizeIfNeeded(Level level, ItemStack stack) {
        if (stack.isEmpty() || level.isClientSide || isReentering()) {
            return stack;
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return stack;
        }
        if (!ContainmentSavedData.get(serverLevel.getServer()).enabled()) {
            return stack;
        }
        REENTRY.set(Boolean.TRUE);
        try {
            DefaultItemCanonicalizer canonicalizer = MigrationServices.itemCanonicalizer();
            CanonicalizationResult result = canonicalizer.canonicalizeCopy(stack);
            if (result.outcome() == CanonicalizationOutcome.REPLACED) {
                return result.resultStack();
            }
            return stack;
        } catch (IllegalStateException ignored) {
            return stack;
        } finally {
            REENTRY.set(Boolean.FALSE);
        }
    }

    public static void canonicalizeItemEntity(ItemEntity entity) {
        ItemStack next = canonicalizeIfNeeded(entity.level(), entity.getItem());
        if (next != entity.getItem()) {
            entity.setItem(next);
        }
    }

    public static void canonicalizePlayerInventory(Player player) {
        if (player.level().isClientSide || isReentering()) {
            return;
        }
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        if (!ContainmentSavedData.get(serverLevel.getServer()).enabled()) {
            return;
        }
        REENTRY.set(Boolean.TRUE);
        try {
            DefaultItemCanonicalizer canonicalizer = MigrationServices.itemCanonicalizer();
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                CanonicalizationResult result = canonicalizer.canonicalizeCopy(stack);
                if (result.outcome() == CanonicalizationOutcome.REPLACED) {
                    player.getInventory().setItem(i, result.resultStack());
                }
            }
        } catch (IllegalStateException ignored) {
            // services not ready
        } finally {
            REENTRY.set(Boolean.FALSE);
        }
    }
}
