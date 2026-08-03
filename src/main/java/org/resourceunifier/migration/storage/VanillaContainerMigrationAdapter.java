package org.resourceunifier.migration.storage;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;
import org.resourceunifier.unification.item.CanonicalizationSlotAccess;

public final class VanillaContainerMigrationAdapter implements StorageMigrationAdapter {
    public static final String ID = "vanilla_container";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public boolean supports(MigrationTarget target) {
        return target instanceof MigrationTarget.BlockEntityTarget be
                && be.blockEntity() instanceof Container;
    }

    @Override
    public StorageMigrationPlan analyze(MigrationTarget target, MigrationContext context) {
        Container container = container(target);
        int migrate = 0;
        int skipped = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CanonicalizationResult result = MigrationServices.itemCanonicalizer()
                    .canonicalizeCopy(stack, context.policy());
            if (result.changed()) {
                migrate++;
            } else if (result.outcome() == CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT) {
                skipped++;
            }
        }
        return new StorageMigrationPlan(ID, migrate, skipped);
    }

    @Override
    public StorageMigrationResult apply(MigrationTarget target, MigrationContext context) {
        Container container = container(target);
        CanonicalizationSlotAccess access = ContainerSlotAccess.of(container);
        return SlotMigrationHelper.migrateSlots(access, context, ID);
    }

    private static Container container(MigrationTarget target) {
        return (Container) ((MigrationTarget.BlockEntityTarget) target).blockEntity();
    }

    static final class ContainerSlotAccess implements CanonicalizationSlotAccess {
        private final Container container;

        private ContainerSlotAccess(Container container) {
            this.container = container;
        }

        static ContainerSlotAccess of(Container container) {
            return new ContainerSlotAccess(container);
        }

        @Override
        public ItemStack get(int slot) {
            return container.getItem(slot);
        }

        @Override
        public boolean set(int slot, ItemStack stack) {
            container.setItem(slot, stack);
            return true;
        }

        @Override
        public int size() {
            return container.getContainerSize();
        }

        @Override
        public void markDirty() {
            if (container instanceof BlockEntity blockEntity) {
                blockEntity.setChanged();
            }
        }

        @Override
        public String ownerLabel() {
            return container instanceof BlockEntity blockEntity
                    ? blockEntity.getBlockPos().toShortString()
                    : ID;
        }
    }
}
