package org.resourceunifier.migration.storage;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;
import org.resourceunifier.unification.item.CanonicalizationSlotAccess;

public final class NeoForgeItemHandlerMigrationAdapter implements StorageMigrationAdapter {
    public static final String ID = "neoforge_item_handler";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int priority() {
        return 20;
    }

    @Override
    public boolean supports(MigrationTarget target) {
        if (!(target instanceof MigrationTarget.BlockEntityTarget be)) {
            return false;
        }
        if (be.blockEntity() instanceof net.minecraft.world.Container) {
            return false;
        }
        return be.blockEntity().getLevel() != null
                && be.blockEntity().getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK,
                be.blockEntity().getBlockPos(),
                be.blockEntity().getBlockState(),
                be.blockEntity(),
                null
        ) != null;
    }

    @Override
    public StorageMigrationPlan analyze(MigrationTarget target, MigrationContext context) {
        IItemHandler handler = handler(target);
        int migrate = 0;
        int skipped = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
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
        IItemHandler handler = handler(target);
        return SlotMigrationHelper.migrateSlots(ItemHandlerSlotAccess.of(handler), context, ID);
    }

    private static IItemHandler handler(MigrationTarget target) {
        MigrationTarget.BlockEntityTarget be = (MigrationTarget.BlockEntityTarget) target;
        return be.blockEntity().getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK,
                be.blockEntity().getBlockPos(),
                be.blockEntity().getBlockState(),
                be.blockEntity(),
                null
        );
    }

    static final class ItemHandlerSlotAccess implements CanonicalizationSlotAccess {
        private final IItemHandler handler;

        private ItemHandlerSlotAccess(IItemHandler handler) {
            this.handler = handler;
        }

        static ItemHandlerSlotAccess of(IItemHandler handler) {
            return new ItemHandlerSlotAccess(handler);
        }

        @Override
        public ItemStack get(int slot) {
            return handler.getStackInSlot(slot);
        }

        @Override
        public boolean set(int slot, ItemStack stack) {
            ItemStack remainder = handler.insertItem(slot, stack, false);
            if (!remainder.isEmpty()) {
                handler.extractItem(slot, stack.getCount() - remainder.getCount(), false);
            }
            return remainder.isEmpty();
        }

        @Override
        public int size() {
            return handler.getSlots();
        }

        @Override
        public void markDirty() {
        }

        @Override
        public String ownerLabel() {
            return ID;
        }
    }
}
