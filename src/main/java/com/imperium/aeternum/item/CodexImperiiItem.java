package com.imperium.aeternum.item;

import com.imperium.aeternum.network.ImperiumNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Codex Imperii — Opens the illustrated multi-page Roman Parchment Book GUI!
 */
public class CodexImperiiItem extends Item {
    public CodexImperiiItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient && user instanceof ServerPlayerEntity serverPlayer) {
            ImperiumNetworking.openCodexGui(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }
}
