package com.imperium.aeternum.combat;

import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3D GeckoLib Roman Bronze Chariot (Quadriga / Currus Triumphalis):
 * - Mountable via Right-Click (up to 2 riders: charioteer + optional spearman/passenger; Sneak + empty hand retrieves item).
 * - +45% Movement Speed bonus on Roman Roads, Stone, Travertine, and Carrara Marble!
 * - High-speed Bronze Scythe/Prow Ramming Damage against enemies in its path!
 */
public class QuadrigaEntity extends PathAwareEntity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.quadriga.idle");
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("animation.quadriga.walk");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Integer> ramCooldowns = new HashMap<>();

    public QuadrigaEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createQuadrigaAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 60.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.36)
                .add(EntityAttributes.ARMOR, 8.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(EntityAttributes.STEP_HEIGHT, 1.15);
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        // Repair bronze chariot with Orichalcum or Iron Ingot while sneaking
        if (player.isSneaking() && (stack.isOf(ModItems.ORICHALCUM_INGOT) || stack.isOf(Items.IRON_INGOT))) {
            if (this.getHealth() < this.getMaxHealth()) {
                if (!this.getWorld().isClient) {
                    this.heal(20.0f);
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    this.getWorld().playSound(null, this.getBlockPos(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.8f, 1.2f);
                }
                return ActionResult.SUCCESS;
            }
        }

        // Retrieve chariot item when sneaking with empty hand and unoccupied
        if (player.isSneaking() && stack.isEmpty() && !this.hasPassengers()) {
            if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
                this.dropStack(serverWorld, new ItemStack(CombatContent.QUADRIGA_CHARIOT));
                serverWorld.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.9f, 1.0f);
                this.discard();
            }
            return ActionResult.SUCCESS;
        }

        if (!this.hasPassenger(player) && this.canAddPassenger(player)) {
            if (!this.getWorld().isClient) {
                player.startRiding(this);
            }
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengerList().size() < 2;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof PlayerEntity player ? player : null;
    }

    @Override
    protected void tickControlled(PlayerEntity controllingPlayer, Vec3d movementInput) {
        super.tickControlled(controllingPlayer, movementInput);
        this.setRotation(controllingPlayer.getYaw(), controllingPlayer.getPitch() * 0.25f);
        this.prevYaw = this.bodyYaw = this.headYaw = this.getYaw();
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity controllingPlayer, Vec3d movementInput) {
        float strafe = controllingPlayer.sidewaysSpeed * 0.35f;
        float forward = controllingPlayer.forwardSpeed;
        if (forward < 0.0f) {
            forward *= 0.3f;
        }
        return new Vec3d(strafe, 0.0, forward);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity controllingPlayer) {
        float base = (float) this.getAttributeValue(EntityAttributes.MOVEMENT_SPEED);
        return isOnRomanRoadOrStone() ? base * 1.45f : base;
    }

    public boolean isOnRomanRoadOrStone() {
        BlockPos below = this.getSteppingPos();
        BlockState state = this.getWorld().getBlockState(below);
        if (state.isAir()) {
            state = this.getWorld().getBlockState(this.getBlockPos().down());
        }
        Block block = state.getBlock();
        return block == ModBlocks.TRAVERTINE
                || block == ModBlocks.POLISHED_TRAVERTINE
                || block == ModBlocks.TRAVERTINE_BRICKS
                || block == ModBlocks.CARRARA_MARBLE
                || block == ModBlocks.OPUS_RETICULATUM
                || block == ModBlocks.ROMAN_MOSAIC_EAGLE
                || block == ModBlocks.ROMAN_MOSAIC_WAVE
                || block == ModBlocks.ROMAN_MOSAIC_SUN
                || block == ModBlocks.TERRACOTTA_TILES
                || block == Blocks.STONE
                || block == Blocks.STONE_BRICKS
                || block == Blocks.SMOOTH_STONE
                || block == Blocks.SMOOTH_STONE_SLAB
                || block == Blocks.COBBLESTONE
                || block == Blocks.SANDSTONE
                || block == Blocks.SMOOTH_SANDSTONE
                || block == Blocks.QUARTZ_BLOCK
                || block == Blocks.QUARTZ_BRICKS
                || block == Blocks.SMOOTH_QUARTZ
                || block == Blocks.DIRT_PATH
                || state.isIn(BlockTags.BASE_STONE_OVERWORLD)
                || state.isIn(BlockTags.STONE_BRICKS);
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        int idx = this.getPassengerList().indexOf(passenger);
        // Driver stands centered in the bronze chariot basket; optional 2nd rider stands slightly behind/left
        Vec3d local = idx <= 0
                ? new Vec3d(0.0, 0.52, -0.15)
                : new Vec3d(-0.35, 0.52, -0.52);
        return local.rotateY(-this.getYaw() * ((float) Math.PI / 180.0f));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient) {
            if (this.hasControllingPassenger() && this.getVelocity().horizontalLengthSquared() > 0.04 && this.age % 3 == 0) {
                this.getWorld().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1, this.getZ(), 0.0, 0.02, 0.0);
            }
            return;
        }

        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        if (!ramCooldowns.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> it = ramCooldowns.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> entry = it.next();
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    it.remove();
                } else {
                    entry.setValue(next);
                }
            }
        }

        LivingEntity driver = this.getControllingPassenger();
        if (driver != null) {
            double horizSpeed = this.getVelocity().horizontalLength();
            // Check driver forward speed + actual velocity for high-speed chariot ramming!
            if (driver.forwardSpeed > 0.4f && (horizSpeed > 0.18 || isOnRomanRoadOrStone())) {
                performChariotRam(serverWorld, driver, horizSpeed);
            }
        }
    }

    private void performChariotRam(ServerWorld world, LivingEntity driver, double horizSpeed) {
        Vec3d forward = Vec3d.fromPolar(0.0f, this.getYaw());
        Box prowBox = this.getBoundingBox().expand(0.65, 0.35, 0.65).offset(forward.multiply(0.55));
        List<LivingEntity> targets = world.getEntitiesByClass(
                LivingEntity.class,
                prowBox,
                entity -> entity.isAlive()
                        && entity != this
                        && !this.hasPassenger(entity)
                        && !entity.isTeammate(driver)
                        && !ramCooldowns.containsKey(entity.getUuid())
        );

        if (targets.isEmpty()) {
            return;
        }

        float bonus = isOnRomanRoadOrStone() ? 3.0f : 0.0f;
        float damage = (float) Math.min(13.0, 7.5 + horizSpeed * 8.0) + bonus;
        for (LivingEntity victim : targets) {
            DamageSource src = driver instanceof PlayerEntity p
                    ? this.getDamageSources().playerAttack(p)
                    : this.getDamageSources().mobAttack(this);
            if (victim.damage(world, src, damage)) {
                victim.addVelocity(forward.x * 1.15, 0.42, forward.z * 1.15);
                victim.velocityDirty = true;
                ramCooldowns.put(victim.getUuid(), 24);
                world.spawnParticles(ParticleTypes.CRIT, victim.getX(), victim.getBodyY(0.5), victim.getZ(), 12, 0.3, 0.3, 0.3, 0.15);
            }
        }
        world.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.PLAYERS, 1.0f, 0.85f);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
            this.dropStack(serverWorld, new ItemStack(CombatContent.QUADRIGA_CHARIOT));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wheel_controller", 2, state ->
                (state.isMoving() || (this.getControllingPassenger() != null && Math.abs(this.getControllingPassenger().forwardSpeed) > 0.05f))
                        ? state.setAndContinue(ROLL)
                        : state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
