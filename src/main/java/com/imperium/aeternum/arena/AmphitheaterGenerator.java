package com.imperium.aeternum.arena;

import com.imperium.aeternum.registry.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Procedural Roman Colosseum / Amphitheater Generator.
 * Bypasses Minecraft's 48x48 single-NBT limit to construct a crisp, elliptical
 * Travertine Amphitheater with tiered seating, arches, 4 gates, braziers, and central Ara Arenae.
 */
public final class AmphitheaterGenerator {

    public static void buildAmphitheater(ServerWorld world, BlockPos center) {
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
                    world.setBlockState(center.add(dx, dy, dz), air);
                }

                // Solid foundation
                world.setBlockState(center.add(dx, -2, dz), travertine);

                if (normIn <= 1.0) {
                    // Arena floor: Arena sand + central Roman Eagle Mosaic ring
                    boolean isCenterMosaic = (dx * dx + dz * dz) <= 9;
                    world.setBlockState(center.add(dx, -1, dz), isCenterMosaic ? mosaic : sand);
                } else {
                    // Tiered Colosseum stands rising outward
                    double t = Math.min(1.0, (Math.sqrt(normOut) - Math.sqrt(innerRx / outerRx)) / (1.0 - Math.sqrt(innerRx / outerRx)));
                    int wallHeight = 3 + (int) Math.round(t * 7.0);

                    // 4 cardinal entrance gates (Porta Triumphalis, etc.)
                    boolean isGate = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) && normIn < 1.55;

                    for (int dy = -1; dy < wallHeight; dy++) {
                        if (isGate && dy >= 0 && dy <= 3) {
                            world.setBlockState(center.add(dx, dy, dz), air);
                            continue;
                        }
                        // Outer Colosseum arched facade
                        boolean isOuterRing = normOut >= 0.88;
                        if (isOuterRing && dy >= 2 && dy <= wallHeight - 2 && ((Math.abs(dx) + Math.abs(dz)) % 4 == 0)) {
                            world.setBlockState(center.add(dx, dy, dz), air);
                        } else if (isOuterRing && ((Math.abs(dx) + Math.abs(dz)) % 4 == 2)) {
                            world.setBlockState(center.add(dx, dy, dz), pillar);
                        } else if (dy == wallHeight - 1) {
                            world.setBlockState(center.add(dx, dy, dz), isOuterRing ? marble : bricks);
                        } else {
                            world.setBlockState(center.add(dx, dy, dz), travertine);
                        }
                    }

                    // Burning bronze braziers around the upper rim
                    if (normOut >= 0.90 && ((Math.abs(dx) + Math.abs(dz)) % 7 == 0)) {
                        world.setBlockState(center.add(dx, wallHeight, dz), brazier);
                    }
                }
            }
        }

        // Place central Ara Arenae altar & 4 inner braziers
        world.setBlockState(center, ModBlocks.ARENA_ALTAR.getDefaultState());
        world.setBlockState(center.add(6, 0, 5), brazier);
        world.setBlockState(center.add(-6, 0, 5), brazier);
        world.setBlockState(center.add(6, 0, -5), brazier);
        world.setBlockState(center.add(-6, 0, -5), brazier);
    }
}
