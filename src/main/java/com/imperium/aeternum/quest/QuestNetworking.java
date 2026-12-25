package com.imperium.aeternum.quest;

import com.imperium.aeternum.ImperiumMod;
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
 * 1.21.4 CustomPayload networking for WoW-style Quest Log sync & actions.
 */
public final class QuestNetworking {
    public record QuestProgressEntry(String questId, int progress) {
        public static final PacketCodec<RegistryByteBuf, QuestProgressEntry> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, QuestProgressEntry::questId,
                PacketCodecs.VAR_INT, QuestProgressEntry::progress,
                QuestProgressEntry::new
        );
    }

    public record SyncQuestsPayload(List<QuestProgressEntry> active, List<String> completed, String trackedQuestId, boolean openGui) implements CustomPayload {
        public static final Id<SyncQuestsPayload> ID = new Id<>(ImperiumMod.id("sync_quests"));
        public static final PacketCodec<RegistryByteBuf, SyncQuestsPayload> CODEC = PacketCodec.tuple(
                QuestProgressEntry.CODEC.collect(PacketCodecs.toList()), SyncQuestsPayload::active,
                PacketCodecs.STRING.collect(PacketCodecs.toList()), SyncQuestsPayload::completed,
                PacketCodecs.STRING, SyncQuestsPayload::trackedQuestId,
                PacketCodecs.BOOLEAN, SyncQuestsPayload::openGui,
                SyncQuestsPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record QuestActionPayload(String action, String questId) implements CustomPayload {
        public static final Id<QuestActionPayload> ID = new Id<>(ImperiumMod.id("quest_action"));
        public static final PacketCodec<RegistryByteBuf, QuestActionPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, QuestActionPayload::action,
                PacketCodecs.STRING, QuestActionPayload::questId,
                QuestActionPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(SyncQuestsPayload.ID, SyncQuestsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(QuestActionPayload.ID, QuestActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(QuestActionPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayerEntity player = context.player();
                    switch (payload.action()) {
                        case "OPEN" -> {
                            QuestManager.recordProgress(player, QuestObjectiveType.OPEN_QUEST_OR_CODEX, 1, "quest_log");
                            syncQuests(player, true);
                        }
                        case "ACCEPT" -> QuestManager.acceptQuest(player, payload.questId());
                        case "CLAIM" -> QuestManager.claimReward(player, payload.questId());
                        case "TRACK" -> QuestManager.trackQuest(player, payload.questId());
                        default -> {}
                    }
                }));
    }

    public static void syncQuests(ServerPlayerEntity player, boolean openGui) {
        PlayerQuestData data = QuestManager.get(player);
        List<QuestProgressEntry> active = new ArrayList<>();
        for (var e : data.getActiveProgress().entrySet()) {
            active.add(new QuestProgressEntry(e.getKey(), e.getValue()));
        }
        ServerPlayNetworking.send(player, new SyncQuestsPayload(
                active,
                new ArrayList<>(data.getCompletedQuests()),
                data.getTrackedQuestId(),
                openGui
        ));
    }
}
