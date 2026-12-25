package com.imperium.aeternum.world;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.world.FactionStructureFeature.StructureKind;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;

/**
 * Registers IMPERIUM: AETERNUM v2.0.0 custom worldgen features (10 historical Antiquitas faction
 * structures + Overworld Ruined Arcus Temporis monument) and injects Overworld biome modifications.
 */
public final class AntiquitasWorldgen {

    // --- 11 Faction & Monument Worldgen Features ---
    public static final Feature<DefaultFeatureConfig> SPQR_CASTRUM = registerStructure(StructureKind.SPQR_CASTRUM);
    public static final Feature<DefaultFeatureConfig> CARTHAGE_COTHON = registerStructure(StructureKind.CARTHAGE_COTHON);
    public static final Feature<DefaultFeatureConfig> GERMANIC_THING = registerStructure(StructureKind.GERMANIC_THING);
    public static final Feature<DefaultFeatureConfig> CELTIC_NEMETON = registerStructure(StructureKind.CELTIC_NEMETON);
    public static final Feature<DefaultFeatureConfig> PARTHIAN_ATASHGAH = registerStructure(StructureKind.PARTHIAN_ATASHGAH);
    public static final Feature<DefaultFeatureConfig> EGYPTIAN_PYLON = registerStructure(StructureKind.EGYPTIAN_PYLON);
    public static final Feature<DefaultFeatureConfig> HELLAS_ACROPOLIS = registerStructure(StructureKind.HELLAS_ACROPOLIS);
    public static final Feature<DefaultFeatureConfig> DACIAN_DAVA = registerStructure(StructureKind.DACIAN_DAVA);
    public static final Feature<DefaultFeatureConfig> REBEL_CAMP = registerStructure(StructureKind.REBEL_CAMP);
    public static final Feature<DefaultFeatureConfig> NUMIDIAN_MAUSOLEUM = registerStructure(StructureKind.NUMIDIAN_MAUSOLEUM);
    public static final Feature<DefaultFeatureConfig> OVERWORLD_RUINED_ARCUS = registerStructure(StructureKind.OVERWORLD_RUINED_ARCUS);

    // --- PlacedFeature Registry Keys ---
    public static final RegistryKey<PlacedFeature> ORICHALCUM_ORE_PLACED = placedKey("orichalcum_ore_placed");
    public static final RegistryKey<PlacedFeature> TRAVERTINE_DEPOSIT_PLACED = placedKey("travertine_deposit_placed");
    public static final RegistryKey<PlacedFeature> CARRARA_MARBLE_DEPOSIT_PLACED = placedKey("carrara_marble_deposit_placed");

    public static final RegistryKey<PlacedFeature> CYPRESS_TREE_PLACED = placedKey("cypress_tree_placed");
    public static final RegistryKey<PlacedFeature> OLIVE_GROVE_TREE_PLACED = placedKey("olive_grove_tree_placed");
    public static final RegistryKey<PlacedFeature> DATE_PALM_TREE_PLACED = placedKey("date_palm_tree_placed");
    public static final RegistryKey<PlacedFeature> TEUTOBURG_PRIMEVAL_TREE_PLACED = placedKey("teutoburg_primeval_tree_placed");

    public static final RegistryKey<PlacedFeature> SPQR_CASTRUM_PLACED = placedKey("spqr_castrum_placed");
    public static final RegistryKey<PlacedFeature> CARTHAGE_COTHON_PLACED = placedKey("carthage_cothon_placed");
    public static final RegistryKey<PlacedFeature> GERMANIC_THING_PLACED = placedKey("germanic_thing_placed");
    public static final RegistryKey<PlacedFeature> CELTIC_NEMETON_PLACED = placedKey("celtic_nemeton_placed");
    public static final RegistryKey<PlacedFeature> PARTHIAN_ATASHGAH_PLACED = placedKey("parthian_atashgah_placed");
    public static final RegistryKey<PlacedFeature> EGYPTIAN_PYLON_PLACED = placedKey("egyptian_pylon_placed");
    public static final RegistryKey<PlacedFeature> HELLAS_ACROPOLIS_PLACED = placedKey("hellas_acropolis_placed");
    public static final RegistryKey<PlacedFeature> DACIAN_DAVA_PLACED = placedKey("dacian_dava_placed");
    public static final RegistryKey<PlacedFeature> REBEL_CAMP_PLACED = placedKey("rebel_camp_placed");
    public static final RegistryKey<PlacedFeature> NUMIDIAN_MAUSOLEUM_PLACED = placedKey("numidian_mausoleum_placed");
    public static final RegistryKey<PlacedFeature> OVERWORLD_RUINED_ARCUS_PLACED = placedKey("overworld_ruined_arcus_placed");

    private AntiquitasWorldgen() {
    }

    private static Feature<DefaultFeatureConfig> registerStructure(StructureKind kind) {
        return Registry.register(Registries.FEATURE, ImperiumMod.id(kind.id), new FactionStructureFeature(kind));
    }

    private static RegistryKey<PlacedFeature> placedKey(String path) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, ImperiumMod.id(path));
    }

    public static void initialize() {
        // Inject Orichalcum Ore veins into Overworld mountain & hill biomes
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld()
                        .and(BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN).or(BiomeSelectors.tag(BiomeTags.IS_HILL))),
                GenerationStep.Feature.UNDERGROUND_ORES,
                ORICHALCUM_ORE_PLACED
        );

        // Inject rare Ruined Arcus Temporis Roman portal monuments into Overworld land biomes
        BiomeModifications.addFeature(
                BiomeSelectors.foundInOverworld()
                        .and(BiomeSelectors.tag(BiomeTags.IS_OCEAN).negate())
                        .and(BiomeSelectors.tag(BiomeTags.IS_DEEP_OCEAN).negate())
                        .and(BiomeSelectors.tag(BiomeTags.IS_RIVER).negate())
                        .and(BiomeSelectors.tag(BiomeTags.IS_BEACH).negate()),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                OVERWORLD_RUINED_ARCUS_PLACED
        );

        ImperiumMod.LOGGER.info("Registered AntiquitasWorldgen: 11 faction/portal structure features, ancient flora & Overworld Orichalcum/Arcus generation.");
    }
}
