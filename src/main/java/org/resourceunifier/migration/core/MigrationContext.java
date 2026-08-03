package org.resourceunifier.migration.core;

import net.minecraft.server.MinecraftServer;
import org.resourceunifier.unification.item.ComponentPolicyMode;

import java.util.Objects;

public final class MigrationContext {
    private final MigrationMode mode;
    private final boolean dryRun;
    private final String mappingHash;
    private final ComponentPolicyMode policy;
    private final MinecraftServer server;
    private final TimeBudget timeBudget;
    private final MigrationCounters counters;

    public MigrationContext(
            MigrationMode mode,
            String mappingHash,
            ComponentPolicyMode policy,
            MinecraftServer server,
            TimeBudget timeBudget,
            MigrationCounters counters
    ) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.dryRun = mode.isDryRun();
        this.mappingHash = Objects.requireNonNull(mappingHash, "mappingHash");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.server = Objects.requireNonNull(server, "server");
        this.timeBudget = Objects.requireNonNull(timeBudget, "timeBudget");
        this.counters = Objects.requireNonNull(counters, "counters");
    }

    public MigrationMode mode() {
        return mode;
    }

    public boolean dryRun() {
        return dryRun;
    }

    public String mappingHash() {
        return mappingHash;
    }

    public ComponentPolicyMode policy() {
        return policy;
    }

    public MinecraftServer server() {
        return server;
    }

    public TimeBudget timeBudget() {
        return timeBudget;
    }

    public MigrationCounters counters() {
        return counters;
    }
}
