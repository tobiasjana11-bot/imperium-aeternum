package com.imperium.aeternum;

import com.imperium.aeternum.arena.ArenaWaveManager;
import com.imperium.aeternum.command.ImperiumCommands;
import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.network.ImperiumNetworking;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModEntities;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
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
        LOGGER.info("IMPERIUM: AETERNUM v1.2.0 Pro-Studio — Initializing for Minecraft 1.21.4 (Fabric)!");

        ImperiumConfig.load();
        ModSounds.initialize();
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
            if (ImperiumConfig.get().giveStarterCodex
                    && !player.getInventory().contains(new ItemStack(ModItems.CODEX_IMPERII))
                    && TalentManager.get(player).getGloria() == 0) {
                player.getInventory().offerOrDrop(new ItemStack(ModItems.CODEX_IMPERII));
            }
        });

        LOGGER.info("IMPERIUM: AETERNUM v1.2.0 Ready! 32x HD + Iris LabPBR 1.3 + 6 Custom .ogg Sounds + Book & Config GUIs + 8 Advancements.");
    }
}
