package com.imperium.aeternum.item;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ShieldItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Roman Scutum / Punic Shield / Hoplite Aspis.
 * Sneak + Right-Click activates the Roman TESTUDO (Shield-Wall) stance (Resistance II + Absorption).
 */
public class ScutumItem extends ShieldItem {
    public ScutumItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user.isSneaking() && !user.getItemCooldownManager().isCoolingDown(user.getStackInHand(hand))) {
            if (!world.isClient) {
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 1));
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 120, 0));
                user.getItemCooldownManager().set(user.getStackInHand(hand), 240);
                user.playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.85f);
                user.sendMessage(Text.literal("🛡️ TESTUDO! Schildwall aktiviert!").formatted(Formatting.GOLD), true);
            }
            return ActionResult.SUCCESS;
        }
        return super.use(world, user, hand);
    }
}
