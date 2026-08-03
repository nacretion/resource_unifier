package org.resourceunifier.recipes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.MigrationCounters;
import org.resourceunifier.migration.core.MigrationMode;
import org.resourceunifier.migration.core.TimeBudget;
import org.resourceunifier.migration.storage.special.SpecialStorageServices;
import org.resourceunifier.recipes.core.RecipeUnificationService;
import org.resourceunifier.recipes.enderio.EnderIoRecipeUnificationAdapter;
import org.resourceunifier.recipes.immersiveengineering.IeRecipeUnificationAdapter;
import org.resourceunifier.recipes.mekanism.MekanismRecipeUnificationAdapter;
import org.resourceunifier.recipes.modernindustrialization.MiRecipeUnificationAdapter;
import org.resourceunifier.recipes.vanilla.VanillaRecipeUnificationAdapter;
import org.resourceunifier.unification.MappingHash;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.unification.item.ComponentPolicyMode;

import java.util.List;

@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class RecipeBootstrap {
    private static RecipeUnificationService service;

    private RecipeBootstrap() {
    }

    public static synchronized RecipeUnificationService service() {
        if (service == null) {
            service = new RecipeUnificationService(List.of(
                    new VanillaRecipeUnificationAdapter(),
                    new MekanismRecipeUnificationAdapter(),
                    new MiRecipeUnificationAdapter(),
                    new IeRecipeUnificationAdapter(),
                    new EnderIoRecipeUnificationAdapter()
            ));
        }
        return service;
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (Boolean.getBoolean("resource_unifier.skipRecipeUnification")) {
            ResourceUnifierMod.LOGGER.info("Skipping recipe unification (test flag)");
        } else if (ResourceUnifierConfig.RECIPE_UNIFICATION_ENABLED.get()) {
            service().unify(event.getServer());
        }
        try {
            MigrationContext ctx = new MigrationContext(
                    MigrationMode.DRY_RUN,
                    MappingHash.compute(MaterialServices.replacementMap()),
                    ComponentPolicyMode.STRICT,
                    event.getServer(),
                    new TimeBudget(8, 1, 1, 1, 1),
                    new MigrationCounters()
            );
            SpecialStorageServices.service().writeAcceptanceReport(event.getServer(), ctx);
        } catch (Exception ex) {
            ResourceUnifierMod.LOGGER.warn("Failed writing storage adapter acceptance report", ex);
        }
    }
}
