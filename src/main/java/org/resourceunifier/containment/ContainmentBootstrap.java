package org.resourceunifier.containment;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.resourceunifier.ResourceUnifierMod;

@EventBusSubscriber(modid = ResourceUnifierMod.MOD_ID)
public final class ContainmentBootstrap {
    private ContainmentBootstrap() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity itemEntity) {
            RuntimeContainment.canonicalizeItemEntity(itemEntity);
        }
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        RuntimeContainment.canonicalizeItemEntity(event.getItemEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        RuntimeContainment.canonicalizePlayerInventory(player);
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        for (ItemEntity drop : event.getDrops()) {
            RuntimeContainment.canonicalizeItemEntity(drop);
        }
    }
}
