package com.imperium.aeternum.entity;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.diplomacy.AquilaStateManager;
import com.imperium.aeternum.diplomacy.CohortCommand;
import com.imperium.aeternum.diplomacy.CohortManager;
import com.imperium.aeternum.diplomacy.DiplomacyData;
import com.imperium.aeternum.diplomacy.DiplomacyManager;
import com.imperium.aeternum.item.WarHornItem;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import com.imperium.aeternum.talent.TalentNode;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Unified ancient warrior entity supporting all 10 historical diplomatic factions (+ Arena),
 * Foedus & Fama neutrality, config-gated faction warfare, role-specific tactical combat AI,
 * Denarius/Aureus recruitment, and 4-command Contubernium cohort formations.
 */
public class FactionWarriorEntity extends HostileEntity {
    private static final Identifier MARCH_SPEED_MOD = ImperiumMod.id("cohort_stone_march_speed");
    private static final String TESTUDO_DAMPED_TAG = "imperium_testudo_damped";

    private final Faction faction;
    private final String variantId;

    private @Nullable UUID recruitedOwnerUuid = null;
    private CohortCommand cohortCommand = CohortCommand.SEQUERE;
    private @Nullable BlockPos guardPos = null;
    private boolean reputationPenalized = false;
    private int rangedAttackCooldown = 25;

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

    public boolean isRecruited() {
        return recruitedOwnerUuid != null;
    }

    public @Nullable UUID getRecruitedOwnerUuid() {
        return recruitedOwnerUuid;
    }

    public boolean isOwnedBy(@Nullable UUID playerUuid) {
        return playerUuid != null && playerUuid.equals(recruitedOwnerUuid);
    }

    public CohortCommand getCohortCommand() {
        return cohortCommand;
    }

    public @Nullable BlockPos getGuardPos() {
        return guardPos;
    }

    public void setCohortCommand(CohortCommand command) {
        if (command == null) return;
        this.cohortCommand = command;
        if (command == CohortCommand.CONSISTE) {
            this.guardPos = this.getBlockPos();
            this.getNavigation().stop();
        } else if (command == CohortCommand.TESTUDO) {
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 2, true, true));
        }
    }

    public boolean isShieldWallUnit() {
        return "roman_legionary".equals(variantId)
                || "roman_centurion".equals(variantId)
                || "greek_hoplite".equals(variantId);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new CohortFormationGoal(this));
        this.goalSelector.add(2, new TacticalMeleeAttackGoal(this, 1.15, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.85) {
            @Override
            public boolean canStart() {
                return !FactionWarriorEntity.this.isRecruited() && super.canStart();
            }
        });
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));

        // 1. Recruited cohort defense/assist for commander
        this.targetSelector.add(1, new CohortOwnerAssistGoal(this));

        // 2. Self-defense retaliation (never against own commander or fellow cohort soldiers)
        this.targetSelector.add(2, new RevengeGoal(this) {
            @Override
            public boolean canStart() {
                LivingEntity attacker = FactionWarriorEntity.this.getAttacker();
                if (attacker != null && FactionWarriorEntity.this.isAlliedWith(attacker)) {
                    return false;
                }
                return super.canStart();
            }
        });

        // 3. Foedus & Fama player hostility: only Arena OR factions where player is HOSTIS (<= -40) attack on sight!
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
                (target, world) -> !this.isRecruited()
                        && target instanceof PlayerEntity p
                        && DiplomacyManager.isHostileToPlayer(p, this.faction)));

        // 4. Faction-vs-Faction warfare (gated by ImperiumConfig.get().enableFactionWarfare)
        this.targetSelector.add(4, new ActiveTargetGoal<>(this, FactionWarriorEntity.class, 10, true, false,
                (target, world) -> ImperiumConfig.get().enableFactionWarfare
                        && !this.isRecruited()
                        && target instanceof FactionWarriorEntity other
                        && !other.isRecruited()
                        && this.faction.isHostileTo(other.faction)));

        // 5. Recruited cohort perimeter defense against nearby hostile monsters
        this.targetSelector.add(5, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false,
                (target, world) -> this.isRecruited()
                        && target.isAlive()
                        && !this.isAlliedWith(target)
                        && isValidCohortPerimeterThreat(target)));
    }

    private boolean isAlliedWith(LivingEntity other) {
        if (other == this) return true;
        if (isRecruited()) {
            if (isOwnedBy(other.getUuid())) return true;
            if (other instanceof FactionWarriorEntity fw && fw.isOwnedBy(this.recruitedOwnerUuid)) return true;
        }
        return false;
    }

    private boolean isValidCohortPerimeterThreat(LivingEntity target) {
        if (target instanceof FactionWarriorEntity fw) {
            if (fw.isOwnedBy(this.recruitedOwnerUuid)) return false;
            if (fw.getFaction().isAlwaysHostileArena()) return true;
            if (fw.getTarget() != null && this.isAlliedWith(fw.getTarget())) return true;
            ServerPlayerEntity owner = getOnlineOwner();
            return owner != null && DiplomacyManager.isHostileToPlayer(owner, fw.getFaction());
        }
        return target instanceof HostileEntity;
    }

    public @Nullable ServerPlayerEntity getOnlineOwner() {
        if (recruitedOwnerUuid == null) return null;
        if (this.getWorld() instanceof ServerWorld sw) {
            PlayerEntity p = sw.getPlayerByUuid(recruitedOwnerUuid);
            if (p instanceof ServerPlayerEntity sp) return sp;
            return sw.getServer().getPlayerManager().getPlayer(recruitedOwnerUuid);
        }
        return null;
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
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PARTHIAN_BOW));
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
            default -> {
            }
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        // 1. Owner tactical command cycling & ration healing
        if (isOwnedBy(player.getUuid())) {
            if (hand != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }
            if (player.isSneaking() && isCommandSignalItem(stack)) {
                if (!this.getWorld().isClient && player instanceof ServerPlayerEntity sp) {
                    CohortManager.cycleCommand(sp);
                }
                return ActionResult.SUCCESS;
            }
            if (isRomanRation(stack) && this.getHealth() < this.getMaxHealth()) {
                if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld sw) {
                    this.heal(8.0f);
                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getBodyY(0.8), this.getZ(), 4, 0.25, 0.25, 0.25, 0.02);
                    sw.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_GENERIC_EAT.value(), SoundCategory.NEUTRAL, 0.9f, 1.0f);
                }
                return ActionResult.SUCCESS;
            }
            return super.interactMob(player, hand);
        }

        // 2. Denarius (4x) or Aureus (1x) recruitment of non-hostile historical warriors
        boolean usingDenarius = stack.isOf(ModItems.COIN_DENARIUS);
        boolean usingAureus = stack.isOf(ModItems.COIN_AUREUS);
        if (!isRecruited() && (usingDenarius || usingAureus)) {
            if (this.getWorld().isClient) {
                return ActionResult.SUCCESS;
            }
            if (!(player instanceof ServerPlayerEntity sp) || !(this.getWorld() instanceof ServerWorld sw)) {
                return ActionResult.PASS;
            }
            if (this.faction.isAlwaysHostileArena()) {
                sp.sendMessage(Text.translatableWithFallback(
                        "imperium.cohort.cannot_recruit_arena",
                        "⚔️ Arena-Kämpfer sind auf Leben und Tod gebunden und nicht rekrutierbar!"
                ).formatted(Formatting.RED), true);
                return ActionResult.FAIL;
            }

            DiplomacyData dip = DiplomacyManager.get(sp);
            int rep = dip.getReputation(this.faction);
            if (!dip.canRecruitFrom(this.faction) || this.getTarget() == sp) {
                sp.sendMessage(Text.translatableWithFallback(
                        "imperium.cohort.reputation_too_low",
                        "⚖️ Foedus zu niedrig (%s bei %s)! Mindestens Ruf 0 (Peregrinus) nötig.",
                        rep, this.faction.displayName).formatted(Formatting.RED), true);
                return ActionResult.FAIL;
            }

            int maxSize = CohortManager.getMaxCohortSize(sp);
            int currentCount = CohortManager.getCohortCount(sp);
            if (currentCount >= maxSize) {
                sp.sendMessage(Text.translatableWithFallback(
                        "imperium.cohort.limit_reached",
                        "🦅 Contubernium voll (%s/%s)! Steige im Cursus Honorum auf für größere Kohorten.",
                        currentCount, maxSize).formatted(Formatting.YELLOW), true);
                return ActionResult.FAIL;
            }

            int required = usingAureus ? CohortManager.AUREUS_RECRUIT_COST : CohortManager.DENARIUS_RECRUIT_COST;
            if (!sp.isCreative() && stack.getCount() < required) {
                sp.sendMessage(Text.translatableWithFallback(
                        "imperium.cohort.insufficient_coins",
                        "🪙 Sold erfordert %s Denarii oder %s Aureus!",
                        CohortManager.DENARIUS_RECRUIT_COST, CohortManager.AUREUS_RECRUIT_COST).formatted(Formatting.YELLOW), true);
                return ActionResult.FAIL;
            }

            if (!sp.isCreative()) {
                stack.decrement(required);
            }

            recruitFor(sp, sw);
            return ActionResult.SUCCESS;
        }

        return super.interactMob(player, hand);
    }

    private boolean isCommandSignalItem(ItemStack stack) {
        return stack.isEmpty()
                || stack.getItem() instanceof SwordItem
                || stack.isIn(ItemTags.SWORDS)
                || stack.getItem() instanceof WarHornItem;
    }

    private boolean isRomanRation(ItemStack stack) {
        return stack.isOf(ModItems.PANIS_QUADRATUS)
                || stack.isOf(ModItems.LUCANICA)
                || stack.isOf(ModItems.POSCA)
                || stack.isOf(ModItems.MULSUM)
                || stack.isOf(ModItems.PULS);
    }

    public void recruitFor(ServerPlayerEntity commander, ServerWorld sw) {
        this.recruitedOwnerUuid = commander.getUuid();
        this.cohortCommand = CohortManager.getActiveCommand(commander);
        if (this.cohortCommand == CohortCommand.PILA_MITTITE) {
            this.cohortCommand = CohortCommand.SEQUERE;
        }
        this.guardPos = this.getBlockPos();
        this.setPersistent();
        this.setTarget(null);
        this.setAttacker(null);
        this.setHealth(this.getMaxHealth());

        CohortManager.registerRecruit(commander, this);
        DiplomacyManager.addReputation(commander, this.faction, 2);

        sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getBodyY(0.85), this.getZ(), 7, 0.35, 0.35, 0.35, 0.03);
        sw.spawnParticles(ParticleTypes.WAX_ON, this.getX(), this.getBodyY(0.65), this.getZ(), 12, 0.4, 0.45, 0.4, 0.05);
        sw.playSound(null, this.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_GOLD.value(), SoundCategory.PLAYERS, 1.1f, 1.05f);

        int count = CohortManager.getCohortCount(commander);
        int max = CohortManager.getMaxCohortSize(commander);
        commander.sendMessage(Text.translatableWithFallback(
                "imperium.cohort.recruited",
                "🦅 Contubernium: %s rekrutiert! (%s/%s | Befehl: %s)",
                this.getName().getString(), count, max, this.cohortCommand.latinTitle).formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient || !(this.getWorld() instanceof ServerWorld sw)) {
            return;
        }

        if (rangedAttackCooldown > 0) {
            rangedAttackCooldown--;
        }

        // Keep recruited soldier registered & handle cohort formation buffs
        if (isRecruited()) {
            if (this.age % 60 == 0) {
                CohortManager.ensureRegistered(sw.getServer(), recruitedOwnerUuid, this.getUuid());
            }
            if (this.getTarget() != null && this.isAlliedWith(this.getTarget())) {
                this.setTarget(null);
            }
            tickCohortBuffsAndTestudo(sw);
        } else {
            updateMarchSpeedModifier(false);
        }

        // Germanic Berserker rage below 50% HP
        if ("germanic_berserker".equals(variantId) && this.getHealth() < this.getMaxHealth() * 0.5f && this.age % 40 == 0) {
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 1, true, true));
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, true, true));
        }

        // Celtic Druid heals nearby Celtic allies or fellow Cohort members + commander in 8-block radius every 80 ticks
        if ("celtic_druid".equals(variantId) && this.age % 80 == 0) {
            tickCelticDruidSupport(sw);
        }

        // Numidian Skirmisher & Germanic Berserker spear/throwing-axe skirmish every 55 ticks at 5..16 blocks
        if (("numidian_skirmisher".equals(variantId) || "germanic_berserker".equals(variantId)) && rangedAttackCooldown <= 0) {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive() && !isAlliedWith(target)) {
                double dist = this.distanceTo(target);
                if (dist >= 5.0 && dist <= 16.0 && this.canSee(target)) {
                    throwSkirmishProjectile(sw, target);
                    rangedAttackCooldown = 55;
                }
            }
        }

        // Parthian Cataphract dynamic weapon switch + Parthian Shot backward maneuver
        if ("parthian_cataphract".equals(variantId)) {
            tickParthianCataphractCombat(sw);
        }
    }

    private void tickCohortBuffsAndTestudo(ServerWorld sw) {
        ServerPlayerEntity owner = getOnlineOwner();

        // SEQUERE: +20% speed on stone, brick, travertine, marble & Roman mosaics
        boolean onRomanRoad = cohortCommand == CohortCommand.SEQUERE && isStoneOrTravertineSurface(sw, this.getBlockPos().down());
        updateMarchSpeedModifier(onRomanRoad);

        if (owner != null && owner.getWorld() == sw) {
            // Passive check for Aquila Recepta when commander reunites with their cohort
            if (this.age % 40 == 0) {
                AquilaStateManager.checkAquilaRecovery(owner);
                // Commander Aura talent empowers nearby cohort soldiers
                if (TalentManager.get(owner).hasTalent(TalentNode.IMPERII_COMMANDER_AURA) && this.distanceTo(owner) <= 12.0f) {
                    this.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 0, true, false));
                }
            }

            // TESTUDO: tight (<3.5m) tortoise shield dome -> Resistance III + active 80%+ projectile defense
            if (cohortCommand == CohortCommand.TESTUDO && this.distanceTo(owner) <= 3.8f) {
                if (this.age % 15 == 0) {
                    this.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 45, 2, true, true));
                    owner.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 45, 2, true, true));
                }
                // Dampen hostile projectiles entering the 3.5m Testudo tortoise dome around commander
                List<PersistentProjectileEntity> incoming = sw.getEntitiesByClass(
                        PersistentProjectileEntity.class,
                        owner.getBoundingBox().expand(3.2),
                        proj -> proj.isAlive()
                                && !proj.getCommandTags().contains(TESTUDO_DAMPED_TAG)
                                && !(proj.getOwner() instanceof LivingEntity le && this.isAlliedWith(le)));
                for (PersistentProjectileEntity proj : incoming) {
                    proj.addCommandTag(TESTUDO_DAMPED_TAG);
                    proj.setDamage(proj.getDamage() * 0.35); // Combined with Resistance III (60%), yields 86% projectile reduction!
                    sw.playSound(null, this.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 0.75f, 1.1f);
                    sw.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 4, 0.1, 0.1, 0.1, 0.05);
                }
            }
        }
    }

    private boolean isStoneOrTravertineSurface(ServerWorld sw, BlockPos groundPos) {
        BlockState state = sw.getBlockState(groundPos);
        if (state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.STONE_BRICKS)) {
            return true;
        }
        Block block = state.getBlock();
        return block == ModBlocks.TRAVERTINE
                || block == ModBlocks.POLISHED_TRAVERTINE
                || block == ModBlocks.TRAVERTINE_BRICKS
                || block == ModBlocks.ROMAN_PILLAR
                || block == ModBlocks.CARRARA_MARBLE
                || block == ModBlocks.TERRACOTTA_TILES
                || block == ModBlocks.OPUS_RETICULATUM
                || block == ModBlocks.ROMAN_MOSAIC_EAGLE
                || block == ModBlocks.ROMAN_MOSAIC_WAVE
                || block == ModBlocks.ROMAN_MOSAIC_SUN;
    }

    private void updateMarchSpeedModifier(boolean active) {
        EntityAttributeInstance inst = this.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (inst == null) return;
        boolean has = inst.hasModifier(MARCH_SPEED_MOD);
        if (active && !has) {
            inst.addTemporaryModifier(new EntityAttributeModifier(MARCH_SPEED_MOD, 0.20, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!active && has) {
            inst.removeModifier(MARCH_SPEED_MOD);
        }
    }

    private void tickCelticDruidSupport(ServerWorld sw) {
        if (isRecruited()) {
            for (FactionWarriorEntity ally : sw.getEntitiesByClass(FactionWarriorEntity.class, this.getBoundingBox().expand(8.0),
                    e -> e.isAlive() && e.isOwnedBy(this.recruitedOwnerUuid))) {
                applyDruidBlessing(sw, ally);
            }
            ServerPlayerEntity owner = getOnlineOwner();
            if (owner != null && owner.getWorld() == sw && this.distanceTo(owner) <= 8.0f) {
                applyDruidBlessing(sw, owner);
            }
        } else {
            for (FactionWarriorEntity ally : sw.getEntitiesByClass(FactionWarriorEntity.class, this.getBoundingBox().expand(8.0),
                    e -> e.isAlive() && !e.isRecruited() && e.faction == Faction.GALLIA_CELTS)) {
                applyDruidBlessing(sw, ally);
            }
        }
    }

    private void applyDruidBlessing(ServerWorld sw, LivingEntity ally) {
        ally.heal(4.0f);
        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0, true, true));
        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 100, 0, true, true));
        sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getBodyY(0.7), ally.getZ(), 5, 0.3, 0.35, 0.3, 0.02);
    }

    private void throwSkirmishProjectile(ServerWorld sw, LivingEntity target) {
        ItemStack thrownStack = new ItemStack("germanic_berserker".equals(variantId) ? ModItems.FRANCISCA : ModItems.PILUM);
        TridentEntity proj = new TridentEntity(sw, this, thrownStack);
        proj.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
        proj.setDamage("germanic_berserker".equals(variantId) ? 7.0 : 6.0);

        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.35) - proj.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        proj.setVelocity(dx, dy + horiz * 0.16, dz, 1.9f, 2.5f);
        sw.spawnEntity(proj);

        this.swingHand(Hand.MAIN_HAND);
        sw.playSound(null, this.getBlockPos(), SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.HOSTILE, 1.25f, 0.92f);
        sw.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getEyeY(), this.getZ(), 10, 0.25, 0.2, 0.25, 0.15);
        sw.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getBodyY(0.6), this.getZ(), 4, 0.2, 0.15, 0.2, 0.03);
    }

    private void tickParthianCataphractCombat(ServerWorld sw) {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || isAlliedWith(target)) {
            return;
        }
        double dist = this.distanceTo(target);
        ItemStack mainHand = this.getMainHandStack();

        if (dist > 6.0) {
            if (!mainHand.isOf(ModItems.PARTHIAN_BOW)) {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PARTHIAN_BOW));
            }
            this.getLookControl().lookAt(target, 30.0f, 30.0f);

            // Parthian Shot Maneuver: retreat backward while keeping aim on target
            if (dist < 13.0 && this.isOnGround()) {
                this.getNavigation().stop();
                Vec3d away = this.getPos().subtract(target.getPos()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSquared() > 0.001) {
                    Vec3d stepBack = away.normalize().multiply(0.14);
                    this.setVelocity(stepBack.x, this.getVelocity().y, stepBack.z);
                }
            }

            if (rangedAttackCooldown <= 0 && dist <= 22.0 && this.canSee(target)) {
                fireParthianArrow(sw, target);
                rangedAttackCooldown = 40;
            }
        } else if (dist < 5.0) {
            if (!mainHand.isOf(ModItems.AKINAKES)) {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.AKINAKES));
                if (ImperiumConfig.get().enableCustomSounds) {
                    sw.playSound(null, this.getBlockPos(), ModSounds.GLADIUS_CLASH, SoundCategory.HOSTILE, 0.85f, 1.15f);
                }
            }
        }
    }

    private void fireParthianArrow(ServerWorld sw, LivingEntity target) {
        ArrowEntity arrow = new ArrowEntity(sw, this, new ItemStack(Items.ARROW), new ItemStack(ModItems.PARTHIAN_BOW));
        arrow.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
        arrow.setDamage(5.5);

        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.33) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        arrow.setVelocity(dx, dy + horiz * 0.14, dz, 2.15f, 1.0f);
        sw.spawnEntity(arrow);

        this.swingHand(Hand.MAIN_HAND);
        sw.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.HOSTILE, 1.1f, 1.05f);
        sw.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getEyeY(), this.getZ(), 6, 0.15, 0.15, 0.15, 0.08);
    }

    /**
     * Triggered by CohortCommand.PILA_MITTITE: launches an immediate coordinated volley at target.
     */
    public void fireCoordinatedVolley(LivingEntity target) {
        if (!(this.getWorld() instanceof ServerWorld sw) || target == null || !target.isAlive()) {
            return;
        }
        this.getLookControl().lookAt(target, 35.0f, 35.0f);
        if ("parthian_cataphract".equals(variantId)) {
            fireParthianArrow(sw, target);
        } else {
            ItemStack volleyItem = new ItemStack("germanic_berserker".equals(variantId) ? ModItems.FRANCISCA : ModItems.PILUM);
            TridentEntity pilum = new TridentEntity(sw, this, volleyItem);
            pilum.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
            pilum.setDamage(7.5);

            double dx = target.getX() - this.getX();
            double dy = target.getBodyY(0.35) - pilum.getY();
            double dz = target.getZ() - this.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);
            pilum.setVelocity(dx, dy + horiz * 0.16, dz, 2.15f, 1.5f);
            sw.spawnEntity(pilum);

            this.swingHand(Hand.MAIN_HAND);
            sw.playSound(null, this.getBlockPos(), SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.PLAYERS, 1.15f, 1.0f);
            sw.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getEyeY(), this.getZ(), 8, 0.2, 0.2, 0.2, 0.12);
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        // Prevent accidental friendly fire among fellow cohort soldiers
        if (source.getAttacker() instanceof FactionWarriorEntity other && this.isRecruited() && other.isOwnedBy(this.recruitedOwnerUuid)) {
            return false;
        }

        // Testudo formation grants 85% projectile damage reduction on cohort soldiers
        if (isRecruited() && cohortCommand == CohortCommand.TESTUDO && source.isIn(DamageTypeTags.IS_PROJECTILE)) {
            amount *= 0.15f;
            world.playSound(null, this.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 0.85f, 1.05f);
        } else if (isShieldWallUnit() && source.isIn(DamageTypeTags.IS_PROJECTILE) && isFrontalProjectileHit(source)) {
            // Roman Legionary, Centurion & Greek Hoplite active shield-wall: -50% frontal projectile damage
            amount *= 0.50f;
            world.playSound(null, this.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE, 0.85f, 0.95f);
            world.spawnParticles(ParticleTypes.CRIT, this.getX(), this.getBodyY(0.6), this.getZ(), 4, 0.2, 0.2, 0.2, 0.05);
        }

        boolean damaged = super.damage(world, source, amount);
        if (damaged && source.getAttacker() instanceof ServerPlayerEntity sp && !isOwnedBy(sp.getUuid())) {
            if (!reputationPenalized && !faction.isAlwaysHostileArena() && amount >= 1.5f) {
                reputationPenalized = true;
                DiplomacyManager.recordHostileAct(sp, this.faction);
            }
        }
        return damaged;
    }

    private boolean isFrontalProjectileHit(DamageSource source) {
        Vec3d pos = source.getPosition();
        if (pos == null && source.getAttacker() != null) {
            pos = source.getAttacker().getPos();
        }
        if (pos == null) return false;
        Vec3d toSource = pos.subtract(this.getPos()).multiply(1.0, 0.0, 1.0);
        Vec3d look = this.getRotationVec(1.0f).multiply(1.0, 0.0, 1.0);
        if (toSource.lengthSquared() < 0.0001 || look.lengthSquared() < 0.0001) return true;
        return toSource.normalize().dotProduct(look.normalize()) >= 0.0;
    }

    @Override
    public boolean onKilledOther(ServerWorld world, LivingEntity other) {
        boolean result = super.onKilledOther(world, other);
        if (other instanceof ServerPlayerEntity sp) {
            AquilaStateManager.onPlayerDeath(sp);
        }
        return result;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (this.getWorld() instanceof ServerWorld sw) {
            if (isRecruited()) {
                ServerPlayerEntity owner = getOnlineOwner();
                CohortManager.unregisterRecruit(sw.getServer(), recruitedOwnerUuid, this.getUuid());
                if (owner != null) {
                    owner.sendMessage(Text.translatableWithFallback(
                            "imperium.cohort.soldier_fallen",
                            "🦅⚔️ Ein Soldat deines Contuberniums (%s) ist ehrenvoll gefallen!",
                            this.getName().getString()).formatted(Formatting.RED), false);
                }
            }

            if (damageSource.getAttacker() instanceof ServerPlayerEntity player && !isOwnedBy(player.getUuid())) {
                if (!reputationPenalized && !faction.isAlwaysHostileArena()) {
                    reputationPenalized = true;
                    DiplomacyManager.recordHostileAct(player, this.faction);
                }
                TalentManager.onPlayerKillEnemy(player, 25);
                if (this.random.nextFloat() < 0.65f) {
                    this.dropStack(sw, new ItemStack(ModItems.COIN_DENARIUS, 1 + this.random.nextInt(3)));
                }
            }
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (recruitedOwnerUuid != null) {
            nbt.putUuid("RecruitedOwnerUuid", recruitedOwnerUuid);
        }
        nbt.putString("CohortCommand", cohortCommand.name());
        if (guardPos != null) {
            nbt.putInt("GuardX", guardPos.getX());
            nbt.putInt("GuardY", guardPos.getY());
            nbt.putInt("GuardZ", guardPos.getZ());
        }
        nbt.putBoolean("ReputationPenalized", reputationPenalized);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("RecruitedOwnerUuid")) {
            this.recruitedOwnerUuid = nbt.getUuid("RecruitedOwnerUuid");
            this.setPersistent();
        } else {
            this.recruitedOwnerUuid = null;
        }
        this.cohortCommand = CohortCommand.byNameOrDefault(nbt.getString("CohortCommand"), CohortCommand.SEQUERE);
        if (nbt.contains("GuardX")) {
            this.guardPos = new BlockPos(nbt.getInt("GuardX"), nbt.getInt("GuardY"), nbt.getInt("GuardZ"));
        }
        this.reputationPenalized = nbt.getBoolean("ReputationPenalized");
    }

    public static DefaultAttributeContainer.Builder createWarriorAttributes(double maxHp, double damage, double speed, double armor) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, maxHp)
                .add(EntityAttributes.ATTACK_DAMAGE, damage)
                .add(EntityAttributes.MOVEMENT_SPEED, speed)
                .add(EntityAttributes.ARMOR, armor)
                .add(EntityAttributes.FOLLOW_RANGE, 28.0);
    }

    /**
     * Melee goal that yields to Parthian Cataphract mounted-archery kiting when > 5.5 blocks away.
     */
    private static final class TacticalMeleeAttackGoal extends MeleeAttackGoal {
        private final FactionWarriorEntity warrior;

        TacticalMeleeAttackGoal(FactionWarriorEntity warrior, double speed, boolean pauseWhenMobIdle) {
            super(warrior, speed, pauseWhenMobIdle);
            this.warrior = warrior;
        }

        @Override
        public boolean canStart() {
            if ("parthian_cataphract".equals(warrior.variantId)) {
                LivingEntity target = warrior.getTarget();
                if (target != null && warrior.distanceTo(target) > 5.5f) {
                    return false;
                }
            }
            if (warrior.isRecruited() && warrior.cohortCommand == CohortCommand.TESTUDO) {
                ServerPlayerEntity owner = warrior.getOnlineOwner();
                LivingEntity target = warrior.getTarget();
                if (owner != null && target != null && target.distanceTo(owner) > 4.8f) {
                    return false;
                }
            }
            return super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            if ("parthian_cataphract".equals(warrior.variantId)) {
                LivingEntity target = warrior.getTarget();
                if (target != null && warrior.distanceTo(target) > 6.0f) {
                    return false;
                }
            }
            if (warrior.isRecruited() && warrior.cohortCommand == CohortCommand.TESTUDO) {
                ServerPlayerEntity owner = warrior.getOnlineOwner();
                if (owner != null && warrior.distanceTo(owner) > 4.2f) {
                    return false;
                }
            }
            return super.shouldContinue();
        }
    }

    /**
     * Executes SEQUERE (formation march), CONSISTE (hold guardPos), and TESTUDO (<3.5m tight ring around owner).
     */
    private static final class CohortFormationGoal extends Goal {
        private final FactionWarriorEntity soldier;
        private int recalcCooldown = 0;

        CohortFormationGoal(FactionWarriorEntity soldier) {
            this.soldier = soldier;
            this.setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (!soldier.isRecruited()) return false;
            CohortCommand cmd = soldier.cohortCommand;
            if (cmd == CohortCommand.CONSISTE) {
                if (soldier.guardPos == null) return false;
                double maxRange = soldier.getTarget() != null ? 10.0 : 2.5;
                return soldier.getBlockPos().getSquaredDistance(soldier.guardPos) > maxRange * maxRange;
            }
            ServerPlayerEntity owner = soldier.getOnlineOwner();
            if (owner == null || owner.getWorld() != soldier.getWorld() || owner.isSpectator()) return false;
            if (cmd == CohortCommand.TESTUDO) {
                Vec3d slot = computeFormationPos(owner, 2.1);
                return soldier.squaredDistanceTo(slot) > 0.85;
            }
            // SEQUERE: follow when not engaged in close melee or if owner moved > 12 blocks away
            double dist = soldier.distanceTo(owner);
            if (soldier.getTarget() != null && dist < 12.0) return false;
            return dist > 3.8;
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void start() {
            recalcCooldown = 0;
        }

        @Override
        public void tick() {
            if (--recalcCooldown > 0) return;
            recalcCooldown = 8;

            if (soldier.cohortCommand == CohortCommand.CONSISTE && soldier.guardPos != null) {
                soldier.getNavigation().startMovingTo(
                        soldier.guardPos.getX() + 0.5,
                        soldier.guardPos.getY(),
                        soldier.guardPos.getZ() + 0.5,
                        1.1);
                return;
            }

            ServerPlayerEntity owner = soldier.getOnlineOwner();
            if (owner == null || owner.getWorld() != soldier.getWorld()) return;

            double dist = soldier.distanceTo(owner);
            if (dist > 28.0 && soldier.cohortCommand != CohortCommand.CONSISTE && !soldier.isLeashed()) {
                Vec3d tp = computeFormationPos(owner, 2.5);
                soldier.refreshPositionAndAngles(tp.x, owner.getY(), tp.z, soldier.getYaw(), soldier.getPitch());
                soldier.getNavigation().stop();
                return;
            }

            if (soldier.cohortCommand == CohortCommand.TESTUDO) {
                Vec3d slot = computeFormationPos(owner, 2.1); // Tightly < 3.5 blocks around commander
                soldier.getNavigation().startMovingTo(slot.x, slot.y, slot.z, 1.25);
            } else {
                Vec3d slot = computeFormationPos(owner, 3.0);
                soldier.getNavigation().startMovingTo(slot.x, slot.y, slot.z, 1.18);
            }
        }

        private Vec3d computeFormationPos(ServerPlayerEntity owner, double radius) {
            List<FactionWarriorEntity> peers = CohortManager.getNearbySoldiers(owner, CohortManager.COMMAND_RADIUS);
            int idx = Math.max(0, peers.indexOf(soldier));
            int count = Math.max(1, peers.size());
            double angle = (2.0 * Math.PI * idx) / count + Math.toRadians(owner.getYaw());
            return new Vec3d(
                    owner.getX() + Math.cos(angle) * radius,
                    owner.getY(),
                    owner.getZ() + Math.sin(angle) * radius);
        }
    }

    /**
     * Targets enemies attacking the cohort's commander or attacked by the commander.
     */
    private static final class CohortOwnerAssistGoal extends TrackTargetGoal {
        private final FactionWarriorEntity soldier;
        private @Nullable LivingEntity pendingTarget;

        CohortOwnerAssistGoal(FactionWarriorEntity soldier) {
            super(soldier, false);
            this.soldier = soldier;
            this.setControls(EnumSet.of(Control.TARGET));
        }

        @Override
        public boolean canStart() {
            if (!soldier.isRecruited()) return false;
            ServerPlayerEntity owner = soldier.getOnlineOwner();
            if (owner == null || owner.getWorld() != soldier.getWorld()) return false;

            LivingEntity candidate = owner.getAttacker();
            if (!isAcceptableTarget(owner, candidate)) {
                candidate = owner.getAttacking();
            }
            if (isAcceptableTarget(owner, candidate)) {
                this.pendingTarget = candidate;
                return true;
            }
            return false;
        }

        private boolean isAcceptableTarget(ServerPlayerEntity owner, @Nullable LivingEntity candidate) {
            if (candidate == null || !candidate.isAlive()) return false;
            if (soldier.isAlliedWith(candidate)) return false;
            if (candidate instanceof PassiveEntity) return false;
            if (soldier.cohortCommand == CohortCommand.CONSISTE && soldier.guardPos != null) {
                return candidate.getBlockPos().isWithinDistance(soldier.guardPos, 16.0);
            }
            return candidate.distanceTo(owner) <= 22.0;
        }

        @Override
        public void start() {
            this.mob.setTarget(this.pendingTarget);
            super.start();
        }
    }
}
