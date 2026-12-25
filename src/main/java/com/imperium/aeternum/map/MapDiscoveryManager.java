package com.imperium.aeternum.map;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.config.ImperiumConfig;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.registry.ModSounds;
import com.imperium.aeternum.talent.TalentManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.*;

/**
 * Server-authoritative PersistentState ("imperium_world_map") tracking every player's
 * Fog-of-War discovery grid, Antiquitas region milestones, and custom waypoint pins.
 */
public final class MapDiscoveryManager extends PersistentState {
    private static final String STATE_KEY = "imperium_world_map";
    private static final int TICK_INTERVAL = 25;
    public static final int REGION_DISCOVERY_GLORIA = 40;
    public static final int GRAND_EXPLORER_GLORIA = 500;
    public static final int GRAND_EXPLORER_AUREI = 5;

    private final Map<UUID, PlayerMapData> playerMaps = new HashMap<>();
    private static int tickCounter = 0;

    public static final Type<MapDiscoveryManager> TYPE = new Type<>(
            MapDiscoveryManager::new,
            MapDiscoveryManager::readNbt,
            null
    );

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(MapDiscoveryManager::onServerTick);
        ImperiumMod.LOGGER.info("Tabula Orbis MapDiscoveryManager initialized (25-tick Fog-of-War & 13-Region Discovery).");
    }

    public static MapDiscoveryManager getState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_KEY);
    }

    public static PlayerMapData get(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return new PlayerMapData();
        }
        MapDiscoveryManager state = getState(player.getServer());
        return state.playerMaps.computeIfAbsent(player.getUuid(), k -> new PlayerMapData());
    }

    private static void onServerTick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter < TICK_INTERVAL) {
            return;
        }
        tickCounter = 0;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isSpectator() && player.isAlive()) {
                samplePlayer(player, true);
            }
        }
    }

    /**
     * Samples the player's current position and biome, revealing a 3x3 cell area (192x192 blocks)
     * in the Fog-of-War and awarding WoW-style Zone Discovery milestones.
     */
    public static void samplePlayer(ServerPlayerEntity player, boolean triggerNetworkSyncOnRegion) {
        if (player == null || player.getServer() == null) return;
        MapDiscoveryManager state = getState(player.getServer());
        PlayerMapData data = state.playerMaps.computeIfAbsent(player.getUuid(), k -> new PlayerMapData());

        BlockPos pos = player.getBlockPos();
        RegistryEntry<Biome> biomeEntry = player.getServerWorld().getBiome(pos);
        String biomeId = biomeEntry.getKey()
                .map(k -> k.getValue().toString())
                .orElse("minecraft:plains");

        PlayerMapData.DiscoveryResult result = data.discoverAtBlock(pos.getX(), pos.getZ(), biomeId);
        if (result.anyNewCell() || result.newRegion()) {
            state.markDirty();
        }

        if (result.newRegion() && result.region() != null) {
            RegionDefinition region = result.region();
            TalentManager.addGloria(player, REGION_DISCOVERY_GLORIA);

            if (ImperiumConfig.get().enableCustomSounds) {
                player.getServerWorld().playSound(null, pos, ModSounds.TRIUMPH_FANFARE,
                        SoundCategory.PLAYERS, 0.7f, 1.05f);
            }

            WorldMapNetworking.sendZoneDiscovered(
                    player,
                    region.displayName(),
                    region.subtitle(),
                    REGION_DISCOVERY_GLORIA,
                    data.getDiscoveredRegionCount(),
                    RegionCatalog.TOTAL_REGIONS
            );

            if (data.isAllRegionsDiscovered() && !data.isGrandExplorerClaimed()) {
                data.setGrandExplorerClaimed(true);
                state.markDirty();
                TalentManager.addGloria(player, GRAND_EXPLORER_GLORIA);
                player.getInventory().offerOrDrop(new ItemStack(ModItems.COIN_AUREUS, GRAND_EXPLORER_AUREI));
                player.sendMessage(
                        Text.literal("🏆 WELTENTDECKER DER ANTIKE! Alle 13 Regionen auf der Tabula Orbis enthüllt! (+500 Gloria & 5 Aurei)")
                                .formatted(Formatting.GOLD, Formatting.BOLD),
                        false
                );
                if (ImperiumConfig.get().enableCustomSounds) {
                    player.getServerWorld().playSound(null, pos, ModSounds.TRIUMPH_FANFARE,
                            SoundCategory.PLAYERS, 1.25f, 0.95f);
                }
            }

            if (triggerNetworkSyncOnRegion) {
                WorldMapNetworking.syncMap(player, false);
            }
        }
    }

    /**
     * Adds or updates a golden waypoint pin for the player and syncs the updated map.
     */
    public static void addPin(ServerPlayerEntity player, int x, int z, String label, String type) {
        if (player == null || player.getServer() == null) return;
        MapDiscoveryManager state = getState(player.getServer());
        PlayerMapData data = state.playerMaps.computeIfAbsent(player.getUuid(), k -> new PlayerMapData());

        data.addPin(x, z, label, type);
        state.markDirty();
        player.sendMessage(
                Text.literal("📍 Wegpunkt auf der Tabula Orbis gesetzt: " + label + " (" + x + ", " + z + ")")
                        .formatted(Formatting.GOLD),
                true
        );
        WorldMapNetworking.syncMap(player, false);
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        for (var entry : playerMaps.entrySet()) {
            PlayerMapData data = entry.getValue();
            NbtCompound p = new NbtCompound();

            NbtList cellsList = new NbtList();
            for (var cell : data.getDiscoveredCells().entrySet()) {
                NbtCompound c = new NbtCompound();
                c.putLong("k", cell.getKey());
                c.putString("b", cell.getValue());
                cellsList.add(c);
            }
            p.put("cells", cellsList);

            NbtList regionsList = new NbtList();
            for (String r : data.getDiscoveredRegions()) {
                regionsList.add(NbtString.of(r));
            }
            p.put("regions", regionsList);

            NbtList pinsList = new NbtList();
            for (PlayerMapData.MapPin pin : data.getPins()) {
                NbtCompound pn = new NbtCompound();
                pn.putInt("x", pin.x());
                pn.putInt("z", pin.z());
                pn.putString("l", pin.label());
                pn.putString("t", pin.type());
                pinsList.add(pn);
            }
            p.put("pins", pinsList);
            p.putBoolean("grandExplorerClaimed", data.isGrandExplorerClaimed());

            playersNbt.put(entry.getKey().toString(), p);
        }
        nbt.put("players", playersNbt);
        return nbt;
    }

    public static MapDiscoveryManager readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        MapDiscoveryManager state = new MapDiscoveryManager();
        NbtCompound playersNbt = nbt.getCompound("players");
        for (String key : playersNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound p = playersNbt.getCompound(key);
                PlayerMapData data = new PlayerMapData();

                NbtList cellsList = p.getList("cells", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < cellsList.size(); i++) {
                    NbtCompound c = cellsList.getCompound(i);
                    data.putCellRaw(c.getLong("k"), c.getString("b"));
                }

                List<String> regions = new ArrayList<>();
                NbtList regionsList = p.getList("regions", NbtElement.STRING_TYPE);
                for (int i = 0; i < regionsList.size(); i++) {
                    regions.add(regionsList.getString(i));
                }
                data.loadDiscoveredRegions(regions);

                List<PlayerMapData.MapPin> pins = new ArrayList<>();
                NbtList pinsList = p.getList("pins", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < pinsList.size(); i++) {
                    NbtCompound pn = pinsList.getCompound(i);
                    pins.add(new PlayerMapData.MapPin(
                            pn.getInt("x"),
                            pn.getInt("z"),
                            pn.getString("l"),
                            pn.getString("t")
                    ));
                }
                data.loadPins(pins);
                data.setGrandExplorerClaimed(p.getBoolean("grandExplorerClaimed"));

                state.playerMaps.put(uuid, data);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return state;
    }
}
