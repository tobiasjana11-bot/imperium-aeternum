package com.imperium.aeternum.block;

import com.imperium.aeternum.world.ImperiumDimension;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Arcus Temporis Portal Block — stepping into it transports the player between
 * the Overworld and the Ancient World dimension (imperium:antiquitas).
 */
public class AntiquitasPortalBlock extends Block {
    public AntiquitasPortalBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClient && entity instanceof ServerPlayerEntity player && !player.hasPortalCooldown()) {
            player.resetPortalCooldown();
            ImperiumDimension.toggleAntiquitasDimension(player);
        }
    }
}
