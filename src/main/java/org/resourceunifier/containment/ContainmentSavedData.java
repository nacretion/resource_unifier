package org.resourceunifier.containment;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import org.resourceunifier.config.ResourceUnifierConfig;

/**
 * World-local containment flag stored in overworld SavedData.
 */
public final class ContainmentSavedData extends SavedData {
    public static final String ID = "resource_unifier_containment";

    private boolean enabled;

    public ContainmentSavedData() {
        this.enabled = ResourceUnifierConfig.SPEC.isLoaded()
                && ResourceUnifierConfig.CONTAINMENT_ENABLED_BY_DEFAULT.get();
    }

    public static ContainmentSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ContainmentSavedData::new, ContainmentSavedData::load, null),
                ID
        );
    }

    private static ContainmentSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        ContainmentSavedData data = new ContainmentSavedData();
        data.enabled = tag.getBoolean("enabled");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("enabled", enabled);
        return tag;
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        setDirty();
    }
}
