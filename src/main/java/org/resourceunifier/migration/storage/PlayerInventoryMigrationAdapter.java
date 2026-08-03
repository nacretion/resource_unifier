package org.resourceunifier.migration.storage;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.CanonicalizationResult;
import org.resourceunifier.unification.item.CanonicalizationSlotAccess;

import java.util.ArrayList;
import java.util.List;

public final class PlayerInventoryMigrationAdapter implements StorageMigrationAdapter {
    public static final String ID = "player_inventory";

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
        return target instanceof MigrationTarget.PlayerTarget;
    }

    @Override
    public StorageMigrationPlan analyze(MigrationTarget target, MigrationContext context) {
        Player player = ((MigrationTarget.PlayerTarget) target).player();
        int migrate = 0;
        int skipped = 0;
        for (CanonicalizationSlotAccess access : slotAccesses(player)) {
            for (int slot = 0; slot < access.size(); slot++) {
                ItemStack stack = access.get(slot);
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
        }
        return new StorageMigrationPlan(ID, migrate, skipped);
    }

    @Override
    public StorageMigrationResult apply(MigrationTarget target, MigrationContext context) {
        Player player = ((MigrationTarget.PlayerTarget) target).player();
        int examined = 0;
        int replaced = 0;
        int skipped = 0;
        boolean mutated = false;
        for (CanonicalizationSlotAccess access : slotAccesses(player)) {
            StorageMigrationResult partial = SlotMigrationHelper.migrateSlots(access, context, ID);
            examined += partial.slotsExamined();
            replaced += partial.slotsReplaced();
            skipped += partial.slotsSkipped();
            mutated |= partial.mutated();
        }
        if (mutated) {
            player.inventoryMenu.broadcastChanges();
        }
        return new StorageMigrationResult(ID, examined, replaced, skipped, mutated);
    }

    private static List<CanonicalizationSlotAccess> slotAccesses(Player player) {
        List<CanonicalizationSlotAccess> accesses = new ArrayList<>();
        Inventory inventory = player.getInventory();
        accesses.add(new InventorySectionAccess(inventory, 0, inventory.items.size(), "main"));
        accesses.add(new InventorySectionAccess(inventory, inventory.items.size(), inventory.armor.size(), "armor"));
        accesses.add(new InventorySectionAccess(
                inventory,
                inventory.items.size() + inventory.armor.size(),
                1,
                "offhand"
        ));
        accesses.add(new EnderChestAccess(player));
        accesses.add(new CarriedAccess(player));
        return accesses;
    }

    private static final class InventorySectionAccess implements CanonicalizationSlotAccess {
        private final Inventory inventory;
        private final int offset;
        private final int length;
        private final String label;

        private InventorySectionAccess(Inventory inventory, int offset, int length, String label) {
            this.inventory = inventory;
            this.offset = offset;
            this.length = length;
            this.label = label;
        }

        @Override
        public ItemStack get(int slot) {
            return inventory.getItem(offset + slot);
        }

        @Override
        public boolean set(int slot, ItemStack stack) {
            inventory.setItem(offset + slot, stack);
            return true;
        }

        @Override
        public int size() {
            return length;
        }

        @Override
        public void markDirty() {
            inventory.setChanged();
        }

        @Override
        public String ownerLabel() {
            return ID + ":" + label;
        }
    }

    private static final class EnderChestAccess implements CanonicalizationSlotAccess {
        private final Player player;

        private EnderChestAccess(Player player) {
            this.player = player;
        }

        @Override
        public ItemStack get(int slot) {
            return player.getEnderChestInventory().getItem(slot);
        }

        @Override
        public boolean set(int slot, ItemStack stack) {
            player.getEnderChestInventory().setItem(slot, stack);
            return true;
        }

        @Override
        public int size() {
            return player.getEnderChestInventory().getContainerSize();
        }

        @Override
        public void markDirty() {
        }

        @Override
        public String ownerLabel() {
            return ID + ":ender_chest";
        }
    }

    private static final class CarriedAccess implements CanonicalizationSlotAccess {
        private final Player player;

        private CarriedAccess(Player player) {
            this.player = player;
        }

        @Override
        public ItemStack get(int slot) {
            return slot == 0 ? player.containerMenu.getCarried() : ItemStack.EMPTY;
        }

        @Override
        public boolean set(int slot, ItemStack stack) {
            if (slot != 0) {
                return false;
            }
            player.containerMenu.setCarried(stack);
            return true;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public void markDirty() {
            player.containerMenu.broadcastChanges();
        }

        @Override
        public String ownerLabel() {
            return ID + ":carried";
        }
    }
}
