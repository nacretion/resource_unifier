package org.resourceunifier.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config for M1–M5.
 *
 * <p>{@code enableTin} gates material-slice diagnostics. Data-driven worldgen cannot be safely
 * toggled from this TOML before datapack registry load, so it does <strong>not</strong> disable
 * tin ore generation — 
 */
public final class ResourceUnifierConfig {
    public static final ModConfigSpec.BooleanValue ENABLE_TIN;
    public static final ModConfigSpec.BooleanValue STRICT_BUNDLED_DEFINITIONS;
    public static final ModConfigSpec.BooleanValue LOG_MISSING_FOREIGN_ENTRIES;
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

        SPEC = builder.build();
    }

    private ResourceUnifierConfig() {
    }
}
