package com.imperium.aeternum.arena;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Procedural Roman Colosseum / Amphitheater Generator.
 * Bypasses Minecraft's 48x48 single-NBT limit to construct a crisp, elliptical
 * Travertine Amphitheater with tiered seating, arches, 4 gates, braziers, central Ara Arenae,
 * bedrock-safe height bounds protection, and data-driven Triumph Chest loot table support.
 */
public final class AmphitheaterGenerator {

    public static final RegistryKey<LootTable> ARENA_BRONZE_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, ImperiumMod.id("chests/arena_bronze"));
    public static final RegistryKey<LootTable> ARENA_SILVER_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, ImperiumMod.id("chests/arena_silver"));
    public static final RegistryKey<LootTable> ARENA_GOLD_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, ImperiumMod.id("chests/arena_gold"));

    private AmphitheaterGenerator() {
    }

    public static RegistryKey<LootTable> getArenaLootTable(int tier) {
        return switch (tier) {
            case 3 -> ARENA_GOLD_LOOT;
            case 2 -> ARENA_SILVER_LOOT;
            default -> ARENA_BRONZE_LOOT;
        };
    }

    /**
     * Places a data-driven Triumph Treasure Chest guarded against bedrock overwrite.
     */
    public static void placeTriumphChest(ServerWorld world, BlockPos chestPos, Direction facing, int tier) {
        BlockState chestState = Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing);
        if (safeSetBlock(world, chestPos, chestState)) {
            LootableInventory.setLootTable(world, world.getRandom(), chestPos, getArenaLootTable(tier));
        }
    }

    private static boolean safeSetBlock(ServerWorld world, BlockPos pos, BlockState state) {
        if (pos.getY() <= world.getBottomY() + 1 || pos.getY() >= world.getTopYInclusive()) {
            return false;
        }
        if (world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
            return false;
        }
        return world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
    }

    public static void buildAmphitheater(ServerWorld world, BlockPos center) {
        // Clamp effective build center above bedrock floor so y <= world.getBottomY() + 1 is never touched
        int minSafeCenterY = world.getBottomY() + 4;
        BlockPos safeCenter = center.getY() < minSafeCenterY
                ? new BlockPos(center.getX(), minSafeCenterY, center.getZ())
                : center;

        double innerRx = 14.0;
        double innerRz = 11.0;
        double outerRx = 23.0;
        double outerRz = 19.0;

        BlockState sand = ModBlocks.ARENA_SAND.getDefaultState();
        BlockState travertine = ModBlocks.TRAVERTINE.getDefaultState();
        BlockState bricks = ModBlocks.TRAVERTINE_BRICKS.getDefaultState();
        BlockState pillar = ModBlocks.ROMAN_PILLAR.getDefaultState();
        BlockState marble = ModBlocks.CARRARA_MARBLE.getDefaultState();
        BlockState mosaic = ModBlocks.ROMAN_MOSAIC_EAGLE.getDefaultState();
        BlockState brazier = ModBlocks.ROMAN_BRAZIER.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                double normIn = (dx * dx) / (innerRx * innerRx) + (dz * dz) / (innerRz * innerRz);
                double normOut = (dx * dx) / (outerRx * outerRx) + (dz * dz) / (outerRz * outerRz);
                if (normOut > 1.05) continue;

                // Clear sky above arena
                for (int dy = 0; dy <= 14; dy++) {
                    safeSetBlock(world, safeCenter.add(dx, dy, dz), air);
                }

                // Solid foundation (protected against bedrock overwrite)
                safeSetBlock(world, safeCenter.add(dx, -2, dz), travertine);

                if (normIn <= 1.0) {
                    // Arena floor: Arena sand + central Roman Eagle Mosaic ring
                    boolean isCenterMosaic = (dx * dx + dz * dz) <= 9;
                    safeSetBlock(world, safeCenter.add(dx, -1, dz), isCenterMosaic ? mosaic : sand);
                } else {
                    // Tiered Colosseum stands rising outward
                    double t = Math.min(1.0, (Math.sqrt(normOut) - Math.sqrt(innerRx / outerRx)) / (1.0 - Math.sqrt(innerRx / outerRx)));
                    int wallHeight = 3 + (int) Math.round(t * 7.0);

                    // 4 cardinal entrance gates (Porta Triumphalis, etc.)
                    boolean isGate = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) && normIn < 1.55;

                    for (int dy = -1; dy < wallHeight; dy++) {
                        if (isGate && dy >= 0 && dy <= 3) {
                            safeSetBlock(world, safeCenter.add(dx, dy, dz), air);
                            continue;
                        }
                        // Outer Colosseum arched facade
                        boolean isOuterRing = normOut >= 0.88;
                        if (isOuterRing && dy >= 2 && dy <= wallHeight - 2 && ((Math.abs(dx) + Math.abs(dz)) % 4 == 0)) {
                            safeSetBlock(world, safeCenter.add(dx, dy, dz), air);
                        } else if (isOuterRing && ((Math.abs(dx) + Math.abs(dz)) % 4 == 2)) {
                            safeSetBlock(world, safeCenter.add(dx, dy, dz), pillar);
                        } else if (dy == wallHeight - 1) {
                            safeSetBlock(world, safeCenter.add(dx, dy, dz), isOuterRing ? marble : bricks);
                        } else {
                            safeSetBlock(world, safeCenter.add(dx, dy, dz), travertine);
                        }
                    }

                    // Burning bronze braziers around the upper rim
                    if (normOut >= 0.90 && ((Math.abs(dx) + Math.abs(dz)) % 7 == 0)) {
                        safeSetBlock(world, safeCenter.add(dx, wallHeight, dz), brazier);
                    }
                }
            }
        }

        // Place central Ara Arenae altar, 4 inner braziers & Pulvinar Imperial Tribune Triumph Chest
        safeSetBlock(world, safeCenter, ModBlocks.ARENA_ALTAR.getDefaultState());
        safeSetBlock(world, safeCenter.add(6, 0, 5), brazier);
        safeSetBlock(world, safeCenter.add(-6, 0, 5), brazier);
        safeSetBlock(world, safeCenter.add(6, 0, -5), brazier);
        safeSetBlock(world, safeCenter.add(-6, 0, -5), brazier);

        // Imperial Podium /Porta Triumphalis Armament & Triumph Chest (data-driven arena_bronze loot table)
        placeTriumphChest(world, safeCenter.add(3, 0, -11), Direction.SOUTH, 1);
    }
}
