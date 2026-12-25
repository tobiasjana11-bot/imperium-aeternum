package com.imperium.aeternum.map;

import java.util.*;

/**
 * Pure POJO storing a player's Tabula Orbis Fog-of-War exploration state,
 * discovered Antiquitas regions, custom waypoint pins, and Grand Explorer reward flag.
 * Kept free of Minecraft classes for fast JUnit 5 unit testing.
 */
public final class PlayerMapData {
    public static final int CELL_SHIFT = 6; // 64x64 blocks per cell
    public static final int CELL_SIZE = 1 << CELL_SHIFT;
    public static final int REVEAL_RADIUS = 1; // 3x3 cells = 192x192 blocks
    public static final int MAX_CELLS = 4096;
    public static final int MAX_PINS = 64;

    public record MapPin(int x, int z, String label, String type) {}

    public record DiscoveryResult(boolean anyNewCell, boolean newRegion, RegionDefinition region) {}

    private final LinkedHashMap<Long, String> discoveredCells = new LinkedHashMap<>();
    private final LinkedHashSet<String> discoveredRegions = new LinkedHashSet<>();
    private final List<MapPin> pins = new ArrayList<>();
    private boolean grandExplorerClaimed = false;

    public static long packCell(int cellX, int cellZ) {
        return (((long) cellX) << 32) | (cellZ & 0xFFFFFFFFL);
    }

    public static int unpackCellX(long packed) {
        return (int) (packed >> 32);
    }

    public static int unpackCellZ(long packed) {
        return (int) packed;
    }

    public static int toCellCoord(int blockCoord) {
        return blockCoord >> CELL_SHIFT;
    }

    /**
     * Reveals a 3x3 cell neighborhood (192x192 blocks) around (cellX, cellZ)
     * and checks whether a new Antiquitas region was discovered.
     */
    public DiscoveryResult discoverCell(int cellX, int cellZ, String biomeId) {
        String safeBiome = (biomeId == null || biomeId.isEmpty()) ? "minecraft:plains" : biomeId;
        boolean anyNewCell = false;

        for (int dx = -REVEAL_RADIUS; dx <= REVEAL_RADIUS; dx++) {
            for (int dz = -REVEAL_RADIUS; dz <= REVEAL_RADIUS; dz++) {
                long key = packCell(cellX + dx, cellZ + dz);
                boolean isCenter = (dx == 0 && dz == 0);
                if (!discoveredCells.containsKey(key)) {
                    putCellBounded(key, safeBiome);
                    anyNewCell = true;
                } else if (isCenter && !safeBiome.equals(discoveredCells.get(key))) {
                    // Keep the center cell accurate if the player walks directly into a new biome border
                    discoveredCells.put(key, safeBiome);
                }
            }
        }

        boolean newRegion = false;
        RegionDefinition regionDef = RegionCatalog.byBiomeId(safeBiome).orElse(null);
        if (regionDef != null && discoveredRegions.add(regionDef.biomeId())) {
            newRegion = true;
        }

        return new DiscoveryResult(anyNewCell, newRegion, regionDef);
    }

    public DiscoveryResult discoverAtBlock(int blockX, int blockZ, String biomeId) {
        return discoverCell(toCellCoord(blockX), toCellCoord(blockZ), biomeId);
    }

    private void putCellBounded(long key, String biomeId) {
        if (!discoveredCells.containsKey(key) && discoveredCells.size() >= MAX_CELLS) {
            Iterator<Long> it = discoveredCells.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        discoveredCells.put(key, biomeId);
    }

    public void putCellRaw(long packedKey, String biomeId) {
        if (biomeId == null || biomeId.isEmpty()) return;
        putCellBounded(packedKey, biomeId);
    }

    public boolean isCellDiscovered(int cellX, int cellZ) {
        return discoveredCells.containsKey(packCell(cellX, cellZ));
    }

    public String getCellBiome(int cellX, int cellZ) {
        return discoveredCells.get(packCell(cellX, cellZ));
    }

    public Map<Long, String> getDiscoveredCells() {
        return Collections.unmodifiableMap(discoveredCells);
    }

    public Set<String> getDiscoveredRegions() {
        return Collections.unmodifiableSet(discoveredRegions);
    }

    public void loadDiscoveredRegions(Collection<String> regions) {
        discoveredRegions.clear();
        if (regions == null) return;
        for (String r : regions) {
            if (RegionCatalog.isAntiquitasRegion(r)) {
                discoveredRegions.add(r);
            }
        }
    }

    public int getDiscoveredRegionCount() {
        return discoveredRegions.size();
    }

    /**
     * Percentage (0..100) of the 13 Antiquitas regions discovered.
     */
    public int getExplorationPercent() {
        if (discoveredRegions.isEmpty()) return 0;
        int pct = (int) Math.round((discoveredRegions.size() * 100.0) / RegionCatalog.TOTAL_REGIONS);
        return Math.max(0, Math.min(100, pct));
    }

    public boolean isAllRegionsDiscovered() {
        return discoveredRegions.size() >= RegionCatalog.TOTAL_REGIONS;
    }

    public boolean isGrandExplorerClaimed() {
        return grandExplorerClaimed;
    }

    public void setGrandExplorerClaimed(boolean grandExplorerClaimed) {
        this.grandExplorerClaimed = grandExplorerClaimed;
    }

    public List<MapPin> getPins() {
        return Collections.unmodifiableList(pins);
    }

    public boolean addPin(int x, int z, String label, String type) {
        String cleanLabel = (label == null || label.isBlank()) ? "Wegpunkt" : label.trim();
        if (cleanLabel.length() > 32) {
            cleanLabel = cleanLabel.substring(0, 32);
        }
        String cleanType = (type == null || type.isBlank()) ? "custom" : type.trim();

        // Update existing nearby pin of same type instead of stacking duplicates
        for (int i = 0; i < pins.size(); i++) {
            MapPin existing = pins.get(i);
            if (existing.type().equals(cleanType)
                    && Math.abs(existing.x() - x) <= 16
                    && Math.abs(existing.z() - z) <= 16) {
                pins.set(i, new MapPin(x, z, cleanLabel, cleanType));
                return true;
            }
        }

        if (pins.size() >= MAX_PINS) {
            pins.remove(0);
        }
        pins.add(new MapPin(x, z, cleanLabel, cleanType));
        return true;
    }

    public boolean removePinNear(int x, int z, int maxDist) {
        int distSq = maxDist * maxDist;
        for (int i = 0; i < pins.size(); i++) {
            MapPin p = pins.get(i);
            long dx = p.x() - x;
            long dz = p.z() - z;
            if (dx * dx + dz * dz <= distSq) {
                pins.remove(i);
                return true;
            }
        }
        return false;
    }

    public void loadPins(Collection<MapPin> loaded) {
        pins.clear();
        if (loaded == null) return;
        for (MapPin pin : loaded) {
            if (pins.size() >= MAX_PINS) break;
            if (pin != null) {
                pins.add(pin);
            }
        }
    }
}
