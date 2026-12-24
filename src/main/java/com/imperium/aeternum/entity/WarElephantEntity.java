package com.imperium.aeternum.entity;

import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 3D GeckoLib Boss: Carthaginian Armored War Elephant (Hannibal's War Elephant with Howdah Battle Tower).
 */
public class WarElephantEntity extends HostileEntity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.war_elephant.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.war_elephant.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.war_elephant.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.literal("🐘 Hannibals Gepanzerter Kriegselefant").formatted(Formatting.DARK_PURPLE, Formatting.BOLD),
            BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);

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
                .add(EntityAttributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.7));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0f));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit && target instanceof LivingEntity living) {
            living.addVelocity(0, 0.55, 0);
            triggerAnim("attack_controller", "attack");
            world.playSound(null, this.getBlockPos(), com.imperium.aeternum.registry.ModSounds.ELEPHANT_TRUMPET,
                    net.minecraft.sound.SoundCategory.HOSTILE, 1.6f, 0.95f);
        }
        return hit;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.bossBar.setPercent(this.getHealth() / this.getMaxHealth());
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
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld sw) {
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
                state.isMoving() ? state.setAndContinue(WALK) : state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>(this, "attack_controller", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
