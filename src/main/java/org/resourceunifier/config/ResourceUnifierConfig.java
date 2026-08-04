package org.resourceunifier.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.resourceunifier.unification.item.ComponentPolicyMode;

/**
 * Common config for M1–M8.
 */
public final class ResourceUnifierConfig {
    public static final ModConfigSpec.BooleanValue ENABLE_TIN;
    public static final ModConfigSpec.BooleanValue STRICT_BUNDLED_DEFINITIONS;
    public static final ModConfigSpec.BooleanValue LOG_MISSING_FOREIGN_ENTRIES;

    public static final ModConfigSpec.BooleanValue RECIPE_UNIFICATION_ENABLED;
    public static final ModConfigSpec.BooleanValue CONTAINMENT_ENABLED_BY_DEFAULT;
    public static final ModConfigSpec.BooleanValue JEI_HIDE_FOREIGN_BASE_RESOURCES;
    public static final ModConfigSpec.BooleanValue SPECIAL_STORAGE_ALLOW_APPLY_WITH_UNSUPPORTED;

    public static final ModConfigSpec.BooleanValue MIGRATION_ENABLED;
    public static final ModConfigSpec.BooleanValue MIGRATION_LAZY_MIGRATION_ENABLED;
    public static final ModConfigSpec.BooleanValue MIGRATION_REQUIRE_BACKUP_ACKNOWLEDGEMENT;
    public static final ModConfigSpec.IntValue MIGRATION_BACKUP_ACKNOWLEDGEMENT_MAX_AGE_HOURS;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_CHUNKS_PER_TICK;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_SECTIONS_PER_TICK;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_BLOCKS_PER_TICK;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_ITEM_STACKS_PER_TICK;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_MILLISECONDS_PER_TICK;
    public static final ModConfigSpec.IntValue MIGRATION_CHECKPOINT_EVERY_CHUNKS;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_LOADED_MIGRATION_CHUNKS;
    public static final ModConfigSpec.IntValue MIGRATION_MAX_RETRIES_PER_CHUNK;
    public static final ModConfigSpec.ConfigValue<String> MIGRATION_COMPONENT_POLICY;
    public static final ModConfigSpec.IntValue MIGRATION_REPORT_SAMPLE_LIMIT;

    /** @deprecated use {@link #MIGRATION_LAZY_MIGRATION_ENABLED} */
    @Deprecated
    public static final ModConfigSpec.BooleanValue MIGRATION_LAZY_ENABLED;
    /** @deprecated use {@link #MIGRATION_MAX_MILLISECONDS_PER_TICK} */
    @Deprecated
    public static final ModConfigSpec.IntValue MIGRATION_MAX_MS_PER_TICK;
    /** @deprecated use {@link #MIGRATION_MAX_LOADED_MIGRATION_CHUNKS} */
    @Deprecated
    public static final ModConfigSpec.IntValue MIGRATION_MAX_LOADED_CHUNKS;
    /** @deprecated use {@link #MIGRATION_BACKUP_ACKNOWLEDGEMENT_MAX_AGE_HOURS} */
    @Deprecated
    public static final ModConfigSpec.IntValue MIGRATION_BACKUP_ACK_MAX_AGE_HOURS;

    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("materials");
        ENABLE_TIN = builder
                .comment(
                        "Enable the tin material unification slice (definitions/diagnostics).",
                        "Does NOT disable data-driven tin worldgen — NeoForge applies mod datapacks unconditionally."
                )
                .define("enableTin", true);
        STRICT_BUNDLED_DEFINITIONS = builder
                .comment("Fail hard if a bundled material JSON fails validation.")
                .define("strictBundledDefinitions", true);
        LOG_MISSING_FOREIGN_ENTRIES = builder
                .comment("Log foreign registry IDs that are declared but absent at runtime.")
                .define("logMissingForeignEntries", true);
        builder.pop();

        builder.push("recipes");
        RECIPE_UNIFICATION_ENABLED = builder
                .comment("Rewrite loaded recipes so foreign mapped outputs become canonical.")
                .define("unificationEnabled", true);
        builder.pop();

        builder.push("containment");
        CONTAINMENT_ENABLED_BY_DEFAULT = builder
                .comment("Default world-local containment flag for new worlds (SavedData overrides per world).")
                .define("enabledByDefault", false);
        JEI_HIDE_FOREIGN_BASE_RESOURCES = builder
                .comment("When JEI is present, hide foreign base resources that map to canonical items.")
                .define("jeiHideForeignBaseResources", true);
        builder.pop();

        builder.push("storage");
        SPECIAL_STORAGE_ALLOW_APPLY_WITH_UNSUPPORTED = builder
                .comment("If true, allow migration apply even when unsupported special storages are documented present (NOT recommended).")
                .define("allowApplyWithUnsupportedSpecialStorage", false);
        builder.pop();

        builder.push("migration");
        MIGRATION_ENABLED = builder
                .comment("Master switch for queue-based migration engine.")
                .define("enabled", true);
        MIGRATION_LAZY_MIGRATION_ENABLED = builder
                .comment("Allow lazy per-chunk migration when migration is armed.")
                .define("lazyMigrationEnabled", false);
        MIGRATION_REQUIRE_BACKUP_ACKNOWLEDGEMENT = builder
                .comment("Require explicit backup acknowledgement before migration runs.")
                .define("requireBackupAcknowledgement", true);
        MIGRATION_BACKUP_ACKNOWLEDGEMENT_MAX_AGE_HOURS = builder
                .comment("Hours before backup acknowledgement expires.")
                .defineInRange("backupAcknowledgementMaxAgeHours", 24, 1, 168);
        MIGRATION_MAX_CHUNKS_PER_TICK = builder
                .comment("Maximum chunks processed per server tick.")
                .defineInRange("maxChunksPerTick", 1, 1, 64);
        MIGRATION_MAX_SECTIONS_PER_TICK = builder
                .comment("Maximum chunk sections processed per tick.")
                .defineInRange("maxSectionsPerTick", 4, 1, 512);
        MIGRATION_MAX_BLOCKS_PER_TICK = builder
                .comment("Maximum block examinations/rewrites per tick.")
                .defineInRange("maxBlocksPerTick", 8192, 1, 1_000_000);
        MIGRATION_MAX_ITEM_STACKS_PER_TICK = builder
                .comment("Maximum item stacks rewritten per tick.")
                .defineInRange("maxItemStacksPerTick", 1024, 1, 1_000_000);
        MIGRATION_MAX_MILLISECONDS_PER_TICK = builder
                .comment("Soft time budget per tick for migration work (milliseconds). Hard wall is this + a few ms.")
                .defineInRange("maxMillisecondsPerTick", 5, 1, 1000);
        MIGRATION_CHECKPOINT_EVERY_CHUNKS = builder
                .comment("Persist migration checkpoint after this many chunks.")
                .defineInRange("checkpointEveryChunks", 1, 1, 1024);
        MIGRATION_MAX_LOADED_MIGRATION_CHUNKS = builder
                .comment("Maximum concurrently loaded migration chunks.")
                .defineInRange("maxLoadedMigrationChunks", 2, 1, 64);
        MIGRATION_MAX_RETRIES_PER_CHUNK = builder
                .comment("Retries per chunk before marking failed.")
                .defineInRange("maxRetriesPerChunk", 2, 0, 16);
        MIGRATION_COMPONENT_POLICY = builder
                .comment("ItemStack component copy policy: STRICT or BEST_EFFORT.")
                .define("componentPolicy", ComponentPolicyMode.STRICT.name());
        MIGRATION_REPORT_SAMPLE_LIMIT = builder
                .comment("Maximum per-slot canonicalization samples stored in migration reports.")
                .defineInRange("reportSampleLimit", 100, 0, 10_000);
        builder.pop();

        MIGRATION_LAZY_ENABLED = MIGRATION_LAZY_MIGRATION_ENABLED;
        MIGRATION_MAX_MS_PER_TICK = MIGRATION_MAX_MILLISECONDS_PER_TICK;
        MIGRATION_MAX_LOADED_CHUNKS = MIGRATION_MAX_LOADED_MIGRATION_CHUNKS;
        MIGRATION_BACKUP_ACK_MAX_AGE_HOURS = MIGRATION_BACKUP_ACKNOWLEDGEMENT_MAX_AGE_HOURS;

        SPEC = builder.build();
    }

    public static ComponentPolicyMode migrationComponentPolicy() {
        return ComponentPolicyMode.fromConfig(MIGRATION_COMPONENT_POLICY.get());
    }

    private ResourceUnifierConfig() {
    }
}
