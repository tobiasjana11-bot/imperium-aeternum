package com.imperium.aeternum.arena;

import com.imperium.aeternum.registry.ModEntities;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * Manages active 5-wave Gladiator & Multi-Faction Boss Arena encounters around an Ara Arenae altar.
 */
public final class ArenaWaveManager {
    private static final Map<BlockPos, ActiveArena> ACTIVE_ARENAS = new HashMap<>();

    private static final class ActiveArena {
        final ServerWorld world;
        final BlockPos altarPos;
        final UUID starterUuid;
        final int tier; // 1 = Bronze, 2 = Silver, 3 = Gold (War Elephant Boss!)
        int currentWave = 0;
        final Set<UUID> waveMobs = new HashSet<>();
        final ServerBossBar bossBar;

        ActiveArena(ServerWorld world, BlockPos altarPos, ServerPlayerEntity starter, int tier) {
            this.world = world;
            this.altarPos = altarPos;
            this.starterUuid = starter.getUuid();
            this.tier = tier;
            this.bossBar = new ServerBossBar(
                    Text.literal("🏟️ AMPHITHEATER — Welle 1/5").formatted(Formatting.GOLD, Formatting.BOLD),
                    tier == 3 ? BossBar.Color.PURPLE : (tier == 2 ? BossBar.Color.YELLOW : BossBar.Color.RED),
                    BossBar.Style.NOTCHED_6);
            this.bossBar.addPlayer(starter);
        }
    }

    public static boolean startArena(ServerWorld world, BlockPos altarPos, ServerPlayerEntity player, int tier) {
        if (ACTIVE_ARENAS.containsKey(altarPos)) {
            player.sendMessage(Text.literal("⚔️ In dieser Arena läuft bereits ein Gladiatorenkampf!").formatted(Formatting.RED), true);
            return false;
        }
        ActiveArena arena = new ActiveArena(world, altarPos, player, tier);
        ACTIVE_ARENAS.put(altarPos, arena);
        if (com.imperium.aeternum.config.ImperiumConfig.get().enableCustomSounds) {
            world.playSound(null, altarPos, com.imperium.aeternum.registry.ModSounds.ARENA_CROWD_ROAR, SoundCategory.HOSTILE, 2.0f, 1.0f);
        }
        String tierName = tier == 3 ? "GOLD (Hannibals Kriegselefant)" : (tier == 2 ? "SILBER (Meister-Gladiatoren)" : "BRONZE (Arena-Prüfung)");
        player.sendMessage(Text.literal("🏟️ AVE CAESAR! Arena-Kampf gestartet — Stufe: " + tierName).formatted(Formatting.GOLD, Formatting.BOLD), false);
        spawnNextWave(arena);
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE_ARENAS.isEmpty()) return;
        Iterator<Map.Entry<BlockPos, ActiveArena>> it = ACTIVE_ARENAS.entrySet().iterator();
        while (it.hasNext()) {
            ActiveArena arena = it.next().getValue();
            for (ServerPlayerEntity p : arena.world.getPlayers()) {
                if (p.getBlockPos().isWithinDistance(arena.altarPos, 40)) {
                    arena.bossBar.addPlayer(p);
                } else {
                    arena.bossBar.removePlayer(p);
                }
            }

            arena.waveMobs.removeIf(uuid -> {
                Entity e = arena.world.getEntity(uuid);
                return e == null || !e.isAlive();
            });

            if (arena.waveMobs.isEmpty()) {
                if (arena.currentWave >= 5) {
                    finishArenaVictory(arena);
                    arena.bossBar.clearPlayers();
                    it.remove();
                } else {
                    spawnNextWave(arena);
                }
            }
        }
    }

    private static void spawnNextWave(ActiveArena arena) {
        arena.currentWave++;
        arena.bossBar.setName(Text.literal("🏟️ AMPHITHEATER — Welle " + arena.currentWave + "/5").formatted(Formatting.GOLD, Formatting.BOLD));
        arena.bossBar.setPercent(arena.currentWave / 5.0f);
        if (com.imperium.aeternum.config.ImperiumConfig.get().enableCustomSounds) {
            arena.world.playSound(null, arena.altarPos, com.imperium.aeternum.registry.ModSounds.WAR_HORN, SoundCategory.HOSTILE, 1.6f, 0.95f + arena.currentWave * 0.05f);
        }

        List<EntityType<? extends MobEntity>> spawns = switch (arena.currentWave) {
            case 1 -> List.of(ModEntities.GLADIATOR, ModEntities.GLADIATOR, ModEntities.GLADIATOR);
            case 2 -> List.of(ModEntities.ARENA_LION, ModEntities.ARENA_LION, ModEntities.GLADIATOR, ModEntities.NUMIDIAN_SKIRMISHER);
            case 3 -> List.of(ModEntities.PUNIC_SPEARMAN, ModEntities.GERMANIC_BERSERKER, ModEntities.CELTIC_WARRIOR, ModEntities.CELTIC_DRUID);
            case 4 -> List.of(ModEntities.PARTHIAN_CATAPHRACT, ModEntities.EGYPTIAN_GUARDIAN, ModEntities.GREEK_HOPLITE, ModEntities.DACIAN_FALXMAN, ModEntities.REBEL_LEGIONARY);
            default -> arena.tier == 3
                    ? List.of(ModEntities.WAR_ELEPHANT, ModEntities.PUNIC_SPEARMAN, ModEntities.PUNIC_SPEARMAN)
                    : List.of(ModEntities.PRIMUS_PALUS, ModEntities.GLADIATOR, ModEntities.ARENA_LION);
        };

        int extra = (arena.tier - 1) + com.imperium.aeternum.config.ImperiumConfig.get().arenaExtraMobs;
        for (int i = 0; i < spawns.size() + (arena.currentWave < 5 ? extra : 0); i++) {
            EntityType<? extends MobEntity> type = spawns.get(i % spawns.size());
            double angle = (2.0 * Math.PI * i) / Math.max(1, spawns.size());
            BlockPos spawnPos = arena.altarPos.add((int) (Math.cos(angle) * 9), 1, (int) (Math.sin(angle) * 7));
            MobEntity mob = type.create(arena.world, SpawnReason.EVENT);
            if (mob != null) {
                mob.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0, 0);
                mob.initialize(arena.world, arena.world.getLocalDifficulty(spawnPos), SpawnReason.EVENT, null);
                arena.world.spawnEntity(mob);
                arena.waveMobs.add(mob.getUuid());
            }
        }
    }

    private static void finishArenaVictory(ActiveArena arena) {
        if (com.imperium.aeternum.config.ImperiumConfig.get().enableCustomSounds) {
            arena.world.playSound(null, arena.altarPos, com.imperium.aeternum.registry.ModSounds.TRIUMPH_FANFARE, SoundCategory.PLAYERS, 1.8f, 1.0f);
        }
        BlockPos chestPos = arena.altarPos.up();
        arena.world.setBlockState(chestPos, Blocks.CHEST.getDefaultState());
        if (arena.world.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setStack(0, new ItemStack(ModItems.COIN_AUREUS, 3 * arena.tier));
            chest.setStack(1, new ItemStack(ModItems.COIN_DENARIUS, 12 * arena.tier));
            chest.setStack(2, new ItemStack(ModItems.FALERNIAN_WINE, 3));
            chest.setStack(3, new ItemStack(ModItems.ORICHALCUM_INGOT, 2 * arena.tier));
            chest.setStack(4, new ItemStack(arena.tier == 3 ? ModItems.CORONA_AUREA : ModItems.PRIMUS_PALUS_GLADIUS));
        }
        for (ServerPlayerEntity p : arena.world.getPlayers()) {
            if (p.getBlockPos().isWithinDistance(arena.altarPos, 40)) {
                TalentManager.addGloria(p, 150 * arena.tier);
                p.sendMessage(Text.literal("🏆 TRIUMPH! Du hast alle 5 Arena-Wellen bezwungen! Die Triumph-Schatztruhe ist auf der Ara Arenae erschienen!").formatted(Formatting.GOLD, Formatting.BOLD), false);
            }
        }
    }
}
