package org.resourceunifier.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.materials.MaterialServices;

import java.util.ArrayList;
import java.util.List;

/**
 * Optional JEI integration: hide foreign base resources only (not a substitute for unification).
 */
@JeiPlugin
public final class ResourceUnifierJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (!ResourceUnifierConfig.SPEC.isLoaded() || !ResourceUnifierConfig.JEI_HIDE_FOREIGN_BASE_RESOURCES.get()) {
            return;
        }
        try {
            IIngredientManager manager = jeiRuntime.getIngredientManager();
            List<ItemStack> hide = new ArrayList<>();
            MaterialServices.replacementMap().itemIdMappings().forEach((source, target) -> {
                if (source.getNamespace().equals(ResourceUnifierMod.MOD_ID)) {
                    return;
                }
                if (!BuiltInRegistries.ITEM.containsKey(source)) {
                    return;
                }
                hide.add(new ItemStack(BuiltInRegistries.ITEM.get(source)));
            });
            if (!hide.isEmpty()) {
                manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hide);
                ResourceUnifierMod.LOGGER.info("JEI hid {} foreign base resource item(s)", hide.size());
            }
        } catch (Throwable t) {
            ResourceUnifierMod.LOGGER.warn("JEI hide skipped: {}", t.toString());
        }
    }
}
