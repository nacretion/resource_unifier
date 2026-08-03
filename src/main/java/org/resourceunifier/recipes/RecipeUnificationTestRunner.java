package org.resourceunifier.recipes;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.slf4j.Logger;

@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class RecipeUnificationTestRunner {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String PROP = "resource_unifier.recipeUnificationTest";

    private RecipeUnificationTestRunner() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean(PROP)) {
            return;
        }
        MinecraftServer server = event.getServer();
        int unresolved = RecipeBootstrap.service().unresolvedCount();
        boolean pass = unresolved == 0;
        LOGGER.info("Recipe unification test unresolved={} pass={}", unresolved, pass);
        boolean finalPass = pass;
        server.execute(() -> server.halt(!finalPass));
    }
}
