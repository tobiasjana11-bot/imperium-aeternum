package com.imperium.aeternum.combat;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

/**
 * 3D Flying Item Projectile for Roman Pilum (9.0f dmg) & Germanic Francisca (8.0f dmg).
 * Renders the authentic thrown weapon item via FlyingItemEntityRenderer and disables enemy shields for 100 ticks on impact!
 */
public class PilumProjectileEntity extends ThrownItemEntity {
    public PilumProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public PilumProjectileEntity(World world, LivingEntity owner, ItemStack stack) {
        super(CombatContent.PILUM_PROJECTILE, owner, world, stack);
    }

    public PilumProjectileEntity(World world, double x, double y, double z, ItemStack stack) {
        super(CombatContent.PILUM_PROJECTILE, x, y, z, world, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.PILUM;
    }

    @Override
    protected double getGravity() {
        return 0.045;
    }

    public boolean isFrancisca() {
        return this.getStack().isOf(ModItems.FRANCISCA);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        Entity hit = entityHitResult.getEntity();
        Entity owner = this.getOwner();
        float damage = isFrancisca() ? 8.0f : 9.0f;

        // Historical Pilum bend / Francisca shield-hook: disable active shields for 100 ticks BEFORE/ON damage!
        if (hit instanceof LivingEntity livingTarget) {
            disableTargetShields(serverWorld, livingTarget);
        }

        hit.damage(serverWorld, this.getDamageSources().thrown(this, owner != null ? owner : this), damage);

        serverWorld.playSound(
                null,
                hit.getX(), hit.getY(), hit.getZ(),
                ModSounds.GLADIUS_CLASH,
                SoundCategory.PLAYERS,
                1.0f,
                isFrancisca() ? 0.92f : 1.08f
        );
        serverWorld.spawnParticles(
                ParticleTypes.CRIT,
                hit.getX(), hit.getBodyY(0.6), hit.getZ(),
                12, 0.25, 0.25, 0.25, 0.15
        );
    }

    private void disableTargetShields(ServerWorld world, LivingEntity target) {
        boolean wasBlocking = target.isBlocking();
        if (target instanceof PlayerEntity player) {
            // Put 100-tick cooldown on vanilla Shield and all Imperium historical shields
            player.getItemCooldownManager().set(new ItemStack(Items.SHIELD), 100);
            player.getItemCooldownManager().set(new ItemStack(ModItems.SCUTUM), 100);
            player.getItemCooldownManager().set(new ItemStack(ModItems.PUNIC_SHIELD), 100);
            player.getItemCooldownManager().set(new ItemStack(ModItems.HOPLITE_ASPIS), 100);
            if (!player.getMainHandStack().isEmpty() && player.getMainHandStack().getItem() instanceof ShieldItem) {
                player.getItemCooldownManager().set(player.getMainHandStack(), 100);
            }
            if (!player.getOffHandStack().isEmpty() && player.getOffHandStack().getItem() instanceof ShieldItem) {
                player.getItemCooldownManager().set(player.getOffHandStack(), 100);
            }
        }
        if (wasBlocking || target.getActiveItem().getItem() instanceof ShieldItem) {
            target.clearActiveItem();
            world.playSound(
                    null,
                    target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ITEM_SHIELD_BREAK,
                    SoundCategory.PLAYERS,
                    1.0f,
                    0.9f
            );
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_HIT_GROUND,
                    SoundCategory.PLAYERS,
                    0.85f,
                    1.1f
            );
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            ItemStack particleStack = this.getStack().isEmpty() ? new ItemStack(getDefaultItem()) : this.getStack();
            serverWorld.spawnParticles(
                    new ItemStackParticleEffect(ParticleTypes.ITEM, particleStack),
                    this.getX(), this.getY(), this.getZ(),
                    6, 0.12, 0.12, 0.12, 0.05
            );
            this.discard();
        }
    }
}
