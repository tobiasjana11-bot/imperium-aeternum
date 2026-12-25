package com.imperium.aeternum.combat;

import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.entity.FactionWarriorEntity;
import com.imperium.aeternum.entity.WarElephantEntity;
import com.imperium.aeternum.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

/**
 * Golden Roman Legionary Eagle Standard (Aquila Legionsadler):
 * - Passive Aura: While held in Main Hand OR Offhand, grants Strength I + Resistance I to the bearer
 *   and all allied players, SPQR legionaries, and tamed mounts within a 16-block radius!
 * - Active Rally (Right-Click): Sounds the Triumph Fanfare and inspires allies with Regeneration I + Speed I.
 */
public class AquilaStandardItem extends Item {
    public static final double AURA_RADIUS = 16.0;

    public AquilaStandardItem(Settings settings) {
        super(settings);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        if (world.isClient || !(entity instanceof LivingEntity bearer)) {
            return;
        }
        boolean heldInHands = bearer.getMainHandStack() == stack || bearer.getOffHandStack() == stack;
        if (!heldInHands || world.getTime() % 20L != 0L) {
            return;
        }
        applyLegionAura(world, bearer, false);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            applyLegionAura(world, user, true);
            serverWorld.playSound(
                    null,
                    user.getBlockPos(),
                    ModSounds.TRIUMPH_FANFARE,
                    SoundCategory.PLAYERS,
                    1.6f,
                    1.0f
            );
            serverWorld.spawnParticles(
                    ParticleTypes.FLAME,
                    user.getX(), user.getBodyY(0.85), user.getZ(),
                    24, 0.8, 0.6, 0.8, 0.04
            );
            user.sendMessage(Text.translatable("message.imperium.aquila_rally").formatted(Formatting.GOLD, Formatting.BOLD), true);
            user.getItemCooldownManager().set(stack, 300);
        }
        return ActionResult.SUCCESS;
    }

    public static void applyLegionAura(World world, LivingEntity bearer, boolean activeRally) {
        Box box = bearer.getBoundingBox().expand(AURA_RADIUS);
        List<LivingEntity> allies = world.getEntitiesByClass(
                LivingEntity.class,
                box,
                candidate -> candidate.isAlive()
                        && candidate.squaredDistanceTo(bearer) <= (AURA_RADIUS * AURA_RADIUS)
                        && isAlliedWithBearer(bearer, candidate)
        );

        int duration = activeRally ? 200 : 65;
        for (LivingEntity ally : allies) {
            ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, duration, 0, true, activeRally, true));
            ally.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, duration, 0, true, activeRally, true));
            if (activeRally) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 0, false, true, true));
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 0, false, true, true));
            }
        }
    }

    private static boolean isAlliedWithBearer(LivingEntity bearer, LivingEntity candidate) {
        if (candidate == bearer || candidate.isTeammate(bearer)) {
            return true;
        }
        if (bearer instanceof PlayerEntity player) {
            if (candidate instanceof PlayerEntity) {
                return true;
            }
            if (candidate instanceof FactionWarriorEntity warrior) {
                return warrior.getFaction() == Faction.SPQR || warrior.getFaction().friendlyToPlayerByDefault;
            }
            if (candidate instanceof WarElephantEntity elephant) {
                return elephant.isTamed() && (player.getUuid().equals(elephant.getOwnerUuid()) || !elephant.isHostileBossMode());
            }
            if (candidate instanceof QuadrigaEntity) {
                return true;
            }
        } else if (bearer instanceof FactionWarriorEntity bearerWarrior && candidate instanceof FactionWarriorEntity otherWarrior) {
            return !bearerWarrior.getFaction().isHostileTo(otherWarrior.getFaction());
        }
        return false;
    }
}
