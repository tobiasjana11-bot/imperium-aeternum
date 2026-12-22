package com.imperium.aeternum.block;

import com.imperium.aeternum.arena.AmphitheaterGenerator;
import com.imperium.aeternum.arena.ArenaWaveManager;
import com.imperium.aeternum.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Ara Arenae — Central Amphitheater Boss Arena Altar.
 * - Right-click with Bronze/Silver/Gold Gladiator Edict: starts a 5-wave Gladiator Boss encounter!
 * - Sneak + Right-click with empty hand: builds a monumental procedural Roman Amphitheater around this altar!
 */
public class ArenaAltarBlock extends Block {
    public ArenaAltarBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.PASS;
        }

        ItemStack held = player.getStackInHand(Hand.MAIN_HAND);

        if (player.isSneaking() && held.isEmpty()) {
            AmphitheaterGenerator.buildAmphitheater(serverWorld, pos);
            serverPlayer.sendMessage(Text.literal("🏛️ Ein monumentales Römisches Amphitheater wurde rund um die Ara Arenae errichtet!").formatted(Formatting.GOLD), false);
            return ActionResult.SUCCESS;
        }

        int tier = 0;
        if (held.isOf(ModItems.EDICT_BRONZE)) tier = 1;
        else if (held.isOf(ModItems.EDICT_SILVER)) tier = 2;
        else if (held.isOf(ModItems.EDICT_GOLD)) tier = 3;

        if (tier > 0) {
            if (ArenaWaveManager.startArena(serverWorld, pos, serverPlayer, tier)) {
                if (!player.isCreative()) {
                    held.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }

        serverPlayer.sendMessage(Text.literal("⚔️ Ara Arenae: Nutze ein Bronze-, Silber- oder Gold-Gladiatoren-Edikt, um 5 Arena-Wellen zu starten! (Schleichen + leere Hand = Amphitheater errichten)").formatted(Formatting.YELLOW), false);
        return ActionResult.SUCCESS;
    }
}
