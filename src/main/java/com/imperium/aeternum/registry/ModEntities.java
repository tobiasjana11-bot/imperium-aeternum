package com.imperium.aeternum.registry;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.combat.ArenaLionEntity;
import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.entity.FactionWarriorEntity;
import com.imperium.aeternum.entity.PrimusPalusEntity;
import com.imperium.aeternum.entity.WarElephantEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

public final class ModEntities {
    public static final EntityType<FactionWarriorEntity> ROMAN_LEGIONARY = registerWarrior("roman_legionary", Faction.SPQR, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> ROMAN_CENTURION = registerWarrior("roman_centurion", Faction.SPQR, 0.65f, 2.0f);
    public static final EntityType<FactionWarriorEntity> GLADIATOR = registerWarrior("gladiator", Faction.ARENA, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> PUNIC_SPEARMAN = registerWarrior("punic_spearman", Faction.CARTHAGE, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> GERMANIC_BERSERKER = registerWarrior("germanic_berserker", Faction.GERMANIA, 0.65f, 2.0f);
    public static final EntityType<FactionWarriorEntity> CELTIC_WARRIOR = registerWarrior("celtic_warrior", Faction.GALLIA_CELTS, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> CELTIC_DRUID = registerWarrior("celtic_druid", Faction.GALLIA_CELTS, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> PARTHIAN_CATAPHRACT = registerWarrior("parthian_cataphract", Faction.PARTHIA, 0.65f, 2.0f);
    public static final EntityType<FactionWarriorEntity> EGYPTIAN_GUARDIAN = registerWarrior("egyptian_guardian", Faction.EGYPT, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> GREEK_HOPLITE = registerWarrior("greek_hoplite", Faction.HELLAS, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> DACIAN_FALXMAN = registerWarrior("dacian_falxman", Faction.DACIA, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> REBEL_LEGIONARY = registerWarrior("rebel_legionary", Faction.ROMAN_REBELS, 0.6f, 1.95f);
    public static final EntityType<FactionWarriorEntity> NUMIDIAN_SKIRMISHER = registerWarrior("numidian_skirmisher", Faction.NUMIDIA, 0.6f, 1.9f);
    public static final EntityType<ArenaLionEntity> ARENA_LION = register("arena_lion",
            EntityType.Builder.create(ArenaLionEntity::new, SpawnGroup.MONSTER).dimensions(0.95f, 1.25f));

    public static final EntityType<PrimusPalusEntity> PRIMUS_PALUS = register("primus_palus",
            EntityType.Builder.create(PrimusPalusEntity::new, SpawnGroup.MONSTER).dimensions(0.85f, 2.4f));
    public static final EntityType<WarElephantEntity> WAR_ELEPHANT = register("war_elephant",
            EntityType.Builder.create(WarElephantEntity::new, SpawnGroup.MONSTER).dimensions(2.4f, 3.2f));

    private static EntityType<FactionWarriorEntity> registerWarrior(String id, Faction faction, float w, float h) {
        return register(id, EntityType.Builder.<FactionWarriorEntity>create((type, world) ->
                new FactionWarriorEntity(type, world, faction, id), SpawnGroup.MONSTER).dimensions(w, h));
    }

    private static <T extends Entity> EntityType<T> register(String id, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, ImperiumMod.id(id));
        return Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
    }

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(ROMAN_LEGIONARY, FactionWarriorEntity.createWarriorAttributes(30, 6, 0.28, 6));
        FabricDefaultAttributeRegistry.register(ROMAN_CENTURION, FactionWarriorEntity.createWarriorAttributes(55, 8, 0.29, 10));
        FabricDefaultAttributeRegistry.register(GLADIATOR, FactionWarriorEntity.createWarriorAttributes(34, 7, 0.31, 4));
        FabricDefaultAttributeRegistry.register(PUNIC_SPEARMAN, FactionWarriorEntity.createWarriorAttributes(32, 6.5, 0.29, 5));
        FabricDefaultAttributeRegistry.register(GERMANIC_BERSERKER, FactionWarriorEntity.createWarriorAttributes(42, 8.5, 0.32, 3));
        FabricDefaultAttributeRegistry.register(CELTIC_WARRIOR, FactionWarriorEntity.createWarriorAttributes(32, 7, 0.31, 3));
        FabricDefaultAttributeRegistry.register(CELTIC_DRUID, FactionWarriorEntity.createWarriorAttributes(28, 5, 0.28, 2));
        FabricDefaultAttributeRegistry.register(PARTHIAN_CATAPHRACT, FactionWarriorEntity.createWarriorAttributes(48, 8, 0.27, 12));
        FabricDefaultAttributeRegistry.register(EGYPTIAN_GUARDIAN, FactionWarriorEntity.createWarriorAttributes(34, 7, 0.30, 5));
        FabricDefaultAttributeRegistry.register(GREEK_HOPLITE, FactionWarriorEntity.createWarriorAttributes(38, 6.5, 0.26, 10));
        FabricDefaultAttributeRegistry.register(DACIAN_FALXMAN, FactionWarriorEntity.createWarriorAttributes(34, 9.5, 0.30, 3));
        FabricDefaultAttributeRegistry.register(REBEL_LEGIONARY, FactionWarriorEntity.createWarriorAttributes(34, 7, 0.29, 6));
        FabricDefaultAttributeRegistry.register(NUMIDIAN_SKIRMISHER, FactionWarriorEntity.createWarriorAttributes(26, 6, 0.36, 2));
        FabricDefaultAttributeRegistry.register(ARENA_LION, ArenaLionEntity.createLionAttributes());
        FabricDefaultAttributeRegistry.register(PRIMUS_PALUS, PrimusPalusEntity.createBossAttributes());
        FabricDefaultAttributeRegistry.register(WAR_ELEPHANT, WarElephantEntity.createElephantAttributes());

        ImperiumMod.LOGGER.info("Registered IMPERIUM: AETERNUM v2.0 entities across 10 historical factions + 3D GeckoLib bosses & mounts.");
    }
}
