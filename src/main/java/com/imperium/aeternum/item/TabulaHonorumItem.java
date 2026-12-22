package com.imperium.aeternum.item;

import com.imperium.aeternum.network.ImperiumNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Tabula Honorum — Opens the Cursus Honorum Roman Talent Tree GUI on the client.
 */
public class TabulaHonorumItem extends Item {
    public TabulaHonorumItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient && user instanceof ServerPlayerEntity serverPlayer) {
            ImperiumNetworking.syncTalentData(serverPlayer, true);
        }
        return ActionResult.SUCCESS;
    }
}
