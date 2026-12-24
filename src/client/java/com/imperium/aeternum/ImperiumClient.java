package com.imperium.aeternum;

import com.imperium.aeternum.client.gui.CodexImperiiScreen;
import com.imperium.aeternum.client.gui.CursusHonorumScreen;
import com.imperium.aeternum.client.gui.ImperiumConfigScreen;
import com.imperium.aeternum.client.render.FactionWarriorRenderer;
import com.imperium.aeternum.client.render.PrimusPalusRenderer;
import com.imperium.aeternum.client.render.WarElephantRenderer;
import com.imperium.aeternum.network.ImperiumNetworking;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModEntities;
import com.imperium.aeternum.talent.CursusHonorumData;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;

public class ImperiumClient implements ClientModInitializer {
    private static KeyBinding openTalentKey;
    private static KeyBinding openConfigKey;
    private static final CursusHonorumData CLIENT_DATA = new CursusHonorumData();

    @Override
    public void onInitializeClient() {
        // Iris Shader & Vanilla Render Layers for Translucent Portal & 3D Sculpted Blocks
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ANTIQUITAS_PORTAL, RenderLayer.getTranslucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ROMAN_BRAZIER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.AMPHORA_BLOCK, RenderLayer.getCutout());

        // 3D GeckoLib Boss Renderers (with Iris-compatible AutoGlowingGeoLayer!)
        EntityRendererRegistry.register(ModEntities.WAR_ELEPHANT, WarElephantRenderer::new);
        EntityRendererRegistry.register(ModEntities.PRIMUS_PALUS, PrimusPalusRenderer::new);

        // 14 Faction Warrior & Arena Entity Renderers
        EntityRendererRegistry.register(ModEntities.ROMAN_LEGIONARY, ctx -> new FactionWarriorRenderer(ctx, "roman_legionary"));
        EntityRendererRegistry.register(ModEntities.ROMAN_CENTURION, ctx -> new FactionWarriorRenderer(ctx, "roman_centurion"));
        EntityRendererRegistry.register(ModEntities.GLADIATOR, ctx -> new FactionWarriorRenderer(ctx, "gladiator"));
        EntityRendererRegistry.register(ModEntities.PUNIC_SPEARMAN, ctx -> new FactionWarriorRenderer(ctx, "punic_spearman"));
        EntityRendererRegistry.register(ModEntities.GERMANIC_BERSERKER, ctx -> new FactionWarriorRenderer(ctx, "germanic_berserker"));
        EntityRendererRegistry.register(ModEntities.CELTIC_WARRIOR, ctx -> new FactionWarriorRenderer(ctx, "celtic_warrior"));
        EntityRendererRegistry.register(ModEntities.CELTIC_DRUID, ctx -> new FactionWarriorRenderer(ctx, "celtic_druid"));
        EntityRendererRegistry.register(ModEntities.PARTHIAN_CATAPHRACT, ctx -> new FactionWarriorRenderer(ctx, "parthian_cataphract"));
        EntityRendererRegistry.register(ModEntities.EGYPTIAN_GUARDIAN, ctx -> new FactionWarriorRenderer(ctx, "egyptian_guardian"));
        EntityRendererRegistry.register(ModEntities.GREEK_HOPLITE, ctx -> new FactionWarriorRenderer(ctx, "greek_hoplite"));
        EntityRendererRegistry.register(ModEntities.DACIAN_FALXMAN, ctx -> new FactionWarriorRenderer(ctx, "dacian_falxman"));
        EntityRendererRegistry.register(ModEntities.REBEL_LEGIONARY, ctx -> new FactionWarriorRenderer(ctx, "rebel_legionary"));
        EntityRendererRegistry.register(ModEntities.NUMIDIAN_SKIRMISHER, ctx -> new FactionWarriorRenderer(ctx, "numidian_skirmisher"));
        EntityRendererRegistry.register(ModEntities.ARENA_LION, ctx -> new FactionWarriorRenderer(ctx, "arena_lion"));

        // Keybind [K] -> Cursus Honorum Talent Tree; [O] -> Imperium Settings GUI
        openTalentKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imperium.cursus_honorum", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.imperium"));
        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imperium.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.imperium"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openTalentKey.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new ImperiumNetworking.RequestSyncPayload(true));
                }
            }
            while (openConfigKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new ImperiumConfigScreen(null));
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(ImperiumNetworking.SyncTalentPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    CLIENT_DATA.setGloria(payload.gloria());
                    CLIENT_DATA.setSpentPoints(payload.spentPoints());
                    CLIENT_DATA.loadUnlocked(new HashSet<>(payload.unlocked()));
                    MinecraftClient mc = context.client();
                    if (payload.openGui()) {
                        mc.setScreen(new CursusHonorumScreen(CLIENT_DATA));
                    } else if (mc.currentScreen instanceof CursusHonorumScreen screen) {
                        screen.updateData(CLIENT_DATA);
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(ImperiumNetworking.OpenCodexPayload.ID, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(new CodexImperiiScreen())));

        ImperiumMod.LOGGER.info("IMPERIUM: AETERNUM v1.2.0 — Client renderers, Book GUI, Config GUI [O] & Talent GUI [K] registered!");
    }
}
