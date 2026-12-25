package com.imperium.aeternum.diplomacy;

import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks Roman legionary Aquila standard loss in battle (Ignominia status)
 * and rewards its recapture (Aquila Recepta) with +150 Gloria XP and TRIUMPH_FANFARE.
 * Decoupled from item class references via registry ID matching so parallel modules have zero compile coupling.
 */
public final class AquilaStateManager extends PersistentState {
    private static final String STATE_KEY = "imperium_aquila_state";
    public static final int AQUILA_RECEPTA_GLORIA = 150;

    public record LostAquilaInfo(String dimensionId, int x, int y, int z, long lostTick) {
    }

    private final Map<UUID, LostAquilaInfo> ignominiaPlayers = new HashMap<>();

    public static final Type<AquilaStateManager> TYPE = new Type<>(
            AquilaStateManager::new,
            AquilaStateManager::readNbt,
            null);

    public static AquilaStateManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    /**
     * Pure-Java item identifier matcher for any Aquila standard item (e.g. imperium:aquila).
     */
    public static boolean isAquilaItemId(String itemIdOrPath) {
        if (itemIdOrPath == null || itemIdOrPath.isBlank()) return false;
        return itemIdOrPath.toLowerCase(Locale.ROOT).contains("aquila");
    }

    public boolean hasIgnominia(UUID playerUuid) {
        return playerUuid != null && ignominiaPlayers.containsKey(playerUuid);
    }

    public @Nullable LostAquilaInfo getLostAquila(UUID playerUuid) {
        return playerUuid == null ? null : ignominiaPlayers.get(playerUuid);
    }

    public void markAquilaLost(UUID playerUuid, String dimensionId, int x, int y, int z, long lostTick) {
        if (playerUuid == null) return;
        ignominiaPlayers.put(playerUuid, new LostAquilaInfo(
                dimensionId == null ? "minecraft:overworld" : dimensionId, x, y, z, lostTick));
        markDirty();
    }

    public boolean markAquilaRecovered(UUID playerUuid) {
        if (playerUuid == null) return false;
        LostAquilaInfo removed = ignominiaPlayers.remove(playerUuid);
        if (removed != null) {
            markDirty();
            return true;
        }
        return false;
    }

    public static boolean hasAquilaInInventory(PlayerEntity player) {
        if (player == null) return false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                Identifier id = Registries.ITEM.getId(stack.getItem());
                if (isAquilaItemId(id.getPath())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isInIgnominia(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return false;
        return getState(player.getServer()).hasIgnominia(player.getUuid());
    }

    /**
     * Checks if a dying player was carrying an Aquila standard and triggers Ignominia if so.
     */
    public static boolean onPlayerDeath(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return false;
        if (!hasAquilaInInventory(player)) return false;
        onAquilaLost(player, player.getBlockPos());
        return true;
    }

    /**
     * Explicitly marks a player as having lost an Aquila standard in battle (Ignominia).
     */
    public static void onAquilaLost(ServerPlayerEntity player, BlockPos pos) {
        if (player == null || player.getServer() == null || pos == null) return;
        AquilaStateManager state = getState(player.getServer());
        String dimId = player.getServerWorld().getRegistryKey().getValue().toString();
        state.markAquilaLost(player.getUuid(), dimId, pos.getX(), pos.getY(), pos.getZ(), player.getServerWorld().getTime());

        player.sendMessage(Text.translatableWithFallback(
                "imperium.aquila.ignominia",
                "🦅⚠️ IGNOMINIA! Der Legionsadler (Aquila) ging bei [%s, %s, %s] verloren! Erobere ihn zurück!",
                pos.getX(), pos.getY(), pos.getZ()).formatted(Formatting.DARK_RED, Formatting.BOLD), false);
    }

    /**
     * Checks if a player currently under Ignominia has recaptured an Aquila standard and awards Aquila Recepta.
     */
    public static boolean checkAquilaRecovery(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return false;
        if (!isInIgnominia(player) || !hasAquilaInInventory(player)) return false;
        return rewardAquilaRecepta(player);
    }

    /**
     * Clears Ignominia and rewards the player with +150 Gloria XP + ModSounds.TRIUMPH_FANFARE.
     */
    public static boolean rewardAquilaRecepta(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) return false;
        AquilaStateManager state = getState(player.getServer());
        if (!state.markAquilaRecovered(player.getUuid())) {
            return false;
        }

        TalentManager.addGloria(player, AQUILA_RECEPTA_GLORIA);
        if (ImperiumConfig.get().enableCustomSounds) {
            player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.TRIUMPH_FANFARE,
                    SoundCategory.PLAYERS, 1.5f, 1.0f);
        }
        player.sendMessage(Text.translatableWithFallback(
                "imperium.aquila.recepta",
                "🦅🏛️ AQUILA RECEPTA! Der Legionsadler ist zurückerobert! (+%s Gloria)",
                AQUILA_RECEPTA_GLORIA).formatted(Formatting.GOLD, Formatting.BOLD), false);
        return true;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound lostNbt = new NbtCompound();
        for (var entry : ignominiaPlayers.entrySet()) {
            NbtCompound info = new NbtCompound();
            info.putString("dim", entry.getValue().dimensionId());
            info.putInt("x", entry.getValue().x());
            info.putInt("y", entry.getValue().y());
            info.putInt("z", entry.getValue().z());
            info.putLong("tick", entry.getValue().lostTick());
            lostNbt.put(entry.getKey().toString(), info);
        }
        nbt.put("ignominia", lostNbt);
        return nbt;
    }

    public static AquilaStateManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        AquilaStateManager state = new AquilaStateManager();
        NbtCompound lostNbt = nbt.getCompound("ignominia");
        for (String key : lostNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound info = lostNbt.getCompound(key);
                state.ignominiaPlayers.put(uuid, new LostAquilaInfo(
                        info.getString("dim"),
                        info.getInt("x"),
                        info.getInt("y"),
                        info.getInt("z"),
                        info.getLong("tick")));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return state;
    }
}
