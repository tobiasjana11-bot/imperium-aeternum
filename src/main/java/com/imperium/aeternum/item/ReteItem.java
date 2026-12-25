package com.imperium.aeternum.item;

import com.imperium.aeternum.combat.ReteProjectileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Retiarius Gladiator Net (Rete) — launches a 3D ReteProjectileEntity in the player's aim direction,
 * ensnaring targets in a 2.5-block radius for 120 ticks with Slowness V + Weakness II.
 */
public class ReteItem extends Item {
    public ReteItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(
                null,
                user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_FISHING_BOBBER_THROW,
                SoundCategory.PLAYERS,
                1.0f,
                0.78f
        );
        if (!world.isClient) {
            ReteProjectileEntity netProj = new ReteProjectileEntity(world, user, stack.copyWithCount(1));
            netProj.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, 1.55f, 0.9f);
            world.spawnEntity(netProj);
        }
        user.incrementStat(Stats.USED.getOrCreateStat(this));
        user.getItemCooldownManager().set(stack, 120);
        return ActionResult.SUCCESS;
    }
}
