package com.imperium.aeternum.entity;

import com.imperium.aeternum.combat.PilumProjectileEntity;
import com.imperium.aeternum.registry.ModEntities;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * 3D GeckoLib Arena Champion Boss: Maximus, Primus Palus!
 *
 * 3 Choreographed Combat Phases:
 * - Phase 1 (100–60% HP): Golden Shield Parry Guard & 3D PilumProjectileEntity throws at distance > 6 blocks!
 * - Phase 2 (<60% HP): Rapid Gladiator Dash lunge + one-time call of 2 Arena Gladiators!
 * - Phase 3 (<30% HP): Imperator's Wrath — 20-tick Flame-Ring Telegraph + devastating AoE Heavy Slam + Anti-Boat Protection!
 */
public class PrimusPalusEntity extends HostileEntity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.primus_palus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.primus_palus.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.primus_palus.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.literal("⚔️ MAXIMUS — PRIMUS PALUS DER ARENA").formatted(Formatting.GOLD, Formatting.BOLD),
            BossBar.Color.RED, BossBar.Style.NOTCHED_10);

    private int currentPhase = 1;
    private int pilumCooldown = 60;
    private int parryCooldown = 80;
    private int parryActiveTicks = 0;

    private int dashCooldown = 65;
    private boolean summonedGladiators = false;

    private int wrathCooldown = 80;
    private int wrathTelegraphTicks = 0;

    public PrimusPalusEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 100;
    }

    public static DefaultAttributeContainer.Builder createBossAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 180.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 11.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.ARMOR, 12.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(EntityAttributes.STEP_HEIGHT, 1.1)
                .add(EntityAttributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0f));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit) {
            triggerAnim("attack_controller", "attack");
            world.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.HOSTILE, 1.1f, 1.0f);
        }
        return hit;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        // Phase 1+ Shield Parry Stance deflects 65% of direct weapon/projectile hits with metallic sparks!
        if (this.parryActiveTicks > 0 && source.getAttacker() != null) {
            world.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.HOSTILE, 1.2f, 1.25f);
            world.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getBodyY(0.65), this.getZ(), 10, 0.3, 0.3, 0.3, 0.15);
            amount *= 0.35f;
        }
        return super.damage(world, source, amount);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        float hpRatio = this.getHealth() / this.getMaxHealth();
        this.bossBar.setPercent(hpRatio);

        int newPhase = hpRatio < 0.30f ? 3 : (hpRatio < 0.60f ? 2 : 1);
        if (newPhase != this.currentPhase) {
            this.currentPhase = newPhase;
            onPhaseTransition(world, newPhase);
        }

        // Phase 2 (<60% HP): One-time reinforcement call of 2 Arena Gladiators!
        if (this.currentPhase >= 2 && !this.summonedGladiators) {
            this.summonedGladiators = true;
            summonArenaCohort(world);
        }

        // Anti-Boat Protection (prevents boat trapping cheese!)
        if (this.currentPhase >= 3 || this.hasVehicle()) {
            destroyNearbyBoats(world);
        }

        if (this.parryActiveTicks > 0) {
            this.parryActiveTicks--;
            if (this.age % 4 == 0) {
                world.spawnParticles(ParticleTypes.ENCHANTED_HIT, this.getX(), this.getBodyY(0.65), this.getZ(), 4, 0.35, 0.35, 0.35, 0.05);
            }
        } else if (this.parryCooldown > 0) {
            this.parryCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        double distSq = this.squaredDistanceTo(target);

        // --- Phase 1+: Shield Parry Window & Long-Range PilumProjectileEntity Throw (> 6 blocks) ---
        if (this.parryCooldown <= 0 && distSq <= 25.0 && this.wrathTelegraphTicks <= 0) {
            this.parryActiveTicks = 26;
            this.parryCooldown = 95;
            world.playSound(null, this.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 1.1f, 0.9f);
        }

        if (this.pilumCooldown > 0) {
            this.pilumCooldown--;
        }
        if (distSq > 36.0 && this.pilumCooldown <= 0 && this.canSee(target) && this.wrathTelegraphTicks <= 0) {
            throwPilumAtTarget(world, target);
            this.pilumCooldown = this.currentPhase >= 2 ? 60 : 80;
        }

        // --- Phase 2 (<60% HP): Fast Gladiator Dash ---
        if (this.currentPhase >= 2) {
            if (this.dashCooldown > 0) {
                this.dashCooldown--;
            }
            if (this.dashCooldown <= 0 && distSq >= 12.0 && distSq <= 144.0 && this.isOnGround() && this.wrathTelegraphTicks <= 0) {
                Vec3d dir = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
                if (dir.lengthSquared() > 1.0E-4) {
                    dir = dir.normalize();
                    this.setVelocity(dir.x * 1.25, 0.34, dir.z * 1.25);
                    this.velocityDirty = true;
                    this.dashCooldown = 68;
                    triggerAnim("attack_controller", "attack");
                    this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 50, 1, true, false));
                    world.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.HOSTILE, 1.3f, 1.15f);
                    world.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(), 10, 0.35, 0.15, 0.35, 0.06);
                }
            }
        }

        // --- Phase 3 (<30% HP): Imperator's Wrath (20-tick Flame-Ring Telegraph -> AoE Heavy Slam) ---
        if (this.currentPhase >= 3) {
            if (this.wrathTelegraphTicks > 0) {
                this.wrathTelegraphTicks--;
                double radius = 1.5 + (1.0 - this.wrathTelegraphTicks / 20.0) * 3.8;
                spawnFlameRing(world, radius);
                if (this.wrathTelegraphTicks == 0) {
                    executeImperatorsWrath(world);
                }
            } else {
                if (this.wrathCooldown > 0) {
                    this.wrathCooldown--;
                }
                if (this.wrathCooldown <= 0 && distSq <= 49.0) {
                    this.wrathTelegraphTicks = 20; // 20-Tick Flame-Ring Telegraph!
                    this.wrathCooldown = 85;
                    triggerAnim("attack_controller", "attack");
                    world.playSound(null, this.getBlockPos(), ModSounds.WAR_HORN, SoundCategory.HOSTILE, 1.5f, 1.2f);
                }
            }
        }
    }

    private void onPhaseTransition(ServerWorld world, int phase) {
        if (phase == 2) {
            this.bossBar.setColor(BossBar.Color.YELLOW);
            this.bossBar.setName(Text.literal("⚔️ MAXIMUS — PHASE II: GLADIATOREN-STURM!").formatted(Formatting.GOLD, Formatting.BOLD));
            world.playSound(null, this.getBlockPos(), ModSounds.ARENA_CROWD_ROAR, SoundCategory.HOSTILE, 1.8f, 1.05f);
        } else if (phase == 3) {
            this.bossBar.setColor(BossBar.Color.PURPLE);
            this.bossBar.setName(Text.literal("🔥 MAXIMUS — PHASE III: ZORN DES IMPERATORS!").formatted(Formatting.RED, Formatting.BOLD));
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 400, 0, true, true));
            world.playSound(null, this.getBlockPos(), ModSounds.TRIUMPH_FANFARE, SoundCategory.HOSTILE, 1.8f, 0.85f);
        }
    }

    private void throwPilumAtTarget(ServerWorld world, LivingEntity target) {
        triggerAnim("attack_controller", "attack");
        PilumProjectileEntity pilum = new PilumProjectileEntity(world, this, new ItemStack(ModItems.PILUM));
        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.45) - pilum.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        pilum.setVelocity(dx, dy + horiz * 0.16, dz, 2.05f, 1.5f);
        world.spawnEntity(pilum);
        world.playSound(null, this.getBlockPos(), SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.HOSTILE, 1.2f, 1.0f);
    }

    private void summonArenaCohort(ServerWorld world) {
        world.playSound(null, this.getBlockPos(), ModSounds.WAR_HORN, SoundCategory.HOSTILE, 1.7f, 1.05f);
        for (int i = 0; i < 2; i++) {
            double offsetAngle = this.getYaw() * (Math.PI / 180.0) + (i == 0 ? 1.3 : -1.3);
            BlockPos pos = BlockPos.ofFloored(
                    this.getX() + Math.cos(offsetAngle) * 2.5,
                    this.getY(),
                    this.getZ() + Math.sin(offsetAngle) * 2.5
            );
            FactionWarriorEntity gladiator = ModEntities.GLADIATOR.create(world, SpawnReason.MOB_SUMMONED);
            if (gladiator != null) {
                gladiator.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.getYaw(), 0.0f);
                gladiator.initialize(world, world.getLocalDifficulty(pos), SpawnReason.MOB_SUMMONED, null);
                if (this.getTarget() != null) {
                    gladiator.setTarget(this.getTarget());
                }
                world.spawnEntity(gladiator);
                world.spawnParticles(ParticleTypes.FLAME, gladiator.getX(), gladiator.getBodyY(0.5), gladiator.getZ(), 14, 0.35, 0.5, 0.35, 0.03);
            }
        }
    }

    private void spawnFlameRing(ServerWorld world, double radius) {
        int points = 20;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            world.spawnParticles(
                    ParticleTypes.FLAME,
                    this.getX() + Math.cos(angle) * radius,
                    this.getY() + 0.2,
                    this.getZ() + Math.sin(angle) * radius,
                    1, 0.04, 0.04, 0.04, 0.01
            );
        }
    }

    private void executeImperatorsWrath(ServerWorld world) {
        triggerAnim("attack_controller", "attack");
        world.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.HOSTILE, 1.8f, 0.72f);
        world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.2f, 0.95f);
        spawnFlameRing(world, 5.2);
        world.spawnParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 0.4, this.getZ(), 16, 1.5, 0.3, 1.5, 0.1);

        Box wrathBox = this.getBoundingBox().expand(5.5, 2.5, 5.5);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, wrathBox,
                e -> e != this && e.isAlive() && !(e instanceof FactionWarriorEntity fw && fw.getFaction() == Faction.ARENA))) {
            if (victim.squaredDistanceTo(this) <= 30.25) {
                victim.damage(world, this.getDamageSources().mobAttack(this), 13.5f);
                victim.setOnFireFor(3);
                Vec3d push = victim.getPos().subtract(this.getPos());
                Vec3d norm = push.lengthSquared() > 1.0E-4 ? push.normalize() : new Vec3d(0.0, 0.0, 1.0);
                victim.addVelocity(norm.x * 1.05, 0.52, norm.z * 1.05);
                victim.velocityDirty = true;
            }
        }
    }

    private void destroyNearbyBoats(ServerWorld world) {
        if (this.hasVehicle() && this.getVehicle() instanceof AbstractBoatEntity ridingBoat) {
            this.stopRiding();
            ridingBoat.discard();
        }
        List<AbstractBoatEntity> boats = world.getEntitiesByClass(
                AbstractBoatEntity.class,
                this.getBoundingBox().expand(1.2, 0.7, 1.2),
                Entity::isAlive
        );
        for (AbstractBoatEntity boat : boats) {
            world.spawnParticles(ParticleTypes.FLAME, boat.getX(), boat.getY() + 0.3, boat.getZ(), 10, 0.35, 0.2, 0.35, 0.04);
            world.playSound(null, boat.getBlockPos(), SoundEvents.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.HOSTILE, 1.1f, 0.9f);
            boat.discard();
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("SummonedGladiators", this.summonedGladiators);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.summonedGladiators = nbt.getBoolean("SummonedGladiators");
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        this.bossBar.clearPlayers();
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld sw) {
            this.dropStack(sw, new ItemStack(ModItems.PRIMUS_PALUS_GLADIUS));
            this.dropStack(sw, new ItemStack(ModItems.CORONA_AUREA));
            this.dropStack(sw, new ItemStack(ModItems.COIN_AUREUS, 4));
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player) {
                TalentManager.onPlayerKillEnemy(player, 200);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move_controller", 3, state ->
                state.isMoving() ? state.setAndContinue(WALK) : state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>(this, "attack_controller", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
