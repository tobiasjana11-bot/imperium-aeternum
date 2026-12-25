package com.imperium.aeternum.client.quest;

import com.imperium.aeternum.quest.PlayerQuestData;
import com.imperium.aeternum.quest.QuestNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers [L] Quest Log keybind, S2C quest sync receiver, and the WoW-style HUD Quest Tracker.
 */
public final class QuestClientInit {
    public static final PlayerQuestData CLIENT_QUESTS = new PlayerQuestData();
    private static KeyBinding openQuestLogKey;

    public static void initializeClient() {
        openQuestLogKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imperium.quest_log", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.imperium"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openQuestLogKey.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new QuestNetworking.QuestActionPayload("OPEN", ""));
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(QuestNetworking.SyncQuestsPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    Map<String, Integer> active = new LinkedHashMap<>();
                    for (var entry : payload.active()) {
                        active.put(entry.questId(), entry.progress());
                    }
                    CLIENT_QUESTS.loadState(active, payload.completed(), payload.trackedQuestId());
                    MinecraftClient mc = context.client();
                    if (payload.openGui()) {
                        mc.setScreen(new QuestLogScreen(CLIENT_QUESTS));
                    } else if (mc.currentScreen instanceof QuestLogScreen screen) {
                        screen.updateData(CLIENT_QUESTS);
                    }
                }));

        HudRenderCallback.EVENT.register(new QuestHudOverlay());
    }
}
