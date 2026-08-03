package org.resourceunifier.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.migration.commands.MigrationCommands;
import org.resourceunifier.reporting.MappingAuditReport;
import org.resourceunifier.unification.ReplacementMap;

/**
 * Read-only diagnostic commands. Do not mutate world state.
 */
public final class ResourceUnifierCommands {
    private ResourceUnifierCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("resourceunifier")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("audit").executes(ResourceUnifierCommands::audit))
                .then(Commands.literal("mappings").executes(ResourceUnifierCommands::mappings));
        MigrationCommands.attach(root);
        dispatcher.register(root);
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
