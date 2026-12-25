package com.imperium.aeternum.client.map;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.map.WorldMapNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Client initializer for Tabula Orbis: registers the [M] keybind, S2C map/discovery receivers,
 * and the ZoneBannerHudOverlay.
 */
public final class WorldMapClientInit {
    private static KeyBinding openWorldMapKey;
    private static WorldMapNetworking.SyncMapPayload lastMapPayload;

    private WorldMapClientInit() {}

    public static void initializeClient() {
        openWorldMapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imperium.world_map",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "key.categories.imperium"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openWorldMapKey.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new WorldMapNetworking.RequestMapPayload(true));
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(WorldMapNetworking.SyncMapPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    lastMapPayload = payload;
                    MinecraftClient mc = context.client();
                    if (payload.openGui()) {
                        mc.setScreen(new WorldMapScreen(payload));
                    } else if (mc.currentScreen instanceof WorldMapScreen screen) {
                        screen.updateData(payload);
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(WorldMapNetworking.ZoneDiscoveredPayload.ID, (payload, context) ->
                context.client().execute(() -> ZoneBannerHudOverlay.showDiscoveryBanner(
                        payload.zoneTitle(),
                        payload.zoneSubtitle(),
                        payload.gloriaAwarded(),
                        payload.discoveredCount(),
                        payload.totalRegions()
                )));

        HudRenderCallback.EVENT.register(new ZoneBannerHudOverlay());

        ImperiumMod.LOGGER.info("Tabula Orbis WorldMapClientInit registered ([M] World Map + Zone Discovery HUD).");
    }

    public static WorldMapNetworking.SyncMapPayload getLastMapPayload() {
        return lastMapPayload;
    }
}
