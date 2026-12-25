package com.imperium.aeternum.diplomacy;

import com.imperium.aeternum.entity.Faction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative PersistentState storing per-player Foedus & Fama DiplomacyData
 * in the Overworld PersistentStateManager.
 */
public final class DiplomacyManager extends PersistentState {
    private static final String STATE_KEY = "imperium_foedus_diplomacy";

    private final Map<UUID, DiplomacyData> playerDiplomacy = new HashMap<>();

    public static final Type<DiplomacyManager> TYPE = new Type<>(
            DiplomacyManager::new,
            DiplomacyManager::readNbt,
            null);

    public static DiplomacyManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    public static DiplomacyData get(MinecraftServer server, UUID playerUuid) {
        if (server == null || playerUuid == null) return new DiplomacyData();
        DiplomacyManager state = getState(server);
        return state.playerDiplomacy.computeIfAbsent(playerUuid, k -> new DiplomacyData());
    }

    public static DiplomacyData get(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return new DiplomacyData();
        return get(player.getServer(), player.getUuid());
    }

    public static int getReputation(ServerPlayerEntity player, Faction faction) {
        return get(player).getReputation(faction);
    }

    public static void setReputation(ServerPlayerEntity player, Faction faction, int value) {
        if (player == null || player.getServer() == null || faction == null || faction.isAlwaysHostileArena()) return;
        DiplomacyManager state = getState(player.getServer());
        DiplomacyData data = state.playerDiplomacy.computeIfAbsent(player.getUuid(), k -> new DiplomacyData());
        data.setReputation(faction, value);
        state.markDirty();
    }

    public static int addReputation(ServerPlayerEntity player, Faction faction, int delta) {
        if (player == null || player.getServer() == null || faction == null || faction.isAlwaysHostileArena()) {
            return DiplomacyData.MIN_REPUTATION;
        }
        DiplomacyManager state = getState(player.getServer());
        DiplomacyData data = state.playerDiplomacy.computeIfAbsent(player.getUuid(), k -> new DiplomacyData());
        ReputationTier oldTier = data.getTier(faction);
        int updated = data.addReputation(faction, delta);
        state.markDirty();
        ReputationTier newTier = data.getTier(faction);
        if (oldTier != newTier) {
            Formatting color = newTier.isHostile() ? Formatting.DARK_RED : (newTier.isAllied() ? Formatting.GOLD : Formatting.YELLOW);
            player.sendMessage(Text.translatableWithFallback(
                    "imperium.diplomacy.tier_changed",
                    "⚖️ Foedus-Status bei %s: %s (%s)",
                    faction.displayName, newTier.displayName, updated).formatted(color), false);
        }
        return updated;
    }

    public static boolean isHostileToPlayer(PlayerEntity player, Faction faction) {
        if (faction == null) return false;
        if (faction.isAlwaysHostileArena()) return true;
        if (player == null) return false;
        if (player instanceof ServerPlayerEntity sp) {
            return get(sp).isHostile(faction);
        }
        if (player.getWorld() instanceof ServerWorld sw) {
            return get(sw.getServer(), player.getUuid()).isHostile(faction);
        }
        return false;
    }

    public static void recordHostileAct(ServerPlayerEntity player, Faction victimFaction) {
        if (player == null || player.getServer() == null || victimFaction == null || victimFaction.isAlwaysHostileArena()) {
            return;
        }
        DiplomacyManager state = getState(player.getServer());
        DiplomacyData data = state.playerDiplomacy.computeIfAbsent(player.getUuid(), k -> new DiplomacyData());
        ReputationTier oldTier = data.getTier(victimFaction);
        data.recordHostileAct(victimFaction);
        state.markDirty();

        int newRep = data.getReputation(victimFaction);
        ReputationTier newTier = data.getTier(victimFaction);
        player.sendMessage(Text.translatableWithFallback(
                "imperium.diplomacy.hostile_shift",
                "⚖️ %s %s (%s, %s) | Rivalen +%s",
                victimFaction.displayName,
                DiplomacyData.HOSTILE_ACT_PENALTY,
                newRep,
                newTier.latinTitle,
                DiplomacyData.RIVAL_BONUS).formatted(newTier.isHostile() ? Formatting.RED : Formatting.YELLOW), true);

        if (oldTier != ReputationTier.HOSTIS && newTier == ReputationTier.HOSTIS) {
            player.sendMessage(Text.translatableWithFallback(
                    "imperium.diplomacy.declared_hostis",
                    "⚔️ HOSTIS! %s hat dich zum Staatsfeind erklärt!",
                    victimFaction.displayName).formatted(Formatting.DARK_RED, Formatting.BOLD), false);
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        for (var entry : playerDiplomacy.entrySet()) {
            NbtCompound fNbt = new NbtCompound();
            for (var repEntry : entry.getValue().getAllReputations().entrySet()) {
                fNbt.putInt(repEntry.getKey().name(), repEntry.getValue());
            }
            playersNbt.put(entry.getKey().toString(), fNbt);
        }
        nbt.put("players", playersNbt);
        return nbt;
    }

    public static DiplomacyManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        DiplomacyManager state = new DiplomacyManager();
        NbtCompound playersNbt = nbt.getCompound("players");
        for (String uuidKey : playersNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidKey);
                NbtCompound fNbt = playersNbt.getCompound(uuidKey);
                DiplomacyData data = new DiplomacyData();
                for (Faction faction : Faction.values()) {
                    if (!faction.isAlwaysHostileArena() && fNbt.contains(faction.name())) {
                        data.setReputation(faction, fNbt.getInt(faction.name()));
                    }
                }
                state.playerDiplomacy.put(uuid, data);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return state;
    }
}
