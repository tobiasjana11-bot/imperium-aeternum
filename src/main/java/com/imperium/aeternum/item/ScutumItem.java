package com.imperium.aeternum.item;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Roman Scutum / Punic Shield / Hoplite Aspis.
 * - Normal Right-Click (Hold): Raises shield in 1.21.4 blocking stance (`using_item` -> `*_blocking` model).
 * - Sneak + Right-Click: Activates TESTUDO (Shield-Wall) stance (Resistance II + Absorption) AND raises shield!
 */
public class ScutumItem extends ShieldItem {
    public ScutumItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking() && !user.getItemCooldownManager().isCoolingDown(stack)) {
            if (!world.isClient) {
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 120, 1));
                user.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 120, 0));
                user.playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.85f);
                user.sendMessage(Text.literal("🛡️ TESTUDO! Schildwall aktiviert!").formatted(Formatting.GOLD), true);
                if (user instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                    com.imperium.aeternum.quest.QuestManager.recordProgress(sp, com.imperium.aeternum.quest.QuestObjectiveType.USE_TESTUDO, 1, "scutum");
                }
            }
            user.setCurrentHand(hand);
            return ActionResult.CONSUME;
        }
        return super.use(world, user, hand);
    }
}
