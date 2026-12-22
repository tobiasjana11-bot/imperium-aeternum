package com.imperium.aeternum;

import com.imperium.aeternum.arena.ArenaWaveManager;
import com.imperium.aeternum.command.ImperiumCommands;
import com.imperium.aeternum.network.ImperiumNetworking;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModEntities;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import com.imperium.aeternum.villager.ModVillagers;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ImperiumMod implements ModInitializer {
    public static final String MOD_ID = "imperium";
    public static final Logger LOGGER = LoggerFactory.getLogger("IMPERIUM: AETERNUM");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("IMPERIUM: AETERNUM — Initializing AAA Ancient Rome Expansion for Minecraft 1.21.4 (Fabric)!");

        ModBlocks.initialize();
        ModItems.initialize();
        ModEntities.initialize();
        ModItems.registerSpawnEggs();
        ModVillagers.initialize();
        ImperiumNetworking.registerPayloads();
        ImperiumCommands.initialize();

        ServerTickEvents.END_SERVER_TICK.register(ArenaWaveManager::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            TalentManager.applyAttributes(player, TalentManager.get(player));
            ImperiumNetworking.syncTalentData(player, false);
            if (!player.getInventory().contains(new ItemStack(ModItems.CODEX_IMPERII)) && TalentManager.get(player).getGloria() == 0) {
                player.getInventory().offerOrDrop(new ItemStack(ModItems.CODEX_IMPERII));
            }
        });

        LOGGER.info("IMPERIUM: AETERNUM — Ready! 10 Factions, 13 Biomes, Amphitheater Arena, 3D GeckoLib Bosses & Cursus Honorum loaded.");
    }
}
