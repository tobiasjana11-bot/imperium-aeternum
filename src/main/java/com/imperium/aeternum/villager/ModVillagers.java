package com.imperium.aeternum.villager;

import com.google.common.collect.ImmutableSet;
import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModItems;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;

import java.util.Optional;

/**
 * 5 Custom Roman Villager Professions with full 5-Tier (Novice to Master) Denarius/Aureus
 * & asymmetric Periplus long-distance trade economies:
 * Fabrus (Master Armorer), Lanista (Arena Promoter), Popinarius (Vintner/Chef),
 * Mercator (Periplus Long-Distance Merchant), Praetor (Imperial Magistrate).
 */
public final class ModVillagers {
    public static VillagerProfession FABRUS;
    public static VillagerProfession LANISTA;
    public static VillagerProfession POPINARIUS;
    public static VillagerProfession MERCATOR;
    public static VillagerProfession PRAETOR;

    private static VillagerProfession registerProfession(String name, Block workstation) {
        RegistryKey<PointOfInterestType> poiKey = RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, ImperiumMod.id(name + "_poi"));
        PointOfInterestHelper.register(ImperiumMod.id(name + "_poi"), 1, 1, workstation);

        return Registry.register(Registries.VILLAGER_PROFESSION, ImperiumMod.id(name),
                new VillagerProfession(
                        ImperiumMod.MOD_ID + "." + name,
                        entry -> entry.matchesKey(poiKey),
                        entry -> entry.matchesKey(poiKey),
                        ImmutableSet.of(),
                        ImmutableSet.of(),
                        SoundEvents.ENTITY_VILLAGER_WORK_WEAPONSMITH));
    }

    public static void initialize() {
        FABRUS = registerProfession("fabrus", ModBlocks.ROMAN_BRAZIER);
        LANISTA = registerProfession("lanista", ModBlocks.ARENA_ALTAR);
        POPINARIUS = registerProfession("popinarius", ModBlocks.CULINA_PRESS);
        MERCATOR = registerProfession("mercator", ModBlocks.AMPHORA_BLOCK);
        PRAETOR = registerProfession("praetor", ModBlocks.ORICHALCUM_BLOCK);

        registerFabrusTrades();
        registerLanistaTrades();
        registerPopinariusTrades();
        registerMercatorTrades();
        registerPraetorTrades();

        ImperiumMod.LOGGER.info("Registered 5 custom Roman Villager professions across all 5 trade tiers (Novice to Master).");
    }

    /**
     * FABRUS — Legionary Weaponsmith & Orichalcum Master Forger (Levels 1-5).
     */
    private static void registerFabrusTrades() {
        // Level 1: Novice — Basic Legionary Blades, Pila & Forge Iron Supply
        TradeOfferHelper.registerVillagerOffers(FABRUS, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(Items.IRON_INGOT, 4), new ItemStack(ModItems.COIN_DENARIUS, 3), 12, 3, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AS, 16), new ItemStack(ModItems.COIN_SESTERTIUS, 4), 16, 2, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 6), new ItemStack(ModItems.GLADIUS), 8, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 5), new ItemStack(ModItems.PILUM, 4), 10, 4, 0.05f));
        });

        // Level 2: Apprentice — Scutum Shields, Spears & Lorica Hamata Chainmail
        TradeOfferHelper.registerVillagerOffers(FABRUS, 2, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.SCUTUM), 6, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 7), new ItemStack(ModItems.HASTA), 6, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 6), new ItemStack(ModItems.LORICA_HAMATA_HELMET), 6, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 9), new ItemStack(ModItems.LORICA_HAMATA_CHESTPLATE), 5, 10, 0.05f));
        });

        // Level 3: Journeyman — Full Lorica Segmentata & Cavalry Spatha
        TradeOfferHelper.registerVillagerOffers(FABRUS, 3, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.LORICA_SEGMENTATA_HELMET), 5, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 12), new ItemStack(ModItems.LORICA_SEGMENTATA_CHESTPLATE), 4, 15, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.LORICA_SEGMENTATA_LEGGINGS), 4, 14, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 7), new ItemStack(ModItems.LORICA_SEGMENTATA_BOOTS), 5, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.SPATHA), 5, 14, 0.05f));
        });

        // Level 4: Expert — Orichalcum Smelting, Scale Armor & Dacian Heavy Blades
        TradeOfferHelper.registerVillagerOffers(FABRUS, 4, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.RAW_ORICHALCUM, 3), Optional.of(new TradedItem(ModItems.COIN_DENARIUS, 4)), new ItemStack(ModItems.ORICHALCUM_INGOT, 2), 8, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 14), new ItemStack(ModItems.LORICA_SQUAMATA_CHESTPLATE), 4, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 11), new ItemStack(ModItems.LORICA_SQUAMATA_LEGGINGS), 4, 18, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 14), new ItemStack(ModItems.DACIAN_FALX), 3, 22, 0.05f));
        });

        // Level 5: Master — Orichalcum Masterwork Forging & Officer Cuirasses
        TradeOfferHelper.registerVillagerOffers(FABRUS, 5, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.ORICHALCUM_INGOT, 2), Optional.of(new TradedItem(ModItems.COIN_AUREUS, 2)), new ItemStack(ModItems.LORICA_MUSCULATA_CHESTPLATE), 3, 30, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.ORICHALCUM_INGOT, 1), Optional.of(new TradedItem(ModItems.COIN_AUREUS, 1)), new ItemStack(ModItems.LORICA_MUSCULATA_HELMET), 3, 28, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.ORICHALCUM_INGOT, 3), Optional.of(new TradedItem(ModItems.COIN_AUREUS, 3)), new ItemStack(ModItems.PRIMUS_PALUS_GLADIUS), 2, 35, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.ORICHALCUM_INGOT, 4), new ItemStack(ModBlocks.ORICHALCUM_BLOCK), 4, 25, 0.05f));
        });
    }

    /**
     * LANISTA — Ludus Gladiator Trainer & Amphitheater Munera Master (Levels 1-5).
     */
    private static void registerLanistaTrades() {
        // Level 1: Novice — Bronze Edicts, Thraex Sica & Arena Sand
        TradeOfferHelper.registerVillagerOffers(LANISTA, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModItems.EDICT_BRONZE), 12, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 6), new ItemStack(ModItems.SICA), 8, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModBlocks.ARENA_SAND, 8), 16, 3, 0.05f));
        });

        // Level 2: Apprentice — Retiarius Net & Trident + Gladiator Posca Ration
        TradeOfferHelper.registerVillagerOffers(LANISTA, 2, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 7), new ItemStack(ModItems.RETE), 6, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 9), new ItemStack(ModItems.TRIDENS), 6, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModItems.POSCA, 3), 10, 6, 0.05f));
        });

        // Level 3: Journeyman — Silver Edicts & Murmillo Heavy Gladiator Armor
        TradeOfferHelper.registerVillagerOffers(LANISTA, 3, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.EDICT_SILVER), 8, 15, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 9), new ItemStack(ModItems.GLADIATOR_MURMILLO_HELMET), 4, 14, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 12), new ItemStack(ModItems.GLADIATOR_MURMILLO_CHESTPLATE), 4, 16, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.GLADIATOR_MURMILLO_LEGGINGS), 4, 14, 0.05f));
        });

        // Level 4: Expert — Exotic Arena Trophy Gear
        TradeOfferHelper.registerVillagerOffers(LANISTA, 4, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.GLADIATOR_MURMILLO_BOOTS), 5, 18, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 11), new ItemStack(ModItems.FALCATA), 4, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.PUNIC_SHIELD), 4, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 14), new ItemStack(ModItems.BERSERKER_CHESTPLATE), 3, 22, 0.05f));
        });

        // Level 5: Master — Gold Boss Edicts, Champion Gladius & War Horns
        TradeOfferHelper.registerVillagerOffers(LANISTA, 5, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.EDICT_GOLD), 4, 30, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), Optional.of(new TradedItem(ModItems.EDICT_SILVER, 1)), new ItemStack(ModItems.PRIMUS_PALUS_GLADIUS), 2, 35, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.CARTHAGE_WAR_HORN), 2, 30, 0.05f));
        });
    }

    /**
     * POPINARIUS — Thermopolium Chef & Imperial Vintner (Levels 1-5).
     */
    private static void registerPopinariusTrades() {
        // Level 1: Novice — Grain Harvest Purchase, Panis Quadratus & Puls
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(Items.WHEAT, 12), new ItemStack(ModItems.COIN_DENARIUS, 2), 16, 3, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.PANIS_QUADRATUS, 4), 16, 3, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 1), new ItemStack(ModItems.PULS, 4), 16, 2, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.OLIVES, 6), 12, 3, 0.05f));
        });

        // Level 2: Apprentice — Vineyard Grape Buy, Posca, Lucanica & Moretum
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 2, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.GRAPES, 8), new ItemStack(ModItems.COIN_DENARIUS, 3), 12, 6, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.POSCA, 3), 12, 6, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.LUCANICA, 3), 12, 6, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.MORETUM, 3), 10, 7, 0.05f));
        });

        // Level 3: Journeyman — Garum, Honeyed Mulsum, Globuli Pastries & Amphorae
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 3, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.GARUM, 2), 10, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.MULSUM, 2), 12, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.GLOBULI, 4), 10, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModBlocks.AMPHORA_BLOCK, 2), 8, 12, 0.05f));
        });

        // Level 4: Expert — Eastern Mediterranean Banquet Delicacies
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 4, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.DATES, 5), 10, 16, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.POMEGRANATE, 4), 10, 16, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModItems.DATE_HONEY_FLATBREAD, 3), 8, 20, 0.05f));
        });

        // Level 5: Master — Vintage Falernian Wine & Imperial Convivium Contracts
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 5, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 5), new ItemStack(ModItems.FALERNIAN_WINE, 1), 8, 25, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 1), new ItemStack(ModItems.FALERNIAN_WINE, 4), 6, 30, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.FALERNIAN_WINE, 3), Optional.of(new TradedItem(ModItems.GARUM, 2)), new ItemStack(ModItems.COIN_AUREUS, 1), 6, 30, 0.05f));
        });
    }

    /**
     * MERCATOR — Asymmetric Periplus Long-Distance Merchant & Money Changer (Levels 1-5).
     */
    private static void registerMercatorTrades() {
        // Level 1: Novice — Argentarius Currency Exchange & Amber Road Caravan
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_SESTERTIUS, 4), new ItemStack(ModItems.COIN_DENARIUS, 1), 16, 3, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 16), new ItemStack(ModItems.COIN_AUREUS, 1), 12, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 1), new ItemStack(ModItems.COIN_DENARIUS, 16), 12, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.BALTIC_AMBER, 3), new ItemStack(ModItems.COIN_DENARIUS, 9), 10, 8, 0.05f));
        });

        // Level 2: Apprentice — Hellas & Aegyptus Maritime Imports
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 2, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.KHOPESH), 5, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.XIPHOS), 5, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 9), new ItemStack(ModItems.HOPLITE_ASPIS), 4, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModBlocks.CARRARA_MARBLE, 8), 12, 8, 0.05f));
        });

        // Level 3: Journeyman — Asymmetric Phoenician Tyrian Purple & Falernian Export
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 3, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.TYRIAN_PURPLE, 2), new ItemStack(ModItems.COIN_AUREUS, 1), 8, 16, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.FALERNIAN_WINE, 3), new ItemStack(ModItems.COIN_DENARIUS, 24), 8, 18, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.GREEK_HOPLITE_HELMET), 4, 14, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 12), new ItemStack(ModItems.GREEK_HOPLITE_CHESTPLATE), 4, 15, 0.05f));
        });

        // Level 4: Expert — Silk Road Parthian Weapons & Bulk Baltic Amber Charter
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 4, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.BALTIC_AMBER, 5), new ItemStack(ModItems.COIN_AUREUS, 2), 6, 24, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 14), new ItemStack(ModItems.PARTHIAN_BOW), 4, 22, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 14), new ItemStack(ModItems.AKINAKES), 4, 22, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 12), new ItemStack(ModItems.CARNYX), 3, 20, 0.05f));
        });

        // Level 5: Master — Grand Periplus Maris Erythraei Asymmetric Treasure Convoys
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 5, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.TYRIAN_PURPLE, 4), Optional.of(new TradedItem(ModItems.BALTIC_AMBER, 4)), new ItemStack(ModItems.COIN_AUREUS, 5), 5, 35, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.FALERNIAN_WINE, 4), Optional.of(new TradedItem(ModItems.TYRIAN_PURPLE, 2)), new ItemStack(ModItems.COIN_AUREUS, 4), 5, 35, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.EGYPTIAN_PHARAOH_CHESTPLATE), 3, 30, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.PARTHIAN_CATAPHRACT_CHESTPLATE), 3, 30, 0.05f));
        });
    }

    /**
     * PRAETOR — Imperial Magistrate, Praetorian Quartermaster & Senate Treasury (Levels 1-5).
     */
    private static void registerPraetorTrades() {
        // Level 1: Novice — Imperial Codices, Tabula Honorum & Forum Columns
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 5), new ItemStack(ModItems.TABULA_HONORUM), 8, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModItems.CODEX_IMPERII), 8, 6, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 6), new ItemStack(ModBlocks.ROMAN_PILLAR, 8), 12, 6, 0.05f));
        });

        // Level 2: Apprentice — Imperial Mosaics & Aerarium Bullion Purchase
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 2, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.ORICHALCUM_INGOT, 2), new ItemStack(ModItems.COIN_AUREUS, 1), 8, 12, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModBlocks.ROMAN_MOSAIC_EAGLE, 4), 10, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModBlocks.ROMAN_MOSAIC_SUN, 4), 10, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModBlocks.ROMAN_MOSAIC_WAVE, 4), 10, 10, 0.05f));
        });

        // Level 3: Journeyman — Ignis Vestae & Praetorian Guard Helm/Boots
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 3, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.IGNIS_VESTAE), 4, 18, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.PRAETORIAN_GUARD_HELMET), 4, 18, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.PRAETORIAN_GUARD_BOOTS), 4, 18, 0.05f));
        });

        // Level 4: Expert — Full Praetorian Guard Panoply & Legate Cuirasses
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 4, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), new ItemStack(ModItems.PRAETORIAN_GUARD_CHESTPLATE), 3, 25, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), new ItemStack(ModItems.PRAETORIAN_GUARD_LEGGINGS), 3, 24, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), new ItemStack(ModItems.LORICA_MUSCULATA_CHESTPLATE), 3, 25, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.LORICA_MUSCULATA_LEGGINGS), 3, 22, 0.05f));
        });

        // Level 5: Master — Imperial Corona Aurea, Gold Edicts & Senatorial Regalia
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 5, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 5), Optional.of(new TradedItem(ModItems.ORICHALCUM_INGOT, 2)), new ItemStack(ModItems.CORONA_AUREA), 2, 35, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.EDICT_GOLD), 4, 30, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), Optional.of(new TradedItem(ModItems.TYRIAN_PURPLE, 2)), new ItemStack(ModItems.PRIMUS_PALUS_GLADIUS), 2, 35, 0.05f));
        });
    }
}
