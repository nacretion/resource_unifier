package org.resourceunifier.migration.reporting;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import org.resourceunifier.migration.core.MigrationCounters;
import org.resourceunifier.migration.core.MigrationJobState;
import org.resourceunifier.migration.core.WorldIdentity;
import org.resourceunifier.migration.queue.MigrationPlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public final class MigrationReportWriter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private MigrationReportWriter() {
    }

    public static Path reportsDirectory(MinecraftServer server) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                .resolve("resource_unifier_reports");
    }

    public static Path writePlan(MinecraftServer server, MigrationPlan plan) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("type", "migration_plan");
        root.addProperty("timestamp", Instant.now().toString());
        root.addProperty("mappingHash", plan.mappingHash());
        root.addProperty("chunkCount", plan.chunkCount());
        root.addProperty("worldIdentity", plan.worldIdentity().id());
        return write(server, "migration_plan", root);
    }

    public static Path writeDryRun(
            MinecraftServer server,
            MigrationCounters counters,
            MigrationJobState state,
            WorldIdentity identity
    ) throws IOException {
        return writeRun(server, "migration_dry_run", counters, state, identity);
    }

    public static Path writeApply(
            MinecraftServer server,
            MigrationCounters counters,
            MigrationJobState state,
            WorldIdentity identity
    ) throws IOException {
        return writeRun(server, "migration_apply", counters, state, identity);
    }

    public static Path writeVerify(
            MinecraftServer server,
            MigrationCounters counters,
            MigrationVerifyVerdict verdict,
            WorldIdentity identity
    ) throws IOException {
        JsonObject root = baseRun("migration_verify", counters, MigrationJobState.VERIFIED, identity);
        root.addProperty("verdict", verdict.name());
        return write(server, "migration_verify", root);
    }

    private static Path writeRun(
            MinecraftServer server,
            String prefix,
            MigrationCounters counters,
            MigrationJobState state,
            WorldIdentity identity
    ) throws IOException {
        JsonObject root = baseRun(prefix, counters, state, identity);
        return write(server, prefix, root);
    }

    private static JsonObject baseRun(
            String type,
            MigrationCounters counters,
            MigrationJobState state,
            WorldIdentity identity
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("type", type);
        root.addProperty("timestamp", Instant.now().toString());
        root.addProperty("state", state.name());
        root.addProperty("worldIdentity", identity.id());
        root.addProperty("blocksExamined", counters.blocksExamined());
        root.addProperty("blocksReplaced", counters.blocksReplaced());
        root.addProperty("blocksSkipped", counters.blocksSkipped());
        root.addProperty("itemStacksExamined", counters.itemStacksExamined());
        root.addProperty("itemStacksReplaced", counters.itemStacksReplaced());
        root.addProperty("itemStacksSkipped", counters.itemStacksSkipped());
        root.addProperty("chunksProcessed", counters.chunksProcessed());
        root.addProperty("unexpectedGeneratedChunks", counters.unexpectedGeneratedChunks());
        root.addProperty("unsupportedCount", counters.unsupported().size());
        return root;
    }

    private static Path write(MinecraftServer server, String prefix, JsonObject root) throws IOException {
        Path dir = reportsDirectory(server);
        Files.createDirectories(dir);
        String timestamp = String.valueOf(System.currentTimeMillis());
        Path file = dir.resolve(prefix + "_" + timestamp + ".json");
        Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        return file;
    }
}
