package com.imperium.aeternum.world;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Chunk-safe procedural worldgen builder for all 10 historical faction structures in Antiquitas
 * plus the Overworld Ruined Arcus Temporis portal monument.
 *
 * Strict chunk-safety invariant: every block write and entity spawn stays within |dx| <= 12, |dz| <= 12
 * (well inside the <= 14 block safe radius of the 3x3 loaded feature generation region) and verifies
 * {@link StructureWorldAccess#isValidForSetBlock(BlockPos)} as well as bedrock protection.
 */
public class FactionStructureFeature extends Feature<DefaultFeatureConfig> {

    public enum StructureKind {
        SPQR_CASTRUM("spqr_castrum"),
        CARTHAGE_COTHON("carthage_cothon"),
        GERMANIC_THING("germanic_thing"),
        CELTIC_NEMETON("celtic_nemeton"),
        PARTHIAN_ATASHGAH("parthian_atashgah"),
        EGYPTIAN_PYLON("egyptian_pylon"),
        HELLAS_ACROPOLIS("hellas_acropolis"),
        DACIAN_DAVA("dacian_dava"),
        REBEL_CAMP("rebel_camp"),
        NUMIDIAN_MAUSOLEUM("numidian_mausoleum"),
        OVERWORLD_RUINED_ARCUS("overworld_ruined_arcus");

        public final String id;

        StructureKind(String id) {
            this.id = id;
        }
    }

    private static final int MAX_SAFE_RADIUS = 14;
    private final StructureKind kind;

    public FactionStructureFeature(StructureKind kind) {
        super(DefaultFeatureConfig.CODEC);
        this.kind = kind;
    }

    public StructureKind getKind() {
        return kind;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos rawOrigin = context.getOrigin();
        Random random = context.getRandom();

        BlockPos base = findSolidGround(world, rawOrigin);
        if (base == null) {
            return false;
        }

        // Reject steep cliffs or submerged spots so monuments sit naturally on terrain
        if (!isTerrainSuitable(world, base, 5, 6)) {
            return false;
        }

        switch (kind) {
            case SPQR_CASTRUM -> buildSpqrCastrum(world, base, random);
            case CARTHAGE_COTHON -> buildCarthageCothon(world, base, random);
            case GERMANIC_THING -> buildGermanicThing(world, base, random);
            case CELTIC_NEMETON -> buildCelticNemeton(world, base, random);
            case PARTHIAN_ATASHGAH -> buildParthianAtashgah(world, base, random);
            case EGYPTIAN_PYLON -> buildEgyptianPylon(world, base, random);
            case HELLAS_ACROPOLIS -> buildHellasAcropolis(world, base, random);
            case DACIAN_DAVA -> buildDacianDava(world, base, random);
            case REBEL_CAMP -> buildRebelCamp(world, base, random);
            case NUMIDIAN_MAUSOLEUM -> buildNumidianMausoleum(world, base, random);
            case OVERWORLD_RUINED_ARCUS -> buildOverworldRuinedArcus(world, base, random);
        }
        return true;
    }

    private BlockPos findSolidGround(StructureWorldAccess world, BlockPos start) {
        int minY = world.getBottomY() + 5;
        int maxY = world.getTopYInclusive() - 16;
        BlockPos pos = start;

        // Step down through tree canopies, logs, snow, or replaceable plants
        for (int i = 0; i < 18 && pos.getY() > minY; i++) {
            BlockState below = world.getBlockState(pos.down());
            if (isCanopyOrReplaceable(below)) {
                pos = pos.down();
            } else {
                break;
            }
        }

        if (pos.getY() <= minY || pos.getY() >= maxY) {
            return null;
        }

        BlockState ground = world.getBlockState(pos.down());
        BlockState at = world.getBlockState(pos);
        if (ground.isAir() || !ground.getFluidState().isEmpty() || !at.getFluidState().isEmpty()) {
            return null;
        }
        if (isCanopyOrReplaceable(ground)) {
            return null;
        }
        return pos;
    }

    private boolean isCanopyOrReplaceable(BlockState state) {
        return state.isAir()
                || state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.LOGS)
                || state.isIn(BlockTags.REPLACEABLE);
    }

    private boolean isTerrainSuitable(StructureWorldAccess world, BlockPos base, int sampleRadius, int maxSlope) {
        int minFound = base.getY();
        int maxFound = base.getY();
        int[][] corners = {
                {-sampleRadius, -sampleRadius},
                {sampleRadius, -sampleRadius},
                {-sampleRadius, sampleRadius},
                {sampleRadius, sampleRadius}
        };
        for (int[] c : corners) {
            BlockPos probe = base.add(c[0], 4, c[1]);
            int steps = 0;
            while (steps < 12 && probe.getY() > world.getBottomY() + 4 && isCanopyOrReplaceable(world.getBlockState(probe.down()))) {
                probe = probe.down();
                steps++;
            }
            BlockState below = world.getBlockState(probe.down());
            if (!below.getFluidState().isEmpty() && kind != StructureKind.CARTHAGE_COTHON) {
                return false;
            }
            minFound = Math.min(minFound, probe.getY());
            maxFound = Math.max(maxFound, probe.getY());
        }
        return (maxFound - minFound) <= maxSlope;
    }

    private void setSafe(StructureWorldAccess world, BlockPos base, int dx, int dy, int dz, BlockState state) {
        if (Math.abs(dx) > MAX_SAFE_RADIUS || Math.abs(dz) > MAX_SAFE_RADIUS) {
            return;
        }
        BlockPos target = base.add(dx, dy, dz);
        if (target.getY() <= world.getBottomY() + 1 || target.getY() >= world.getTopYInclusive()) {
            return;
        }
        if (!world.isValidForSetBlock(target)) {
            return;
        }
        if (world.getBlockState(target).isOf(Blocks.BEDROCK)) {
            return;
        }
        world.setBlockState(target, state, Block.NOTIFY_LISTENERS);
    }

    private void clearVolumeAndFoundation(StructureWorldAccess world, BlockPos base, int rx, int rz, int clearHeight, BlockState foundation, BlockState floor) {
        BlockState air = Blocks.AIR.getDefaultState();
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                setSafe(world, base, dx, -1, dz, floor);
                for (int fy = -2; fy >= -5; fy--) {
                    BlockPos check = base.add(dx, fy, dz);
                    if (check.getY() > world.getBottomY() + 1 && world.isValidForSetBlock(check)) {
                        BlockState existing = world.getBlockState(check);
                        if (existing.isAir() || !existing.getFluidState().isEmpty() || isCanopyOrReplaceable(existing)) {
                            setSafe(world, base, dx, fy, dz, foundation);
                        }
                    }
                }
                for (int dy = 0; dy <= clearHeight; dy++) {
                    setSafe(world, base, dx, dy, dz, air);
                }
            }
        }
    }

    private void placeLootChest(StructureWorldAccess world, BlockPos base, int dx, int dy, int dz, Direction facing, Random random, String chestLootId) {
        if (Math.abs(dx) > MAX_SAFE_RADIUS || Math.abs(dz) > MAX_SAFE_RADIUS) {
            return;
        }
        BlockState chestState = Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing);
        setSafe(world, base, dx, dy, dz, chestState);
        BlockPos chestPos = base.add(dx, dy, dz);
        if (world.isValidForSetBlock(chestPos)) {
            RegistryKey<LootTable> lootKey = RegistryKey.of(RegistryKeys.LOOT_TABLE, ImperiumMod.id("chests/" + chestLootId));
            LootableInventory.setLootTable(world, random, chestPos, lootKey);
        }
    }

    private void spawnPersistentGuard(StructureWorldAccess world, BlockPos base, int dx, int dy, int dz, EntityType<? extends MobEntity> type, Random random) {
        if (Math.abs(dx) > 12 || Math.abs(dz) > 12) {
            return;
        }
        BlockPos spawnPos = base.add(dx, dy, dz);
        if (!world.isValidForSetBlock(spawnPos)) {
            return;
        }
        MobEntity mob = type.create(world.toServerWorld(), SpawnReason.STRUCTURE);
        if (mob != null) {
            mob.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360.0f, 0.0f);
            mob.initialize(world, world.getLocalDifficulty(spawnPos), SpawnReason.STRUCTURE, null);
            mob.setPersistent();
            world.spawnEntityAndPassengers(mob);
        }
    }

    // =========================================================================
    // 1) SPQR CASTRUM — Roman Travertine Castellum with Principia & Eagle Mosaic
    // =========================================================================
    private void buildSpqrCastrum(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState polished = ModBlocks.POLISHED_TRAVERTINE.getDefaultState();
        BlockState bricks = ModBlocks.TRAVERTINE_BRICKS.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState eagle = ModBlocks.ROMAN_MOSAIC_EAGLE.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();
        BlockState culina = ModBlocks.CULINA_PRESS.getDefaultState();
        BlockState tiles = ModBlocks.TERRACOTTA_TILES.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 8, travertine, polished);

        // Central SPQR Eagle Mosaic courtyard
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                setSafe(world, base, dx, -1, dz, eagle);
            }
        }

        // Outer fortification walls (radius 7) with 4 cardinal arched gates & crenellations
        for (int i = -7; i <= 7; i++) {
            for (int side : new int[]{-7, 7}) {
                boolean gate = Math.abs(i) <= 1;
                for (int dy = 0; dy <= 3; dy++) {
                    if (!gate || dy == 3) {
                        setSafe(world, base, i, dy, side, bricks);
                        setSafe(world, base, side, dy, i, bricks);
                    }
                }
                if (Math.abs(i) % 2 == 0) {
                    setSafe(world, base, i, 4, side, bricks);
                    setSafe(world, base, side, 4, i, bricks);
                }
            }
        }

        // 4 Corner Watchtowers + Roman Braziers
        int[][] corners = {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}};
        for (int[] c : corners) {
            for (int tdx = 0; tdx <= 1; tdx++) {
                for (int tdz = 0; tdz <= 1; tdz++) {
                    int x = c[0] + (c[0] < 0 ? tdx : -tdx);
                    int z = c[1] + (c[1] < 0 ? tdz : -tdz);
                    for (int dy = 0; dy <= 5; dy++) {
                        setSafe(world, base, x, dy, z, bricks);
                    }
                    setSafe(world, base, x, 6, z, tiles);
                }
            }
            setSafe(world, base, c[0], 7, c[1], brazier);
        }

        // Inner Principia Colonnade & Terracotta Canopy on North side
        for (int dx : new int[]{-4, 0, 4}) {
            for (int dy = 0; dy <= 3; dy++) {
                setSafe(world, base, dx, dy, -4, pillar);
                if (dx != 0) {
                    setSafe(world, base, dx, dy, 4, pillar);
                }
            }
        }
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -6; dz <= -3; dz++) {
                setSafe(world, base, dx, 4, dz, tiles);
            }
        }

        // Braziers, Amphorae, Culina & Castrum Treasury
        setSafe(world, base, -3, 0, -3, brazier);
        setSafe(world, base, 3, 0, -3, brazier);
        setSafe(world, base, -5, 0, -5, amphora);
        setSafe(world, base, -4, 0, -5, amphora);
        setSafe(world, base, 5, 0, -5, culina);
        placeLootChest(world, base, 0, 0, -5, Direction.SOUTH, random, "spqr_castrum");

        spawnPersistentGuard(world, base, 0, 0, -2, ModEntities.ROMAN_CENTURION, random);
        spawnPersistentGuard(world, base, -3, 0, 2, ModEntities.ROMAN_LEGIONARY, random);
        spawnPersistentGuard(world, base, 3, 0, 2, ModEntities.ROMAN_LEGIONARY, random);
    }

    // =========================================================================
    // 2) CARTHAGE COTHON — Punic Circular Harbor Basin & Merchant Emporium
    // =========================================================================
    private void buildCarthageCothon(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState sandstone = Blocks.CUT_SANDSTONE.getDefaultState();
        BlockState polished = ModBlocks.POLISHED_TRAVERTINE.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState waveMosaic = ModBlocks.ROMAN_MOSAIC_WAVE.getDefaultState();
        BlockState tiles = ModBlocks.TERRACOTTA_TILES.getDefaultState();
        BlockState purple = Blocks.PURPLE_TERRACOTTA.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();
        BlockState water = Blocks.WATER.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 7, sandstone, polished);

        // Circular sunken Cothon water ring around central Admiral's Island
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq >= 5 && distSq <= 22 && !(Math.abs(dx) <= 1 && dz >= 2)) {
                    setSafe(world, base, dx, -2, dz, waveMosaic);
                    setSafe(world, base, dx, -1, dz, water);
                } else if (distSq < 5) {
                    setSafe(world, base, dx, -1, dz, waveMosaic);
                }
            }
        }

        // Punic colonnade portico around harbor quay
        int[][] pillarCoords = {{-6, -6}, {-2, -6}, {2, -6}, {6, -6}, {-6, -2}, {6, -2}, {-6, 2}, {6, 2}, {-6, 6}, {6, 6}};
        for (int[] p : pillarCoords) {
            for (int dy = 0; dy <= 3; dy++) {
                setSafe(world, base, p[0], dy, p[1], pillar);
            }
            setSafe(world, base, p[0], 4, p[1], purple);
        }
        for (int dx = -6; dx <= 6; dx++) {
            setSafe(world, base, dx, 4, -6, tiles);
            setSafe(world, base, -6, 4, dx, tiles);
            setSafe(world, base, 6, 4, dx, tiles);
        }

        // Central Admiral Pavilion & Pharos Braziers
        for (int dy = 0; dy <= 2; dy++) {
            setSafe(world, base, -1, dy, -1, pillar);
            setSafe(world, base, 1, dy, -1, pillar);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setSafe(world, base, dx, 3, dz, tiles);
            }
        }
        setSafe(world, base, 0, 4, 0, brazier);
        setSafe(world, base, -6, 5, 6, brazier);
        setSafe(world, base, 6, 5, 6, brazier);

        // Tyrian trade amphorae & Punic treasury chest
        setSafe(world, base, -5, 0, -6, amphora);
        setSafe(world, base, 5, 0, -6, amphora);
        setSafe(world, base, 4, 0, -6, amphora);
        placeLootChest(world, base, 0, 0, 0, Direction.SOUTH, random, "carthage_cothon");

        spawnPersistentGuard(world, base, 0, 0, 4, ModEntities.PUNIC_SPEARMAN, random);
        spawnPersistentGuard(world, base, -5, 0, 0, ModEntities.PUNIC_SPEARMAN, random);
        spawnPersistentGuard(world, base, 5, 0, 0, ModEntities.PUNIC_SPEARMAN, random);
    }

    // =========================================================================
    // 3) GERMANIC THING — Oak/Spruce Mead Longhouse & Bog Plankway
    // =========================================================================
    private void buildGermanicThing(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState cobble = Blocks.MOSSY_COBBLESTONE.getDefaultState();
        BlockState planks = Blocks.SPRUCE_PLANKS.getDefaultState();
        BlockState darkPlanks = Blocks.DARK_OAK_PLANKS.getDefaultState();
        BlockState logY = Blocks.SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
        BlockState logX = Blocks.SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.X);
        BlockState slab = Blocks.OAK_SLAB.getDefaultState();
        BlockState fence = Blocks.OAK_FENCE.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 6, 8, cobble, planks);

        // Bohlenweg (wooden bog plank causeway) at South entrance
        for (int dz = 4; dz <= 6; dz++) {
            for (int dx = -7; dx <= 7; dx++) {
                if (Math.abs(dx) <= 1) {
                    setSafe(world, base, dx, -1, dz, logX);
                } else {
                    setSafe(world, base, dx, -1, dz, cobble);
                }
            }
        }

        // Longhouse timber walls (dx in [-5..5], dz in [-5..3])
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                setSafe(world, base, dx, dy, -5, darkPlanks);
                if (Math.abs(dx) > 1 || dy == 2) {
                    setSafe(world, base, dx, dy, 3, darkPlanks);
                }
            }
        }
        for (int dz = -5; dz <= 3; dz++) {
            for (int dy = 0; dy <= 2; dy++) {
                setSafe(world, base, -5, dy, dz, darkPlanks);
                setSafe(world, base, 5, dy, dz, darkPlanks);
            }
            if (Math.abs(dz) % 4 == 1) {
                for (int dy = 0; dy <= 3; dy++) {
                    setSafe(world, base, -5, dy, dz, logY);
                    setSafe(world, base, 5, dy, dz, logY);
                }
            }
        }

        // Pitched A-frame timber roof
        for (int dz = -6; dz <= 4; dz++) {
            for (int step = 0; step <= 5; step++) {
                int rx1 = -5 + step;
                int rx2 = 5 - step;
                int ry = 3 + (step / 2);
                setSafe(world, base, rx1, ry, dz, step == 5 ? logY : planks);
                setSafe(world, base, rx2, ry, dz, step == 5 ? logY : planks);
            }
        }

        // Central hearth pit, captured Roman trophies & Chieftain loot chest
        setSafe(world, base, 0, -1, -1, cobble);
        setSafe(world, base, 0, 0, -1, Blocks.CAMPFIRE.getDefaultState());
        setSafe(world, base, -2, 0, 4, fence);
        setSafe(world, base, -2, 1, 4, brazier);
        setSafe(world, base, 2, 0, 4, fence);
        setSafe(world, base, 2, 1, 4, brazier);
        setSafe(world, base, -4, 0, -4, amphora);
        setSafe(world, base, 4, 0, -4, slab);
        placeLootChest(world, base, 0, 0, -4, Direction.SOUTH, random, "germanic_thing");

        spawnPersistentGuard(world, base, 0, 0, 1, ModEntities.GERMANIC_BERSERKER, random);
        spawnPersistentGuard(world, base, -3, 0, -2, ModEntities.GERMANIC_BERSERKER, random);
        spawnPersistentGuard(world, base, 3, 0, -2, ModEntities.GERMANIC_BERSERKER, random);
    }

    // =========================================================================
    // 4) CELTIC NEMETON — Sacred Megalithic Stone Circle & Palisade Oppidum
    // =========================================================================
    private void buildCelticNemeton(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState mossyStone = Blocks.MOSSY_STONE_BRICKS.getDefaultState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.getDefaultState();
        BlockState mossyCobble = Blocks.MOSSY_COBBLESTONE.getDefaultState();
        BlockState palisade = Blocks.STRIPPED_OAK_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState sunMosaic = ModBlocks.ROMAN_MOSAIC_SUN.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 7, mossyCobble, grass);

        // Outer timber palisade ring (radius ~7) with South gate
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 >= 42 && d2 <= 54 && !(Math.abs(dx) <= 1 && dz > 0)) {
                    int h = ((Math.abs(dx) + Math.abs(dz)) % 2 == 0) ? 2 : 3;
                    for (int dy = 0; dy < h; dy++) {
                        setSafe(world, base, dx, dy, dz, palisade);
                    }
                }
            }
        }

        // 8 Megalithic Standing Menhirs & Trilithon Lintels
        int[][] menhirs = {{-4, 0}, {4, 0}, {0, -4}, {0, 4}, {-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] m : menhirs) {
            for (int dy = 0; dy <= 3; dy++) {
                setSafe(world, base, m[0], dy, m[1], dy % 2 == 0 ? mossyStone : stoneBricks);
            }
        }
        // North Trilithon Lintel arch
        for (int dx = -1; dx <= 1; dx++) {
            setSafe(world, base, dx, 4, -4, mossyStone);
        }

        // Central Druidic Sun Altar
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setSafe(world, base, dx, -1, dz, sunMosaic);
            }
        }
        setSafe(world, base, 0, 0, 0, mossyStone);
        setSafe(world, base, 0, 1, 0, brazier);
        placeLootChest(world, base, 0, 0, -2, Direction.SOUTH, random, "celtic_nemeton");

        spawnPersistentGuard(world, base, 0, 0, 2, ModEntities.CELTIC_DRUID, random);
        spawnPersistentGuard(world, base, -2, 0, 1, ModEntities.CELTIC_WARRIOR, random);
        spawnPersistentGuard(world, base, 2, 0, 1, ModEntities.CELTIC_WARRIOR, random);
    }

    // =========================================================================
    // 5) PARTHIAN ATASHGAH — Zoroastrian Chahar-Taq Eternal Fire Temple
    // =========================================================================
    private void buildParthianAtashgah(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState polished = ModBlocks.POLISHED_TRAVERTINE.getDefaultState();
        BlockState bricks = ModBlocks.TRAVERTINE_BRICKS.getDefaultState();
        BlockState tiles = ModBlocks.TERRACOTTA_TILES.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState sunMosaic = ModBlocks.ROMAN_MOSAIC_SUN.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();

        clearVolumeAndFoundation(world, base, 6, 6, 9, travertine, polished);

        // Stepped Fire Temple Plinth & Sun Mosaic Sanctuary
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                setSafe(world, base, dx, 0, dz, bricks);
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    setSafe(world, base, dx, 0, dz, sunMosaic);
                }
            }
        }

        // 4 Monumental Chahar-Taq Corner Piers
        int[][] piers = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] p : piers) {
            for (int ox = 0; ox <= 1; ox++) {
                for (int oz = 0; oz <= 1; oz++) {
                    int x = p[0] + (p[0] < 0 ? ox : -ox);
                    int z = p[1] + (p[1] < 0 ? oz : -oz);
                    for (int dy = 1; dy <= 4; dy++) {
                        setSafe(world, base, x, dy, z, (ox == 0 && oz == 0) ? bricks : pillar);
                    }
                }
            }
        }

        // 4 Open Arches & Stepped Terracotta Dome
        for (int i = -3; i <= 3; i++) {
            setSafe(world, base, i, 5, -3, bricks);
            setSafe(world, base, i, 5, 3, bricks);
            setSafe(world, base, -3, 5, i, bricks);
            setSafe(world, base, 3, 5, i, bricks);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                setSafe(world, base, dx, 6, dz, tiles);
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    setSafe(world, base, dx, 7, dz, polished);
                }
            }
        }

        // Eternal Sacred Flame (Atar) in the center
        setSafe(world, base, 0, 1, 0, Blocks.NETHERRACK.getDefaultState());
        setSafe(world, base, 0, 2, 0, Blocks.FIRE.getDefaultState());
        setSafe(world, base, -5, 0, -5, brazier);
        setSafe(world, base, 5, 0, -5, brazier);
        setSafe(world, base, -5, 0, 5, brazier);
        setSafe(world, base, 5, 0, 5, brazier);
        placeLootChest(world, base, 0, 1, -2, Direction.SOUTH, random, "parthian_atashgah");

        spawnPersistentGuard(world, base, -2, 1, 2, ModEntities.PARTHIAN_CATAPHRACT, random);
        spawnPersistentGuard(world, base, 2, 1, 2, ModEntities.PARTHIAN_CATAPHRACT, random);
    }

    // =========================================================================
    // 6) EGYPTIAN PYLON — Twin-Tower Sandstone/Marble Pylon & Sunken Nilometer
    // =========================================================================
    private void buildEgyptianPylon(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState sandstone = Blocks.SANDSTONE.getDefaultState();
        BlockState cutSandstone = Blocks.CUT_SANDSTONE.getDefaultState();
        BlockState chiseled = Blocks.CHISELED_SANDSTONE.getDefaultState();
        BlockState marble = ModBlocks.CARRARA_MARBLE.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState sunMosaic = ModBlocks.ROMAN_MOSAIC_SUN.getDefaultState();
        BlockState gold = Blocks.GOLD_BLOCK.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();
        BlockState water = Blocks.WATER.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 9, sandstone, cutSandstone);

        // Twin Battered Pylon Towers on North side (dz in [-6..-3])
        for (int side : new int[]{-1, 1}) {
            for (int dy = 0; dy <= 6; dy++) {
                int minX = side < 0 ? (-7 + (dy / 4)) : 2;
                int maxX = side < 0 ? -2 : (7 - (dy / 4));
                for (int dx = minX; dx <= maxX; dx++) {
                    for (int dz = -6; dz <= -3; dz++) {
                        BlockState mat = (dy == 6) ? marble : (dy == 3 ? chiseled : cutSandstone);
                        setSafe(world, base, dx, dy, dz, mat);
                    }
                }
            }
        }

        // Royal Winged-Sun Portal Gate between Pylon Towers
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -6; dz <= -3; dz++) {
                setSafe(world, base, dx, -1, dz, sunMosaic);
                setSafe(world, base, dx, 4, dz, marble);
                setSafe(world, base, dx, 5, dz, chiseled);
            }
        }
        setSafe(world, base, 0, 5, -2, gold);

        // Twin Obelisks flanking the forecourt
        for (int ox : new int[]{-4, 4}) {
            for (int dy = 0; dy <= 4; dy++) {
                setSafe(world, base, ox, dy, 0, pillar);
            }
            setSafe(world, base, ox, 5, 0, gold);
        }

        // Sunken Nilometer Well in the South forecourt
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 2; dz <= 6; dz++) {
                if (Math.abs(dx) <= 1 && dz >= 3 && dz <= 5) {
                    setSafe(world, base, dx, -2, dz, marble);
                    setSafe(world, base, dx, -1, dz, water);
                } else {
                    setSafe(world, base, dx, -1, dz, marble);
                }
            }
        }

        setSafe(world, base, -2, 0, -2, brazier);
        setSafe(world, base, 2, 0, -2, brazier);
        setSafe(world, base, -6, 0, -2, amphora);
        setSafe(world, base, 6, 0, -2, amphora);
        placeLootChest(world, base, 0, 0, -5, Direction.SOUTH, random, "egyptian_pylon");

        spawnPersistentGuard(world, base, -2, 0, 1, ModEntities.EGYPTIAN_GUARDIAN, random);
        spawnPersistentGuard(world, base, 2, 0, 1, ModEntities.EGYPTIAN_GUARDIAN, random);
        spawnPersistentGuard(world, base, 0, 0, -1, ModEntities.EGYPTIAN_GUARDIAN, random);
    }

    // =========================================================================
    // 7) HELLAS ACROPOLIS — Carrara-Marble Peripteros Temple with Wave Mosaic
    // =========================================================================
    private void buildHellasAcropolis(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState marble = ModBlocks.CARRARA_MARBLE.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState waveMosaic = ModBlocks.ROMAN_MOSAIC_WAVE.getDefaultState();
        BlockState tiles = ModBlocks.TERRACOTTA_TILES.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 6, 9, marble, marble);

        // Elevated Stylobate & Inner Wave Mosaic Naos Floor
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                setSafe(world, base, dx, 0, dz, marble);
                if (Math.abs(dx) <= 3 && Math.abs(dz) <= 2) {
                    setSafe(world, base, dx, 0, dz, waveMosaic);
                }
            }
        }

        // Peripteral Colonnade of Carrara-Marble Roman Pillars
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dy = 1; dy <= 4; dy++) {
                setSafe(world, base, dx, dy, -5, pillar);
                setSafe(world, base, dx, dy, 5, pillar);
            }
        }
        for (int dz = -3; dz <= 3; dz += 3) {
            for (int dy = 1; dy <= 4; dy++) {
                setSafe(world, base, -6, dy, dz, pillar);
                setSafe(world, base, 6, dy, dz, pillar);
            }
        }

        // Marble Architrave, Triangular Pediments & Terracotta Roof Ridge
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) == 6 || Math.abs(dz) == 5) {
                    setSafe(world, base, dx, 5, dz, marble);
                } else {
                    setSafe(world, base, dx, 5, dz, tiles);
                }
                if (Math.abs(dz) <= 3) {
                    setSafe(world, base, dx, 6, dz, (Math.abs(dx) == 6) ? marble : tiles);
                }
                if (Math.abs(dz) <= 1) {
                    setSafe(world, base, dx, 7, dz, marble);
                }
            }
        }

        setSafe(world, base, -4, 1, 3, brazier);
        setSafe(world, base, 4, 1, 3, brazier);
        setSafe(world, base, -3, 1, -2, amphora);
        setSafe(world, base, 3, 1, -2, amphora);
        placeLootChest(world, base, 0, 1, -2, Direction.SOUTH, random, "hellas_acropolis");

        spawnPersistentGuard(world, base, 0, 1, 2, ModEntities.GREEK_HOPLITE, random);
        spawnPersistentGuard(world, base, -3, 1, 1, ModEntities.GREEK_HOPLITE, random);
        spawnPersistentGuard(world, base, 3, 1, 1, ModEntities.GREEK_HOPLITE, random);
    }

    // =========================================================================
    // 8) DACIAN DAVA — Murus-Dacicus Mountain Citadel & Solar Calendar Sanctuary
    // =========================================================================
    private void buildDacianDava(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState stoneBricks = Blocks.STONE_BRICKS.getDefaultState();
        BlockState cobble = Blocks.COBBLESTONE.getDefaultState();
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState logX = Blocks.SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.X);
        BlockState logZ = Blocks.SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Z);
        BlockState sunMosaic = ModBlocks.ROMAN_MOSAIC_SUN.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 8, cobble, travertine);

        // Murus Dacicus timber-laced stone fortress ramparts (radius 7)
        for (int i = -7; i <= 7; i++) {
            boolean gate = Math.abs(i) <= 1;
            for (int dy = 0; dy <= 3; dy++) {
                BlockState wallX = (dy == 1) ? logX : ((dy % 2 == 0) ? stoneBricks : travertine);
                BlockState wallZ = (dy == 1) ? logZ : ((dy % 2 == 0) ? stoneBricks : travertine);
                setSafe(world, base, i, dy, -7, wallX);
                if (!gate || dy == 3) {
                    setSafe(world, base, i, dy, 7, wallX);
                }
                setSafe(world, base, -7, dy, i, wallZ);
                setSafe(world, base, 7, dy, i, wallZ);
            }
            if (Math.abs(i) % 2 == 1) {
                setSafe(world, base, i, 4, -7, stoneBricks);
                setSafe(world, base, i, 4, 7, stoneBricks);
                setSafe(world, base, -7, 4, i, stoneBricks);
                setSafe(world, base, 7, 4, i, stoneBricks);
            }
        }

        // Sarmizegetusa Regia Circular Solar-Calendar Stone Ring
        int[][] calendarPillars = {{-4, -1}, {-4, 1}, {4, -1}, {4, 1}, {-1, -4}, {1, -4}, {-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int i = 0; i < calendarPillars.length; i++) {
            int[] cp = calendarPillars[i];
            int height = (i % 3 == 0) ? 2 : 1;
            for (int dy = 0; dy <= height; dy++) {
                setSafe(world, base, cp[0], dy, cp[1], pillar);
            }
        }

        // Central Solar Disc Altar
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setSafe(world, base, dx, -1, dz, sunMosaic);
            }
        }
        setSafe(world, base, 0, 0, 0, brazier);
        setSafe(world, base, -6, 4, -6, brazier);
        setSafe(world, base, 6, 4, -6, brazier);
        placeLootChest(world, base, 0, 0, -2, Direction.SOUTH, random, "dacian_dava");

        spawnPersistentGuard(world, base, 0, 0, 2, ModEntities.DACIAN_FALXMAN, random);
        spawnPersistentGuard(world, base, -3, 0, 0, ModEntities.DACIAN_FALXMAN, random);
        spawnPersistentGuard(world, base, 3, 0, 0, ModEntities.DACIAN_FALXMAN, random);
    }

    // =========================================================================
    // 9) REBEL CAMP — Civil-War Gladiator Camp with Iron Cage & Villager Prisoner
    // =========================================================================
    private void buildRebelCamp(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState opus = ModBlocks.OPUS_RETICULATUM.getDefaultState();
        BlockState arenaSand = ModBlocks.ARENA_SAND.getDefaultState();
        BlockState oakLog = Blocks.OAK_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
        BlockState fence = Blocks.OAK_FENCE.getDefaultState();
        BlockState redWool = Blocks.RED_WOOL.getDefaultState();
        BlockState ironBars = Blocks.IRON_BARS.getDefaultState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 7, opus, arenaSand);

        // Spiked Perimeter Palisade around Rebel Camp
        for (int i = -7; i <= 7; i += 2) {
            if (Math.abs(i) > 1) {
                setSafe(world, base, i, 0, 7, oakLog);
                setSafe(world, base, i, 1, 7, fence);
            }
            setSafe(world, base, i, 0, -7, oakLog);
            setSafe(world, base, i, 1, -7, fence);
            setSafe(world, base, -7, 0, i, oakLog);
            setSafe(world, base, -7, 1, i, fence);
            setSafe(world, base, 7, 0, i, oakLog);
            setSafe(world, base, 7, 1, i, fence);
        }

        // Crimson Rebel Commander Tent on West side (dx in [-6..-2], dz in [-4..2])
        for (int dz = -4; dz <= 2; dz++) {
            setSafe(world, base, -6, 0, dz, fence);
            setSafe(world, base, -6, 1, dz, redWool);
            setSafe(world, base, -2, 0, dz, fence);
            setSafe(world, base, -2, 1, dz, redWool);
            setSafe(world, base, -5, 2, dz, redWool);
            setSafe(world, base, -3, 2, dz, redWool);
            setSafe(world, base, -4, 3, dz, redWool);
        }

        // Iron Prisoner Cage on East side (dx in [2..6], dz in [-3..1]) with Villager Prisoner
        for (int dx = 2; dx <= 6; dx++) {
            for (int dz = -3; dz <= 1; dz++) {
                setSafe(world, base, dx, -1, dz, stoneBricks);
                setSafe(world, base, dx, 3, dz, stoneBricks);
                boolean border = (dx == 2 || dx == 6 || dz == -3 || dz == 1);
                if (border) {
                    for (int dy = 0; dy <= 2; dy++) {
                        setSafe(world, base, dx, dy, dz, ironBars);
                    }
                }
            }
        }

        setSafe(world, base, 0, 0, 0, brazier);
        setSafe(world, base, -5, 0, -3, amphora);
        placeLootChest(world, base, -4, 0, -3, Direction.SOUTH, random, "rebel_camp");

        // Captive Villager inside the iron cage + Rebel Legionary & Gladiator guards
        spawnPersistentGuard(world, base, 4, 0, -1, EntityType.VILLAGER, random);
        spawnPersistentGuard(world, base, 0, 0, 3, ModEntities.REBEL_LEGIONARY, random);
        spawnPersistentGuard(world, base, -3, 0, 4, ModEntities.REBEL_LEGIONARY, random);
        spawnPersistentGuard(world, base, 1, 0, -4, ModEntities.GLADIATOR, random);
    }

    // =========================================================================
    // 10) NUMIDIAN MAUSOLEUM — Stepped Circular Royal Medracen Tumulus
    // =========================================================================
    private void buildNumidianMausoleum(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState polished = ModBlocks.POLISHED_TRAVERTINE.getDefaultState();
        BlockState cutSandstone = Blocks.CUT_SANDSTONE.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState sunMosaic = ModBlocks.ROMAN_MOSAIC_SUN.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        clearVolumeAndFoundation(world, base, 7, 7, 9, cutSandstone, polished);

        // Circular Drum Base (radius 6) with Engaged Columns
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r <= 6.3 && r >= 4.7) {
                    boolean column = ((Math.abs(dx) + Math.abs(dz)) % 3 == 0);
                    for (int dy = 0; dy <= 2; dy++) {
                        setSafe(world, base, dx, dy, dz, column ? pillar : cutSandstone);
                    }
                } else if (r < 4.7) {
                    setSafe(world, base, dx, -1, dz, sunMosaic);
                }
            }
        }

        // 4-Tier Stepped Conical Dome above the Royal Burial Chamber
        int[] radii = {5, 4, 3, 1};
        for (int step = 0; step < radii.length; step++) {
            int rad = radii[step];
            int dy = 3 + step;
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz <= rad * rad + 1) {
                        setSafe(world, base, dx, dy, dz, (step % 2 == 0) ? travertine : cutSandstone);
                    }
                }
            }
        }
        setSafe(world, base, 0, 7, 0, brazier);

        // Carve South Tomb Dromos Entrance & Inner Chamber
        for (int dz = 0; dz <= 6; dz++) {
            for (int dy = 0; dy <= 1; dy++) {
                setSafe(world, base, 0, dy, dz, air);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    setSafe(world, base, dx, dy, dz, air);
                }
            }
        }

        setSafe(world, base, -2, 0, -2, amphora);
        setSafe(world, base, 2, 0, -2, amphora);
        setSafe(world, base, -2, 0, 7, brazier);
        setSafe(world, base, 2, 0, 7, brazier);
        placeLootChest(world, base, 0, 0, -2, Direction.SOUTH, random, "numidian_mausoleum");

        spawnPersistentGuard(world, base, 0, 0, 5, ModEntities.NUMIDIAN_SKIRMISHER, random);
        spawnPersistentGuard(world, base, -4, 0, 5, ModEntities.NUMIDIAN_SKIRMISHER, random);
        spawnPersistentGuard(world, base, 4, 0, 5, ModEntities.NUMIDIAN_SKIRMISHER, random);
    }

    // =========================================================================
    // 11) OVERWORLD RUINED ARCUS — Weathered Triumphal Arch Portal Monument
    // =========================================================================
    private void buildOverworldRuinedArcus(StructureWorldAccess world, BlockPos base, Random random) {
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState polished = ModBlocks.POLISHED_TRAVERTINE.getDefaultState();
        BlockState bricks = ModBlocks.TRAVERTINE_BRICKS.getDefaultState();
        BlockState pillarY = ModBlocks.ROMAN_PILLAR.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
        BlockState pillarX = ModBlocks.ROMAN_PILLAR.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.X);
        BlockState marble = ModBlocks.CARRARA_MARBLE.getDefaultState();
        BlockState eagle = ModBlocks.ROMAN_MOSAIC_EAGLE.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState amphora = ModBlocks.AMPHORA_BLOCK.getDefaultState();
        BlockState mossy = Blocks.MOSSY_STONE_BRICKS.getDefaultState();

        clearVolumeAndFoundation(world, base, 4, 3, 7, travertine, polished);

        // Weathered Via Sacra Mosaic Pavement
        for (int dz = -2; dz <= 2; dz++) {
            setSafe(world, base, 0, -1, dz, eagle);
        }

        // 5-wide Ruined Roman Triumphal Arch Frame (ready to repair/ignite with Ignis Vestae!)
        for (int dx = -2; dx <= 2; dx++) {
            setSafe(world, base, dx, -1, 0, polished);
        }
        // West column intact to full height; East column weathered with fallen drum nearby
        for (int dy = 0; dy <= 3; dy++) {
            setSafe(world, base, -2, dy, 0, pillarY);
        }
        for (int dy = 0; dy <= 2; dy++) {
            setSafe(world, base, 2, dy, 0, pillarY);
        }
        setSafe(world, base, 2, 3, 0, bricks);

        // Partial Attic Entablature & Marble Crown
        for (int dx = -2; dx <= 1; dx++) {
            setSafe(world, base, dx, 4, 0, dx == 0 ? mossy : bricks);
        }
        setSafe(world, base, -2, 5, 0, marble);
        setSafe(world, base, -1, 5, 0, marble);
        setSafe(world, base, -2, 6, 0, brazier);

        // Fallen column drums & votive explorer chest with Ignis Vestae clues & Roman coins
        setSafe(world, base, 3, 0, 1, pillarX);
        setSafe(world, base, 4, 0, 1, mossy);
        setSafe(world, base, -3, 0, -1, amphora);
        placeLootChest(world, base, -3, 0, 1, Direction.EAST, random, "overworld_ruined_arcus");
    }
}
