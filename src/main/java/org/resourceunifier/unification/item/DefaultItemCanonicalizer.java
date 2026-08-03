package org.resourceunifier.unification.item;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.resourceunifier.unification.ReplacementMap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Default {@link ItemCanonicalizer} backed by the immutable {@link ReplacementMap}.
 */
public final class DefaultItemCanonicalizer implements ItemCanonicalizer {
    private final ReplacementMap replacementMap;
    private final ComponentPolicyMode defaultPolicy;
    private final int reportSampleLimit;

    public DefaultItemCanonicalizer(ReplacementMap replacementMap) {
        this(replacementMap, ComponentPolicyMode.STRICT, 100);
    }

    public DefaultItemCanonicalizer(ReplacementMap replacementMap, ComponentPolicyMode defaultPolicy, int reportSampleLimit) {
        this.replacementMap = Objects.requireNonNull(replacementMap, "replacementMap");
        this.defaultPolicy = Objects.requireNonNull(defaultPolicy, "defaultPolicy");
        this.reportSampleLimit = Math.max(0, reportSampleLimit);
    }

    public ReplacementMap replacementMap() {
        return replacementMap;
    }

    @Override
    public CanonicalizationResult canonicalize(ItemStack source) {
        return canonicalizeInternal(source, false);
    }

    @Override
    public CanonicalizationResult canonicalizeCopy(ItemStack source) {
        return canonicalizeInternal(source, true);
    }

    public CanonicalizationResult canonicalizeCopy(ItemStack source, ComponentPolicyMode policy) {
        return canonicalizeWithPolicy(source.copy(), policy);
    }

    @Override
    public boolean requiresCanonicalization(ItemStack source) {
        if (source.isEmpty()) {
            return false;
        }
        ResourceLocation sourceId = itemId(source.getItem());
        if (sourceId == null) {
            return false;
        }
        Optional<ResourceLocation> targetId = replacementMap.canonicalItemId(sourceId);
        return targetId.isPresent() && !targetId.get().equals(sourceId);
    }

    @Override
    public InventoryCanonicalizationResult canonicalizeSlots(
            CanonicalizationSlotAccess slots,
            CanonicalizationContext context
    ) {
        Objects.requireNonNull(slots, "slots");
        Objects.requireNonNull(context, "context");
        InventoryCanonicalizationResult.Builder builder = new InventoryCanonicalizationResult.Builder(reportSampleLimit);
        boolean dirty = false;

        for (int index = 0; index < slots.size(); index++) {
            ItemStack current = slots.get(index);
            if (current.isEmpty()) {
                continue;
            }
            CanonicalizationResult result = canonicalizeWithPolicy(current, context.policy());
            builder.record(result, index);

            if (result.changed() && context.applyWrites() && !context.dryRun()) {
                if (slots.set(index, result.resultStack())) {
                    dirty = true;
                }
            }
        }

        if (dirty) {
            slots.markDirty();
        }
        return builder.build();
    }

    private CanonicalizationResult canonicalizeInternal(ItemStack source, boolean copySource) {
        ItemStack working = copySource ? source.copy() : source;
        return canonicalizeWithPolicy(working, defaultPolicy);
    }

    private CanonicalizationResult canonicalizeWithPolicy(ItemStack source, ComponentPolicyMode policy) {
        if (source.isEmpty()) {
            return CanonicalizationResult.unchangedUnmapped(source, null);
        }

        ResourceLocation sourceId = itemId(source.getItem());
        if (sourceId == null) {
            return CanonicalizationResult.error(source, null, "Unregistered source item");
        }

        Optional<ResourceLocation> mappedTargetId = replacementMap.canonicalItemId(sourceId);
        if (mappedTargetId.isEmpty()) {
            if (replacementMap.isCanonical(sourceId)) {
                return CanonicalizationResult.unchangedCanonical(source, sourceId);
            }
            return CanonicalizationResult.unchangedUnmapped(source, sourceId);
        }

        ResourceLocation targetId = mappedTargetId.get();
        if (targetId.equals(sourceId)) {
            return CanonicalizationResult.unchangedCanonical(source, sourceId);
        }

        Optional<Item> targetItem = replacementMap.canonicalItem(source.getItem());
        if (targetItem.isEmpty()) {
            return CanonicalizationResult.skippedMissingTarget(
                    source,
                    sourceId,
                    targetId,
                    "Canonical target item not resolved at runtime: " + targetId
            );
        }

        Set<ResourceLocation> componentIds = presentComponentIds(source.getComponentsPatch());
        boolean targetDamageable = isDamageable(targetItem.get());
        OutcomeDecision decision = decideOutcome(
                sourceId,
                componentIds,
                policy,
                true,
                targetId,
                targetDamageable,
                replacementMap.isCanonical(sourceId)
        );

        if (decision.outcome() != CanonicalizationOutcome.REPLACED) {
            return switch (decision.outcome()) {
                case SKIPPED_UNSAFE_COMPONENT -> CanonicalizationResult.skippedUnsafeComponent(
                        source,
                        sourceId,
                        targetId,
                        decision.skipReason(),
                        decision.warnings()
                );
                case SKIPPED_MISSING_TARGET -> CanonicalizationResult.skippedMissingTarget(
                        source,
                        sourceId,
                        targetId,
                        decision.skipReason()
                );
                case ERROR -> CanonicalizationResult.error(source, sourceId, decision.skipReason());
                default -> CanonicalizationResult.unchangedUnmapped(source, sourceId);
            };
        }

        List<String> warnings = new ArrayList<>(decision.warnings());
        DataComponentPatch filteredPatch = filterTransferableComponents(
                source.getComponentsPatch(),
                policy,
                targetDamageable,
                warnings
        );
        ItemStack resultStack = new ItemStack(
                targetItem.get().builtInRegistryHolder(),
                source.getCount(),
                filteredPatch
        );
        if (resultStack.isEmpty()) {
            return CanonicalizationResult.error(source, sourceId, "Canonicalization produced empty stack");
        }

        return CanonicalizationResult.replaced(
                sourceId,
                targetId,
                source.getCount(),
                !filteredPatch.isEmpty(),
                warnings,
                resultStack
        );
    }

    static OutcomeDecision decideOutcome(
            ResourceLocation sourceId,
            Set<ResourceLocation> componentIds,
            ComponentPolicyMode policy,
            boolean hasItemMapping,
            ResourceLocation mappedTargetId,
            boolean targetDamageable,
            boolean sourceIsCanonical
    ) {
        Objects.requireNonNull(sourceId, "sourceId");
        Objects.requireNonNull(componentIds, "componentIds");
        Objects.requireNonNull(policy, "policy");

        if (!hasItemMapping) {
            if (sourceIsCanonical) {
                return OutcomeDecision.of(CanonicalizationOutcome.UNCHANGED_CANONICAL);
            }
            return OutcomeDecision.of(CanonicalizationOutcome.UNCHANGED_UNMAPPED);
        }

        if (mappedTargetId == null) {
            return OutcomeDecision.skip(
                    CanonicalizationOutcome.SKIPPED_MISSING_TARGET,
                    "Missing canonical target for " + sourceId
            );
        }

        if (mappedTargetId.equals(sourceId)) {
            return OutcomeDecision.of(CanonicalizationOutcome.UNCHANGED_CANONICAL);
        }

        List<String> warnings = new ArrayList<>();
        for (ResourceLocation componentId : componentIds) {
            ComponentSafety safety = ComponentClassifier.classify(componentId);
            if (safety == ComponentSafety.FORBIDDEN) {
                return OutcomeDecision.skip(
                        CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT,
                        "Forbidden component present: " + componentId
                );
            }
            if (safety == ComponentSafety.CONDITIONAL
                    && !ComponentClassifier.isTransferable(componentId, policy, targetDamageable)) {
                return OutcomeDecision.skip(
                        CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT,
                        "Unsafe conditional component present: " + componentId
                );
            }
            if (safety == ComponentSafety.CONDITIONAL
                    && "custom_data".equals(componentId.getPath())
                    && policy == ComponentPolicyMode.BEST_EFFORT) {
                warnings.add("Copying custom_data under BEST_EFFORT policy");
            }
        }

        return new OutcomeDecision(CanonicalizationOutcome.REPLACED, warnings, null);
    }

    static DataComponentPatch filterTransferableComponents(
            DataComponentPatch sourcePatch,
            ComponentPolicyMode policy,
            boolean targetDamageable,
            List<String> warnings
    ) {
        if (sourcePatch.isEmpty()) {
            return DataComponentPatch.EMPTY;
        }

        DataComponentPatch.Builder builder = DataComponentPatch.builder();
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : sourcePatch.entrySet()) {
            Optional<?> value = entry.getValue();
            if (value.isEmpty()) {
                continue;
            }
            ResourceLocation componentId = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey());
            if (componentId == null) {
                continue;
            }
            if (!ComponentClassifier.isTransferable(componentId, policy, targetDamageable)) {
                continue;
            }
            if ("custom_data".equals(componentId.getPath()) && policy == ComponentPolicyMode.BEST_EFFORT) {
                warnings.add("Copied custom_data under BEST_EFFORT policy");
            }
            copyComponent(builder, entry.getKey(), value.get());
        }
        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private static <T> void copyComponent(
            DataComponentPatch.Builder builder,
            DataComponentType<?> type,
            Object value
    ) {
        builder.set((DataComponentType<T>) type, (T) value);
    }

    static Set<ResourceLocation> presentComponentIds(DataComponentPatch patch) {
        Set<ResourceLocation> ids = new HashSet<>();
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey());
            if (id != null) {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    private static boolean isDamageable(Item item) {
        return new ItemStack(item, 1).isDamageableItem();
    }

    private static ResourceLocation itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    record OutcomeDecision(CanonicalizationOutcome outcome, List<String> warnings, String skipReason) {
        static OutcomeDecision of(CanonicalizationOutcome outcome) {
            return new OutcomeDecision(outcome, List.of(), null);
        }

        static OutcomeDecision skip(CanonicalizationOutcome outcome, String reason) {
            return new OutcomeDecision(outcome, List.of(), reason);
        }
    }
}
