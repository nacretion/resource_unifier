package org.resourceunifier.migration.storage;

import net.minecraft.world.item.ItemStack;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;
import org.resourceunifier.unification.item.CanonicalizationSlotAccess;

final class SlotMigrationHelper {
    private SlotMigrationHelper() {
    }

    static StorageMigrationResult migrateSlots(
            CanonicalizationSlotAccess access,
            MigrationContext context,
            String adapterId
    ) {
        int examined = 0;
        int replaced = 0;
        int skipped = 0;
        boolean mutated = false;

        for (int slot = 0; slot < access.size(); slot++) {
            if (context.timeBudget().exhausted()) {
                break;
            }
            ItemStack stack = access.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            examined++;
            context.counters().addItemStacksExamined(1);
            if (!context.timeBudget().tryConsumeItemStack()) {
                skipped++;
                context.counters().addItemStacksSkipped(1);
                continue;
            }

            CanonicalizationResult result = MigrationServices.itemCanonicalizer()
                    .canonicalizeCopy(stack, context.policy());
            if (!result.changed()) {
                if (result.outcome() == CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT) {
                    skipped++;
                    context.counters().addItemStacksSkipped(1);
                }
                continue;
            }

            if (!context.dryRun()) {
                access.set(slot, result.resultStack());
                access.markDirty();
                mutated = true;
            }
            replaced++;
            context.counters().addItemStacksReplaced(1);
        }

        return new StorageMigrationResult(adapterId, examined, replaced, skipped, mutated);
    }
}
