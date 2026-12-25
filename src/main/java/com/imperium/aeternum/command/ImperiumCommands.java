package com.imperium.aeternum.command;

import com.imperium.aeternum.arena.AmphitheaterGenerator;
import com.imperium.aeternum.diplomacy.CohortManager;
import com.imperium.aeternum.diplomacy.DiplomacyData;
import com.imperium.aeternum.diplomacy.DiplomacyManager;
import com.imperium.aeternum.diplomacy.ReputationTier;
import com.imperium.aeternum.entity.Faction;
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
                                    player.sendMessage(Text.literal("🏛️ Rang: " + data.getRank().title + " | Gloria: " + data.getGloria() + " | Talentpunkte: " + data.getAvailablePoints() + " | Max. Kohorte: " + CohortManager.getMaxCohortSize(player)).formatted(Formatting.GOLD), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("reputation")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    DiplomacyData dip = DiplomacyManager.get(player);
                                    player.sendMessage(Text.literal("⚖️ FOEDUS & FAMA — Diplomatischer Ruf:").formatted(Formatting.GOLD, Formatting.BOLD), false);
                                    for (Faction f : Faction.values()) {
                                        if (f.isAlwaysHostileArena()) continue;
                                        int rep = dip.getReputation(f);
                                        ReputationTier tier = dip.getTier(f);
                                        Formatting col = tier.isHostile() ? Formatting.RED : (tier.isAllied() ? Formatting.GREEN : Formatting.YELLOW);
                                        player.sendMessage(Text.literal(" • " + f.displayName + ": " + tier.displayName + " (" + rep + ")").formatted(col), false);
                                    }
                                    return 1;
                                }))
                        .then(CommandManager.literal("cohort")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    CohortManager.cycleCommand(player);
                                    return 1;
                                }))
                        .then(CommandManager.literal("reset_talents")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    TalentManager.resetTalents(player);
                                    player.sendMessage(Text.literal("🔄 Alle Talentpunkte im Cursus Honorum wurden zurückgesetzt!").formatted(Formatting.GREEN), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("quests")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    com.imperium.aeternum.quest.QuestManager.recordProgress(player, com.imperium.aeternum.quest.QuestObjectiveType.OPEN_QUEST_OR_CODEX, 1, "command");
                                    com.imperium.aeternum.quest.QuestNetworking.syncQuests(player, true);
                                    return 1;
                                }))
                        .then(CommandManager.literal("map")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    com.imperium.aeternum.map.WorldMapNetworking.syncMap(player, true);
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
