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
 * Retiarius Gladiator Net (Rete) — ensnares nearby foes in front of the player with heavy Slowness & Weakness.
 */
public class ReteItem extends Item {
    public ReteItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient) {
            Box box = user.getBoundingBox().expand(5.5);
            int caught = 0;
            for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box, e -> e != user && !(e instanceof PlayerEntity))) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 4));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1));
                caught++;
            }
            user.playSound(SoundEvents.ENTITY_FISHING_BOBBER_THROW, 1.0f, 0.8f);
            user.sendMessage(Text.literal(caught > 0
                    ? "🕸️ Rete geworfen! " + caught + " Gegner im Gladiatoren-Netz gefangen!"
                    : "🕸️ Rete geworfen — kein Gegner in Reichweite.").formatted(Formatting.AQUA), true);
            user.getItemCooldownManager().set(user.getStackInHand(hand), 140);
        }
        return ActionResult.SUCCESS;
    }
}
