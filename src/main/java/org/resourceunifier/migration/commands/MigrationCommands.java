package org.resourceunifier.migration.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.migration.core.LoadedMigrationService;
import org.resourceunifier.migration.core.MigrationEngine;
import org.resourceunifier.migration.core.MigrationServices;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.migration.state.MigrationSavedData;

public final class MigrationCommands {
    private MigrationCommands() {
    }

    public static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("migrate")
                        .then(Commands.literal("loaded")
                                .then(Commands.literal("dry-run")
                                        .executes(MigrationCommands::loadedDryRun))
                                .then(Commands.literal("apply")
                                        .then(Commands.literal("confirm")
                                                .executes(MigrationCommands::loadedApply))
                                        .executes(ctx -> failConfirm(ctx, "apply")))
                                .then(Commands.literal("verify")
                                        .executes(MigrationCommands::loadedVerify)))
                        .then(Commands.literal("plan")
                                .then(Commands.literal("loaded")
                                        .executes(MigrationCommands::planLoaded))
                                .then(Commands.literal("radius")
                                        .then(Commands.argument("blocks", IntegerArgumentType.integer(1, 1_000_000))
                                                .executes(MigrationCommands::planRadius)))
                                .then(Commands.literal("dimension")
                                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                .executes(MigrationCommands::planDimension)))
                                .then(Commands.literal("all")
                                        .executes(MigrationCommands::planAll)))
                        .then(Commands.literal("start")
                                .then(Commands.literal("dry-run")
                                        .executes(MigrationCommands::startDryRun))
                                .then(Commands.literal("apply")
                                        .then(Commands.literal("confirm")
                                                .executes(MigrationCommands::startApply))
                                        .executes(ctx -> failConfirm(ctx, "start apply"))))
                        .then(Commands.literal("pause").executes(MigrationCommands::pause))
                        .then(Commands.literal("resume").executes(MigrationCommands::resume))
                        .then(Commands.literal("cancel")
                                .then(Commands.literal("confirm")
                                        .executes(MigrationCommands::cancel))
                                .executes(ctx -> failConfirm(ctx, "cancel")))
                        .then(Commands.literal("status").executes(MigrationCommands::status))
                        .then(Commands.literal("verify").executes(MigrationCommands::verify)))
                .then(Commands.literal("migration")
                        .then(Commands.literal("arm")
                                .then(Commands.literal("confirm")
                                        .executes(MigrationCommands::arm)))
                        .then(Commands.literal("disarm")
                                .executes(MigrationCommands::disarm)))
                .then(Commands.literal("backup")
                        .then(Commands.literal("acknowledge")
                                .then(Commands.argument("label", StringArgumentType.string())
                                        .then(Commands.literal("confirm")
                                                .executes(MigrationCommands::backupAck))
                                        .executes(ctx -> failConfirm(ctx, "backup acknowledge")))));
    }

    private static int failConfirm(CommandContext<CommandSourceStack> ctx, String action) {
        ctx.getSource().sendFailure(Component.literal(action + " requires trailing 'confirm'"));
        return 0;
    }

    private static int loadedDryRun(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "loaded dry-run", () -> {
            var counters = LoadedMigrationService.dryRun(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(
                    () -> Component.literal("Loaded dry-run complete: blocks="
                            + counters.blocksReplaced() + " items=" + counters.itemStacksReplaced()),
                    true
            );
            return 1;
        });
    }

    private static int loadedApply(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "loaded apply", () -> {
            var counters = LoadedMigrationService.apply(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(
                    () -> Component.literal("Loaded apply complete: blocks="
                            + counters.blocksReplaced() + " items=" + counters.itemStacksReplaced()),
                    true
            );
            return 1;
        });
    }

    private static int loadedVerify(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "loaded verify", () -> {
            var verdict = LoadedMigrationService.verify(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(() -> Component.literal("Loaded verify: " + verdict), true);
            return 1;
        });
    }

    private static int planLoaded(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "plan loaded", () -> {
            MigrationPlan plan = engine(ctx).createPlanLoaded(server(ctx));
            sendPlan(ctx, plan);
            return plan.chunkCount();
        });
    }

    private static int planRadius(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "plan radius", () -> {
            int blocks = IntegerArgumentType.getInteger(ctx, "blocks");
            BlockPos center = BlockPos.containing(ctx.getSource().getPosition());
            MigrationPlan plan = engine(ctx).createPlanRadius(server(ctx), center, blocks);
            sendPlan(ctx, plan);
            return plan.chunkCount();
        });
    }

    private static int planDimension(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "plan dimension", () -> {
            ResourceLocation dimension = DimensionArgument.getDimension(ctx, "dimension").dimension().location();
            MigrationPlan plan = engine(ctx).createPlanDimension(server(ctx), dimension);
            sendPlan(ctx, plan);
            return plan.chunkCount();
        });
    }

    private static int planAll(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "plan all", () -> {
            MigrationPlan plan = engine(ctx).createPlanAll(server(ctx));
            sendPlan(ctx, plan);
            return plan.chunkCount();
        });
    }

    private static int startDryRun(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "start dry-run", () -> {
            engine(ctx).startDryRun(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration dry-run started"), true);
            return 1;
        });
    }

    private static int startApply(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "start apply", () -> {
            engine(ctx).startApply(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration apply started"), true);
            return 1;
        });
    }

    private static int pause(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "pause", () -> {
            engine(ctx).pause(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration paused"), true);
            return 1;
        });
    }

    private static int resume(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "resume", () -> {
            engine(ctx).resume(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration resumed"), true);
            return 1;
        });
    }

    private static int cancel(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "cancel", () -> {
            engine(ctx).cancel(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration cancelled (not rolled back)"), true);
            return 1;
        });
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "status", () -> {
            MinecraftServer server = server(ctx);
            MigrationEngine.MigrationStatus status;
            try {
                status = engine(ctx).status(server);
            } catch (Throwable t) {
                // Absolute last resort: never leave the operator without feedback.
                ResourceUnifierMod.LOGGER.error("Migration status failed hard", t);
                MigrationSavedData saved = MigrationSavedData.get(server);
                String fallback = "Migration status (fallback): state=" + saved.state()
                        + " index=" + saved.queueIndex()
                        + " error=" + (saved.lastError().isEmpty() ? t.getClass().getSimpleName() : saved.lastError());
                ctx.getSource().sendSuccess(() -> Component.literal(fallback), false);
                return 1;
            }
            String error = status.lastError().isEmpty() ? "" : (" error=" + status.lastError());
            String line = "Migration status: state=" + status.state()
                    + " mode=" + status.mode()
                    + " index=" + status.queueIndex() + "/" + status.queueTotal()
                    + " blocks=" + status.counters().blocksReplaced()
                    + " items=" + status.counters().itemStacksReplaced()
                    + error;
            ctx.getSource().sendSuccess(() -> Component.literal(line), false);
            return 1;
        });
    }

    private static int verify(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "verify", () -> {
            var verdict = engine(ctx).verify(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Migration verify: " + verdict), true);
            return 1;
        });
    }

    private static int arm(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "arm", () -> {
            engine(ctx).armMigration(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Lazy migration armed"), true);
            return 1;
        });
    }

    private static int disarm(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "disarm", () -> {
            engine(ctx).disarmMigration(server(ctx));
            ctx.getSource().sendSuccess(() -> Component.literal("Lazy migration disarmed"), true);
            return 1;
        });
    }

    private static int backupAck(CommandContext<CommandSourceStack> ctx) {
        return guard(ctx, "backup acknowledge", () -> {
            String label = StringArgumentType.getString(ctx, "label");
            engine(ctx).acknowledgeBackup(
                    server(ctx),
                    label,
                    ctx.getSource().getEntity() != null ? ctx.getSource().getEntity().getUUID() : null
            );
            ctx.getSource().sendSuccess(() -> Component.literal("Backup acknowledged: " + label), true);
            return 1;
        });
    }

    /**
     * Catches both {@link Exception} and {@link LinkageError} (incl. {@link NoClassDefFoundError}).
     * Uncaught Errors escape Brigadier into the server tick loop and crash the integrated server.
     */
    private static int guard(CommandContext<CommandSourceStack> ctx, String action, CommandBody body) {
        try {
            return body.run();
        } catch (Exception | LinkageError ex) {
            ResourceUnifierMod.LOGGER.error("Migration command '{}' failed", action, ex);
            String detail = ex.getMessage();
            if (detail == null || detail.isBlank()) {
                detail = ex.getClass().getSimpleName();
            } else {
                detail = ex.getClass().getSimpleName() + ": " + detail;
            }
            return fail(ctx, "Failed " + action + ": " + detail);
        }
    }

    @FunctionalInterface
    private interface CommandBody {
        int run() throws Exception;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String message) {
        ctx.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static void sendPlan(CommandContext<CommandSourceStack> ctx, MigrationPlan plan) {
        ctx.getSource().sendSuccess(
                () -> Component.literal("Migration plan created: chunks=" + plan.chunkCount()
                        + " hash=" + plan.mappingHash().substring(0, 8) + "..."),
                true
        );
    }

    private static MigrationEngine engine(CommandContext<CommandSourceStack> ctx) {
        return MigrationServices.engine();
    }

    private static MinecraftServer server(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getServer();
    }
}
