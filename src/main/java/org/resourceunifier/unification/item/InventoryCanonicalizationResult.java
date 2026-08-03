package org.resourceunifier.unification.item;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aggregated result of canonicalizing all slots in an inventory.
 */
public final class InventoryCanonicalizationResult {
    private final int scanned;
    private final int replaced;
    private final int skippedUnsafe;
    private final int unchanged;
    private final int errors;
    private final List<String> warnings;
    private final List<SlotDetail> slotDetailsSample;

    public InventoryCanonicalizationResult(
            int scanned,
            int replaced,
            int skippedUnsafe,
            int unchanged,
            int errors,
            List<String> warnings,
            List<SlotDetail> slotDetailsSample
    ) {
        this.scanned = scanned;
        this.replaced = replaced;
        this.skippedUnsafe = skippedUnsafe;
        this.unchanged = unchanged;
        this.errors = errors;
        this.warnings = List.copyOf(warnings);
        this.slotDetailsSample = List.copyOf(slotDetailsSample);
    }

    public static InventoryCanonicalizationResult empty() {
        return new InventoryCanonicalizationResult(0, 0, 0, 0, 0, List.of(), List.of());
    }

    public int scanned() {
        return scanned;
    }

    public int replaced() {
        return replaced;
    }

    public int skippedUnsafe() {
        return skippedUnsafe;
    }

    public int unchanged() {
        return unchanged;
    }

    public int errors() {
        return errors;
    }

    public List<String> warnings() {
        return warnings;
    }

    public List<SlotDetail> slotDetailsSample() {
        return slotDetailsSample;
    }

    public record SlotDetail(int slotIndex, CanonicalizationOutcome outcome, ResourceLocation sourceId, ResourceLocation targetId) {
        public SlotDetail {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    public static final class Builder {
        private int scanned;
        private int replaced;
        private int skippedUnsafe;
        private int unchanged;
        private int errors;
        private final List<String> warnings = new ArrayList<>();
        private final List<SlotDetail> slotDetailsSample = new ArrayList<>();
        private final int sampleLimit;

        public Builder(int sampleLimit) {
            this.sampleLimit = Math.max(0, sampleLimit);
        }

        public void record(CanonicalizationResult result, int slotIndex) {
            scanned++;
            switch (result.outcome()) {
                case REPLACED -> replaced++;
                case SKIPPED_UNSAFE_COMPONENT -> skippedUnsafe++;
                case ERROR -> errors++;
                case UNCHANGED_CANONICAL, UNCHANGED_UNMAPPED, SKIPPED_MISSING_TARGET -> unchanged++;
            }
            warnings.addAll(result.warnings());
            if (slotDetailsSample.size() < sampleLimit) {
                slotDetailsSample.add(new SlotDetail(
                        slotIndex,
                        result.outcome(),
                        result.sourceId(),
                        result.targetId()
                ));
            }
        }

        public InventoryCanonicalizationResult build() {
            return new InventoryCanonicalizationResult(
                    scanned,
                    replaced,
                    skippedUnsafe,
                    unchanged,
                    errors,
                    warnings,
                    slotDetailsSample
            );
        }
    }
}
