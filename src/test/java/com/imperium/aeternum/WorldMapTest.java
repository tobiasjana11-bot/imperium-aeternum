package com.imperium.aeternum;

import com.imperium.aeternum.map.PlayerMapData;
import com.imperium.aeternum.map.RegionCatalog;
import com.imperium.aeternum.map.RegionDefinition;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WorldMapTest {

    @Test
    void testRegionCatalogCompletenessAndFallbacks() {
        assertEquals(13, RegionCatalog.TOTAL_REGIONS);
        assertEquals(13, RegionCatalog.all().size());

        Set<String> ids = new HashSet<>();
        for (RegionDefinition def : RegionCatalog.all()) {
            assertTrue(ids.add(def.biomeId()), "Duplicate biomeId: " + def.biomeId());
            assertTrue(def.biomeId().startsWith("imperium:"));
            assertFalse(def.displayName().isBlank());
            assertFalse(def.subtitle().isBlank());
            assertFalse(def.faction().isBlank());
            assertFalse(def.recommendedRank().isBlank());
            assertFalse(def.signatureMonument().isBlank());
            assertEquals(0xFF000000, def.argbColor() & 0xFF000000, "Color must be opaque ARGB");
            assertTrue(RegionCatalog.byBiomeId(def.biomeId()).isPresent());
            assertEquals(def.argbColor(), RegionCatalog.colorForBiome(def.biomeId()));
        }

        // Overworld fallback colors
        assertNotEquals(RegionCatalog.colorForBiome("minecraft:ocean"), RegionCatalog.colorForBiome("minecraft:desert"));
        assertNotEquals(RegionCatalog.colorForBiome("minecraft:forest"), RegionCatalog.colorForBiome("minecraft:snowy_peaks"));
        assertEquals("Dark Forest", RegionCatalog.displayNameForBiome("minecraft:dark_forest"));
    }

    @Test
    void testFogOfWarThreeByThreeCellDiscoveryAndPacking() {
        PlayerMapData data = new PlayerMapData();
        assertEquals(0, data.getDiscoveredCells().size());

        // Negative coordinate packing round-trip
        long packed = PlayerMapData.packCell(-17, -42);
        assertEquals(-17, PlayerMapData.unpackCellX(packed));
        assertEquals(-42, PlayerMapData.unpackCellZ(packed));

        // 1 cell = 64x64 blocks -> block (128, -64) maps to cell (2, -1)
        PlayerMapData.DiscoveryResult first = data.discoverAtBlock(128, -64, "imperium:latium_plains");
        assertTrue(first.anyNewCell());
        assertTrue(first.newRegion());
        assertNotNull(first.region());
        assertEquals("Latium-Ebenen", first.region().displayName());

        // 3x3 neighborhood = 9 cells revealed around (2, -1)
        assertEquals(9, data.getDiscoveredCells().size());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                assertTrue(data.isCellDiscovered(2 + dx, -1 + dz));
                assertEquals("imperium:latium_plains", data.getCellBiome(2 + dx, -1 + dz));
            }
        }

        // Re-discovering same cell does not trigger new cell or new region
        PlayerMapData.DiscoveryResult repeat = data.discoverCell(2, -1, "imperium:latium_plains");
        assertFalse(repeat.anyNewCell());
        assertFalse(repeat.newRegion());
    }

    @Test
    void testThirteenRegionProgressionToGrandExplorer() {
        PlayerMapData data = new PlayerMapData();
        assertEquals(0, data.getExplorationPercent());
        assertFalse(data.isAllRegionsDiscovered());

        // Non-Antiquitas biome does not count toward the 13 regions
        PlayerMapData.DiscoveryResult overworld = data.discoverCell(0, 0, "minecraft:plains");
        assertTrue(overworld.anyNewCell());
        assertFalse(overworld.newRegion());
        assertEquals(0, data.getDiscoveredRegionCount());
        assertEquals(0, data.getExplorationPercent());

        int idx = 0;
        for (RegionDefinition def : RegionCatalog.all()) {
            PlayerMapData.DiscoveryResult res = data.discoverCell(idx * 5, 0, def.biomeId());
            assertTrue(res.newRegion(), "Expected new region for " + def.biomeId());
            idx++;
            assertEquals(idx, data.getDiscoveredRegionCount());
        }

        assertEquals(13, data.getDiscoveredRegionCount());
        assertEquals(100, data.getExplorationPercent());
        assertTrue(data.isAllRegionsDiscovered());
        assertFalse(data.isGrandExplorerClaimed());
        data.setGrandExplorerClaimed(true);
        assertTrue(data.isGrandExplorerClaimed());
    }

    @Test
    void testWaypointPinsAndCellCap() {
        PlayerMapData data = new PlayerMapData();
        assertTrue(data.addPin(120, -240, "Castrum Nord", "custom"));
        assertEquals(1, data.getPins().size());
        assertEquals("Castrum Nord", data.getPins().get(0).label());

        // Updating nearby pin replaces instead of duplicating
        assertTrue(data.addPin(125, -236, "Castrum Haupttor", "custom"));
        assertEquals(1, data.getPins().size());
        assertEquals("Castrum Haupttor", data.getPins().get(0).label());

        assertTrue(data.removePinNear(120, -240, 20));
        assertTrue(data.getPins().isEmpty());

        // Enforce MAX_CELLS = 4096 cap
        for (int i = 0; i < PlayerMapData.MAX_CELLS + 150; i++) {
            data.putCellRaw(PlayerMapData.packCell(i, 0), "imperium:mare_nostrum");
        }
        assertEquals(PlayerMapData.MAX_CELLS, data.getDiscoveredCells().size());
    }
}
