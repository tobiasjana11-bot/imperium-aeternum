package com.imperium.aeternum.item;

import com.imperium.aeternum.combat.PilumProjectileEntity;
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
 * Throwable Roman Pilum / Germanic Francisca — launches a 3D PilumProjectileEntity
 * that renders the true thrown weapon item and disables enemy shields for 100 ticks on hit!
 */
public class PilumItem extends Item {
    public PilumItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(
                null,
                user.getX(), user.getY(), user.getZ(),
                SoundEvents.ITEM_TRIDENT_THROW.value(),
                SoundCategory.PLAYERS,
                0.95f,
                1.08f
        );
        if (!world.isClient) {
            PilumProjectileEntity proj = new PilumProjectileEntity(world, user, stack.copyWithCount(1));
            proj.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, 2.35f, 0.85f);
            world.spawnEntity(proj);
            if (user instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                com.imperium.aeternum.quest.QuestManager.recordProgress(sp, com.imperium.aeternum.quest.QuestObjectiveType.THROW_PILUM, 1, "pilum");
            }
            if (!user.isCreative()) {
                stack.decrement(1);
            }
        }
        user.incrementStat(Stats.USED.getOrCreateStat(this));
        user.getItemCooldownManager().set(stack, 18);
        return ActionResult.SUCCESS;
    }
}
