package com.imperium.aeternum.registry;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.item.*;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {
    // --- 1.21.4 Armor Materials ---
    private static ArmorMaterial makeArmor(String assetName, int durability, int helm, int chest, int legs, int boots, int ench, float toughness) {
        Map<EquipmentType, Integer> def = new EnumMap<>(EquipmentType.class);
        def.put(EquipmentType.HELMET, helm);
        def.put(EquipmentType.CHESTPLATE, chest);
        def.put(EquipmentType.LEGGINGS, legs);
        def.put(EquipmentType.BOOTS, boots);
        def.put(EquipmentType.BODY, chest);
        RegistryKey<EquipmentAsset> assetKey = RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, ImperiumMod.id(assetName));
        return new ArmorMaterial(durability, def, ench, SoundEvents.ITEM_ARMOR_EQUIP_IRON, toughness, 0.05f, ItemTags.IRON_TOOL_MATERIALS, assetKey);
    }

    public static final ArmorMaterial LORICA_SEGMENTATA_MAT = makeArmor("lorica_segmentata", 28, 3, 7, 6, 3, 12, 1.5f);
    public static final ArmorMaterial LORICA_HAMATA_MAT = makeArmor("lorica_hamata", 26, 2, 6, 5, 2, 14, 1.0f);
    public static final ArmorMaterial LORICA_SQUAMATA_MAT = makeArmor("lorica_squamata", 30, 3, 7, 6, 3, 15, 1.5f);
    public static final ArmorMaterial LORICA_MUSCULATA_MAT = makeArmor("lorica_musculata", 36, 4, 8, 7, 3, 18, 2.5f);
    public static final ArmorMaterial PRAETORIAN_GUARD_MAT = makeArmor("praetorian_guard", 40, 4, 9, 7, 4, 20, 3.0f);
    public static final ArmorMaterial GLADIATOR_MURMILLO_MAT = makeArmor("gladiator_murmillo", 28, 3, 6, 5, 3, 15, 1.5f);
    public static final ArmorMaterial SACRED_BAND_MAT = makeArmor("sacred_band", 30, 3, 7, 6, 3, 14, 1.5f);
    public static final ArmorMaterial GREEK_HOPLITE_MAT = makeArmor("greek_hoplite", 32, 3, 7, 6, 3, 16, 2.0f);
    public static final ArmorMaterial PARTHIAN_CATAPHRACT_MAT = makeArmor("parthian_cataphract", 36, 4, 8, 7, 3, 14, 2.5f);
    public static final ArmorMaterial BERSERKER_MAT = makeArmor("berserker", 26, 3, 6, 5, 3, 14, 1.0f);
    public static final ArmorMaterial CELTIC_CHIEFTAIN_MAT = makeArmor("celtic_chieftain", 28, 3, 6, 5, 3, 18, 1.2f);
    public static final ArmorMaterial EGYPTIAN_PHARAOH_MAT = makeArmor("egyptian_pharaoh", 34, 4, 7, 6, 3, 22, 2.0f);
    public static final ArmorMaterial CORONA_AUREA_MAT = makeArmor("corona_aurea", 40, 4, 4, 4, 4, 25, 3.0f);

    // --- Weapons & Shields ---
    public static final Item GLADIUS = register("gladius", s -> new GladiusItem(ToolMaterial.IRON, 4, -2.1f, false, s), new Item.Settings());
    public static final Item PRIMUS_PALUS_GLADIUS = register("primus_palus_gladius", s -> new GladiusItem(ToolMaterial.DIAMOND, 6, -1.9f, true, s), new Item.Settings());
    public static final Item PILUM = register("pilum", PilumItem::new, new Item.Settings().maxCount(16));
    public static final Item SPATHA = register("spatha", s -> new SwordItem(ToolMaterial.IRON, 5, -2.5f, s), new Item.Settings());
    public static final Item HASTA = register("hasta", s -> new SwordItem(ToolMaterial.IRON, 4, -2.6f, s), new Item.Settings());
    public static final Item SCUTUM = register("scutum", ScutumItem::new, new Item.Settings().maxDamage(512));

    public static final Item TRIDENS = register("tridens", s -> new SwordItem(ToolMaterial.IRON, 5, -2.5f, s), new Item.Settings());
    public static final Item RETE = register("rete", ReteItem::new, new Item.Settings().maxCount(1));
    public static final Item SICA = register("sica", s -> new SwordItem(ToolMaterial.IRON, 3, -1.8f, s), new Item.Settings());

    public static final Item FALCATA = register("falcata", s -> new SwordItem(ToolMaterial.IRON, 5, -2.3f, s), new Item.Settings());
    public static final Item PUNIC_SHIELD = register("punic_shield", ScutumItem::new, new Item.Settings().maxDamage(448));
    public static final Item CARTHAGE_WAR_HORN = register("carthage_war_horn", s -> new WarHornItem("HANNIBAL AD PORTAS! Karthagos Kriegshorn erschallt!", s), new Item.Settings().maxCount(1));

    public static final Item FRAMEA = register("framea", s -> new SwordItem(ToolMaterial.IRON, 4, -2.4f, s), new Item.Settings());
    public static final Item FRANCISCA = register("francisca", PilumItem::new, new Item.Settings().maxCount(16));
    public static final Item SEAX = register("seax", s -> new SwordItem(ToolMaterial.IRON, 3, -1.9f, s), new Item.Settings());

    public static final Item CELTIC_LONGSWORD = register("celtic_longsword", s -> new SwordItem(ToolMaterial.IRON, 5, -2.4f, s), new Item.Settings());
    public static final Item CARNYX = register("carnyx", s -> new WarHornItem("CARNYX! Der Kriegsruf der Kelten hallt über das Feld!", s), new Item.Settings().maxCount(1));
    public static final Item PARTHIAN_BOW = register("parthian_bow", com.imperium.aeternum.combat.ParthianBowItem::new, new Item.Settings().maxDamage(640));
    public static final Item AKINAKES = register("akinakes", s -> new SwordItem(ToolMaterial.DIAMOND, 4, -2.0f, s), new Item.Settings());
    public static final Item KHOPESH = register("khopesh", s -> new SwordItem(ToolMaterial.GOLD, 6, -2.2f, s), new Item.Settings().maxDamage(480));
    public static final Item XIPHOS = register("xiphos", s -> new SwordItem(ToolMaterial.IRON, 4, -2.1f, s), new Item.Settings());
    public static final Item HOPLITE_ASPIS = register("hoplite_aspis", ScutumItem::new, new Item.Settings().maxDamage(480));
    public static final Item DACIAN_FALX = register("dacian_falx", s -> new SwordItem(ToolMaterial.DIAMOND, 6, -2.7f, s), new Item.Settings());

    // --- 12 Authentic Ancient Armor Sets (All Dyeable & 11-Material Armor-Trimmable!) ---
    public static final Item LORICA_SEGMENTATA_HELMET = registerArmor("lorica_segmentata_helmet", LORICA_SEGMENTATA_MAT, EquipmentType.HELMET);
    public static final Item LORICA_SEGMENTATA_CHESTPLATE = registerArmor("lorica_segmentata_chestplate", LORICA_SEGMENTATA_MAT, EquipmentType.CHESTPLATE);
    public static final Item LORICA_SEGMENTATA_LEGGINGS = registerArmor("lorica_segmentata_leggings", LORICA_SEGMENTATA_MAT, EquipmentType.LEGGINGS);
    public static final Item LORICA_SEGMENTATA_BOOTS = registerArmor("lorica_segmentata_boots", LORICA_SEGMENTATA_MAT, EquipmentType.BOOTS);

    public static final Item LORICA_HAMATA_HELMET = registerArmor("lorica_hamata_helmet", LORICA_HAMATA_MAT, EquipmentType.HELMET);
    public static final Item LORICA_HAMATA_CHESTPLATE = registerArmor("lorica_hamata_chestplate", LORICA_HAMATA_MAT, EquipmentType.CHESTPLATE);
    public static final Item LORICA_HAMATA_LEGGINGS = registerArmor("lorica_hamata_leggings", LORICA_HAMATA_MAT, EquipmentType.LEGGINGS);
    public static final Item LORICA_HAMATA_BOOTS = registerArmor("lorica_hamata_boots", LORICA_HAMATA_MAT, EquipmentType.BOOTS);

    public static final Item LORICA_SQUAMATA_HELMET = registerArmor("lorica_squamata_helmet", LORICA_SQUAMATA_MAT, EquipmentType.HELMET);
    public static final Item LORICA_SQUAMATA_CHESTPLATE = registerArmor("lorica_squamata_chestplate", LORICA_SQUAMATA_MAT, EquipmentType.CHESTPLATE);
    public static final Item LORICA_SQUAMATA_LEGGINGS = registerArmor("lorica_squamata_leggings", LORICA_SQUAMATA_MAT, EquipmentType.LEGGINGS);
    public static final Item LORICA_SQUAMATA_BOOTS = registerArmor("lorica_squamata_boots", LORICA_SQUAMATA_MAT, EquipmentType.BOOTS);

    public static final Item LORICA_MUSCULATA_HELMET = registerArmor("lorica_musculata_helmet", LORICA_MUSCULATA_MAT, EquipmentType.HELMET);
    public static final Item LORICA_MUSCULATA_CHESTPLATE = registerArmor("lorica_musculata_chestplate", LORICA_MUSCULATA_MAT, EquipmentType.CHESTPLATE);
    public static final Item LORICA_MUSCULATA_LEGGINGS = registerArmor("lorica_musculata_leggings", LORICA_MUSCULATA_MAT, EquipmentType.LEGGINGS);
    public static final Item LORICA_MUSCULATA_BOOTS = registerArmor("lorica_musculata_boots", LORICA_MUSCULATA_MAT, EquipmentType.BOOTS);

    public static final Item PRAETORIAN_GUARD_HELMET = registerArmor("praetorian_guard_helmet", PRAETORIAN_GUARD_MAT, EquipmentType.HELMET);
    public static final Item PRAETORIAN_GUARD_CHESTPLATE = registerArmor("praetorian_guard_chestplate", PRAETORIAN_GUARD_MAT, EquipmentType.CHESTPLATE);
    public static final Item PRAETORIAN_GUARD_LEGGINGS = registerArmor("praetorian_guard_leggings", PRAETORIAN_GUARD_MAT, EquipmentType.LEGGINGS);
    public static final Item PRAETORIAN_GUARD_BOOTS = registerArmor("praetorian_guard_boots", PRAETORIAN_GUARD_MAT, EquipmentType.BOOTS);

    public static final Item GLADIATOR_MURMILLO_HELMET = registerArmor("gladiator_murmillo_helmet", GLADIATOR_MURMILLO_MAT, EquipmentType.HELMET);
    public static final Item GLADIATOR_MURMILLO_CHESTPLATE = registerArmor("gladiator_murmillo_chestplate", GLADIATOR_MURMILLO_MAT, EquipmentType.CHESTPLATE);
    public static final Item GLADIATOR_MURMILLO_LEGGINGS = registerArmor("gladiator_murmillo_leggings", GLADIATOR_MURMILLO_MAT, EquipmentType.LEGGINGS);
    public static final Item GLADIATOR_MURMILLO_BOOTS = registerArmor("gladiator_murmillo_boots", GLADIATOR_MURMILLO_MAT, EquipmentType.BOOTS);

    public static final Item SACRED_BAND_HELMET = registerArmor("sacred_band_helmet", SACRED_BAND_MAT, EquipmentType.HELMET);
    public static final Item SACRED_BAND_CHESTPLATE = registerArmor("sacred_band_chestplate", SACRED_BAND_MAT, EquipmentType.CHESTPLATE);
    public static final Item SACRED_BAND_LEGGINGS = registerArmor("sacred_band_leggings", SACRED_BAND_MAT, EquipmentType.LEGGINGS);
    public static final Item SACRED_BAND_BOOTS = registerArmor("sacred_band_boots", SACRED_BAND_MAT, EquipmentType.BOOTS);

    public static final Item GREEK_HOPLITE_HELMET = registerArmor("greek_hoplite_helmet", GREEK_HOPLITE_MAT, EquipmentType.HELMET);
    public static final Item GREEK_HOPLITE_CHESTPLATE = registerArmor("greek_hoplite_chestplate", GREEK_HOPLITE_MAT, EquipmentType.CHESTPLATE);
    public static final Item GREEK_HOPLITE_LEGGINGS = registerArmor("greek_hoplite_leggings", GREEK_HOPLITE_MAT, EquipmentType.LEGGINGS);
    public static final Item GREEK_HOPLITE_BOOTS = registerArmor("greek_hoplite_boots", GREEK_HOPLITE_MAT, EquipmentType.BOOTS);

    public static final Item PARTHIAN_CATAPHRACT_HELMET = registerArmor("parthian_cataphract_helmet", PARTHIAN_CATAPHRACT_MAT, EquipmentType.HELMET);
    public static final Item PARTHIAN_CATAPHRACT_CHESTPLATE = registerArmor("parthian_cataphract_chestplate", PARTHIAN_CATAPHRACT_MAT, EquipmentType.CHESTPLATE);
    public static final Item PARTHIAN_CATAPHRACT_LEGGINGS = registerArmor("parthian_cataphract_leggings", PARTHIAN_CATAPHRACT_MAT, EquipmentType.LEGGINGS);
    public static final Item PARTHIAN_CATAPHRACT_BOOTS = registerArmor("parthian_cataphract_boots", PARTHIAN_CATAPHRACT_MAT, EquipmentType.BOOTS);

    public static final Item BERSERKER_HELMET = registerArmor("berserker_helmet", BERSERKER_MAT, EquipmentType.HELMET);
    public static final Item BERSERKER_CHESTPLATE = registerArmor("berserker_chestplate", BERSERKER_MAT, EquipmentType.CHESTPLATE);
    public static final Item BERSERKER_LEGGINGS = registerArmor("berserker_leggings", BERSERKER_MAT, EquipmentType.LEGGINGS);
    public static final Item BERSERKER_BOOTS = registerArmor("berserker_boots", BERSERKER_MAT, EquipmentType.BOOTS);

    public static final Item CELTIC_CHIEFTAIN_HELMET = registerArmor("celtic_chieftain_helmet", CELTIC_CHIEFTAIN_MAT, EquipmentType.HELMET);
    public static final Item CELTIC_CHIEFTAIN_CHESTPLATE = registerArmor("celtic_chieftain_chestplate", CELTIC_CHIEFTAIN_MAT, EquipmentType.CHESTPLATE);
    public static final Item CELTIC_CHIEFTAIN_LEGGINGS = registerArmor("celtic_chieftain_leggings", CELTIC_CHIEFTAIN_MAT, EquipmentType.LEGGINGS);
    public static final Item CELTIC_CHIEFTAIN_BOOTS = registerArmor("celtic_chieftain_boots", CELTIC_CHIEFTAIN_MAT, EquipmentType.BOOTS);

    public static final Item EGYPTIAN_PHARAOH_HELMET = registerArmor("egyptian_pharaoh_helmet", EGYPTIAN_PHARAOH_MAT, EquipmentType.HELMET);
    public static final Item EGYPTIAN_PHARAOH_CHESTPLATE = registerArmor("egyptian_pharaoh_chestplate", EGYPTIAN_PHARAOH_MAT, EquipmentType.CHESTPLATE);
    public static final Item EGYPTIAN_PHARAOH_LEGGINGS = registerArmor("egyptian_pharaoh_leggings", EGYPTIAN_PHARAOH_MAT, EquipmentType.LEGGINGS);
    public static final Item EGYPTIAN_PHARAOH_BOOTS = registerArmor("egyptian_pharaoh_boots", EGYPTIAN_PHARAOH_MAT, EquipmentType.BOOTS);

    public static final Item CORONA_AUREA = registerArmor("corona_aurea", CORONA_AUREA_MAT, EquipmentType.HELMET);

    // --- Special & Edicts ---
    public static final Item IGNIS_VESTAE = register("ignis_vestae", IgnisVestaeItem::new, new Item.Settings().maxCount(1));
    public static final Item TABULA_HONORUM = register("tabula_honorum", TabulaHonorumItem::new, new Item.Settings().maxCount(1));
    public static final Item CODEX_IMPERII = register("codex_imperii", CodexImperiiItem::new, new Item.Settings().maxCount(1));
    public static final Item EDICT_BRONZE = register("edict_bronze", Item::new, new Item.Settings().maxCount(16));
    public static final Item EDICT_SILVER = register("edict_silver", Item::new, new Item.Settings().maxCount(16));
    public static final Item EDICT_GOLD = register("edict_gold", Item::new, new Item.Settings().maxCount(16));

    // --- Currency & Trade Goods ---
    public static final Item COIN_AS = register("coin_as", Item::new, new Item.Settings());
    public static final Item COIN_SESTERTIUS = register("coin_sestertius", Item::new, new Item.Settings());
    public static final Item COIN_DENARIUS = register("coin_denarius", Item::new, new Item.Settings());
    public static final Item COIN_AUREUS = register("coin_aureus", Item::new, new Item.Settings());
    public static final Item RAW_ORICHALCUM = register("raw_orichalcum", Item::new, new Item.Settings());
    public static final Item ORICHALCUM_INGOT = register("orichalcum_ingot", Item::new, new Item.Settings());
    public static final Item TYRIAN_PURPLE = register("tyrian_purple", Item::new, new Item.Settings());
    public static final Item BALTIC_AMBER = register("baltic_amber", Item::new, new Item.Settings());

    // --- Roman & Ancient Food / Drinks ---
    public static final Item PULS = registerFood("puls", 5, 0.6f, null);
    public static final Item PANIS_QUADRATUS = registerFood("panis_quadratus", 7, 0.8f, null);
    public static final Item GARUM = registerFood("garum", 4, 0.5f, new StatusEffectInstance(StatusEffects.HASTE, 300, 0));
    public static final Item MORETUM = registerFood("moretum", 6, 0.7f, null);
    public static final Item LUCANICA = registerFood("lucanica", 9, 0.9f, null);
    public static final Item GLOBULI = registerFood("globuli", 5, 0.6f, new StatusEffectInstance(StatusEffects.SPEED, 300, 0));
    public static final Item MULSUM = registerDrink("mulsum", 4, 0.6f, new StatusEffectInstance(StatusEffects.REGENERATION, 240, 0));
    public static final Item POSCA = registerDrink("posca", 3, 0.5f, new StatusEffectInstance(StatusEffects.RESISTANCE, 300, 0));
    public static final Item FALERNIAN_WINE = registerDrink("falernian_wine", 6, 0.8f, new StatusEffectInstance(StatusEffects.STRENGTH, 400, 1));
    public static final Item OLIVES = registerFood("olives", 3, 0.4f, null);
    public static final Item GRAPES = registerFood("grapes", 3, 0.4f, null);
    public static final Item POMEGRANATE = registerFood("pomegranate", 4, 0.5f, null);
    public static final Item DATES = registerFood("dates", 4, 0.5f, null);
    public static final Item DATE_HONEY_FLATBREAD = registerFood("date_honey_flatbread", 8, 0.85f, new StatusEffectInstance(StatusEffects.SATURATION, 100, 0));

    // --- Spawn Eggs (registered after ModEntities) ---
    public static Item LEGIONARY_SPAWN_EGG;
    public static Item CENTURION_SPAWN_EGG;
    public static Item GLADIATOR_SPAWN_EGG;
    public static Item PRIMUS_PALUS_SPAWN_EGG;
    public static Item WAR_ELEPHANT_SPAWN_EGG;
    public static Item PUNIC_SPEARMAN_SPAWN_EGG;
    public static Item GERMANIC_BERSERKER_SPAWN_EGG;
    public static Item CELTIC_WARRIOR_SPAWN_EGG;
    public static Item CELTIC_DRUID_SPAWN_EGG;
    public static Item PARTHIAN_CATAPHRACT_SPAWN_EGG;
    public static Item EGYPTIAN_GUARDIAN_SPAWN_EGG;
    public static Item GREEK_HOPLITE_SPAWN_EGG;
    public static Item DACIAN_FALXMAN_SPAWN_EGG;
    public static Item REBEL_LEGIONARY_SPAWN_EGG;
    public static Item NUMIDIAN_SKIRMISHER_SPAWN_EGG;
    public static Item ARENA_LION_SPAWN_EGG;

    private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ImperiumMod.id(name));
        return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
    }

    private static Item registerArmor(String name, ArmorMaterial mat, EquipmentType type) {
        return register(name, s -> new ArmorItem(mat, type, s), new Item.Settings());
    }

    private static Item registerFood(String name, int nutrition, float sat, StatusEffectInstance effect) {
        FoodComponent food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(sat).alwaysEdible().build();
        Item.Settings s = new Item.Settings().food(food);
        if (effect != null) {
            ConsumableComponent cons = ConsumableComponents.food().consumeEffect(new ApplyEffectsConsumeEffect(effect, 1.0f)).build();
            s = s.food(food, cons);
        }
        return register(name, Item::new, s);
    }

    private static Item registerDrink(String name, int nutrition, float sat, StatusEffectInstance effect) {
        FoodComponent food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(sat).alwaysEdible().build();
        ConsumableComponent cons = ConsumableComponents.drink().consumeEffect(new ApplyEffectsConsumeEffect(effect, 1.0f)).build();
        return register(name, Item::new, new Item.Settings().food(food, cons));
    }

    public static void registerSpawnEggs() {
        LEGIONARY_SPAWN_EGG = register("legionary_spawn_egg", s -> new SpawnEggItem(ModEntities.ROMAN_LEGIONARY, s), new Item.Settings());
        CENTURION_SPAWN_EGG = register("centurion_spawn_egg", s -> new SpawnEggItem(ModEntities.ROMAN_CENTURION, s), new Item.Settings());
        GLADIATOR_SPAWN_EGG = register("gladiator_spawn_egg", s -> new SpawnEggItem(ModEntities.GLADIATOR, s), new Item.Settings());
        PRIMUS_PALUS_SPAWN_EGG = register("primus_palus_spawn_egg", s -> new SpawnEggItem(ModEntities.PRIMUS_PALUS, s), new Item.Settings());
        WAR_ELEPHANT_SPAWN_EGG = register("war_elephant_spawn_egg", s -> new SpawnEggItem(ModEntities.WAR_ELEPHANT, s), new Item.Settings());
        PUNIC_SPEARMAN_SPAWN_EGG = register("punic_spearman_spawn_egg", s -> new SpawnEggItem(ModEntities.PUNIC_SPEARMAN, s), new Item.Settings());
        GERMANIC_BERSERKER_SPAWN_EGG = register("germanic_berserker_spawn_egg", s -> new SpawnEggItem(ModEntities.GERMANIC_BERSERKER, s), new Item.Settings());
        CELTIC_WARRIOR_SPAWN_EGG = register("celtic_warrior_spawn_egg", s -> new SpawnEggItem(ModEntities.CELTIC_WARRIOR, s), new Item.Settings());
        CELTIC_DRUID_SPAWN_EGG = register("celtic_druid_spawn_egg", s -> new SpawnEggItem(ModEntities.CELTIC_DRUID, s), new Item.Settings());
        PARTHIAN_CATAPHRACT_SPAWN_EGG = register("parthian_cataphract_spawn_egg", s -> new SpawnEggItem(ModEntities.PARTHIAN_CATAPHRACT, s), new Item.Settings());
        EGYPTIAN_GUARDIAN_SPAWN_EGG = register("egyptian_guardian_spawn_egg", s -> new SpawnEggItem(ModEntities.EGYPTIAN_GUARDIAN, s), new Item.Settings());
        GREEK_HOPLITE_SPAWN_EGG = register("greek_hoplite_spawn_egg", s -> new SpawnEggItem(ModEntities.GREEK_HOPLITE, s), new Item.Settings());
        DACIAN_FALXMAN_SPAWN_EGG = register("dacian_falxman_spawn_egg", s -> new SpawnEggItem(ModEntities.DACIAN_FALXMAN, s), new Item.Settings());
        REBEL_LEGIONARY_SPAWN_EGG = register("rebel_legionary_spawn_egg", s -> new SpawnEggItem(ModEntities.REBEL_LEGIONARY, s), new Item.Settings());
        NUMIDIAN_SKIRMISHER_SPAWN_EGG = register("numidian_skirmisher_spawn_egg", s -> new SpawnEggItem(ModEntities.NUMIDIAN_SKIRMISHER, s), new Item.Settings());
        ARENA_LION_SPAWN_EGG = register("arena_lion_spawn_egg", s -> new SpawnEggItem(ModEntities.ARENA_LION, s), new Item.Settings());

        Registry.register(Registries.ITEM_GROUP, ImperiumMod.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(GLADIUS))
                .displayName(Text.translatable("itemGroup.imperium.main"))
                .entries((ctx, e) -> {
                    // Key tools & blocks
                    e.add(CODEX_IMPERII); e.add(IGNIS_VESTAE); e.add(TABULA_HONORUM);
                    e.add(EDICT_BRONZE); e.add(EDICT_SILVER); e.add(EDICT_GOLD);
                    e.add(ModBlocks.ARENA_ALTAR); e.add(ModBlocks.TRAVERTINE); e.add(ModBlocks.POLISHED_TRAVERTINE);
                    e.add(ModBlocks.TRAVERTINE_BRICKS); e.add(ModBlocks.ROMAN_PILLAR); e.add(ModBlocks.CARRARA_MARBLE);
                    e.add(ModBlocks.TERRACOTTA_TILES); e.add(ModBlocks.ROMAN_MOSAIC_EAGLE); e.add(ModBlocks.ROMAN_MOSAIC_WAVE);
                    e.add(ModBlocks.ROMAN_MOSAIC_SUN); e.add(ModBlocks.OPUS_RETICULATUM); e.add(ModBlocks.ARENA_SAND);
                    e.add(ModBlocks.ORICHALCUM_ORE); e.add(ModBlocks.ORICHALCUM_BLOCK); e.add(ModBlocks.CULINA_PRESS);
                    e.add(ModBlocks.ROMAN_BRAZIER); e.add(ModBlocks.AMPHORA_BLOCK);
                    // Weapons, shields, standards & chariots
                    for (Item combatItem : com.imperium.aeternum.combat.CombatContent.getCombatItems()) {
                        e.add(combatItem);
                    }
                    e.add(GLADIUS); e.add(PRIMUS_PALUS_GLADIUS); e.add(PILUM); e.add(SPATHA); e.add(HASTA); e.add(SCUTUM);
                    e.add(TRIDENS); e.add(RETE); e.add(SICA); e.add(FALCATA); e.add(PUNIC_SHIELD); e.add(CARTHAGE_WAR_HORN);
                    e.add(FRAMEA); e.add(FRANCISCA); e.add(SEAX); e.add(CELTIC_LONGSWORD); e.add(CARNYX);
                    e.add(PARTHIAN_BOW); e.add(AKINAKES); e.add(KHOPESH); e.add(XIPHOS); e.add(HOPLITE_ASPIS); e.add(DACIAN_FALX);
                    // 12 Ancient Armor Sets (All Dyeable & Armor-Trimmable!)
                    e.add(CORONA_AUREA);
                    e.add(LORICA_SEGMENTATA_HELMET); e.add(LORICA_SEGMENTATA_CHESTPLATE); e.add(LORICA_SEGMENTATA_LEGGINGS); e.add(LORICA_SEGMENTATA_BOOTS);
                    e.add(LORICA_HAMATA_HELMET); e.add(LORICA_HAMATA_CHESTPLATE); e.add(LORICA_HAMATA_LEGGINGS); e.add(LORICA_HAMATA_BOOTS);
                    e.add(LORICA_SQUAMATA_HELMET); e.add(LORICA_SQUAMATA_CHESTPLATE); e.add(LORICA_SQUAMATA_LEGGINGS); e.add(LORICA_SQUAMATA_BOOTS);
                    e.add(LORICA_MUSCULATA_HELMET); e.add(LORICA_MUSCULATA_CHESTPLATE); e.add(LORICA_MUSCULATA_LEGGINGS); e.add(LORICA_MUSCULATA_BOOTS);
                    e.add(PRAETORIAN_GUARD_HELMET); e.add(PRAETORIAN_GUARD_CHESTPLATE); e.add(PRAETORIAN_GUARD_LEGGINGS); e.add(PRAETORIAN_GUARD_BOOTS);
                    e.add(GLADIATOR_MURMILLO_HELMET); e.add(GLADIATOR_MURMILLO_CHESTPLATE); e.add(GLADIATOR_MURMILLO_LEGGINGS); e.add(GLADIATOR_MURMILLO_BOOTS);
                    e.add(SACRED_BAND_HELMET); e.add(SACRED_BAND_CHESTPLATE); e.add(SACRED_BAND_LEGGINGS); e.add(SACRED_BAND_BOOTS);
                    e.add(GREEK_HOPLITE_HELMET); e.add(GREEK_HOPLITE_CHESTPLATE); e.add(GREEK_HOPLITE_LEGGINGS); e.add(GREEK_HOPLITE_BOOTS);
                    e.add(PARTHIAN_CATAPHRACT_HELMET); e.add(PARTHIAN_CATAPHRACT_CHESTPLATE); e.add(PARTHIAN_CATAPHRACT_LEGGINGS); e.add(PARTHIAN_CATAPHRACT_BOOTS);
                    e.add(BERSERKER_HELMET); e.add(BERSERKER_CHESTPLATE); e.add(BERSERKER_LEGGINGS); e.add(BERSERKER_BOOTS);
                    e.add(CELTIC_CHIEFTAIN_HELMET); e.add(CELTIC_CHIEFTAIN_CHESTPLATE); e.add(CELTIC_CHIEFTAIN_LEGGINGS); e.add(CELTIC_CHIEFTAIN_BOOTS);
                    e.add(EGYPTIAN_PHARAOH_HELMET); e.add(EGYPTIAN_PHARAOH_CHESTPLATE); e.add(EGYPTIAN_PHARAOH_LEGGINGS); e.add(EGYPTIAN_PHARAOH_BOOTS);
                    // Currency & food
                    e.add(COIN_AS); e.add(COIN_SESTERTIUS); e.add(COIN_DENARIUS); e.add(COIN_AUREUS);
                    e.add(RAW_ORICHALCUM); e.add(ORICHALCUM_INGOT); e.add(TYRIAN_PURPLE); e.add(BALTIC_AMBER);
                    e.add(PULS); e.add(PANIS_QUADRATUS); e.add(GARUM); e.add(MORETUM); e.add(LUCANICA); e.add(GLOBULI);
                    e.add(MULSUM); e.add(POSCA); e.add(FALERNIAN_WINE); e.add(OLIVES); e.add(GRAPES); e.add(POMEGRANATE);
                    e.add(DATES); e.add(DATE_HONEY_FLATBREAD);
                    // Spawn eggs
                    e.add(LEGIONARY_SPAWN_EGG); e.add(CENTURION_SPAWN_EGG); e.add(GLADIATOR_SPAWN_EGG);
                    e.add(PRIMUS_PALUS_SPAWN_EGG); e.add(WAR_ELEPHANT_SPAWN_EGG); e.add(PUNIC_SPEARMAN_SPAWN_EGG);
                    e.add(GERMANIC_BERSERKER_SPAWN_EGG); e.add(CELTIC_WARRIOR_SPAWN_EGG); e.add(CELTIC_DRUID_SPAWN_EGG);
                    e.add(PARTHIAN_CATAPHRACT_SPAWN_EGG); e.add(EGYPTIAN_GUARDIAN_SPAWN_EGG); e.add(GREEK_HOPLITE_SPAWN_EGG);
                    e.add(DACIAN_FALXMAN_SPAWN_EGG); e.add(REBEL_LEGIONARY_SPAWN_EGG); e.add(NUMIDIAN_SKIRMISHER_SPAWN_EGG);
                    e.add(ARENA_LION_SPAWN_EGG);
                })
                .build());
    }

    public static void initialize() {
        ImperiumMod.LOGGER.info("Registered IMPERIUM: AETERNUM items, weapons, armor & Roman cuisine.");
    }
}
