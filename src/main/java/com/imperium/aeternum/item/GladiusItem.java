package com.imperium.aeternum.item;

import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;

/**
 * Roman Gladius (and legendary Primus Palus Gladius):
 * Grants a rapid Ancient Shield-Combo bonus when wielded alongside Scutum, Punic Shield, OR Hoplite Aspis in the offhand!
 */
public class GladiusItem extends SwordItem {
    private final boolean legendary;

    public GladiusItem(ToolMaterial material, float attackDamage, float attackSpeed, boolean legendary, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
        this.legendary = legendary;
    }

    public static boolean isAncientComboShield(ItemStack offhand) {
        return offhand.isOf(ModItems.SCUTUM)
                || offhand.isOf(ModItems.PUNIC_SHIELD)
                || offhand.isOf(ModItems.HOPLITE_ASPIS);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (isAncientComboShield(attacker.getOffHandStack())) {
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 0, true, false));
            if (attacker.getWorld() instanceof ServerWorld serverWorld) {
                target.damage(
                        serverWorld,
                        attacker.getDamageSources().mobAttack(attacker),
                        legendary ? 3.5f : 1.5f
                );
            }
            attacker.getWorld().playSound(
                    null,
                    attacker.getBlockPos(),
                    ModSounds.GLADIUS_CLASH,
                    SoundCategory.PLAYERS,
                    0.85f,
                    1.0f
            );
        }
        if (legendary) {
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 80, 0, true, false));
        }
        return super.postHit(stack, target, attacker);
    }
}
