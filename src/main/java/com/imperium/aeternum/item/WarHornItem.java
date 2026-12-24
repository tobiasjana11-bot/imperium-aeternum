package com.imperium.aeternum.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * Ancient War Horn (Carthage War Horn / Celtic Carnyx) — rallies nearby allies and empowers the wielder.
 */
public class WarHornItem extends Item {
    private final String battleCry;

    public WarHornItem(String battleCry, Settings settings) {
        super(settings);
        this.battleCry = battleCry;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient) {
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 240, 1));
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 240, 0));
            for (LivingEntity ally : world.getEntitiesByClass(LivingEntity.class, new Box(user.getBlockPos()).expand(14), e -> e instanceof PlayerEntity)) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 240, 0));
            }
            world.playSound(null, user.getBlockPos(), com.imperium.aeternum.registry.ModSounds.WAR_HORN,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.4f, 1.0f);
            user.sendMessage(Text.literal("📯 " + battleCry).formatted(Formatting.GOLD), true);
            user.getItemCooldownManager().set(user.getStackInHand(hand), 300);
        }
        return ActionResult.SUCCESS;
    }
}
