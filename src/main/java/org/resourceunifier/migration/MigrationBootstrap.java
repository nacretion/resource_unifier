package org.resourceunifier.migration;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.MigrationServices;

@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class MigrationBootstrap {
    private MigrationBootstrap() {
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        try {
            MigrationServices.engine().onServerStarting(event.getServer());
        } catch (IllegalStateException ignored) {
            // Migration services not initialized yet.
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        try {
            // Production path: real NeoForge Post tick — synthetic runners must call engine.onServerTick
            // only when simulating this exact lifecycle, never a private fast-path.
            MigrationServices.engine().onServerTick(event.getServer());
        } catch (IllegalStateException ignored) {
            // Migration services not initialized yet.
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        try {
            MigrationServices.engine().onServerStopping(event.getServer());
        } catch (IllegalStateException ignored) {
            // Migration services not initialized yet.
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        try {
            MigrationServices.engine().onChunkLoad(level, chunk);
        } catch (IllegalStateException ignored) {
            // Migration services not initialized yet.
        }
    }
}
