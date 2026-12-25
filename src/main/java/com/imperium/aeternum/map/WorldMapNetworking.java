package com.imperium.aeternum.map;

import com.imperium.aeternum.ImperiumMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

import java.util.ArrayList;
import java.util.List;

/**
 * Minecraft 1.21.4 CustomPayload networking for the Tabula Orbis world map,
 * Fog-of-War sync, custom pins, and WoW-style Zone Discovery banners.
 */
public final class WorldMapNetworking {

    public record CellEntry(int cellX, int cellZ, String biomeId) {
        public static final PacketCodec<RegistryByteBuf, CellEntry> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, CellEntry::cellX,
                PacketCodecs.VAR_INT, CellEntry::cellZ,
                PacketCodecs.STRING, CellEntry::biomeId,
                CellEntry::new
        );
    }

    public record PinEntry(int x, int z, String label, String type) {
        public static final PacketCodec<RegistryByteBuf, PinEntry> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, PinEntry::x,
                PacketCodecs.VAR_INT, PinEntry::z,
                PacketCodecs.STRING, PinEntry::label,
                PacketCodecs.STRING, PinEntry::type,
                PinEntry::new
        );
    }

    public record SyncMapPayload(
            int playerX,
            int playerZ,
            float playerYaw,
            String dimensionId,
            String currentBiomeId,
            List<CellEntry> cells,
            List<String> discoveredRegions,
            List<PinEntry> pins,
            boolean openGui
    ) implements CustomPayload {
        public static final Id<SyncMapPayload> ID = new Id<>(ImperiumMod.id("sync_world_map"));

        public static final PacketCodec<RegistryByteBuf, SyncMapPayload> CODEC = new PacketCodec<>() {
            @Override
            public SyncMapPayload decode(RegistryByteBuf buf) {
                int playerX = buf.readVarInt();
                int playerZ = buf.readVarInt();
                float playerYaw = buf.readFloat();
                String dimensionId = buf.readString();
                String currentBiomeId = buf.readString();

                int cellCount = Math.min(buf.readVarInt(), PlayerMapData.MAX_CELLS);
                List<CellEntry> cells = new ArrayList<>(cellCount);
                for (int i = 0; i < cellCount; i++) {
                    cells.add(CellEntry.CODEC.decode(buf));
                }

                int regionCount = Math.min(buf.readVarInt(), 64);
                List<String> regions = new ArrayList<>(regionCount);
                for (int i = 0; i < regionCount; i++) {
                    regions.add(buf.readString());
                }

                int pinCount = Math.min(buf.readVarInt(), PlayerMapData.MAX_PINS);
                List<PinEntry> pins = new ArrayList<>(pinCount);
                for (int i = 0; i < pinCount; i++) {
                    pins.add(PinEntry.CODEC.decode(buf));
                }

                boolean openGui = buf.readBoolean();
                return new SyncMapPayload(playerX, playerZ, playerYaw, dimensionId, currentBiomeId, cells, regions, pins, openGui);
            }

            @Override
            public void encode(RegistryByteBuf buf, SyncMapPayload value) {
                buf.writeVarInt(value.playerX());
                buf.writeVarInt(value.playerZ());
                buf.writeFloat(value.playerYaw());
                buf.writeString(value.dimensionId());
                buf.writeString(value.currentBiomeId());

                buf.writeVarInt(value.cells().size());
                for (CellEntry cell : value.cells()) {
                    CellEntry.CODEC.encode(buf, cell);
                }

                buf.writeVarInt(value.discoveredRegions().size());
                for (String region : value.discoveredRegions()) {
                    buf.writeString(region);
                }

                buf.writeVarInt(value.pins().size());
                for (PinEntry pin : value.pins()) {
                    PinEntry.CODEC.encode(buf, pin);
                }

                buf.writeBoolean(value.openGui());
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record ZoneDiscoveredPayload(
            String zoneTitle,
            String zoneSubtitle,
            int gloriaAwarded,
            int discoveredCount,
            int totalRegions
    ) implements CustomPayload {
        public static final Id<ZoneDiscoveredPayload> ID = new Id<>(ImperiumMod.id("zone_discovered"));

        public static final PacketCodec<RegistryByteBuf, ZoneDiscoveredPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, ZoneDiscoveredPayload::zoneTitle,
                PacketCodecs.STRING, ZoneDiscoveredPayload::zoneSubtitle,
                PacketCodecs.VAR_INT, ZoneDiscoveredPayload::gloriaAwarded,
                PacketCodecs.VAR_INT, ZoneDiscoveredPayload::discoveredCount,
                PacketCodecs.VAR_INT, ZoneDiscoveredPayload::totalRegions,
                ZoneDiscoveredPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record RequestMapPayload(boolean openGui) implements CustomPayload {
        public static final Id<RequestMapPayload> ID = new Id<>(ImperiumMod.id("request_world_map"));

        public static final PacketCodec<RegistryByteBuf, RequestMapPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOLEAN, RequestMapPayload::openGui,
                RequestMapPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record AddMapPinPayload(int x, int z, String label) implements CustomPayload {
        public static final Id<AddMapPinPayload> ID = new Id<>(ImperiumMod.id("add_map_pin"));

        public static final PacketCodec<RegistryByteBuf, AddMapPinPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, AddMapPinPayload::x,
                PacketCodecs.VAR_INT, AddMapPinPayload::z,
                PacketCodecs.STRING, AddMapPinPayload::label,
                AddMapPinPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private WorldMapNetworking() {}

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(SyncMapPayload.ID, SyncMapPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ZoneDiscoveredPayload.ID, ZoneDiscoveredPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestMapPayload.ID, RequestMapPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AddMapPinPayload.ID, AddMapPinPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestMapPayload.ID, (payload, context) ->
                context.server().execute(() -> syncMap(context.player(), payload.openGui())));

        ServerPlayNetworking.registerGlobalReceiver(AddMapPinPayload.ID, (payload, context) ->
                context.server().execute(() -> MapDiscoveryManager.addPin(
                        context.player(), payload.x(), payload.z(), payload.label(), "custom")));
    }

    public static void syncMap(ServerPlayerEntity player, boolean openGui) {
        if (player == null || player.getServer() == null) return;

        // Ensure the player's current cell is revealed before syncing
        MapDiscoveryManager.samplePlayer(player, false);
        PlayerMapData data = MapDiscoveryManager.get(player);

        BlockPos pos = player.getBlockPos();
        String dimensionId = player.getServerWorld().getRegistryKey().getValue().toString();
        RegistryEntry<Biome> biomeEntry = player.getServerWorld().getBiome(pos);
        String currentBiomeId = biomeEntry.getKey()
                .map(k -> k.getValue().toString())
                .orElse("minecraft:plains");

        List<CellEntry> cells = new ArrayList<>(data.getDiscoveredCells().size());
        for (var entry : data.getDiscoveredCells().entrySet()) {
            long packed = entry.getKey();
            cells.add(new CellEntry(
                    PlayerMapData.unpackCellX(packed),
                    PlayerMapData.unpackCellZ(packed),
                    entry.getValue()
            ));
        }

        List<String> regions = new ArrayList<>(data.getDiscoveredRegions());

        List<PinEntry> pins = new ArrayList<>(data.getPins().size());
        for (PlayerMapData.MapPin pin : data.getPins()) {
            pins.add(new PinEntry(pin.x(), pin.z(), pin.label(), pin.type()));
        }

        ServerPlayNetworking.send(player, new SyncMapPayload(
                pos.getX(),
                pos.getZ(),
                player.getYaw(),
                dimensionId,
                currentBiomeId,
                cells,
                regions,
                pins,
                openGui
        ));
    }

    public static void sendZoneDiscovered(
            ServerPlayerEntity player,
            String zoneTitle,
            String zoneSubtitle,
            int gloriaAwarded,
            int discoveredCount,
            int totalRegions
    ) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new ZoneDiscoveredPayload(
                zoneTitle,
                zoneSubtitle,
                gloriaAwarded,
                discoveredCount,
                totalRegions
        ));
    }
}
