package com.imperium.aeternum.world;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.Set;

/**
 * Manages travel between the Overworld and the Ancient World dimension (imperium:antiquitas),
 * plus construction of the Arcus Temporis (Roman Triumphal Arch Portal).
 */
public final class ImperiumDimension {
    public static final RegistryKey<World> ANTIQUITAS = RegistryKey.of(RegistryKeys.WORLD, ImperiumMod.id("antiquitas"));

    public static void buildTriumphalArchPortal(World world, BlockPos baseCenter) {
        // 5-wide, 6-high Roman Travertine Triumphal Arch with golden portal interior
        for (int dx = -2; dx <= 2; dx++) {
            world.setBlockState(baseCenter.add(dx, -1, 0), ModBlocks.POLISHED_TRAVERTINE.getDefaultState());
            world.setBlockState(baseCenter.add(dx, 4, 0), ModBlocks.TRAVERTINE_BRICKS.getDefaultState());
            world.setBlockState(baseCenter.add(dx, 5, 0), ModBlocks.CARRARA_MARBLE.getDefaultState());
        }
        for (int dy = 0; dy <= 3; dy++) {
            world.setBlockState(baseCenter.add(-2, dy, 0), ModBlocks.ROMAN_PILLAR.getDefaultState());
            world.setBlockState(baseCenter.add(2, dy, 0), ModBlocks.ROMAN_PILLAR.getDefaultState());
            for (int dx = -1; dx <= 1; dx++) {
                world.setBlockState(baseCenter.add(dx, dy, 0), ModBlocks.ANTIQUITAS_PORTAL.getDefaultState());
            }
        }
        world.setBlockState(baseCenter.add(-2, 5, 0), ModBlocks.ROMAN_BRAZIER.getDefaultState());
        world.setBlockState(baseCenter.add(2, 5, 0), ModBlocks.ROMAN_BRAZIER.getDefaultState());
    }

    public static void toggleAntiquitasDimension(ServerPlayerEntity player) {
        if (player.getServer() == null) return;
        boolean inAntiquitas = player.getWorld().getRegistryKey().equals(ANTIQUITAS);
        RegistryKey<World> targetKey = inAntiquitas ? World.OVERWORLD : ANTIQUITAS;
        ServerWorld targetWorld = player.getServer().getWorld(targetKey);
        if (targetWorld == null) {
            player.sendMessage(Text.literal("⚠️ Dimension imperium:antiquitas konnte nicht geladen werden.").formatted(Formatting.RED), false);
            return;
        }

        BlockPos origin = player.getBlockPos();
        targetWorld.getChunk(origin.getX() >> 4, origin.getZ() >> 4);
        int topY = Math.max(66, targetWorld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ()));
        BlockPos landing = new BlockPos(origin.getX(), topY, origin.getZ());

        // Safe Travertine arrival platform so player never falls into water/lava/void
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                targetWorld.setBlockState(landing.add(dx, -1, dz), ModBlocks.POLISHED_TRAVERTINE.getDefaultState());
                targetWorld.setBlockState(landing.add(dx, 0, dz), Blocks.AIR.getDefaultState());
                targetWorld.setBlockState(landing.add(dx, 1, dz), Blocks.AIR.getDefaultState());
            }
        }
        targetWorld.setBlockState(landing.add(-2, 0, -2), ModBlocks.ROMAN_BRAZIER.getDefaultState());
        targetWorld.setBlockState(landing.add(2, 0, 2), ModBlocks.ROMAN_BRAZIER.getDefaultState());

        player.teleport(targetWorld, landing.getX() + 0.5, landing.getY() + 0.2, landing.getZ() + 0.5, Set.of(), player.getYaw(), player.getPitch(), false);
        if (com.imperium.aeternum.config.ImperiumConfig.get().enableCustomSounds) {
            targetWorld.playSound(null, landing, com.imperium.aeternum.registry.ModSounds.PORTAL_HUM,
                    net.minecraft.sound.SoundCategory.AMBIENT, 1.3f, 1.0f);
        }
        if (!inAntiquitas) {
            player.sendMessage(Text.literal("🏛️ AVE! Du hast die Antike Welt (IMPERIUM: AETERNUM) betreten — 10 Fraktionen & 13 Biome erwarten dich!").formatted(Formatting.GOLD, Formatting.BOLD), false);
        } else {
            player.sendMessage(Text.literal("🌍 Du bist in die Overworld zurückgekehrt.").formatted(Formatting.GREEN), false);
        }
    }
}
