package org.resourceunifier.migration.state;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.resourceunifier.migration.core.MigrationCounters;
import org.resourceunifier.migration.core.MigrationJobState;
import org.resourceunifier.migration.core.MigrationMode;
import org.resourceunifier.migration.core.UnsupportedStorageRecord;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class MigrationSavedData extends SavedData {
    public static final String ID = "resource_unifier_migration";
    public static final int SCHEMA_VERSION = 1;
    public static final String TEST_BYPASS_BACKUP = "resource_unifier.migration.testBypassBackup";

    private int schemaVersion = SCHEMA_VERSION;
    private String mappingHash = "";
    private MigrationJobState state = MigrationJobState.IDLE;
    private int queueIndex;
    private MigrationCounters counters = new MigrationCounters();
    private Optional<BackupAcknowledgement> backupAcknowledgement = Optional.empty();
    private boolean migrationArmed;
    private int sectionCursor;
    private int blockCursor;
    private String worldIdentityId = "";
    private String lastError = "";
    private PlanKind planKind = PlanKind.NONE;
    private String planDimension = "";
    private int planRadiusBlocks;
    private int planCenterX;
    private int planCenterY;
    private int planCenterZ;
    private MigrationMode activeMode = MigrationMode.DRY_RUN;

    public enum PlanKind {
        NONE,
        ALL,
        LOADED,
        RADIUS,
        DIMENSION
    }

    public record BackupAcknowledgement(
            String label,
            long timestampEpochMillis,
            String mappingHash,
            String worldIdentity,
            UUID operatorUuid
    ) {
        public Instant timestamp() {
            return Instant.ofEpochMilli(timestampEpochMillis);
        }
    }

    public static MigrationSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(MigrationSavedData::new, MigrationSavedData::load, null),
                ID
        );
    }

    public static MigrationSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return get(overworld);
    }

    private static MigrationSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        MigrationSavedData data = new MigrationSavedData();
        data.schemaVersion = tag.getInt("schemaVersion");
        data.mappingHash = tag.getString("mappingHash");
        data.state = parseState(tag.getString("state"));
        data.queueIndex = tag.getInt("queueIndex");
        data.migrationArmed = tag.getBoolean("migrationArmed");
        data.sectionCursor = tag.getInt("sectionCursor");
        data.blockCursor = tag.getInt("blockCursor");
        data.worldIdentityId = tag.getString("worldIdentityId");
        data.lastError = tag.getString("lastError");
        data.planKind = parsePlanKind(tag.getString("planKind"));
        data.planDimension = tag.getString("planDimension");
        data.planRadiusBlocks = tag.getInt("planRadiusBlocks");
        data.planCenterX = tag.getInt("planCenterX");
        data.planCenterY = tag.getInt("planCenterY");
        data.planCenterZ = tag.getInt("planCenterZ");
        data.activeMode = parseMode(tag.getString("activeMode"));
        data.counters = loadCounters(tag.getCompound("counters"));
        if (tag.contains("backupAck")) {
            CompoundTag ack = tag.getCompound("backupAck");
            data.backupAcknowledgement = Optional.of(new BackupAcknowledgement(
                    ack.getString("label"),
                    ack.getLong("timestamp"),
                    ack.getString("mappingHash"),
                    ack.getString("worldIdentity"),
                    ack.getUUID("operatorUuid")
            ));
        }
        return data;
    }

    private static MigrationJobState parseState(String value) {
        try {
            return MigrationJobState.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return MigrationJobState.IDLE;
        }
    }

    private static PlanKind parsePlanKind(String value) {
        try {
            return PlanKind.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return PlanKind.NONE;
        }
    }

    private static MigrationMode parseMode(String value) {
        try {
            return MigrationMode.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return MigrationMode.DRY_RUN;
        }
    }

    private static MigrationCounters loadCounters(CompoundTag tag) {
        MigrationCounters counters = new MigrationCounters();
        counters.addBlocksExamined(tag.getLong("blocksExamined"));
        counters.addBlocksReplaced(tag.getLong("blocksReplaced"));
        counters.addBlocksSkipped(tag.getLong("blocksSkipped"));
        counters.addItemStacksExamined(tag.getLong("itemStacksExamined"));
        counters.addItemStacksReplaced(tag.getLong("itemStacksReplaced"));
        counters.addItemStacksSkipped(tag.getLong("itemStacksSkipped"));
        for (int i = 0; i < tag.getLong("playersMigrated"); i++) {
            counters.incrementPlayersMigrated();
        }
        for (int i = 0; i < tag.getLong("entitiesMigrated"); i++) {
            counters.incrementEntitiesMigrated();
        }
        for (int i = 0; i < tag.getLong("chunksProcessed"); i++) {
            counters.incrementChunksProcessed();
        }
        for (int i = 0; i < tag.getLong("chunksSkipped"); i++) {
            counters.incrementChunksSkipped();
        }
        for (int i = 0; i < tag.getLong("unexpectedGeneratedChunks"); i++) {
            counters.incrementUnexpectedGeneratedChunks();
        }
        if (tag.contains("unsupported", Tag.TAG_LIST)) {
            ListTag list = tag.getList("unsupported", Tag.TAG_COMPOUND);
            for (Tag entry : list) {
                CompoundTag record = (CompoundTag) entry;
                counters.addUnsupported(new UnsupportedStorageRecord(
                        net.minecraft.resources.ResourceLocation.parse(record.getString("dimension")),
                        record.getString("position"),
                        record.getString("modId"),
                        record.getString("className"),
                        record.getString("reason")
                ));
            }
        }
        return counters;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("schemaVersion", schemaVersion);
        tag.putString("mappingHash", mappingHash);
        tag.putString("state", state.name());
        tag.putInt("queueIndex", queueIndex);
        tag.putBoolean("migrationArmed", migrationArmed);
        tag.putInt("sectionCursor", sectionCursor);
        tag.putInt("blockCursor", blockCursor);
        tag.putString("worldIdentityId", worldIdentityId);
        tag.putString("lastError", lastError);
        tag.putString("planKind", planKind.name());
        tag.putString("planDimension", planDimension);
        tag.putInt("planRadiusBlocks", planRadiusBlocks);
        tag.putInt("planCenterX", planCenterX);
        tag.putInt("planCenterY", planCenterY);
        tag.putInt("planCenterZ", planCenterZ);
        tag.putString("activeMode", activeMode.name());
        tag.put("counters", saveCounters(counters));
        backupAcknowledgement.ifPresent(ack -> tag.put("backupAck", saveAck(ack)));
        return tag;
    }

    private static CompoundTag saveAck(BackupAcknowledgement ack) {
        CompoundTag tag = new CompoundTag();
        tag.putString("label", ack.label());
        tag.putLong("timestamp", ack.timestampEpochMillis());
        tag.putString("mappingHash", ack.mappingHash());
        tag.putString("worldIdentity", ack.worldIdentity());
        tag.putUUID("operatorUuid", ack.operatorUuid());
        return tag;
    }

    private static CompoundTag saveCounters(MigrationCounters counters) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("blocksExamined", counters.blocksExamined());
        tag.putLong("blocksReplaced", counters.blocksReplaced());
        tag.putLong("blocksSkipped", counters.blocksSkipped());
        tag.putLong("itemStacksExamined", counters.itemStacksExamined());
        tag.putLong("itemStacksReplaced", counters.itemStacksReplaced());
        tag.putLong("itemStacksSkipped", counters.itemStacksSkipped());
        tag.putLong("playersMigrated", counters.playersMigrated());
        tag.putLong("entitiesMigrated", counters.entitiesMigrated());
        tag.putLong("chunksProcessed", counters.chunksProcessed());
        tag.putLong("chunksSkipped", counters.chunksSkipped());
        tag.putLong("unexpectedGeneratedChunks", counters.unexpectedGeneratedChunks());
        ListTag unsupported = new ListTag();
        for (UnsupportedStorageRecord record : counters.unsupported()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("dimension", record.dimension().toString());
            entry.putString("position", record.positionOrEntityId());
            entry.putString("modId", record.modId());
            entry.putString("className", record.className());
            entry.putString("reason", record.reason());
            unsupported.add(entry);
        }
        tag.put("unsupported", unsupported);
        return tag;
    }

    public int schemaVersion() {
        return schemaVersion;
    }

    public String mappingHash() {
        return mappingHash;
    }

    public MigrationJobState state() {
        return state;
    }

    public int queueIndex() {
        return queueIndex;
    }

    public MigrationCounters counters() {
        return counters;
    }

    public Optional<BackupAcknowledgement> backupAcknowledgement() {
        return backupAcknowledgement;
    }

    public boolean migrationArmed() {
        return migrationArmed;
    }

    public int sectionCursor() {
        return sectionCursor;
    }

    public int blockCursor() {
        return blockCursor;
    }

    public String worldIdentityId() {
        return worldIdentityId;
    }

    public String lastError() {
        return lastError;
    }

    public PlanKind planKind() {
        return planKind;
    }

    public String planDimension() {
        return planDimension;
    }

    public int planRadiusBlocks() {
        return planRadiusBlocks;
    }

    public int planCenterX() {
        return planCenterX;
    }

    public int planCenterY() {
        return planCenterY;
    }

    public int planCenterZ() {
        return planCenterZ;
    }

    public MigrationMode activeMode() {
        return activeMode;
    }

    public void setPlanMetadata(
            PlanKind kind,
            String dimension,
            int radiusBlocks,
            int centerX,
            int centerY,
            int centerZ
    ) {
        this.planKind = kind;
        this.planDimension = dimension == null ? "" : dimension;
        this.planRadiusBlocks = radiusBlocks;
        this.planCenterX = centerX;
        this.planCenterY = centerY;
        this.planCenterZ = centerZ;
        setDirty();
    }

    public void setActiveMode(MigrationMode activeMode) {
        this.activeMode = activeMode;
        setDirty();
    }

    public void setState(MigrationJobState state) {
        this.state = state;
        setDirty();
    }

    public void setMappingHash(String mappingHash) {
        this.mappingHash = mappingHash;
        setDirty();
    }

    public void setQueueIndex(int queueIndex) {
        this.queueIndex = queueIndex;
        setDirty();
    }

    public void setCounters(MigrationCounters counters) {
        this.counters = counters;
        setDirty();
    }

    public void setMigrationArmed(boolean migrationArmed) {
        this.migrationArmed = migrationArmed;
        setDirty();
    }

    public void setCursors(int sectionCursor, int blockCursor) {
        this.sectionCursor = sectionCursor;
        this.blockCursor = blockCursor;
        setDirty();
    }

    public void setWorldIdentityId(String worldIdentityId) {
        this.worldIdentityId = worldIdentityId;
        setDirty();
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
        setDirty();
    }

    public void setBackupAcknowledgement(BackupAcknowledgement acknowledgement) {
        this.backupAcknowledgement = Optional.of(acknowledgement);
        setDirty();
    }

    public void clearBackupAcknowledgement() {
        this.backupAcknowledgement = Optional.empty();
        setDirty();
    }

    public static boolean isTestBypassBackupEnabled() {
        return Boolean.getBoolean(TEST_BYPASS_BACKUP);
    }
}
