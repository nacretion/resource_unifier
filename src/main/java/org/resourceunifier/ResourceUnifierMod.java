package org.resourceunifier;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTabs;
import org.resourceunifier.commands.ResourceUnifierCommands;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.datagen.DataGenerators;
import org.resourceunifier.materials.MaterialBootstrap;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.storage.ItemEntityMigrationAdapter;
import org.resourceunifier.migration.storage.NeoForgeItemHandlerMigrationAdapter;
import org.resourceunifier.migration.storage.PlayerInventoryMigrationAdapter;
import org.resourceunifier.migration.storage.StorageAdapterRegistry;
import org.resourceunifier.migration.storage.VanillaContainerMigrationAdapter;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModCreativeTabs;
import org.resourceunifier.registry.ModItems;
import org.resourceunifier.reporting.MappingAuditReport;
import org.resourceunifier.unification.RuntimeRegistryLookup;
import org.slf4j.Logger;

@Mod(ResourceUnifierMod.MOD_ID)
public final class ResourceUnifierMod {
    public static final String MOD_ID = "resource_unifier";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ResourceUnifierMod(IEventBus modEventBus, ModContainer modContainer) {
        MaterialBootstrap.loadBundledDefinitions();

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(DataGenerators::gatherData);

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        modContainer.registerConfig(ModConfig.Type.COMMON, ResourceUnifierConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MaterialServices.resolveRuntime(new RuntimeRegistryLookup());
            MappingAuditReport report = MappingAuditReport.from(MaterialServices.materialRegistry(), MaterialServices.replacementMap());
            report.logTo(LOGGER);

            StorageAdapterRegistry registry = new StorageAdapterRegistry();
            registry.register(new PlayerInventoryMigrationAdapter());
            registry.register(new ItemEntityMigrationAdapter());
            registry.register(new VanillaContainerMigrationAdapter());
            registry.register(new NeoForgeItemHandlerMigrationAdapter());
            MigrationServices.initialize(
                    MigrationServices.createDefaultItemCanonicalizer(MaterialServices.replacementMap()),
                    registry
            );
        });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.RAW_TIN);
            event.accept(ModItems.TIN_INGOT);
            event.accept(ModItems.TIN_NUGGET);
            event.accept(ModItems.TIN_DUST);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ModItems.TIN_ORE);
            event.accept(ModItems.DEEPSLATE_TIN_ORE);
            event.accept(ModItems.RAW_TIN_BLOCK);
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModItems.TIN_BLOCK);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        ResourceUnifierCommands.register(event.getDispatcher());
    }
}
