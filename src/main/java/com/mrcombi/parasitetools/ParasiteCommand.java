package com.mrcombi.parasitetools;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Debug/test command, OP only (permission level 2):
 *   /parasite add <dark|nether|total|deep|rare|logs> <amount>
 * adds use to the held parasite tool through the real progression
 * path, so variant locking and stage-ups behave exactly as in play.
 *   /parasite seed   gives a Parasite Seed
 */
public final class ParasiteCommand {
    private ParasiteCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("parasite")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("seed").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    player.getInventory().add(new ItemStack(ParasiteTools.PARASITE_SEED.get()));
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            "command.parasite_tools.seed"), false);
                    return 1;
                }))
                .then(Commands.literal("add")
                        .then(Commands.argument("counter", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (String c : new String[]{"dark", "nether", "total",
                                            "deep", "rare", "logs"}) builder.suggest(c);
                                    return builder.buildFuture();
                                })
                                .then(Commands.argument("amount",
                                                IntegerArgumentType.integer(1, 10000))
                                        .executes(ctx -> {
                                            ServerPlayer player =
                                                    ctx.getSource().getPlayerOrException();
                                            ItemStack held = player.getMainHandItem();
                                            if (ParasiteLogic.stateOf(held) == null) {
                                                ctx.getSource().sendFailure(Component.translatable(
                                                        "command.parasite_tools.not_parasite"));
                                                return 0;
                                            }
                                            ParasiteLogic.addUse(player, held,
                                                    StringArgumentType.getString(ctx, "counter"),
                                                    IntegerArgumentType.getInteger(ctx, "amount"));
                                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                                    "command.parasite_tools.added"), false);
                                            return 1;
                                        })))));
    }
}
