package com.imperium.aeternum.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.world.World;

import java.util.List;

/**
 * Composite Parthian Horseback Recurve Bow (Parthischer Kompositbogen):
 * - 25% faster draw speed than a standard wooden bow.
 * - High arrow velocity (3.45f; 3.8f during a mounted "Parthian Shot" from horseback, Quadriga, or War Elephant!).
 */
public class ParthianBowItem extends BowItem {
    public ParthianBowItem(Settings settings) {
        super(settings);
    }

    public static float getFastPullProgress(int useTicks) {
        float f = (float) useTicks / 16.0f;
        f = (f * f + f * 2.0f) / 3.0f;
        return Math.min(1.0f, f);
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof PlayerEntity player)) {
            return false;
        }
        ItemStack projectileType = player.getProjectileType(stack);
        if (projectileType.isEmpty()) {
            return false;
        }

        int useTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;
        float pullProgress = getFastPullProgress(useTicks);
        if (pullProgress < 0.1f) {
            return false;
        }

        List<ItemStack> projectiles = load(stack, projectileType, player);
        if (world instanceof ServerWorld serverWorld && !projectiles.isEmpty()) {
            boolean mountedParthianShot = player.hasVehicle();
            float speedMultiplier = mountedParthianShot ? 3.8f : 3.45f;
            this.shootAll(
                    serverWorld,
                    player,
                    player.getActiveHand(),
                    stack,
                    projectiles,
                    pullProgress * speedMultiplier,
                    mountedParthianShot ? 0.65f : 0.85f,
                    pullProgress >= 0.95f,
                    null
            );
            if (mountedParthianShot && pullProgress >= 0.85f) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, true, false));
            }
        }

        world.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.ENTITY_ARROW_SHOOT,
                SoundCategory.PLAYERS,
                1.0f,
                1.05f / (world.getRandom().nextFloat() * 0.4f + 1.2f) + pullProgress * 0.55f
        );
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        return true;
    }

    @Override
    public int getRange() {
        return 20;
    }
}
