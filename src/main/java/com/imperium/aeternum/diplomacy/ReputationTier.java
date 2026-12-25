package com.imperium.aeternum.diplomacy;

/**
 * 5-tier Roman Foedus & Fama diplomatic reputation levels (-100 to +100).
 * Pure Java enum so JUnit 5 tests require no Minecraft bootstrap.
 */
public enum ReputationTier {
    HOSTIS(-100, -40, "Hostis", "Hostis (Staatsfeind)", 0xAA0000),
    SUSPECTUS(-39, -10, "Suspectus", "Suspectus (Misstraut)", 0xFF5555),
    PEREGRINUS(-9, 24, "Peregrinus", "Peregrinus (Neutral)", 0xAAAAAA),
    HOSPES(25, 64, "Hospes", "Hospes (Gastfreund)", 0x55FF55),
    SOCIUS(65, 100, "Socius", "Socius Populi (Bundesgenosse)", 0xFFAA00);

    public final int minReputation;
    public final int maxReputation;
    public final String latinTitle;
    public final String displayName;
    public final int colorRgb;

    ReputationTier(int minReputation, int maxReputation, String latinTitle, String displayName, int colorRgb) {
        this.minReputation = minReputation;
        this.maxReputation = maxReputation;
        this.latinTitle = latinTitle;
        this.displayName = displayName;
        this.colorRgb = colorRgb;
    }

    public boolean isHostile() {
        return this == HOSTIS;
    }

    public boolean isAllied() {
        return this == HOSPES || this == SOCIUS;
    }

    public static ReputationTier fromReputation(int reputation) {
        int clamped = Math.max(-100, Math.min(100, reputation));
        if (clamped <= -40) return HOSTIS;
        if (clamped <= -10) return SUSPECTUS;
        if (clamped <= 24) return PEREGRINUS;
        if (clamped <= 64) return HOSPES;
        return SOCIUS;
    }
}
