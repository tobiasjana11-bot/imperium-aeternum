package com.imperium.aeternum.combat;

import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.entity.FactionWarriorEntity;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Quadruped 3D GeckoLib Colosseum Beast: Atlas / Numidian Arena Lion (Leo Arenae).
 * Note: EntityType registration stays in ModEntities.ARENA_LION (switched to ArenaLionEntity::new at Integration Gate).
 */
public class ArenaLionEntity extends HostileEntity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.arena_lion.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.arena_lion.walk");
    private static final RawAnimation LEAP = RawAnimation.begin().thenPlay("animation.arena_lion.leap");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.arena_lion.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int leapCooldown = 0;

    public ArenaLionEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 18;
    }

    public static DefaultAttributeContainer.Builder createLionAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 38.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 8.5)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.37)
                .add(EntityAttributes.ARMOR, 3.0)
                .add(EntityAttributes.ATTACK_KNOCKBACK, 1.15)
                .add(EntityAttributes.STEP_HEIGHT, 1.0)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new PounceAtTargetGoal(this, 0.44f));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.25, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.9));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 14.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, FactionWarriorEntity.class, 10, true, false,
                (target, world) -> target instanceof FactionWarriorEntity warrior && warrior.getFaction() != Faction.ARENA));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && this.isOnGround() && this.leapCooldown <= 0) {
            double distSq = this.squaredDistanceTo(target);
            if (distSq >= 12.25 && distSq <= 72.25) { // 3.5 to 8.5 blocks
                Vec3d dir = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
                if (dir.lengthSquared() > 1.0E-4) {
                    dir = dir.normalize().multiply(0.95).add(this.getVelocity().multiply(0.2));
                    this.setVelocity(dir.x, 0.44, dir.z);
                    this.velocityDirty = true;
                    this.leapCooldown = 55;
                    triggerAnim("action_controller", "leap");
                    world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 0.95f, 1.35f);
                    world.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.15, this.getZ(), 8, 0.35, 0.1, 0.35, 0.04);
                }
            }
        }
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit) {
            triggerAnim("action_controller", "attack");
            world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_POLAR_BEAR_WARNING, SoundCategory.HOSTILE, 1.0f, 1.15f);
            if (target instanceof LivingEntity living) {
                // Claw swipe bleed / stagger
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0), this);
                world.spawnParticles(ParticleTypes.CRIT, living.getX(), living.getBodyY(0.5), living.getZ(), 10, 0.3, 0.3, 0.3, 0.12);
            }
        }
        return hit;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
            this.dropStack(serverWorld, new ItemStack(Items.LEATHER, 1 + this.random.nextInt(2)));
            if (this.random.nextFloat() < 0.7f) {
                this.dropStack(serverWorld, new ItemStack(ModItems.COIN_DENARIUS, 1 + this.random.nextInt(2)));
            }
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player) {
                TalentManager.onPlayerKillEnemy(player, 35);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move_controller", 3, state ->
                state.isMoving() ? state.setAndContinue(WALK) : state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>(this, "action_controller", 2, state -> PlayState.STOP)
                .triggerableAnim("leap", LEAP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
