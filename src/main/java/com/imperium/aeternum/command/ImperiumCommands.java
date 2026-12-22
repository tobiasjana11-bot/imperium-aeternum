package com.imperium.aeternum.command;

import com.imperium.aeternum.arena.AmphitheaterGenerator;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentManager;
import com.imperium.aeternum.world.ImperiumDimension;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ImperiumCommands {
    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("imperium")
                        .then(CommandManager.literal("dimension")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    ImperiumDimension.toggleAntiquitasDimension(player);
                                    return 1;
                                }))
                        .then(CommandManager.literal("arena")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    AmphitheaterGenerator.buildAmphitheater(player.getServerWorld(), player.getBlockPos());
                                    player.sendMessage(Text.literal("🏛️ Monumentales Amphitheater an deiner Position erbaut!").formatted(Formatting.GOLD), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("gloria")
                                .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 10000))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            TalentManager.addGloria(player, amount);
                                            player.sendMessage(Text.literal("⭐ +" + amount + " Gloria-XP erhalten!").formatted(Formatting.GOLD), false);
                                            return 1;
                                        })))
                        .then(CommandManager.literal("rank")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    CursusHonorumData data = TalentManager.get(player);
                                    player.sendMessage(Text.literal("🏛️ Rang: " + data.getRank().title + " | Gloria: " + data.getGloria() + " | Talentpunkte: " + data.getAvailablePoints()).formatted(Formatting.GOLD), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("factions")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    player.sendMessage(Text.literal("⚔️ 10 Fraktionen: SPQR, Karthago, Germania, Gallia/Kelten, Parther, Ägypten, Hellas, Dacia, Bürgerkriegs-Rebellen, Numidien (+ Arena-Gladiatoren).").formatted(Formatting.YELLOW), false);
                                    return 1;
                                }))
                ));
    }
}
