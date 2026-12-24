package com.imperium.aeternum.entity;

import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Unified customizable ancient warrior entity supporting all 10 historical factions,
 * faction-vs-faction warfare, Berserker rage, Druid healing, and Gloria XP drops.
 */
public class FactionWarriorEntity extends HostileEntity {
    private final Faction faction;
    private final String variantId;

    public FactionWarriorEntity(EntityType<? extends HostileEntity> entityType, World world, Faction faction, String variantId) {
        super(entityType, world);
        this.faction = faction;
        this.variantId = variantId;
    }

    public Faction getFaction() {
        return faction;
    }

    public String getVariantId() {
        return variantId;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        if (!faction.friendlyToPlayerByDefault) {
            this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }
        // Faction vs Faction dynamic battles (e.g. SPQR vs Rebels, Carthage, Germania, Celts, Parthia...)
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, FactionWarriorEntity.class, 10, true, false,
                (target, world) -> target instanceof FactionWarriorEntity other && this.faction.isHostileTo(other.faction)));
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        equipFactionGear();
        return data;
    }

    private void equipFactionGear() {
        switch (variantId) {
            case "roman_legionary" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.GLADIUS));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SCUTUM));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.LORICA_SEGMENTATA_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.LORICA_SEGMENTATA_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.LORICA_SEGMENTATA_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.LORICA_SEGMENTATA_BOOTS));
            }
            case "roman_centurion" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SPATHA));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SCUTUM));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.LORICA_MUSCULATA_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.LORICA_MUSCULATA_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.LORICA_MUSCULATA_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.LORICA_MUSCULATA_BOOTS));
            }
            case "gladiator" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(this.random.nextBoolean() ? ModItems.TRIDENS : ModItems.SICA));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.RETE));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.GLADIATOR_MURMILLO_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.GLADIATOR_MURMILLO_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.GLADIATOR_MURMILLO_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.GLADIATOR_MURMILLO_BOOTS));
            }
            case "punic_spearman" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FALCATA));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.PUNIC_SHIELD));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.SACRED_BAND_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.SACRED_BAND_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.SACRED_BAND_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.SACRED_BAND_BOOTS));
            }
            case "germanic_berserker" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FRANCISCA));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SEAX));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.BERSERKER_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.BERSERKER_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.BERSERKER_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.BERSERKER_BOOTS));
            }
            case "celtic_warrior" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.CELTIC_LONGSWORD));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.CELTIC_CHIEFTAIN_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.CELTIC_CHIEFTAIN_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.CELTIC_CHIEFTAIN_LEGGINGS));
            }
            case "celtic_druid" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.CARNYX));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.CELTIC_CHIEFTAIN_CHESTPLATE));
            }
            case "parthian_cataphract" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.AKINAKES));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.PARTHIAN_CATAPHRACT_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.PARTHIAN_CATAPHRACT_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.PARTHIAN_CATAPHRACT_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.PARTHIAN_CATAPHRACT_BOOTS));
            }
            case "egyptian_guardian" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.KHOPESH));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.EGYPTIAN_PHARAOH_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.EGYPTIAN_PHARAOH_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.EGYPTIAN_PHARAOH_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.EGYPTIAN_PHARAOH_BOOTS));
            }
            case "greek_hoplite" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.XIPHOS));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.HOPLITE_ASPIS));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.GREEK_HOPLITE_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.GREEK_HOPLITE_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.GREEK_HOPLITE_LEGGINGS));
                equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.GREEK_HOPLITE_BOOTS));
            }
            case "dacian_falxman" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DACIAN_FALX));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.LORICA_HAMATA_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.LORICA_HAMATA_LEGGINGS));
            }
            case "rebel_legionary" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.GLADIUS));
                equipStack(EquipmentSlot.OFFHAND, new ItemStack(ModItems.SCUTUM));
                equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.PRAETORIAN_GUARD_HELMET));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.PRAETORIAN_GUARD_CHESTPLATE));
                equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.PRAETORIAN_GUARD_LEGGINGS));
            }
            case "numidian_skirmisher" -> {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PILUM));
                equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.LORICA_SQUAMATA_CHESTPLATE));
            }
            default -> {}
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient) {
            // Germanic Berserker rage below 50% HP
            if ("germanic_berserker".equals(variantId) && this.getHealth() < this.getMaxHealth() * 0.5f && this.age % 40 == 0) {
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 1, true, true));
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, true, true));
            }
            // Celtic Druid heals nearby Celtic allies
            if ("celtic_druid".equals(variantId) && this.age % 80 == 0) {
                for (FactionWarriorEntity ally : this.getWorld().getEntitiesByClass(FactionWarriorEntity.class, this.getBoundingBox().expand(10), e -> e.faction == Faction.GALLIA_CELTS)) {
                    ally.heal(3.0f);
                }
            }
        }
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient && damageSource.getAttacker() instanceof ServerPlayerEntity player) {
            TalentManager.onPlayerKillEnemy(player, 25);
            if (this.getWorld() instanceof ServerWorld sw && this.random.nextFloat() < 0.65f) {
                this.dropStack(sw, new ItemStack(ModItems.COIN_DENARIUS, 1 + this.random.nextInt(3)));
            }
        }
    }

    public static DefaultAttributeContainer.Builder createWarriorAttributes(double maxHp, double damage, double speed, double armor) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, maxHp)
                .add(EntityAttributes.ATTACK_DAMAGE, damage)
                .add(EntityAttributes.MOVEMENT_SPEED, speed)
                .add(EntityAttributes.ARMOR, armor)
                .add(EntityAttributes.FOLLOW_RANGE, 28.0);
    }
}
