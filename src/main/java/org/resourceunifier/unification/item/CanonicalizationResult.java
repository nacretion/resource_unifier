package org.resourceunifier.unification.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * Immutable outcome of canonicalizing a single {@link ItemStack}.
 *
 * <p>For unchanged or skipped outcomes {@link #resultStack()} is {@link ItemStack#EMPTY}; callers
 * should keep the original stack.
 */
public final class CanonicalizationResult {
    private final CanonicalizationOutcome outcome;
    private final ResourceLocation sourceId;
    private final ResourceLocation targetId;
    private final boolean changed;
    private final int sourceCount;
    private final int resultCount;
    private final boolean componentsCopied;
    private final List<String> warnings;
    private final String skipReason;
    private final ItemStack resultStack;

    private CanonicalizationResult(
            CanonicalizationOutcome outcome,
            ResourceLocation sourceId,
            ResourceLocation targetId,
            boolean changed,
            int sourceCount,
            int resultCount,
            boolean componentsCopied,
            List<String> warnings,
            String skipReason,
            ItemStack resultStack
    ) {
        this.outcome = Objects.requireNonNull(outcome, "outcome");
        this.sourceId = sourceId;
        this.targetId = targetId;
        this.changed = changed;
        this.sourceCount = sourceCount;
        this.resultCount = resultCount;
        this.componentsCopied = componentsCopied;
        this.warnings = List.copyOf(warnings);
        this.skipReason = skipReason;
        this.resultStack = resultStack.copy();
    }

    public static CanonicalizationResult unchangedCanonical(ItemStack source, ResourceLocation sourceId) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.UNCHANGED_CANONICAL,
                sourceId,
                sourceId,
                false,
                source.getCount(),
                source.getCount(),
                false,
                List.of(),
                null,
                ItemStack.EMPTY
        );
    }

    public static CanonicalizationResult unchangedUnmapped(ItemStack source, ResourceLocation sourceId) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.UNCHANGED_UNMAPPED,
                sourceId,
                null,
                false,
                source.getCount(),
                source.getCount(),
                false,
                List.of(),
                null,
                ItemStack.EMPTY
        );
    }

    public static CanonicalizationResult replaced(
            ResourceLocation sourceId,
            ResourceLocation targetId,
            int count,
            boolean componentsCopied,
            List<String> warnings,
            ItemStack resultStack
    ) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.REPLACED,
                sourceId,
                targetId,
                true,
                count,
                count,
                componentsCopied,
                warnings,
                null,
                resultStack
        );
    }

    public static CanonicalizationResult skippedMissingTarget(
            ItemStack source,
            ResourceLocation sourceId,
            ResourceLocation targetId,
            String reason
    ) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.SKIPPED_MISSING_TARGET,
                sourceId,
                targetId,
                false,
                source.getCount(),
                source.getCount(),
                false,
                List.of(),
                reason,
                ItemStack.EMPTY
        );
    }

    public static CanonicalizationResult skippedUnsafeComponent(
            ItemStack source,
            ResourceLocation sourceId,
            ResourceLocation targetId,
            String reason,
            List<String> warnings
    ) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT,
                sourceId,
                targetId,
                false,
                source.getCount(),
                source.getCount(),
                false,
                warnings,
                reason,
                ItemStack.EMPTY
        );
    }

    public static CanonicalizationResult error(
            ItemStack source,
            ResourceLocation sourceId,
            String reason
    ) {
        return new CanonicalizationResult(
                CanonicalizationOutcome.ERROR,
                sourceId,
                null,
                false,
                source.getCount(),
                source.getCount(),
                false,
                List.of(),
                reason,
                ItemStack.EMPTY
        );
    }

    public CanonicalizationOutcome outcome() {
        return outcome;
    }

    public ResourceLocation sourceId() {
        return sourceId;
    }

    public ResourceLocation targetId() {
        return targetId;
    }

    public boolean changed() {
        return changed;
    }

    public int sourceCount() {
        return sourceCount;
    }

    public int resultCount() {
        return resultCount;
    }

    public boolean componentsCopied() {
        return componentsCopied;
    }

    public List<String> warnings() {
        return warnings;
    }

    public String skipReason() {
        return skipReason;
    }

    public ItemStack resultStack() {
        return resultStack.copy();
    }
}
