package org.resourceunifier.migration.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.resourceunifier.migration.core.MigrationContext;
import org.resourceunifier.migration.core.UnsupportedStorageRecord;

import java.util.List;
import java.util.Locale;

public final class UnsupportedStorageDetector {
    private static final List<String> UNSUPPORTED_CLASS_PREFIXES = List.of(
            "appeng.",
            "mekanism.common.content.qio",
            "com.enderio.",
            "com.jaquadro.minecraft.storagedrawers"
    );

    private static final List<String> UNSUPPORTED_MOD_IDS = List.of(
            "appliedenergistics2",
            "appeng"
    );

    private UnsupportedStorageDetector() {
    }

    public static boolean isUnsupportedBlockEntity(BlockEntity blockEntity) {
        return isUnsupportedClass(blockEntity.getClass().getName());
    }

    public static boolean isUnsupportedClass(String className) {
        String lower = className.toLowerCase(Locale.ROOT);
        for (String prefix : UNSUPPORTED_CLASS_PREFIXES) {
            if (lower.startsWith(prefix.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        if (lower.contains("infinitestoragecell") || lower.contains("qio")) {
            return true;
        }
        return false;
    }

    public static void reportBlockEntity(
            MigrationContext context,
            ResourceLocation dimension,
            BlockPos pos,
            BlockEntity blockEntity,
            String reason
    ) {
        String modId = blockEntity.getBlockState().getBlock().builtInRegistryHolder().key().location().getNamespace();
        context.counters().addUnsupported(new UnsupportedStorageRecord(
                dimension,
                pos.getX() + "," + pos.getY() + "," + pos.getZ(),
                modId,
                blockEntity.getClass().getName(),
                reason
        ));
    }

    public static void reportEntity(
            MigrationContext context,
            ResourceLocation dimension,
            Entity entity,
            String reason
    ) {
        context.counters().addUnsupported(new UnsupportedStorageRecord(
                dimension,
                "entity:" + entity.getId(),
                entity.getType().builtInRegistryHolder().key().location().getNamespace(),
                entity.getClass().getName(),
                reason
        ));
    }

    public static boolean isUnsupportedMod(String modId) {
        return UNSUPPORTED_MOD_IDS.contains(modId);
    }
}
