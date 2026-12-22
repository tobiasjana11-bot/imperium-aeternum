package com.imperium.aeternum.villager;

import com.google.common.collect.ImmutableSet;
import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModItems;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;

/**
 * 5 Custom Roman Villager Professions with Denarius/Aureus trade economies:
 * Fabrus (Weaponsmith), Lanista (Gladiator Trainer), Popinarius (Vintner/Chef), Mercator (Merchant), Praetor.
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

        // Fabrus: Roman Weapons & Armor
        TradeOfferHelper.registerVillagerOffers(FABRUS, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 6), new ItemStack(ModItems.GLADIUS), 8, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.SCUTUM), 6, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 12), new ItemStack(ModItems.LORICA_SEGMENTATA_CHESTPLATE), 4, 10, 0.05f));
        });

        // Lanista: Arena Edicts & Gladiator Gear
        TradeOfferHelper.registerVillagerOffers(LANISTA, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 4), new ItemStack(ModItems.EDICT_BRONZE), 12, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 10), new ItemStack(ModItems.EDICT_SILVER), 8, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.EDICT_GOLD), 4, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 7), new ItemStack(ModItems.RETE), 6, 8, 0.05f));
        });

        // Popinarius: Roman Wine & Cuisine
        TradeOfferHelper.registerVillagerOffers(POPINARIUS, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.PANIS_QUADRATUS, 4), 16, 3, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 3), new ItemStack(ModItems.MULSUM, 2), 12, 5, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 5), new ItemStack(ModItems.FALERNIAN_WINE, 1), 8, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 2), new ItemStack(ModItems.LUCANICA, 3), 12, 4, 0.05f));
        });

        // Mercator: Exotic Trade Goods (Carthage Purple, Baltic Amber, Coins)
        TradeOfferHelper.registerVillagerOffers(MERCATOR, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.TYRIAN_PURPLE, 2), new ItemStack(ModItems.COIN_AUREUS, 1), 8, 10, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.BALTIC_AMBER, 3), new ItemStack(ModItems.COIN_DENARIUS, 6), 10, 8, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 8), new ItemStack(ModItems.KHOPESH), 4, 12, 0.05f));
        });

        // Praetor: Imperial Relics & Orichalcum
        TradeOfferHelper.registerVillagerOffers(PRAETOR, 1, f -> {
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 3), new ItemStack(ModItems.LORICA_MUSCULATA_CHESTPLATE), 3, 20, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_AUREUS, 2), new ItemStack(ModItems.IGNIS_VESTAE), 4, 15, 0.05f));
            f.add((e, r) -> new TradeOffer(new TradedItem(ModItems.COIN_DENARIUS, 5), new ItemStack(ModItems.TABULA_HONORUM), 8, 10, 0.05f));
        });

        ImperiumMod.LOGGER.info("Registered 5 custom Roman Villager professions (Fabrus, Lanista, Popinarius, Mercator, Praetor).");
    }
}
