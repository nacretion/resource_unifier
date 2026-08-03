package org.resourceunifier.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.resourceunifier.containment.ContainmentSavedData;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.migration.commands.MigrationCommands;
import org.resourceunifier.reporting.MappingAuditReport;
import org.resourceunifier.unification.ReplacementMap;

/**
 * Commands for diagnostics, migration, and world-local containment.
 */
public final class ResourceUnifierCommands {
    private ResourceUnifierCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("resourceunifier")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("audit").executes(ResourceUnifierCommands::audit))
                .then(Commands.literal("mappings").executes(ResourceUnifierCommands::mappings))
                .then(Commands.literal("containment")
                        .then(Commands.literal("status").executes(ResourceUnifierCommands::containmentStatus))
                        .then(Commands.literal("enable").executes(ctx -> setContainment(ctx, true)))
                        .then(Commands.literal("disable").executes(ctx -> setContainment(ctx, false))));
        MigrationCommands.attach(root);
        dispatcher.register(root);
    }

    private static int containmentStatus(CommandContext<CommandSourceStack> context) {
        var server = context.getSource().getServer();
        boolean enabled = ContainmentSavedData.get(server).enabled();
        context.getSource().sendSuccess(
                () -> Component.literal("containmentEnabled=" + enabled + " (world-local SavedData)"),
                false
        );
        return enabled ? 1 : 0;
    }

    private static int setContainment(CommandContext<CommandSourceStack> context, boolean enabled) {
        ContainmentSavedData.get(context.getSource().getServer()).setEnabled(enabled);
        context.getSource().sendSuccess(
                () -> Component.literal("containmentEnabled set to " + enabled),
                true
        );
        return 1;
    }

    private static int audit(CommandContext<CommandSourceStack> context) {
        MappingAuditReport report = MappingAuditReport.from(
                MaterialServices.materialRegistry(),
                MaterialServices.replacementMap()
        );
        for (String line : report.lines()) {
            context.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int mappings(CommandContext<CommandSourceStack> context) {
        ReplacementMap map = MaterialServices.replacementMap();
        context.getSource().sendSuccess(
                () -> Component.literal("Item mappings (" + map.itemMappingCount() + "):"),
                false
        );
        map.itemIdMappings().forEach((source, target) ->
                context.getSource().sendSuccess(
                        () -> Component.literal("  " + source + " -> " + target),
                        false
                )
        );
        context.getSource().sendSuccess(
                () -> Component.literal("Block mappings (" + map.blockMappingCount() + "):"),
                false
        );
        map.blockIdMappings().forEach((source, target) ->
                context.getSource().sendSuccess(
                        () -> Component.literal("  " + source + " -> " + target),
                        false
                )
        );
        return map.itemMappingCount() + map.blockMappingCount();
    }
}
