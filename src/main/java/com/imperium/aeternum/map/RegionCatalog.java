package com.imperium.aeternum.map;

import java.util.*;

/**
 * Historical 13-region cartographic atlas for imperium:antiquitas,
 * including antique parchment fallback colors for vanilla/Overworld biomes.
 */
public final class RegionCatalog {
    public static final int TOTAL_REGIONS = 13;

    private static final List<RegionDefinition> REGIONS = List.of(
            new RegionDefinition(
                    "imperium:latium_plains",
                    "Latium-Ebenen",
                    "Herzland des Römischen Reiches (SPQR)",
                    "SPQR",
                    "Tiro+",
                    "Castrum Stativum",
                    0xFFA8B568
            ),
            new RegionDefinition(
                    "imperium:tuscan_cypress_hills",
                    "Toskanische Zypressenhügel",
                    "Weinberge & Villen der Republik (SPQR)",
                    "SPQR",
                    "Tiro+",
                    "Villa Rustica & Aquädukt",
                    0xFF8FA35D
            ),
            new RegionDefinition(
                    "imperium:vesuvius_basalt_peaks",
                    "Vesuv-Basaltgipfel",
                    "Vulkanische Höhen Kampaniens (SPQR)",
                    "SPQR",
                    "Miles+",
                    "Schmiede des Vulcanus",
                    0xFF6B534B
            ),
            new RegionDefinition(
                    "imperium:punic_dunes",
                    "Punische Dünen",
                    "Küstensande des Karthagischen Reiches",
                    "Karthago",
                    "Miles+",
                    "Cothon-Hafen",
                    0xFFD4AD62
            ),
            new RegionDefinition(
                    "imperium:mare_nostrum",
                    "Mare Nostrum",
                    "Antikes Mittelmeer & Seewege",
                    "Mare Nostrum",
                    "Tiro+",
                    "Pharos & Triremen-Route",
                    0xFF3F738E
            ),
            new RegionDefinition(
                    "imperium:teutoburg_forest",
                    "Teutoburger Urwald",
                    "Reich der Germania Magna",
                    "Germania Magna",
                    "Miles+",
                    "Thing-Langhalle",
                    0xFF3E6342
            ),
            new RegionDefinition(
                    "imperium:celtic_highlands",
                    "Keltisches Hochland",
                    "Nebelberge von Gallia & den Druiden",
                    "Gallia & Kelten",
                    "Miles+",
                    "Nemeton-Steinkreis",
                    0xFF5D7A63
            ),
            new RegionDefinition(
                    "imperium:parthian_steppe",
                    "Parthische Steppe",
                    "Weiten der Ost-Imperium-Kataphrakte",
                    "Partherreich",
                    "Centurio+",
                    "Atashgah-Feuertempel",
                    0xFFB89552
            ),
            new RegionDefinition(
                    "imperium:nile_delta",
                    "Nildelta-Oase",
                    "Fruchtbares Reich der Pharaonen",
                    "Ägypten",
                    "Miles+",
                    "Pylon & Nilometer",
                    0xFF4F8E65
            ),
            new RegionDefinition(
                    "imperium:aegean_coast",
                    "Ägäische Küste",
                    "Kalksteinklippen & Poleis von Hellas",
                    "Hellas",
                    "Tiro+",
                    "Akropolis",
                    0xFF8BB8AE
            ),
            new RegionDefinition(
                    "imperium:dacian_peaks",
                    "Karpatische Daker-Gipfel",
                    "Bergfestungen des Königreichs Dacia",
                    "Dacia",
                    "Centurio+",
                    "Dava-Bergfestung",
                    0xFF7B7872
            ),
            new RegionDefinition(
                    "imperium:rubicon_battlefield",
                    "Rubikon-Schlachtfeld",
                    "Umkämpfte Grenzlande des Bürgerkriegs",
                    "Römische Rebellen",
                    "Legatus+",
                    "Spartacus-Refugium",
                    0xFF8C4A3E
            ),
            new RegionDefinition(
                    "imperium:numidian_savanna",
                    "Numidische Savanne",
                    "Steppenland der Numidischen Reiter",
                    "Numidien",
                    "Centurio+",
                    "Medracen-Mausoleum",
                    0xFFC4924A
            )
    );

    private static final Map<String, RegionDefinition> BY_ID;

    static {
        Map<String, RegionDefinition> map = new LinkedHashMap<>();
        for (RegionDefinition def : REGIONS) {
            map.put(def.biomeId(), def);
        }
        BY_ID = Collections.unmodifiableMap(map);
    }

    private RegionCatalog() {}

    public static List<RegionDefinition> all() {
        return REGIONS;
    }

    public static Optional<RegionDefinition> byBiomeId(String biomeId) {
        if (biomeId == null || biomeId.isEmpty()) return Optional.empty();
        return Optional.ofNullable(BY_ID.get(biomeId));
    }

    public static boolean isAntiquitasRegion(String biomeId) {
        return biomeId != null && BY_ID.containsKey(biomeId);
    }

    /**
     * Returns an antique cartographic ARGB color for any Antiquitas or vanilla/Overworld biome.
     */
    public static int colorForBiome(String biomeId) {
        if (biomeId == null || biomeId.isEmpty()) {
            return 0xFF8E9B64;
        }
        RegionDefinition known = BY_ID.get(biomeId);
        if (known != null) {
            return known.argbColor();
        }
        String lower = biomeId.toLowerCase(Locale.ROOT);
        if (lower.contains("ocean") || lower.contains("river") || lower.contains("sea")) {
            return 0xFF47748C;
        }
        if (lower.contains("beach") || lower.contains("shore")) {
            return 0xFFD2BE84;
        }
        if (lower.contains("desert") || lower.contains("dune")) {
            return 0xFFD4B46A;
        }
        if (lower.contains("badlands") || lower.contains("mesa")) {
            return 0xFFB86B46;
        }
        if (lower.contains("savanna")) {
            return 0xFFB89E54;
        }
        if (lower.contains("snow") || lower.contains("ice") || lower.contains("frozen") || lower.contains("grove")) {
            return 0xFFC7D1D4;
        }
        if (lower.contains("swamp") || lower.contains("mangrove") || lower.contains("marsh")) {
            return 0xFF566E52;
        }
        if (lower.contains("jungle") || lower.contains("bamboo")) {
            return 0xFF4B7C44;
        }
        if (lower.contains("taiga") || lower.contains("spruce") || lower.contains("pine")) {
            return 0xFF476348;
        }
        if (lower.contains("forest") || lower.contains("woods") || lower.contains("birch")) {
            return 0xFF5B7D4C;
        }
        if (lower.contains("peak") || lower.contains("mountain") || lower.contains("hills")
                || lower.contains("slopes") || lower.contains("stony")) {
            return 0xFF7D7B74;
        }
        if (lower.contains("nether") || lower.contains("crimson") || lower.contains("basalt")) {
            return 0xFF7A3832;
        }
        if (lower.contains("end")) {
            return 0xFF6B5B7B;
        }
        // Default plains / meadow antique olive
        return 0xFF8E9B64;
    }

    /**
     * Human-readable display name for any biome ID (Antiquitas regions in German, fallback formatted).
     */
    public static String displayNameForBiome(String biomeId) {
        if (biomeId == null || biomeId.isEmpty()) {
            return "Unbekanntes Land";
        }
        RegionDefinition known = BY_ID.get(biomeId);
        if (known != null) {
            return known.displayName();
        }
        String path = biomeId.contains(":") ? biomeId.substring(biomeId.indexOf(':') + 1) : biomeId;
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.isEmpty() ? biomeId : sb.toString();
    }
}
