package com.imperium.aeternum.entity;

import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 3D GeckoLib Boss & Tameable 3-Seat Howdah Battle Mount:
 * Carthaginian Armored War Elephant (Hannibals Gepanzerter Kriegselefant).
 *
 * - Hostile / Boss Mode (3 Choreographed Combat Phases):
 *   * Phase 1 (100–60% HP): Heavy armored tusk sweeps & upward hurl.
 *   * Phase 2 (<60% HP): Stampede Charge with 24-tick ground smoke/flame ring telegraph + ELEPHANT_TRUMPET!
 *   * Phase 3 (<30% HP): Earthshaker Stomp AoE shockwave every 90 ticks with 24-tick warning ring + Anti-Cheese Boat Crush!
 *
 * - Tameable & 3-Seater Howdah Mount (when not an active Arena Event Boss):
 *   * Right-Click with ModItems.DATES or ModItems.POMEGRANATE heals & tames the elephant (saves ownerUuid in NBT).
 *   * Owner steers via WASD (getControllingPassenger + travel); up to 3 total riders (Mahout driver + 2 Howdah warriors).
 *   * Jumping / Trumpeting triggers Terror Elephantorum (Weakness II + Slowness II on nearby enemies)!
 */
public class WarElephantEntity extends HostileEntity implements GeoEntity, JumpingMount, Tameable {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.war_elephant.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.war_elephant.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.war_elephant.attack");

    private static final TrackedData<Boolean> TAMED = DataTracker.registerData(WarElephantEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Optional<UUID>> OWNER_UUID = DataTracker.registerData(WarElephantEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Boolean> ARENA_BOSS = DataTracker.registerData(WarElephantEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.literal("🐘 Hannibals Gepanzerter Kriegselefant").formatted(Formatting.DARK_PURPLE, Formatting.BOLD),
            BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);

    // 3-Phase Boss Choreography Timers
    private int currentPhase = 1;
    private int chargeCooldown = 90;
    private int chargeTelegraphTicks = 0;
    private int activeChargeTicks = 0;
    private Vec3d chargeDirection = Vec3d.ZERO;

    private int stompCooldown = 90;
    private int stompTelegraphTicks = 0;

    // Taming & Mount State
    private int feedCount = 0;
    private int terrorCooldown = 0;
    private int clientJumpStrength = 0;

    public WarElephantEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 120;
    }

    public static DefaultAttributeContainer.Builder createElephantAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 240.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 13.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.ARMOR, 10.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.95)
                .add(EntityAttributes.ATTACK_KNOCKBACK, 2.5)
                .add(EntityAttributes.STEP_HEIGHT, 1.35)
                .add(EntityAttributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(TAMED, false);
        builder.add(OWNER_UUID, Optional.empty());
        builder.add(ARENA_BOSS, false);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        if (spawnReason == SpawnReason.EVENT) {
            this.setArenaBoss(true);
        }
        return data;
    }

    public boolean isTamed() {
        return this.dataTracker.get(TAMED);
    }

    public void setTamed(boolean tamed) {
        this.dataTracker.set(TAMED, tamed);
        if (tamed) {
            this.bossBar.setVisible(false);
            this.bossBar.clearPlayers();
            this.setPersistent();
        }
    }

    @Override
    public @Nullable UUID getOwnerUuid() {
        return this.dataTracker.get(OWNER_UUID).orElse(null);
    }

    public void setOwnerUuid(@Nullable UUID uuid) {
        this.dataTracker.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    public boolean isArenaBoss() {
        return this.dataTracker.get(ARENA_BOSS);
    }

    public void setArenaBoss(boolean arenaBoss) {
        this.dataTracker.set(ARENA_BOSS, arenaBoss);
    }

    public boolean isHostileBossMode() {
        return !isTamed() && (isArenaBoss() || this.getTarget() != null);
    }

    @Override
    public boolean cannotDespawn() {
        return isTamed() || isArenaBoss() || super.cannotDespawn();
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override
            public boolean canStart() {
                return !WarElephantEntity.this.hasControllingPassenger() && super.canStart();
            }
        });
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.7) {
            @Override
            public boolean canStart() {
                return !WarElephantEntity.this.hasControllingPassenger() && !WarElephantEntity.this.isTamed() && super.canStart();
            }
        });
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0f));

        this.targetSelector.add(1, new RevengeGoal(this) {
            @Override
            public boolean canStart() {
                if (WarElephantEntity.this.isTamed() && WarElephantEntity.this.getAttacker() != null
                        && WarElephantEntity.this.getAttacker().getUuid().equals(WarElephantEntity.this.getOwnerUuid())) {
                    return false;
                }
                return super.canStart();
            }
        });
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
                (target, world) -> !this.isTamed()));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false,
                (target, world) -> this.isTamed()
                        && target != this
                        && !(target instanceof WarElephantEntity e && e.isTamed())
                        && !(target instanceof FactionWarriorEntity fw && fw.getFaction() == Faction.SPQR)));
    }

    // -------------------------------------------------------------------------
    // Taming (Dates / Pomegranate) & 3-Seater Howdah Mount Interaction
    // -------------------------------------------------------------------------
    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        boolean isTamingFruit = stack.isOf(ModItems.DATES) || stack.isOf(ModItems.POMEGRANATE);

        // Cannot tame an active Colosseum Wave 5 Arena Boss
        if (!isArenaBoss() && isTamingFruit) {
            if (!isTamed() || this.getHealth() < this.getMaxHealth()) {
                if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    this.heal(25.0f);
                    serverWorld.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_EAT.value(), SoundCategory.NEUTRAL, 1.1f, 0.9f);

                    if (!isTamed()) {
                        this.feedCount++;
                        this.setTarget(null);
                        if (this.feedCount >= 3 || this.random.nextFloat() < 0.45f) {
                            this.setTamed(true);
                            this.setOwnerUuid(player.getUuid());
                            serverWorld.spawnParticles(ParticleTypes.HEART, this.getX(), this.getBodyY(0.85), this.getZ(), 18, 0.9, 0.6, 0.9, 0.05);
                            serverWorld.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.PLAYERS, 1.4f, 1.12f);
                            player.sendMessage(Text.translatable("message.imperium.elephant_tamed").formatted(Formatting.GOLD, Formatting.BOLD), true);
                        } else {
                            serverWorld.spawnParticles(ParticleTypes.SMOKE, this.getX(), this.getBodyY(0.85), this.getZ(), 10, 0.7, 0.5, 0.7, 0.03);
                        }
                    } else {
                        serverWorld.spawnParticles(ParticleTypes.HEART, this.getX(), this.getBodyY(0.85), this.getZ(), 8, 0.8, 0.5, 0.8, 0.04);
                    }
                }
                return ActionResult.SUCCESS;
            }
        }

        // Tamed 3-Seat Howdah Mount Interaction
        if (isTamed()) {
            boolean isOwner = player.getUuid().equals(this.getOwnerUuid()) || this.getOwnerUuid() == null;

            // Sneak + Right-Click by owner boards nearby allied SPQR warriors into open Howdah tower seats!
            if (isOwner && player.isSneaking() && stack.isEmpty()) {
                if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
                    int boarded = boardNearbyAlliedWarriors(serverWorld);
                    if (boarded > 0) {
                        player.sendMessage(Text.translatable("message.imperium.elephant_howdah_boarded", boarded).formatted(Formatting.GOLD), true);
                    } else {
                        triggerTerrorElephantorum(serverWorld, player);
                    }
                }
                return ActionResult.SUCCESS;
            }

            // Board the War Elephant (seat 0 = owner/driver; seats 1 & 2 = allied Howdah tower passengers!)
            if (!this.hasPassenger(player) && this.canAddPassenger(player)) {
                if (this.getPassengerList().isEmpty() && !isOwner) {
                    if (!this.getWorld().isClient) {
                        player.sendMessage(Text.translatable("message.imperium.elephant_not_owner").formatted(Formatting.RED), true);
                    }
                    return ActionResult.FAIL;
                }
                if (!this.getWorld().isClient) {
                    player.startRiding(this);
                }
                return ActionResult.SUCCESS;
            }
        }

        return super.interactMob(player, hand);
    }

    private int boardNearbyAlliedWarriors(ServerWorld world) {
        if (this.getPassengerList().size() >= 3) {
            return 0;
        }
        List<FactionWarriorEntity> allies = world.getEntitiesByClass(
                FactionWarriorEntity.class,
                this.getBoundingBox().expand(8.0),
                w -> w.isAlive() && !w.hasVehicle() && (w.getFaction() == Faction.SPQR || w.getFaction().friendlyToPlayerByDefault)
        );
        int count = 0;
        for (FactionWarriorEntity ally : allies) {
            if (this.getPassengerList().size() >= 3) {
                break;
            }
            if (ally.startRiding(this)) {
                count++;
            }
        }
        return count;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return isTamed() && this.getPassengerList().size() < 3;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        if (!isTamed()) {
            return null;
        }
        Entity first = this.getFirstPassenger();
        if (first instanceof PlayerEntity player && (this.getOwnerUuid() == null || player.getUuid().equals(this.getOwnerUuid()))) {
            return player;
        }
        return null;
    }

    @Override
    protected void tickControlled(PlayerEntity controllingPlayer, Vec3d movementInput) {
        super.tickControlled(controllingPlayer, movementInput);
        this.setRotation(controllingPlayer.getYaw(), controllingPlayer.getPitch() * 0.3f);
        this.prevYaw = this.bodyYaw = this.headYaw = this.getYaw();
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity controllingPlayer, Vec3d movementInput) {
        float strafe = controllingPlayer.sidewaysSpeed * 0.4f;
        float forward = controllingPlayer.forwardSpeed;
        if (forward < 0.0f) {
            forward *= 0.35f;
        }
        return new Vec3d(strafe, 0.0, forward);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity controllingPlayer) {
        return (float) this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED) * 1.15f;
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        int idx = this.getPassengerList().indexOf(passenger);
        // Seat 0: Mahout Driver on front armored neck; Seats 1 & 2: Warriors inside elevated Howdah Battle Tower!
        Vec3d local = switch (idx) {
            case 0 -> new Vec3d(0.0, 2.52, 0.85);
            case 1 -> new Vec3d(0.45, 3.12, -0.32);
            default -> new Vec3d(-0.45, 3.12, -0.32);
        };
        return local.rotateY(-this.getYaw() * ((float) Math.PI / 180.0f));
    }

    // -------------------------------------------------------------------------
    // JumpingMount & Terror Elephantorum (Trumpet Roar Fear Shockwave)
    // -------------------------------------------------------------------------
    @Override
    public void setJumpStrength(int strength) {
        this.clientJumpStrength = Math.max(0, Math.min(100, strength));
    }

    @Override
    public boolean canJump() {
        return isTamed() && this.isOnGround();
    }

    @Override
    public void startJumping(int height) {
        if (!isTamed()) {
            return;
        }
        if (this.isOnGround()) {
            double jumpVel = 0.42 + (Math.min(100, Math.max(0, height)) / 100.0) * 0.22;
            Vec3d vel = this.getVelocity();
            this.setVelocity(vel.x, jumpVel, vel.z);
            this.velocityDirty = true;
        }
        if (this.getWorld() instanceof ServerWorld serverWorld && this.terrorCooldown <= 0) {
            triggerTerrorElephantorum(serverWorld, this.getControllingPassenger());
        }
    }

    @Override
    public void stopJumping() {
        this.clientJumpStrength = 0;
    }

    public void triggerTerrorElephantorum(ServerWorld world, @Nullable LivingEntity rider) {
        if (this.terrorCooldown > 0) {
            return;
        }
        this.terrorCooldown = 80;
        triggerAnim("attack_controller", "attack");
        world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.PLAYERS, 1.8f, 0.92f);

        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0 * i) / 24.0;
            world.spawnParticles(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    this.getX() + Math.cos(angle) * 3.5,
                    this.getY() + 0.2,
                    this.getZ() + Math.sin(angle) * 3.5,
                    1, 0.1, 0.05, 0.1, 0.01
            );
        }

        Box area = this.getBoundingBox().expand(8.5, 3.5, 8.5);
        List<LivingEntity> foes = world.getEntitiesByClass(
                LivingEntity.class,
                area,
                e -> e.isAlive()
                        && e != this
                        && !this.hasPassenger(e)
                        && (rider == null || (e != rider && !e.isTeammate(rider)))
                        && !(e instanceof PlayerEntity p && p.getUuid().equals(this.getOwnerUuid()))
                        && !(e instanceof FactionWarriorEntity fw && fw.getFaction() == Faction.SPQR)
        );
        for (LivingEntity foe : foes) {
            foe.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 140, 1), this);
            foe.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 140, 1), this);
            Vec3d push = foe.getPos().subtract(this.getPos()).normalize().multiply(0.65);
            foe.addVelocity(push.x, 0.3, push.z);
            foe.velocityDirty = true;
        }
    }

    // -------------------------------------------------------------------------
    // 3-Phase Boss Combat Choreography
    // -------------------------------------------------------------------------
    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit && target instanceof LivingEntity living) {
            living.addVelocity(0.0, 0.55, 0.0);
            living.velocityDirty = true;
            triggerAnim("attack_controller", "attack");
            world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.HOSTILE, 1.6f, 0.95f);
        }
        return hit;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.terrorCooldown > 0) {
            this.terrorCooldown--;
        }

        if (isTamed()) {
            if (this.bossBar.isVisible()) {
                this.bossBar.setVisible(false);
                this.bossBar.clearPlayers();
            }
            return;
        }

        float hpRatio = this.getHealth() / this.getMaxHealth();
        int newPhase = hpRatio < 0.30f ? 3 : (hpRatio < 0.60f ? 2 : 1);
        if (newPhase != this.currentPhase) {
            this.currentPhase = newPhase;
            updateBossBarForPhase(world, newPhase);
        }

        boolean showBossBar = isArenaBoss() || this.getTarget() != null || hpRatio < 0.99f;
        this.bossBar.setVisible(showBossBar);
        this.bossBar.setPercent(hpRatio);

        LivingEntity target = this.getTarget();

        // Phase 3 (and Phase 2 charge): Anti-Cheese Boat Destruction on Contact!
        if (this.currentPhase >= 3 || this.activeChargeTicks > 0) {
            destroyContactBoats(world);
        }

        // --- Phase 2 & 3: Stampede Charge (24-tick Ground Ring Telegraph -> Unstoppable Charge) ---
        if (this.currentPhase >= 2) {
            if (this.chargeTelegraphTicks > 0) {
                this.chargeTelegraphTicks--;
                this.getNavigation().stop();
                spawnGroundRing(world, 3.2, ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.FLAME);
                if (this.chargeTelegraphTicks == 0) {
                    // Launch Stampede Charge!
                    this.activeChargeTicks = 18;
                    if (target != null && target.isAlive()) {
                        Vec3d d = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
                        if (d.lengthSquared() > 1.0E-4) {
                            this.chargeDirection = d.normalize();
                        }
                    }
                    world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.HOSTILE, 2.0f, 0.82f);
                    triggerAnim("attack_controller", "attack");
                }
            } else if (this.activeChargeTicks > 0) {
                this.activeChargeTicks--;
                this.setVelocity(this.chargeDirection.x * 1.15, this.getVelocity().y, this.chargeDirection.z * 1.15);
                this.velocityDirty = true;
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.15, this.getZ(), 5, 0.8, 0.1, 0.8, 0.03);
                for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, this.getBoundingBox().expand(0.9, 0.4, 0.9),
                        e -> e != this && e.isAlive() && !(e instanceof FactionWarriorEntity fw && fw.getFaction() == Faction.CARTHAGE))) {
                    if (victim.damage(world, this.getDamageSources().mobAttack(this), 15.0f)) {
                        victim.addVelocity(this.chargeDirection.x * 1.45, 0.55, this.chargeDirection.z * 1.45);
                        victim.velocityDirty = true;
                    }
                }
            } else if (target != null && target.isAlive()) {
                if (this.chargeCooldown > 0) {
                    this.chargeCooldown--;
                }
                double distSq = this.squaredDistanceTo(target);
                if (this.chargeCooldown <= 0 && distSq >= 16.0 && distSq <= 324.0 && this.stompTelegraphTicks <= 0) {
                    this.chargeTelegraphTicks = 24; // 24-Tick Telegraph!
                    this.chargeCooldown = 130;
                    Vec3d d = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
                    this.chargeDirection = d.lengthSquared() > 1.0E-4 ? d.normalize() : Vec3d.fromPolar(0.0f, this.getYaw());
                    world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.HOSTILE, 1.8f, 1.08f);
                }
            }
        }

        // --- Phase 3 (<30% HP): Earthshaker Stomp AoE Shockwave every 90 ticks with 24-tick Warning Ring! ---
        if (this.currentPhase >= 3 && target != null && target.isAlive()) {
            if (this.stompTelegraphTicks > 0) {
                this.stompTelegraphTicks--;
                double progress = 1.0 - (this.stompTelegraphTicks / 24.0);
                spawnGroundRing(world, 2.0 + progress * 4.5, ParticleTypes.FLAME, ParticleTypes.CAMPFIRE_COSY_SMOKE);
                if (this.stompTelegraphTicks == 0) {
                    executeEarthshakerStomp(world);
                }
            } else {
                if (this.stompCooldown > 0) {
                    this.stompCooldown--;
                }
                if (this.stompCooldown <= 0 && this.activeChargeTicks <= 0) {
                    this.stompTelegraphTicks = 24; // 24-Tick Warning Ring!
                    this.stompCooldown = 90;       // Every 90 ticks!
                    triggerAnim("attack_controller", "attack");
                    world.playSound(null, this.getBlockPos(), ModSounds.WAR_HORN, SoundCategory.HOSTILE, 1.6f, 0.75f);
                }
            }
        }
    }

    private void updateBossBarForPhase(ServerWorld world, int phase) {
        if (phase == 2) {
            this.bossBar.setColor(BossBar.Color.YELLOW);
            this.bossBar.setName(Text.literal("🐘 Hannibals Kriegselefant — PHASE II: STAMPEDE!").formatted(Formatting.GOLD, Formatting.BOLD));
            world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.HOSTILE, 2.0f, 0.9f);
        } else if (phase == 3) {
            this.bossBar.setColor(BossBar.Color.RED);
            this.bossBar.setName(Text.literal("🐘 Hannibals Kriegselefant — PHASE III: ERDBEBEN-ZORN!").formatted(Formatting.RED, Formatting.BOLD));
            world.playSound(null, this.getBlockPos(), ModSounds.ELEPHANT_TRUMPET, SoundCategory.HOSTILE, 2.2f, 0.78f);
        }
    }

    private void spawnGroundRing(ServerWorld world, double radius, net.minecraft.particle.SimpleParticleType primary, net.minecraft.particle.SimpleParticleType secondary) {
        int points = 24;
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            double px = this.getX() + Math.cos(angle) * radius;
            double pz = this.getZ() + Math.sin(angle) * radius;
            world.spawnParticles(i % 2 == 0 ? primary : secondary, px, this.getY() + 0.15, pz, 1, 0.05, 0.04, 0.05, 0.01);
        }
    }

    private void executeEarthshakerStomp(ServerWorld world) {
        world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.5f, 0.75f);
        spawnGroundRing(world, 6.5, ParticleTypes.CAMPFIRE_COSY_SMOKE, ParticleTypes.FLAME);
        world.spawnParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.3, this.getZ(), 4, 1.8, 0.2, 1.8, 0.05);

        Box shockBox = this.getBoundingBox().expand(6.5, 2.5, 6.5);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, shockBox,
                e -> e != this && e.isAlive() && !(e instanceof FactionWarriorEntity fw && fw.getFaction() == Faction.CARTHAGE))) {
            if (victim.squaredDistanceTo(this) <= 44.0) {
                victim.damage(world, this.getDamageSources().mobAttack(this), 13.0f);
                Vec3d out = victim.getPos().subtract(this.getPos());
                Vec3d norm = out.lengthSquared() > 1.0E-4 ? out.normalize() : new Vec3d(0.0, 0.0, 1.0);
                victim.addVelocity(norm.x * 1.1, 0.62, norm.z * 1.1);
                victim.velocityDirty = true;
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1), this);
            }
        }
    }

    private void destroyContactBoats(ServerWorld world) {
        if (this.hasVehicle() && this.getVehicle() instanceof AbstractBoatEntity ridingBoat) {
            this.stopRiding();
            ridingBoat.discard();
        }
        List<AbstractBoatEntity> boats = world.getEntitiesByClass(
                AbstractBoatEntity.class,
                this.getBoundingBox().expand(1.35, 0.8, 1.35),
                Entity::isAlive
        );
        for (AbstractBoatEntity boat : boats) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, boat.getX(), boat.getY() + 0.3, boat.getZ(), 10, 0.4, 0.2, 0.4, 0.04);
            world.playSound(null, boat.getBlockPos(), SoundEvents.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.HOSTILE, 1.2f, 0.8f);
            boat.discard();
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Tamed", this.isTamed());
        nbt.putBoolean("ArenaBoss", this.isArenaBoss());
        nbt.putInt("FeedCount", this.feedCount);
        UUID owner = this.getOwnerUuid();
        if (owner != null) {
            nbt.putUuid("Owner", owner);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setArenaBoss(nbt.getBoolean("ArenaBoss"));
        this.feedCount = nbt.getInt("FeedCount");
        if (nbt.containsUuid("Owner")) {
            this.setOwnerUuid(nbt.getUuid("Owner"));
        }
        this.setTamed(nbt.getBoolean("Tamed"));
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        if (!isTamed()) {
            this.bossBar.addPlayer(player);
        }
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
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld sw && !isTamed()) {
            this.dropStack(sw, new ItemStack(ModItems.CARTHAGE_WAR_HORN));
            this.dropStack(sw, new ItemStack(ModItems.COIN_AUREUS, 5));
            this.dropStack(sw, new ItemStack(ModItems.TYRIAN_PURPLE, 6));
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player) {
                TalentManager.onPlayerKillEnemy(player, 250);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move_controller", 4, state ->
                (state.isMoving() || (this.getControllingPassenger() != null && Math.abs(this.getControllingPassenger().forwardSpeed) > 0.05f))
                        ? state.setAndContinue(WALK)
                        : state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>(this, "attack_controller", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
