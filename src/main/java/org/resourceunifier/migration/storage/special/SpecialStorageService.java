package org.resourceunifier.migration.storage.special;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.migration.core.MigrationContext;

import org.resourceunifier.reporting.ProjectPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SpecialStorageService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final List<SpecialStorageAdapter> adapters;

    public SpecialStorageService(List<SpecialStorageAdapter> adapters) {
        this.adapters = List.copyOf(adapters);
    }

    public List<SpecialStorageAnalysis> analyzeAll(MinecraftServer server) {
        List<SpecialStorageAnalysis> out = new ArrayList<>();
        for (SpecialStorageAdapter adapter : adapters) {
            out.add(adapter.analyze(server));
        }
        return out;
    }

    public boolean shouldBlockApply(MinecraftServer server) {
        if (ResourceUnifierConfig.SPECIAL_STORAGE_ALLOW_APPLY_WITH_UNSUPPORTED.get()) {
            return false;
        }
        for (SpecialStorageAdapter adapter : adapters) {
            if (!adapter.blocksApplyWhenUnsupported()) {
                continue;
            }
            SpecialStorageAnalysis analysis = adapter.analyze(server);
            if (analysis.unsupportedTargets() > 0) {
                return true;
            }
        }
        return false;
    }

    public JsonObject acceptanceReport(MinecraftServer server, MigrationContext context) {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        boolean allOk = true;
        for (SpecialStorageAdapter adapter : adapters) {
            SpecialStorageAnalysis analysis = adapter.analyze(server);
            SpecialStoragePlan plan = adapter.dryRun(server, context);
            SpecialStorageResult verify = adapter.verify(server, context);
            JsonObject entry = new JsonObject();
            entry.addProperty("adapter", adapter.id());
            entry.addProperty("modPresent", analysis.modPresent());
            entry.addProperty("publicApiAvailable", analysis.publicApiAvailable());
            entry.addProperty("unsupportedTargets", analysis.unsupportedTargets());
            entry.addProperty("applyBlocked", plan.applyBlocked());
            entry.addProperty("verifySuccess", verify.success());
            JsonArray notes = new JsonArray();
            analysis.notes().forEach(notes::add);
            entry.add("notes", notes);
            arr.add(entry);
            if (adapter.blocksApplyWhenUnsupported() && analysis.unsupportedTargets() > 0) {
                allOk = false;
            }
        }
        root.add("adapters", arr);
        root.addProperty("acceptance", allOk ? "PASS_WITH_DOCUMENTED_GAPS" : "BLOCKED_UNSUPPORTED_SPECIAL_STORAGE");
        root.addProperty("blocksGlobalApply", shouldBlockApply(server));
        return root;
    }

    public void writeAcceptanceReport(MinecraftServer server, MigrationContext context) throws IOException {
        Path path = ProjectPaths.reportsDir().resolve("storage_adapter_acceptance.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(acceptanceReport(server, context)));
    }
}
