package com.imperium.aeternum.diplomacy;

import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.entity.FactionWarriorEntity;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Manages Contubernium recruited warrior cohorts, Cursus Honorum rank-scaled size limits,
 * 24-block tactical command cycling, and coordinated Pila Mittite ranged volleys.
 */
public final class CohortManager extends PersistentState {
    private static final String STATE_KEY = "imperium_contubernium_cohorts";

    public static final double COMMAND_RADIUS = 24.0;
    public static final double VOLLEY_TARGET_RADIUS = 20.0;
    public static final long PILA_MITTITE_COOLDOWN_TICKS = 120L; // 6 seconds
    public static final int DENARIUS_RECRUIT_COST = 4;
    public static final int AUREUS_RECRUIT_COST = 1;

    private final Map<UUID, Set<UUID>> playerCohorts = new HashMap<>();
    private final Map<UUID, CohortCommand> activeCommands = new HashMap<>();
    private final Map<UUID, Long> volleyCooldownUntilTick = new HashMap<>();

    public static final Type<CohortManager> TYPE = new Type<>(
            CohortManager::new,
            CohortManager::readNbt,
            null);

    /**
     * Rank-scaled Contubernium cohort limit:
     * Tiro/Miles: 2, Optio/Centurio: 4, Tribunus: 6, Legatus/Imperator: 8.
     */
    public static int getMaxCohortSize(CursusHonorumData.RomanRank rank) {
        if (rank == null) return 2;
        return switch (rank) {
            case TIRO, MILES -> 2;
            case OPTIO, CENTURIO -> 4;
            case TRIBUNUS -> 6;
            case LEGATUS, IMPERATOR -> 8;
        };
    }

    public static int getMaxCohortSize(CursusHonorumData data) {
        return data == null ? 2 : getMaxCohortSize(data.getRank());
    }

    public static int getMaxCohortSize(ServerPlayerEntity player) {
        if (player == null) return 2;
        return getMaxCohortSize(TalentManager.get(player));
    }

    public static CohortManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    public CohortCommand getCommandForOwner(UUID ownerUuid) {
        if (ownerUuid == null) return CohortCommand.SEQUERE;
        return activeCommands.getOrDefault(ownerUuid, CohortCommand.SEQUERE);
    }

    public void setCommandForOwner(UUID ownerUuid, CohortCommand command) {
        if (ownerUuid == null || command == null) return;
        activeCommands.put(ownerUuid, command);
        markDirty();
    }

    public static CohortCommand getActiveCommand(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return CohortCommand.SEQUERE;
        return getState(player.getServer()).getCommandForOwner(player.getUuid());
    }

    public static int getCohortCount(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return 0;
        CohortManager state = getState(player.getServer());
        Set<UUID> set = state.playerCohorts.get(player.getUuid());
        if (set == null || set.isEmpty()) return 0;

        boolean changed = false;
        Iterator<UUID> it = set.iterator();
        while (it.hasNext()) {
            UUID soldierId = it.next();
            for (ServerWorld world : player.getServer().getWorlds()) {
                Entity entity = world.getEntity(soldierId);
                if (entity != null) {
                    if (!entity.isAlive() || !(entity instanceof FactionWarriorEntity fw) || !fw.isOwnedBy(player.getUuid())) {
                        it.remove();
                        changed = true;
                    }
                    break;
                }
            }
        }
        if (changed) {
            state.markDirty();
        }
        return set.size();
    }

    public static boolean canRecruitMore(ServerPlayerEntity player) {
        return getCohortCount(player) < getMaxCohortSize(player);
    }

    public static void registerRecruit(ServerPlayerEntity player, FactionWarriorEntity soldier) {
        if (player == null || player.getServer() == null || soldier == null) return;
        CohortManager state = getState(player.getServer());
        state.playerCohorts.computeIfAbsent(player.getUuid(), k -> new LinkedHashSet<>()).add(soldier.getUuid());
        state.markDirty();
    }

    public static void ensureRegistered(MinecraftServer server, UUID ownerUuid, UUID soldierUuid) {
        if (server == null || ownerUuid == null || soldierUuid == null) return;
        CohortManager state = getState(server);
        Set<UUID> set = state.playerCohorts.computeIfAbsent(ownerUuid, k -> new LinkedHashSet<>());
        if (set.add(soldierUuid)) {
            state.markDirty();
        }
    }

    public static void unregisterRecruit(MinecraftServer server, UUID ownerUuid, UUID soldierUuid) {
        if (server == null || ownerUuid == null || soldierUuid == null) return;
        CohortManager state = getState(server);
        Set<UUID> set = state.playerCohorts.get(ownerUuid);
        if (set != null && set.remove(soldierUuid)) {
            state.markDirty();
        }
    }

    public static List<FactionWarriorEntity> getNearbySoldiers(ServerPlayerEntity player, double radius) {
        if (player == null) return List.of();
        List<FactionWarriorEntity> list = new ArrayList<>(player.getServerWorld().getEntitiesByClass(
                FactionWarriorEntity.class,
                player.getBoundingBox().expand(radius),
                w -> w.isAlive() && w.isOwnedBy(player.getUuid())));
        list.sort(Comparator.comparing(Entity::getUuid));
        return list;
    }

    /**
     * Cycles the tactical command for the player's entire Contubernium within 24 blocks:
     * SEQUERE -> CONSISTE -> TESTUDO -> PILA_MITTITE (fires volley & returns to SEQUERE).
     */
    public static CohortCommand cycleCommand(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return CohortCommand.SEQUERE;
        CohortManager state = getState(player.getServer());
        CohortCommand current = state.getCommandForOwner(player.getUuid());
        CohortCommand next = current.next();
        issueCommand(player, next);
        return next;
    }

    public static void issueCommand(ServerPlayerEntity player, CohortCommand command) {
        if (player == null || player.getServer() == null || command == null) return;
        CohortManager state = getState(player.getServer());
        List<FactionWarriorEntity> nearby = getNearbySoldiers(player, COMMAND_RADIUS);

        if (command == CohortCommand.PILA_MITTITE) {
            long now = player.getServerWorld().getTime();
            long readyAt = state.volleyCooldownUntilTick.getOrDefault(player.getUuid(), 0L);

            if (now < readyAt) {
                double remSeconds = (readyAt - now) / 20.0;
                player.sendMessage(Text.translatableWithFallback(
                        "imperium.cohort.volley_cooldown",
                        "⏳ Pila Mittite Cooldown (%ss) — Contubernium kehrt zu SEQUERE zurück!",
                        String.format(Locale.ROOT, "%.1f", remSeconds)).formatted(Formatting.YELLOW), true);
            } else {
                LivingEntity target = findVolleyTarget(player);
                if (target != null && !nearby.isEmpty()) {
                    for (FactionWarriorEntity soldier : nearby) {
                        soldier.fireCoordinatedVolley(target);
                    }
                    state.volleyCooldownUntilTick.put(player.getUuid(), now + PILA_MITTITE_COOLDOWN_TICKS);
                    if (ImperiumConfig.get().enableCustomSounds) {
                        player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.WAR_HORN,
                                SoundCategory.PLAYERS, 1.1f, 1.15f);
                    }
                    player.sendMessage(Text.translatableWithFallback(
                            "imperium.cohort.volley_fired",
                            "🎯 PILA MITTITE! %s Soldaten feuern Salve auf %s (-> Sequere)!",
                            nearby.size(), target.getName().getString()).formatted(Formatting.GOLD, Formatting.BOLD), true);
                } else {
                    player.sendMessage(Text.translatableWithFallback(
                            "imperium.cohort.volley_no_target",
                            "🎯 Pila Mittite: Kein Feindziel in 20m — Contubernium kehrt zu SEQUERE zurück!"
                    ).formatted(Formatting.YELLOW), true);
                }
            }

            // Return to SEQUERE after PILA_MITTITE
            state.setCommandForOwner(player.getUuid(), CohortCommand.SEQUERE);
            for (FactionWarriorEntity soldier : nearby) {
                soldier.setCohortCommand(CohortCommand.SEQUERE);
            }
            return;
        }

        state.setCommandForOwner(player.getUuid(), command);
        for (FactionWarriorEntity soldier : nearby) {
            soldier.setCohortCommand(command);
        }

        if (ImperiumConfig.get().enableCustomSounds) {
            player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.GLADIUS_CLASH,
                    SoundCategory.PLAYERS, 0.9f, command == CohortCommand.TESTUDO ? 0.85f : 1.1f);
        }
        player.sendMessage(Text.translatableWithFallback(
                "imperium.cohort.command_set",
                "🦅 Contubernium (%s Mann): %s — %s",
                nearby.size(), command.latinTitle, command.germanTitle).formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    public static @Nullable LivingEntity findVolleyTarget(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0f).normalize();

        List<LivingEntity> candidates = world.getEntitiesByClass(
                LivingEntity.class,
                player.getBoundingBox().expand(VOLLEY_TARGET_RADIUS),
                e -> isValidVolleyTarget(player, e));

        // 1. Prioritize entity directly in the player's line of sight cone
        LivingEntity bestAimed = null;
        double bestAimScore = 0.88;
        for (LivingEntity candidate : candidates) {
            if (!player.canSee(candidate)) continue;
            Vec3d dir = candidate.getEyePos().subtract(eyePos).normalize();
            double dot = lookVec.dotProduct(dir);
            if (dot > bestAimScore) {
                bestAimScore = dot;
                bestAimed = candidate;
            }
        }
        if (bestAimed != null) return bestAimed;

        // 2. Player's recent combat target or attacker within 20m
        LivingEntity attacking = player.getAttacking();
        if (attacking != null && attacking.distanceTo(player) <= VOLLEY_TARGET_RADIUS && isValidVolleyTarget(player, attacking)) {
            return attacking;
        }
        LivingEntity attacker = player.getAttacker();
        if (attacker != null && attacker.distanceTo(player) <= VOLLEY_TARGET_RADIUS && isValidVolleyTarget(player, attacker)) {
            return attacker;
        }

        // 3. Nearest hostile enemy within 20m
        LivingEntity closestHostile = null;
        double closestDistSq = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            boolean activelyHostile;
            if (candidate instanceof FactionWarriorEntity fw) {
                activelyHostile = DiplomacyManager.isHostileToPlayer(player, fw.getFaction()) || fw.getTarget() == player;
            } else {
                activelyHostile = candidate instanceof HostileEntity;
            }
            if (activelyHostile) {
                double dSq = candidate.squaredDistanceTo(player);
                if (dSq < closestDistSq) {
                    closestDistSq = dSq;
                    closestHostile = candidate;
                }
            }
        }
        return closestHostile;
    }

    private static boolean isValidVolleyTarget(ServerPlayerEntity player, LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == player) return false;
        if (entity.distanceTo(player) > VOLLEY_TARGET_RADIUS) return false;
        if (entity instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) return false;
        if (entity instanceof PassiveEntity) return false;
        if (entity instanceof FactionWarriorEntity fw && fw.isOwnedBy(player.getUuid())) return false;
        return true;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        Set<UUID> allPlayers = new HashSet<>(playerCohorts.keySet());
        allPlayers.addAll(activeCommands.keySet());

        for (UUID playerUuid : allPlayers) {
            NbtCompound p = new NbtCompound();
            CohortCommand cmd = activeCommands.getOrDefault(playerUuid, CohortCommand.SEQUERE);
            p.putString("command", cmd.name());
            NbtList list = new NbtList();
            for (UUID soldierId : playerCohorts.getOrDefault(playerUuid, Set.of())) {
                list.add(NbtString.of(soldierId.toString()));
            }
            p.put("soldiers", list);
            playersNbt.put(playerUuid.toString(), p);
        }
        nbt.put("players", playersNbt);
        return nbt;
    }

    public static CohortManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        CohortManager state = new CohortManager();
        NbtCompound playersNbt = nbt.getCompound("players");
        for (String key : playersNbt.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(key);
                NbtCompound p = playersNbt.getCompound(key);
                state.activeCommands.put(playerUuid, CohortCommand.byNameOrDefault(p.getString("command"), CohortCommand.SEQUERE));
                Set<UUID> soldiers = new LinkedHashSet<>();
                NbtList list = p.getList("soldiers", NbtString.STRING_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    try {
                        soldiers.add(UUID.fromString(list.getString(i)));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                state.playerCohorts.put(playerUuid, soldiers);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return state;
    }
}
