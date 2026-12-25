package com.imperium.aeternum.network;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21.4 CustomPayload networking for Cursus Honorum talent sync & Codex Imperii book GUI.
 */
public final class ImperiumNetworking {

    public record SyncTalentPayload(int gloria, int spentPoints, List<String> unlocked, boolean openGui) implements CustomPayload {
        public static final Id<SyncTalentPayload> ID = new Id<>(ImperiumMod.id("sync_talent"));
        public static final PacketCodec<RegistryByteBuf, SyncTalentPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, SyncTalentPayload::gloria,
                PacketCodecs.VAR_INT, SyncTalentPayload::spentPoints,
                PacketCodecs.STRING.collect(PacketCodecs.toList()), SyncTalentPayload::unlocked,
                PacketCodecs.BOOLEAN, SyncTalentPayload::openGui,
                SyncTalentPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record UnlockTalentPayload(String talentId) implements CustomPayload {
        public static final Id<UnlockTalentPayload> ID = new Id<>(ImperiumMod.id("unlock_talent"));
        public static final PacketCodec<RegistryByteBuf, UnlockTalentPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, UnlockTalentPayload::talentId,
                UnlockTalentPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record RequestSyncPayload(boolean openGui) implements CustomPayload {
        public static final Id<RequestSyncPayload> ID = new Id<>(ImperiumMod.id("request_sync"));
        public static final PacketCodec<RegistryByteBuf, RequestSyncPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOLEAN, RequestSyncPayload::openGui,
                RequestSyncPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenCodexPayload(boolean open) implements CustomPayload {
        public static final Id<OpenCodexPayload> ID = new Id<>(ImperiumMod.id("open_codex"));
        public static final PacketCodec<RegistryByteBuf, OpenCodexPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOLEAN, OpenCodexPayload::open,
                OpenCodexPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CycleCohortCommandPayload(boolean cycle) implements CustomPayload {
        public static final Id<CycleCohortCommandPayload> ID = new Id<>(ImperiumMod.id("cycle_cohort_cmd"));
        public static final PacketCodec<RegistryByteBuf, CycleCohortCommandPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOLEAN, CycleCohortCommandPayload::cycle,
                CycleCohortCommandPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(SyncTalentPayload.ID, SyncTalentPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenCodexPayload.ID, OpenCodexPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UnlockTalentPayload.ID, UnlockTalentPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestSyncPayload.ID, RequestSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CycleCohortCommandPayload.ID, CycleCohortCommandPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UnlockTalentPayload.ID, (payload, context) ->
                context.server().execute(() -> TalentManager.tryUnlock(context.player(), payload.talentId())));

        ServerPlayNetworking.registerGlobalReceiver(RequestSyncPayload.ID, (payload, context) ->
                context.server().execute(() -> syncTalentData(context.player(), payload.openGui())));

        ServerPlayNetworking.registerGlobalReceiver(CycleCohortCommandPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    com.imperium.aeternum.diplomacy.CohortManager.cycleCommand(context.player());
                    com.imperium.aeternum.quest.QuestManager.recordProgress(context.player(), com.imperium.aeternum.quest.QuestObjectiveType.RECRUIT_OR_COMMAND_COHORT, 1, "cohort");
                    com.imperium.aeternum.quest.QuestManager.recordProgress(context.player(), com.imperium.aeternum.quest.QuestObjectiveType.USE_TESTUDO, 1, "cohort");
                }));
    }

    public static void syncTalentData(ServerPlayerEntity player, boolean openGui) {
        CursusHonorumData data = TalentManager.get(player);
        ServerPlayNetworking.send(player, new SyncTalentPayload(
                data.getGloria(),
                data.getSpentPoints(),
                new ArrayList<>(data.getUnlockedTalents()),
                openGui
        ));
    }

    public static void openCodexGui(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new OpenCodexPayload(true));
    }
}
