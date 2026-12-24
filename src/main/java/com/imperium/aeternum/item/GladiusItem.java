package com.imperium.aeternum.item;

import com.imperium.aeternum.registry.ModItems;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;

/**
 * Roman Gladius (and legendary Primus Palus Gladius):
 * Grants a rapid Roman Shield-Combo bonus when wielded alongside a Scutum in the offhand.
 */
public class GladiusItem extends SwordItem {
    private final boolean legendary;

    public GladiusItem(ToolMaterial material, float attackDamage, float attackSpeed, boolean legendary, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
        this.legendary = legendary;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getOffHandStack().isOf(ModItems.SCUTUM)) {
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 0, true, false));
            target.damage(attacker.getWorld() instanceof net.minecraft.server.world.ServerWorld sw ? sw : null,
                    attacker.getDamageSources().mobAttack(attacker), legendary ? 3.5f : 1.5f);
            attacker.getWorld().playSound(null, attacker.getBlockPos(), com.imperium.aeternum.registry.ModSounds.GLADIUS_CLASH,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.85f, 1.0f);
        }
        if (legendary) {
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 80, 0, true, false));
        }
        return super.postHit(stack, target, attacker);
    }
}
