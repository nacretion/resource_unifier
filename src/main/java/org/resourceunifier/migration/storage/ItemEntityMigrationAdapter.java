package org.resourceunifier.migration.storage;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;

public final class ItemEntityMigrationAdapter implements StorageMigrationAdapter {
    public static final String ID = "item_entity";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int priority() {
        return 5;
    }

    @Override
    public boolean supports(MigrationTarget target) {
        return target instanceof MigrationTarget.ItemEntityTarget;
    }

    @Override
    public StorageMigrationPlan analyze(MigrationTarget target, MigrationContext context) {
        ItemEntity entity = ((MigrationTarget.ItemEntityTarget) target).itemEntity();
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) {
            return StorageMigrationPlan.empty(ID);
        }
        CanonicalizationResult result = MigrationServices.itemCanonicalizer()
                .canonicalizeCopy(stack, context.policy());
        int migrate = result.changed() ? 1 : 0;
        int skipped = result.outcome() == CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT ? 1 : 0;
        return new StorageMigrationPlan(ID, migrate, skipped);
    }

    @Override
    public StorageMigrationResult apply(MigrationTarget target, MigrationContext context) {
        ItemEntity entity = ((MigrationTarget.ItemEntityTarget) target).itemEntity();
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) {
            return StorageMigrationResult.none(ID);
        }
        context.counters().addItemStacksExamined(1);
        if (!context.timeBudget().tryConsumeItemStack()) {
            context.counters().addItemStacksSkipped(1);
            return new StorageMigrationResult(ID, 1, 0, 1, false);
        }

        CanonicalizationResult result = MigrationServices.itemCanonicalizer()
                .canonicalizeCopy(stack, context.policy());
        if (!result.changed()) {
            if (result.outcome() == CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT) {
                context.counters().addItemStacksSkipped(1);
            }
            return new StorageMigrationResult(ID, 1, 0,
                    result.outcome() == CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT ? 1 : 0, false);
        }

        if (!context.dryRun()) {
            entity.setItem(result.resultStack());
        }
        context.counters().addItemStacksReplaced(1);
        return new StorageMigrationResult(ID, 1, 1, 0, !context.dryRun());
    }
}
