package com.imperium.aeternum.combat;

import com.imperium.aeternum.registry.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

/**
 * 3D Retiarius Gladiator Net Projectile (Rete):
 * Flies along the thrower's aim vector and ensnares foes in a 2.5-block radius for 120 ticks
 * with Slowness V (amplifier 4) + Weakness II (amplifier 1) + critical net burst particles.
 */
public class ReteProjectileEntity extends ThrownItemEntity {
    public ReteProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public ReteProjectileEntity(World world, LivingEntity owner, ItemStack stack) {
        super(CombatContent.RETE_PROJECTILE, owner, world, stack);
    }

    public ReteProjectileEntity(World world, double x, double y, double z, ItemStack stack) {
        super(CombatContent.RETE_PROJECTILE, x, y, z, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.RETE;
    }

    @Override
    protected double getGravity() {
        return 0.04;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient) {
            this.getWorld().addParticle(ParticleTypes.CRIT, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        Entity owner = this.getOwner();
        Box netBox = Box.of(hitResult.getPos(), 5.0, 5.0, 5.0); // 2.5-block radius around impact point
        List<LivingEntity> victims = serverWorld.getEntitiesByClass(
                LivingEntity.class,
                netBox,
                target -> target.isAlive()
                        && target != owner
                        && (owner == null || !target.isTeammate(owner))
                        && target.squaredDistanceTo(hitResult.getPos()) <= (2.5 * 2.5 + 1.5)
        );

        for (LivingEntity target : victims) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 4));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1));
            target.setVelocity(target.getVelocity().multiply(0.15, 0.5, 0.15));
            serverWorld.spawnParticles(
                    ParticleTypes.CRIT,
                    target.getX(), target.getBodyY(0.5), target.getZ(),
                    16, 0.45, 0.5, 0.45, 0.08
            );
            serverWorld.spawnParticles(
                    ParticleTypes.CLOUD,
                    target.getX(), target.getBodyY(0.35), target.getZ(),
                    8, 0.4, 0.3, 0.4, 0.02
            );
        }

        // Visual net lattice ring on impact
        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0 * i) / 16.0;
            serverWorld.spawnParticles(
                    ParticleTypes.CRIT,
                    hitResult.getPos().x + Math.cos(angle) * 2.0,
                    hitResult.getPos().y + 0.25,
                    hitResult.getPos().z + Math.sin(angle) * 2.0,
                    2, 0.05, 0.05, 0.05, 0.01
            );
        }

        serverWorld.playSound(
                null,
                hitResult.getPos().x, hitResult.getPos().y, hitResult.getPos().z,
                SoundEvents.BLOCK_COBWEB_PLACE,
                SoundCategory.PLAYERS,
                1.2f,
                0.85f
        );

        if (owner instanceof PlayerEntity player) {
            player.sendMessage(
                    Text.translatable(
                            victims.isEmpty() ? "message.imperium.rete_miss" : "message.imperium.rete_hit",
                            victims.size()
                    ).formatted(Formatting.AQUA),
                    true
            );
        }

        this.discard();
    }
}
