package com.imperium.aeternum.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Throwable Roman Pilum / Germanic Francisca — launches a fast armor-piercing projectile on right-click.
 */
public class PilumItem extends Item {
    public PilumItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 0.9f, 1.1f);
        if (!world.isClient) {
            TridentEntity proj = new TridentEntity(world, user, stack.copyWithCount(1));
            proj.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, 2.3f, 1.0f);
            if (user.isCreative()) {
                proj.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
            }
            world.spawnEntity(proj);
            if (!user.isCreative()) {
                stack.decrement(1);
            }
        }
        user.incrementStat(Stats.USED.getOrCreateStat(this));
        user.getItemCooldownManager().set(stack, 18);
        return ActionResult.SUCCESS;
    }
}
