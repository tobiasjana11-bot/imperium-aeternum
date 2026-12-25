package com.imperium.aeternum.map;

/**
 * Immutable definition of one of the 13 historical regions in imperium:antiquitas
 * for the Tabula Orbis discoverable world map.
 */
public record RegionDefinition(
        String biomeId,
        String displayName,
        String subtitle,
        String faction,
        String recommendedRank,
        String signatureMonument,
        int argbColor
) {
}
